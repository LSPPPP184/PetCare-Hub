# 01 — Domain: lịch hẹn và State của lịch hẹn

Nhóm này giải thích 12 file: Appointment và 11 file trong domain/appointment. Đọc tiếp sau [nhóm giỏ hàng và đơn hàng](01-domain-02-gio-hang-don-hang.md); tiến độ chung ở [INDEX.md](INDEX.md). Các file service, repository, DTO, controller, cấu hình, template và test được đối chiếu để xác nhận hành vi; chúng chưa được tick là đã có phần giải thích riêng.

Tài liệu được lập bằng đọc mã nguồn và tìm lời gọi. Không chạy ứng dụng, Maven, test, seed hay công cụ sinh tài liệu. Mọi ca test nêu dưới đây là nội dung đã đọc trong source, không phải kết quả chạy mới.

## Thuật ngữ dùng trong nhóm

| Thuật ngữ | Ý nghĩa trong nhóm lịch hẹn |
| --- | --- |
| Entity, JPA, Hibernate | Entity là đối tượng ánh xạ tới bảng; annotation JPA mô tả cột/quan hệ, Hibernate thực hiện lưu và tải dữ liệu. |
| Service, repository, controller, DTO | Service điều phối nghiệp vụ; repository truy cập dữ liệu; controller nhận request và chọn trang; DTO mang dữ liệu giữa các tầng/giao diện. Appointment là entity, khác AppointmentService. |
| Bean, dependency injection | Bean là đối tượng Spring quản lý; dependency injection đưa đối tượng cộng tác vào constructor/trường. Các lớp State ở đây là đối tượng Java được tạo bằng new, không phải bean Spring. |
| State, Context, Factory | State cung cấp hành vi theo trạng thái; Context là Appointment, giữ mã trạng thái và ủy quyền thao tác; Factory tra mã để lấy đối tượng State. |
| Enum, lớp trừu tượng, đa hình | Enum giới hạn tập giá trị; lớp trừu tượng dùng chung hành vi; đa hình chọn phiên bản phương thức của State cụ thể qua interface AppointmentState. |
| LAZY, proxy, unproxy | LAZY cho phép tải quan hệ muộn; proxy đại diện đối tượng Hibernate chưa tải; unproxy lấy thực thể phía sau proxy để ép về đúng lớp dịch vụ. |
| Giao dịch, rollback, flush | Giao dịch gom các thay đổi; rollback hoàn tác ghi database khi lỗi; flush đẩy thay đổi xuống database nhưng chưa đồng nghĩa commit. |
| @Version, khóa lạc quan/bi quan | Version phát hiện cập nhật từ bản cũ; PESSIMISTIC_WRITE khóa bản ghi khi giao dịch khác cùng sửa. Chống trùng lịch còn cần khóa nhân viên và truy vấn khoảng giờ. |
| Snapshot | Giá và giờ kết thúc được chốt khi tạo lịch, không tính lại từ giá/thời lượng danh mục mỗi lần đọc. Tên dịch vụ/nhân viên vẫn lấy qua quan hệ hiện tại. |
| Clock, LocalDateTime | Clock là nguồn thời gian có thể thay trong test; LocalDateTime lưu ngày giờ không kèm múi giờ. AppointmentPolicy diễn giải giờ Việt Nam qua Clock được inject. |
| Observer, event | Service phát sự kiện hoàn tất; listener nhận để cộng điểm. Gọi Appointment.finish trực tiếp không tự phát sự kiện. |
| Idempotent | Gọi lặp không nhân đôi tác dụng. Hủy lịch lần nữa bị State từ chối; hoàn lượt gói còn có cờ và khóa, không có nghĩa mọi request lặp đều trả thành công. |
| CSRF, MockMvc | CSRF token giúp chống giả mạo request thay đổi dữ liệu; MockMvc mô phỏng request đi qua Spring MVC trong test. Ẩn nút trên trang không thay kiểm tra ở server. |
| BigDecimal, precision, scale | Số thập phân dùng cho tiền; precision là tổng chữ số, scale là số chữ số phần lẻ. Chuẩn hóa để tính/lưu khác với định dạng hiển thị qua MoneyFormatter. |

## Bản đồ trạng thái đã đối chiếu

| Mã lưu | Lớp State | Nhãn | Thao tác hợp lệ sau khi đã tạo lịch |
| --- | --- | --- | --- |
| BOOKED | BookedState | Đã đặt | START → IN_PROGRESS; CANCEL → CANCELLED |
| IN_PROGRESS | InProgressState | Đang thực hiện | FINISH → DONE |
| DONE | DoneState | Hoàn tất | Không có |
| CANCELLED | CancelledState | Đã hủy | Không có |

```mermaid
stateDiagram-v2
    [*] --> BOOKED: create / book
    BOOKED --> IN_PROGRESS: start
    BOOKED --> CANCELLED: cancel
    IN_PROGRESS --> DONE: finish
    DONE --> [*]
    CANCELLED --> [*]
```

Cạnh khởi tạo biểu diễn Appointment.create gọi trực tiếp BookedState.book khi stateName còn null. Không có enum DRAFT và không có thao tác đặt lại lịch đã tạo. Hai cạnh tới [*] chỉ đánh dấu kết thúc, không phải phương thức mới.

AppointmentStateTest.testsWholeTransitionTable sinh 4 trạng thái × 4 thao tác book/start/finish/cancel = 16 cặp: 3 hợp lệ và 13 bị từ chối. Test còn kiểm tra getName khớp enum, danh sách nút tương ứng với thao tác hợp lệ và trạng thái không đổi sau lỗi. initialBookingSnapshotsPriceAndDuration kiểm tra riêng khởi tạo BOOKED.

Tên bảng/cột tường minh lấy từ annotation. Khi annotation không đặt tên cột, phần dưới ghi tên thuộc tính Java, không coi đó là tên cột SQL đã kiểm chứng. Getter Lombok trả kiểu tương ứng của trường; getter viết tay được giải thích riêng. Ví dụ số thập phân là dữ liệu tính toán/test, còn template dùng MoneyFormatter qua bean money.

### src/main/java/com/petcare/domain/Appointment.java

- **Loại và tầng**: Entity domain ánh xạ bảng appointments; Context của State pattern lịch hẹn.

- **Mục đích**: Giữ khách hàng, thú cưng, dịch vụ, nhân viên, khoảng giờ và giá chốt của một lịch. Bảo vệ cách khởi tạo, chuyển trạng thái, áp dụng gói và đánh dấu đã hoàn lượt.

- **Tính năng và trách nhiệm**: Kiểm tra dữ liệu tạo lịch; chốt giá/thời lượng; lưu mã trạng thái; ủy quyền book/start/finish/cancel; chốt giảm giá hoặc ghi nhận dùng gói; đọc tương thích lịch cũ thiếu cột giảm giá; nhận khóa nhận diện dữ liệu mẫu. Entity không tự tìm giờ trống, phân quyền người đăng nhập, trừ/hoàn lượt gói hoặc cộng điểm.

- **Thành phần chính**:
  - Long id sinh IDENTITY; long version có @Version. String seedKey có length=100, updatable=false, không unique tường minh. assignSeedKey(String key): void chỉ gán khi chưa có key/id, key không null/trắng và dài tối đa 100; sai ném IllegalArgumentException.
  - User customer, User staff và ServiceItem service: ManyToOne LAZY, optional=false; tên khóa ngoại lần lượt customer_id, staff_id, service_id. @JoinColumn chỉ ghi tên, không ghi nullable=false riêng. Không khai báo cascade cho các quan hệ này.
  - String petName: không null, tối đa 100; Species petSpecies: EnumType.STRING, không null, length=20. Lịch ghi tên/loài, không có trường liên kết OwnedPet trong file.
  - LocalDateTime startTime/endTime: đều không null. String note: length=1000. BigDecimal price: không null, precision=19, scale=2.
  - Subscription subscription: ManyToOne LAZY, tùy chọn, không chỉ định tên cột. boolean subscriptionUseRefunded: không null, columnDefinition là bit default 0; giá trị Java ban đầu false.
  - BigDecimal discountAmount/finalAmount: precision=19, scale=2, cho phép null để đọc lịch cũ. AppointmentStatus stateName: EnumType.STRING, không null khi lưu, length=20; lúc new còn null.
  - Bảng có index idx_appointment_staff_time trên staff_id,start_time,end_time và idx_appointment_customer trên customer_id. Đây là chỉ mục hỗ trợ truy vấn, không phải unique chống trùng lịch.
  - @Getter sinh getter các trường; boolean dùng isSubscriptionUseRefunded. @NoArgsConstructor(PROTECTED) tạo constructor không tham số cho JPA; không sinh setter công khai.
  - static create(User customer,String petName,Species species,ServiceItem service,User staff,LocalDateTime start,String note): Appointment kiểm tra vai trò CUSTOMER/STAFF chính xác, tên/loài/ghi chú, dịch vụ qua AppointmentServices.require, start và thời lượng dương. Tên/ghi chú được strip sau kiểm tra độ dài; note null thành chuỗi rỗng. endTime=start.plusMinutes(durationMinutes); price lấy calculatePrice và setScale(2,UNNECESSARY). Giá cần làm tròn bị đổi thành AppointmentException; giá âm hoặc precision>19 cũng bị từ chối. Cuối cùng BookedState.book trả BOOKED; phương thức trả lịch chưa tự lưu.
  - @Transient getState(): AppointmentState tra Factory từ stateName. getDiscountAmount(): BigDecimal trả ZERO khi trường null; getFinalAmount(): BigDecimal trả price khi trường null. Getter chỉ diễn giải dữ liệu cũ, không gán lại trường.
  - snapshotDiscount(BigDecimal discount): void chỉ nhận khi id còn null, discount không null, không âm, không vượt price; sai ném AppointmentException. Hợp lệ thì setScale(2,UNNECESSARY), lưu discountAmount và finalAmount=price-discountAmount; lỗi cần làm tròn ở đây là ArithmeticException, không được chuyển đổi như trong create.
  - applySubscription(Subscription subscription): void từ chối khi đã có id/gói, đầu vào null hoặc customer.id không bằng customer.id của gói; hợp lệ gán quan hệ và đặt cả price, discountAmount, finalAmount thành 0.00. Phương thức không tự kiểm tra hạn, dịch vụ được hưởng, số lượt hay trừ lượt.
  - markSubscriptionUseRefunded(): void yêu cầu CANCELLED, có subscription và cờ chưa true; sai ném AppointmentException. Hợp lệ chỉ đổi cờ true, không tự cộng lại lượt.
  - book(), start(), finish(), cancel(): void lấy State, gọi thao tác rồi gán enum trả về. Lỗi InvalidStateTransitionException xảy ra trước phép gán; book trên lịch đã khởi tạo luôn bị từ chối.

- **Luồng hoạt động**:
  1. AppointmentController nhận POST /appointments; AppointmentService.book xác định khách, khóa User khách, User nhân viên, Product dịch vụ, rồi kiểm tra giờ và xung đột trước khi gọi create.
  2. create chốt dữ liệu và BOOKED. Ví dụ AppointmentStateTest tạo dịch vụ VET giá 100.00, thời lượng 45 phút, giờ 10:00 thì endTime=10:45.
  3. SubscriptionService.useOnce tìm gói phù hợp và trừ lượt trong giao dịch hiện tại. Có gói thì service gọi applySubscription; không có thì gọi snapshotDiscount bằng kết quả LoyaltyPricingService.snapshot. Sau đó repository.save trả id.
  4. Khách hủy: AppointmentService kiểm tra chủ, khóa dữ liệu, kiểm tra còn ít nhất 2 giờ, gọi cancel rồi SubscriptionService.restoreUse. Nhân viên được giao hoặc ADMIN hủy BOOKED không qua giới hạn 2 giờ. Service hoàn lượt và đánh dấu cờ trong cùng giao dịch.
  5. Nhân viên/ADMIN bắt đầu rồi hoàn tất qua service. Appointment.finish chỉ đổi IN_PROGRESS → DONE; AppointmentService.finish mới phát AppointmentCompletedEvent cho LoyaltyEventListener.
  6. AppointmentView.from đọc các getter và State để tạo nhãn/nút. Repository truy vấn lịch chưa CANCELLED khi xét chiếm giờ; sửa giá/thời lượng dịch vụ sau khi đặt không đổi price/endTime đã chốt.

- **Phụ thuộc**: User/Role, Species, ServiceItem, Subscription, các lớp trong domain/appointment, JPA/Lombok và java.math/java.time. Caller chính: service/AppointmentService.java, service/SubscriptionService.java, service/LoyaltyService.java, dto/AppointmentView.java, config/AppointmentDemoSeeder.java; repository/AppointmentRepository.java lưu/truy vấn; service/ProductDeletionPolicy.java đếm tham chiếu qua JPQL; domain/PointTransaction.java liên kết relatedAppointment. Các State nhận Appointment làm tham số. Các đường dẫn rút gọn lấy gốc src/main/java/com/petcare/; phụ lục ghi đường dẫn đầy đủ. Các test tạo trực tiếp còn có AppointmentStateTest, DashboardIntegrationTest, ProductLifecycleIntegrationTest.

- **Quy tắc nghiệp vụ và ràng buộc**: Người thực hiện phải có role STAFF, dù ADMIN được quyền quản lý lịch ở service. Tên tối đa 100, ghi chú tối đa 1000 được kiểm tra trên đầu vào trước strip; loài bắt buộc. Chỉ dịch vụ GROOMING/VET đang active; thời lượng dương; giá không âm, vừa cột (19,2). Giá giảm phải trong [0,price]. Điều kiện không quá khứ, ngày/giờ làm việc, trùng nhân viên và hạn hủy không nằm trong create/State. Không có phương thức đổi nhân viên hoặc dời lịch trong entity này.

- **Design pattern và kỹ thuật OOP**: Appointment đóng gói trường private, không setter và cho phép đổi qua phương thức nghiệp vụ. State tách hành vi theo trạng thái, Factory trả implementation qua interface; entity không switch trạng thái. create là phương thức tạo có kiểm tra, không đồng nghĩa ProductFactory của hệ sản phẩm. Observer được phối hợp ở service/event, không nằm trong finish của entity.

- **Bảo mật, đồng thời, thời gian, dữ liệu**: Vai trò của đối tượng truyền vào không thay kiểm tra phiên đăng nhập/quyền sở hữu. SecurityConfig, CommerceAccess, AppointmentService và CSRF bảo vệ request. @Version phát hiện cập nhật bản cũ; khóa nhân viên trong giao dịch giúp hai khách không cùng chiếm một khoảng, vì hai lịch mới chưa có chung version để tranh chấp. Entity nhận LocalDateTime từ caller, không gọi now trực tiếp; AppointmentPolicy dùng Clock múi giờ Asia/Ho_Chi_Minh. application.properties bật nationalized character data của Hibernate; cần kiểm chứng nvarchar trên SQL Server thật. Giá/giảm giá hiển thị qua MoneyFormatter trong template, không phải setScale.

- **Test liên quan**: AppointmentStateTest.initialBookingSnapshotsPriceAndDuration và testsWholeTransitionTable; AppointmentWebTest.completeBookingJourneyAndSnapshotsSurviveServiceEdits, overlapBoundarySameStaffDifferentStaffAndCancellationReleaseSlot, cancellationCutoffAndOwnershipAreEnforcedAtPostBoundary, concurrentBookingAllowsOnlyOneCustomerForTheSameStaffAndTime. SubscriptionIntegrationTest.concurrentLastUseNeverNegativeAndDoubleCancellationRefundsOnce và bookingAndCancellationRollbackTogetherWithUses kiểm tra trừ/hoàn lượt, cờ và rollback. LoyaltyIntegrationTest.appointmentSnapshotsDiscountAndDonePublishesIdempotentEvent kiểm tra giá sau giảm 190000 giữ nguyên và cộng điểm một lần. ProductLifecycleIntegrationTest.appointmentBlocksServiceDeletion, hiddenServiceCannotBeBookedAndExistingAppointmentSurvives kiểm tra tham chiếu và ẩn dịch vụ. AppointmentDemoTest.seedsStaffAndStatesWithoutDuplicateOrBlockingCancelledSlots kiểm tra 5 lịch, đủ 4 trạng thái và seed lặp.

- **Quan sát**: getFinalAmount/getDiscountAmount không ghi sửa lịch cũ. Lịch dùng gói đặt cả price lẫn giảm giá bằng 0, không lưu lại giá danh mục ban đầu trong một trường khác. applySubscription so sánh id bằng Objects.equals; hai id null có thể bằng nhau, nên không được coi đây là kiểm tra đầy đủ cho các User chưa persist. State/Factory không nhận null như một trạng thái bình thường; create gọi BookedState trực tiếp để khởi tạo. snapshotDiscount không bắt ArithmeticException do dư phần lẻ. [CẦN XÁC MINH] Chưa thấy test riêng cho mọi nhánh dữ liệu đầu vào/null/làm tròn trong entity; các ca tích hợp hiện được đọc không chứng minh bao phủ hết. Seed key không unique và AppointmentDemoSeeder bỏ qua tạo lịch khi bảng đã có bất kỳ dòng nào, không bổ sung từng mẫu thiếu theo key.

- **Cách giải thích với giảng viên**: “Appointment là dữ liệu của lịch và là Context của State pattern. Nó chốt giá, giờ kết thúc và chỉ đổi trạng thái qua các phương thức nghiệp vụ. Service bổ sung quyền truy cập, kiểm tra thời gian, giao dịch, chống trùng lịch và phối hợp lượt gói hoặc cộng điểm.”

### src/main/java/com/petcare/domain/appointment/AbstractAppointmentState.java

- **Loại và tầng**: Lớp trừu tượng ở domain, triển khai phần hành vi chung của interface AppointmentState.

- **Mục đích**: Mặc định từ chối cả bốn thao tác để mỗi State chỉ mở các chuyển đổi hợp lệ. Tập trung cách tạo thông báo lỗi tiếng Việt.

- **Tính năng và trách nhiệm**: Cung cấp book/start/finish/cancel đều ném lỗi; tạo ngoại lệ có tên hành động và nhãn trạng thái. Lớp con cung cấp getName/getLabel và ghi đè những thao tác được phép.

- **Thành phần chính**: Không có trường hoặc ánh xạ database. protected invalid(String action): InvalidStateTransitionException tạo ngoại lệ với mẫu “Không thể … lịch hẹn ở trạng thái ….”, gọi getLabel bằng đa hình. public book(Appointment a), start(a), finish(a), cancel(a): AppointmentStatus lần lượt ném invalid với “đặt lại”, “bắt đầu”, “hoàn tất”, “hủy”; không dùng a để sửa dữ liệu. getAllowedActions kế thừa mặc định rỗng từ interface; lớp vẫn abstract vì chưa cài getName/getLabel.

- **Luồng hoạt động**: Appointment lấy State từ Factory. Nếu State không ghi đè thao tác, Java chạy phương thức của lớp này; invalid lấy nhãn cụ thể rồi ném lỗi. Ví dụ gọi finish khi BOOKED tạo lỗi chứa “hoàn tất” và “Đã đặt”; phép gán stateName trong Appointment không diễn ra.

- **Phụ thuộc**: Appointment, AppointmentState và com.petcare.domain.order.InvalidStateTransitionException. Bốn lớp kế thừa trực tiếp, đều trong src/main/java/com/petcare/domain/appointment/: BookedState.java, InProgressState.java, DoneState.java, CancelledState.java. Appointment.java sử dụng gián tiếp qua interface; AppointmentExceptionHandler xử lý ngoại lệ tại web.

- **Quy tắc nghiệp vụ và ràng buộc**: Thao tác chưa được State cụ thể cho phép đều lỗi. Không tự chuyển thành BOOKED, không bỏ qua thao tác lặp, không xác định quyền khách/nhân viên.

- **Design pattern và kỹ thuật OOP**: Kế thừa để dùng chung hành vi từ chối, trừu tượng để buộc lớp con có tên/nhãn, đa hình để chọn thao tác và nhãn thực tế. Đây là lớp hỗ trợ State; không có chuỗi thuật toán nhiều bước để khẳng định thêm một Template Method pattern.

- **Bảo mật, đồng thời, thời gian, dữ liệu**: Không có trạng thái mutable, Clock, transaction hoặc khóa. Việc từ chối bảo vệ chuỗi trạng thái nhưng không thay xác thực/quyền sở hữu. Không ghi database trước khi ném lỗi; rollback của phần nghiệp vụ khác do service điều phối.

- **Test liên quan**: AppointmentStateTest.testsWholeTransitionTable kiểm tra 13 cặp không hợp lệ của toàn bộ State, thông báo chứa “Không thể” và nhãn, stateName giữ nguyên. AppointmentWebTest.completeBookingJourneyAndSnapshotsSurviveServiceEdits gọi finish khi BOOKED và mong có flash error.

- **Quan sát**: Ngoại lệ dùng chung nằm trong package domain/order dù thông báo ở đây dành cho lịch hẹn; không phải AppointmentException. Các phương thức nhận Appointment để cùng hợp đồng với thao tác hợp lệ, nhưng bản mặc định không đọc tham số. File chưa có Javadoc tiếng Việt giải thích State và lý do dùng theo quy ước AGENTS.md.

- **Cách giải thích với giảng viên**: “Lớp nền từ chối mọi thao tác trước, rồi State cụ thể chỉ mở thao tác phù hợp. Cách này giúp không vô tình cho phép chuyển trạng thái khi thêm lớp mới. Thông báo vẫn dùng đúng nhãn của lớp con nhờ đa hình.”

### src/main/java/com/petcare/domain/appointment/AppointmentAction.java

- **Loại và tầng**: Enum domain mô tả hành động trên lịch; được DTO và template dùng để dựng nút.

- **Mục đích**: Gắn tên hành động với đoạn URL và nhãn tiếng Việt thống nhất. Phân biệt hành động START/FINISH/CANCEL với mã trạng thái BOOKED/IN_PROGRESS/DONE/CANCELLED.

- **Tính năng và trách nhiệm**: Khai báo ba thao tác có thể hiển thị; cung cấp path/label cho caller. Enum không thực thi bắt đầu, hoàn tất hoặc hủy.

- **Thành phần chính**: START có path=start, label=Bắt đầu; FINISH có path=finish, label=Hoàn tất; CANCEL có path=cancel, label=Hủy lịch. Hai trường private final String path và label; @RequiredArgsConstructor sinh constructor gán hai trường, @Getter sinh getPath(): String và getLabel(): String. Java cung cấp values()/valueOf(String) cho enum; không có cột database trong file.

- **Luồng hoạt động**: BookedState trả START,CANCEL; InProgressState trả FINISH; hai State cuối trả rỗng. AppointmentView.from sắp xếp enum rồi đưa vào actions; templates/appointments/fragments.html lặp actions để dựng POST /staff/appointments/{id}/{action.path} và nhãn action.label. Nút khách hủy dùng customerCanCancel và URL cố định, không lặp nguyên danh sách của nhân viên.

- **Phụ thuộc**: Lombok và enum Java. Caller trực tiếp: src/main/java/com/petcare/domain/appointment/AppointmentState.java, BookedState.java, InProgressState.java cùng thư mục; src/main/java/com/petcare/dto/AppointmentView.java. Consumer phía giao diện: src/main/resources/templates/appointments/fragments.html; route tương ứng ở src/main/java/com/petcare/controller/StaffAppointmentController.java. AppointmentStateTest đối chiếu enum hành động với thao tác.

- **Quy tắc nghiệp vụ và ràng buộc**: Không có BOOK trong enum; khởi tạo lịch đi qua POST đặt lịch riêng. path phải khớp các route start/finish/cancel hiện có. Set từ State không quy định thứ tự hiển thị; AppointmentView dùng sorted theo thứ tự khai báo enum, vì vậy ở BOOKED nút start đứng trước cancel.

- **Design pattern và kỹ thuật OOP**: Đóng gói metadata bất biến trong enum thay vì rải chuỗi nhãn/đường dẫn. Enum hỗ trợ State cung cấp tập thao tác, bản thân không phải implementation State.

- **Bảo mật, đồng thời, thời gian, dữ liệu**: Không quyền, Clock, transaction hoặc dữ liệu từng lịch. Các POST vẫn qua CSRF, kiểm tra người được giao/ADMIN và State phía server. Thay path gửi lên không làm một chuyển đổi bị cấm trở thành hợp lệ.

- **Test liên quan**: AppointmentStateTest.testsWholeTransitionTable dùng valueOf với tên thao tác và kiểm tra có trong allowedActions đúng lúc. AppointmentWebTest.completeBookingJourneyAndSnapshotsSurviveServiceEdits kiểm tra liên kết start/cancel ở BOOKED, finish ở IN_PROGRESS và không còn nút hủy khi DONE; adminCanManageVetAppointmentAssignedToAnotherStaffWithCsrf kiểm tra POST thiếu token bị 403.

- **Quan sát**: Nhãn hành động “Hủy lịch” khác nhãn trạng thái “Đã hủy”. Thay thứ tự enum có thể đổi thứ tự nút vì DTO dùng sorted; không liên quan tới thứ tự nghiệp vụ hoặc thứ tự lưu trạng thái.

- **Cách giải thích với giảng viên**: “AppointmentAction mô tả nút được phép xuất hiện, gồm URL và chữ trên nút. State quyết định danh sách, DTO chuyển ra giao diện, còn controller/service xử lý khi nhấn. Enum không tự cấp quyền và không tự đổi trạng thái.”

### src/main/java/com/petcare/domain/appointment/AppointmentException.java

- **Loại và tầng**: Ngoại lệ nghiệp vụ ở domain, kế thừa RuntimeException.

- **Mục đích**: Báo dữ liệu hoặc điều kiện đặt lịch/dịch vụ không hợp lệ bằng thông báo có thể đưa về giao diện. Cũng được dùng khi cấu hình dịch vụ áp dụng của gói tháng.

- **Tính năng và trách nhiệm**: Mang message từ nơi phát hiện lỗi lên caller; phân loại lỗi nghiệp vụ để controller xử lý. Không tự chọn trang, ghi log hoặc đổi dữ liệu.

- **Thành phần chính**: public AppointmentException(String message) gọi super(message). Không có trường riêng, mã lỗi hoặc constructor nhận cause; getMessage và hành vi ném/bắt kế thừa RuntimeException. Đây là unchecked exception: phương thức gọi không bắt buộc khai báo throws.

- **Luồng hoạt động**: AppointmentServices.require từ chối dịch vụ ẩn/sai loại, hoặc AppointmentPolicy từ chối hủy quá sát giờ, bằng ngoại lệ này. AppointmentExceptionHandler.business bắt ngoại lệ, đặt flash error rồi redirect về trang lịch/dịch vụ phù hợp. Khi ProductService/MonthlyCarePackage báo lỗi chọn dịch vụ cho gói, ProductController.save bắt và thêm lỗi form.

- **Phụ thuộc**: java.lang.RuntimeException. Nơi ném trực tiếp đã tìm: src/main/java/com/petcare/domain/Appointment.java, domain/MonthlyCarePackage.java, domain/appointment/AppointmentServices.java, service/AppointmentPolicy.java, service/AppointmentService.java, service/ProductService.java. Nơi bắt: controller/AppointmentExceptionHandler.java, controller/ProductController.java; các đường dẫn rút gọn lấy gốc src/main/java/com/petcare/. Test dùng kiểu này gồm AppointmentPolicyTest, AppointmentWebTest, PackageCoverageValidationTest, ProductLifecycleIntegrationTest, PetHealthDemoTest.

- **Quy tắc nghiệp vụ và ràng buộc**: Không đặt ngưỡng hoặc quy tắc riêng; message do nơi ném quyết định. Sai chuyển trạng thái dùng InvalidStateTransitionException ở domain/order, không phải lớp này. AppointmentExceptionHandler có bắt cả hai nhưng chúng không kế thừa nhau.

- **Design pattern và kỹ thuật OOP**: Kế thừa chuyên biệt hóa ngoại lệ chuẩn; tách phát hiện lỗi trong domain/service khỏi trình bày ở controller. Không phải một State hoặc Strategy.

- **Bảo mật, đồng thời, thời gian, dữ liệu**: Khi thoát khỏi service @Transactional, RuntimeException thuộc nhóm gây rollback mặc định. Lớp ngoại lệ không tự rollback và không tự khóa dữ liệu. Handler lịch hẹn tách lỗi đồng thời ConcurrencyFailureException khỏi lỗi nghiệp vụ này; không nên coi mọi lỗi request đều có cùng kiểu.

- **Test liên quan**: AppointmentPolicyTest.clockUsesVietnamTimeAndCancellationIncludesExactlyTwoHours kiểm tra kiểu lỗi và thông báo “ít nhất 2 tiếng”; validatesWorkingHoursAndPast kiểm tra giờ/ngày sai. AppointmentWebTest.validationHiddenWrongServiceAndCsrf xác nhận lỗi dịch vụ ẩn/MONTHLY; PackageCoverageValidationTest.serviceAlsoRejectsMissingServicesWithoutBeanValidation và configuredPackageCanBeSavedAndCannotHaveAllServicesRemoved kiểm tra đường service trực tiếp. Các test không phải đã được chạy trong lượt viết tài liệu.

- **Quan sát**: Tên AppointmentException hẹp hơn phạm vi sử dụng thực tế vì cấu hình gói tháng cũng ném nó. Không có chuyển đổi chung cho mọi lỗi Java: ArithmeticException trong snapshotDiscount hoặc NullPointerException khi truyền null vào helper không tự thành AppointmentException.

- **Cách giải thích với giảng viên**: “Đây là kiểu lỗi nghiệp vụ mang thông báo tiếng Việt. Domain và service ném lỗi, controller quyết định đưa về form hay trang danh sách. Nó khác lỗi chuyển State dù cả hai được handler lịch hẹn xử lý.”

### src/main/java/com/petcare/domain/appointment/AppointmentServices.java

- **Loại và tầng**: Lớp tiện ích final ở domain, có phương thức static; không phải Spring service dù tên có Services.

- **Mục đích**: Xác định Product nào là dịch vụ có thể đặt lịch và lấy đúng ServiceItem từ entity/proxy. Dùng chung tiêu chí GROOMING/VET đang hiển thị cho đặt lịch và cấu hình gói.

- **Tính năng và trách nhiệm**: Kiểm tra khả năng đặt lịch bằng boolean; từ chối sản phẩm sai loại/đã ẩn bằng ngoại lệ; chuyển proxy về GroomingService hoặc VetService. Không tìm giờ trống, kiểm tra nhân viên hoặc tính giá.

- **Thành phần chính**: Constructor private ngăn tạo instance thông thường. private static final Map<ProductType,Function<Product,ServiceItem>> TYPES tạo bằng Map.of, có GROOMING → Hibernate.unproxy rồi GroomingService.class.cast và VET → unproxy rồi VetService.class.cast. public static supports(Product product): boolean trả product.isActive() và map có product.getType(); không gọi converter. public static require(Product product): ServiceItem lấy converter theo type, ném AppointmentException nếu không có converter hoặc inactive, sau đó converter.apply(product). Không có trường dữ liệu từng lịch hoặc annotation persistence.

- **Luồng hoạt động**: AppointmentService lấy Product từ repository/khóa rồi gọi require để có dịch vụ; Appointment.create gọi lại require để giữ điều kiện ở domain. ProductView.create dùng supports để đưa cờ appointmentService lên giao diện. ProductService.configureServices dùng require cho từng lựa chọn; MonthlyCarePackage.configureCoveredServices cũng kiểm tra từng dịch vụ. PackageCoverage.isValid dùng supports qua anyMatch để xét có ít nhất một dịch vụ còn dùng được.

- **Phụ thuộc**: Product, ProductType, ServiceItem, GroomingService, VetService, AppointmentException; Hibernate và java.util.function.Function. Caller đã tìm: src/main/java/com/petcare/domain/Appointment.java, domain/MonthlyCarePackage.java, domain/subscription/PackageCoverage.java, service/AppointmentService.java, service/ProductService.java, dto/ProductView.java. Các đường dẫn rút gọn lấy gốc src/main/java/com/petcare/.

- **Quy tắc nghiệp vụ và ràng buộc**: Chỉ nhận hai type GROOMING/VET và active=true. MONTHLY dù cũng kế thừa ServiceItem vẫn không được đặt lịch trực tiếp; PET/ACCESSORY không có converter. supports chỉ trả khả năng, require mới trả đối tượng hoặc báo “Chỉ có thể đặt lịch dịch vụ tắm tỉa hoặc thú y đang hiển thị.”. Một gói có quyền lợi dùng dịch vụ khác với việc đặt lịch cho chính sản phẩm gói.

- **Design pattern và kỹ thuật OOP**: Registry là bảng ánh xạ type tới hàm chuyển đổi, tập trung phân loại tại một chỗ. Function là hợp đồng hàm có thể gọi qua apply; không có if/switch rải theo từng lớp dịch vụ. Helper không tạo sản phẩm nên không thay ProductFactory; cũng không điều khiển State.

- **Bảo mật, đồng thời, thời gian, dữ liệu**: Kiểm tra active không phải kiểm tra quyền người gọi. require có thể cần tải proxy qua Hibernate, vì vậy caller phải có ngữ cảnh persistence phù hợp; không nên coi đây là phép cast luôn không truy vấn. Map không đổi sau khởi tạo nhưng Product vẫn mutable; kiểm tra cuối lúc đặt lịch được service thực hiện dưới khóa Product. Không có Clock/transaction trong helper.

- **Test liên quan**: AppointmentWebTest.validationHiddenWrongServiceAndCsrf thử MONTHLY và dịch vụ ẩn, mong có lỗi và không lưu lịch; completeBookingJourneyAndSnapshotsSurviveServiceEdits dùng GROOMING, adminCanManageVetAppointmentAssignedToAnotherStaffWithCsrf dùng VET. PackageCoverageValidationTest.nonexistentHiddenOrNonBookableServiceReturnsFormError kiểm tra missing/hidden/accessory/package; configuredPackageCanBeSavedAndCannotHaveAllServicesRemoved có VET hợp lệ. ProductLifecycleIntegrationTest.hiddenServiceCannotBeBookedAndExistingAppointmentSurvives xác nhận ẩn dịch vụ chặn đặt mới nhưng giữ lịch cũ.

- **Quan sát**: supports và require đều không có guard product==null; truyền null có thể ném NullPointerException. Kiểu runtime phải khớp ProductType, nếu không class.cast có thể ném ClassCastException; các đường thông thường dựa vào hệ phân cấp Product. supports không kiểm tra thời lượng/giá, nên true chưa chứng minh đặt lịch thành công. PackageCoverage dùng “có ít nhất một”, còn cấu hình mới kiểm tra từng dịch vụ; không được diễn giải hai caller thành cùng một quy tắc.

- **Cách giải thích với giảng viên**: “Helper gom tiêu chí dịch vụ đặt lịch: tắm tỉa hoặc thú y còn hiển thị. supports phục vụ quyết định hiển thị, require vừa kiểm tra vừa lấy đối tượng dịch vụ thật từ proxy. Những điều kiện về giờ, nhân viên và giao dịch vẫn do service thực hiện.”

### src/main/java/com/petcare/domain/appointment/AppointmentState.java

- **Loại và tầng**: Interface domain, hợp đồng chung của State pattern lịch hẹn.

- **Mục đích**: Cho Appointment gọi cùng một tập phương thức mà không cần biết đang ở lớp trạng thái cụ thể nào. Đồng thời cung cấp tên, nhãn và các thao tác hợp lệ cho DTO.

- **Tính năng và trách nhiệm**: Định nghĩa bốn thao tác chuyển trạng thái; định nghĩa cách đọc mã/nhãn; mặc định không có nút hành động. Interface không lưu trạng thái và không thực hiện điều kiện giờ/phân quyền.

- **Thành phần chính**: book(Appointment appointment), start(appointment), finish(appointment), cancel(appointment) đều public trừu tượng, trả AppointmentStatus. getName(): String và getLabel(): String cũng trừu tượng. default getAllowedActions(): Set<AppointmentAction> trả Set.of() rỗng, không sửa được. Không có trường, constructor hoặc cột database. Không khai báo checked exception; implementation có thể ném InvalidStateTransitionException khi thao tác không hợp lệ.

- **Luồng hoạt động**: Appointment.getState trả interface từ Factory; Appointment.start gọi state.start(this) rồi lưu mã kết quả. Ở BOOKED implementation trả IN_PROGRESS, ở trạng thái khác lời gọi rơi vào cách từ chối chung. AppointmentView.from gọi getLabel và getAllowedActions để tạo dữ liệu hiển thị; getName còn được test đối chiếu với enum.

- **Phụ thuộc**: Appointment, AppointmentStatus, AppointmentAction, Set. Nơi dùng kiểu trực tiếp: src/main/java/com/petcare/domain/Appointment.java, src/main/java/com/petcare/domain/appointment/AbstractAppointmentState.java và AppointmentStateFactory.java. DTO src/main/java/com/petcare/dto/AppointmentView.java dùng kết quả getState. Bốn State cụ thể triển khai gián tiếp qua lớp abstract.

- **Quy tắc nghiệp vụ và ràng buộc**: Hợp đồng cho phép implementation từ chối bất kỳ thao tác không phù hợp. Default allowedActions rỗng khiến trạng thái cuối không có nút nếu không ghi đè. Danh sách hành động và phương thức chuyển đổi là hai phần riêng, cần đồng nhất; test bảng chuyển trạng thái kiểm tra mối liên hệ đó.

- **Design pattern và kỹ thuật OOP**: Trừu tượng hóa bằng interface; đa hình động chọn hành vi của BookedState/InProgressState/DoneState/CancelledState. Appointment phụ thuộc vào hợp đồng thay vì một chuỗi if/else theo mã trạng thái.

- **Bảo mật, đồng thời, thời gian, dữ liệu**: Không @Transactional, @Version, Clock hay thông tin tài khoản đăng nhập. Các State cụ thể hiện tại trả mã; Context mới gán stateName. getAllowedActions không phải cơ chế phân quyền: DTO/service còn giới hạn hủy khách theo thời gian, server kiểm tra lại khi POST.

- **Test liên quan**: AppointmentStateTest.testsWholeTransitionTable kiểm tra qua interface đủ 16 cặp và đối chiếu allowedActions cho start/finish/cancel; initialBookingSnapshotsPriceAndDuration kiểm tra getState là BookedState. AppointmentWebTest kiểm tra danh sách nút và chặn gọi sai thứ tự trên đường web.

- **Quan sát**: book tồn tại trong interface nhưng không có AppointmentAction.BOOK; nó phục vụ khởi tạo có kiểm soát, không phải chức năng đặt lại. Interface không buộc bằng kiểu dữ liệu rằng allowedActions phải khớp các method, nên test có vai trò giữ hai phần nhất quán. File chưa có Javadoc tiếng Việt giải thích pattern/lý do dùng theo AGENTS.md.

- **Cách giải thích với giảng viên**: “Interface này là hợp đồng của mọi trạng thái lịch hẹn. Appointment gọi cùng một phương thức, còn lớp State quyết định được đi tiếp hay phải báo lỗi. Đây là chỗ thể hiện tính trừu tượng và đa hình của thiết kế.”

### src/main/java/com/petcare/domain/appointment/AppointmentStateFactory.java

- **Loại và tầng**: Lớp final ở domain, factory tra cứu implementation State từ enum lưu trong Appointment.

- **Mục đích**: Nối dữ liệu trạng thái được JPA lưu với hành vi Java phù hợp. Tránh để Appointment tự khởi tạo hoặc phân nhánh cho từng trạng thái mỗi lần thao tác.

- **Tính năng và trách nhiệm**: Khởi tạo bảng bốn State; trả State theo mã; chặn tham số null với thông báo rõ ràng. Không tạo/lưu lịch hoặc kiểm tra chuyển đổi.

- **Thành phần chính**: Constructor private. private static final Map<AppointmentStatus,AppointmentState> STATES=Map.of chứa BOOKED→new BookedState(), IN_PROGRESS→new InProgressState(), DONE→new DoneState(), CANCELLED→new CancelledState(). public static from(AppointmentStatus status): AppointmentState dùng Objects.requireNonNull với thông báo “Trạng thái lịch hẹn không được trống.” rồi STATES.get. Đầu vào null ném NullPointerException; bốn enum hiện có đều có ánh xạ.

- **Luồng hoạt động**: Khi tải Appointment, JPA phục hồi stateName. getState gọi from và nhận đối tượng State đã tạo trong map; cùng một mã dùng lại cùng đối tượng đó. Ví dụ stateName=DONE trả DoneState, nhãn “Hoàn tất”, tập hành động rỗng. Riêng lúc tạo lịch, Appointment.create trực tiếp new BookedState vì stateName ban đầu null.

- **Phụ thuộc**: AppointmentStatus, AppointmentState, BookedState, InProgressState, DoneState, CancelledState, Map và Objects. Caller sản xuất trực tiếp tìm thấy là src/main/java/com/petcare/domain/Appointment.java qua getState; test đi qua Appointment chứ không có test Factory riêng trong nhóm đã đọc.

- **Quy tắc nghiệp vụ và ràng buộc**: Phải có ánh xạ cho mọi mã hợp lệ. Null không được hiểu là BOOKED. Nếu bổ sung enum mà quên map, from cho mã mới có thể trả null; bản đồ hiện tại đầy đủ bốn giá trị. Factory không quyết định từ BOOKED có được finish hay không, đó là nhiệm vụ State.

- **Design pattern và kỹ thuật OOP**: Simple Factory/registry giấu cách chọn lớp cụ thể phía sau kiểu trả về interface. Các State không giữ dữ liệu từng lịch nên dùng lại instance; không cần gọi đây là Singleton pattern chính thức vì constructor các State vẫn công khai mặc định và create còn new BookedState riêng.

- **Bảo mật, đồng thời, thời gian, dữ liệu**: Map không sửa được; các State hiện tại không có trường mutable nên không chia sẻ dữ liệu lịch giữa request. Factory không khóa lịch, không ghi database và không đọc Clock. Lưu enum bằng STRING ở entity khác với lưu chính đối tượng trong map.

- **Test liên quan**: AppointmentStateTest.initialBookingSnapshotsPriceAndDuration kiểm tra lớp BookedState trả về; testsWholeTransitionTable đi qua getState cho đủ bốn enum, kiểm tra getName/allowedActions/kết quả. Đây là kiểm tra gián tiếp mapping hiện tại; chưa thấy test riêng cho from(null) trong các test lịch hẹn đã đọc.

- **Quan sát**: Map trả đối tượng dùng chung, nên nếu sau này thêm trường giữ Appointment vào State sẽ phá giả định hiện tại; đây là lưu ý về thiết kế, không phải lỗi đã có. from không có thông báo riêng khi thiếu mapping cho enum mới. File chưa có Javadoc tiếng Việt giải thích Factory/State và lý do dùng theo AGENTS.md.

- **Cách giải thích với giảng viên**: “Database lưu mã trạng thái, còn Java cần đối tượng có hành vi. Factory tra mã để lấy đúng State và trả qua interface. Các State không giữ dữ liệu riêng nên có thể tái sử dụng giữa nhiều lịch.”

### src/main/java/com/petcare/domain/appointment/AppointmentStatus.java

- **Loại và tầng**: Enum domain chứa mã trạng thái bền vững của lịch hẹn.

- **Mục đích**: Giới hạn lịch vào bốn trạng thái được hỗ trợ và cung cấp khóa chung cho entity, Factory, DTO và truy vấn. Enum không tự chứa nhãn hoặc logic chuyển đổi.

- **Tính năng và trách nhiệm**: Khai báo BOOKED, IN_PROGRESS, DONE, CANCELLED theo thứ tự trong file; cho phép so sánh kiểu an toàn thay vì chuỗi tùy ý.

- **Thành phần chính**: Không có trường hay phương thức tự viết. Java cung cấp values(): AppointmentStatus[], valueOf(String): AppointmentStatus và name(): String; valueOf đòi tên khớp chính xác. Annotation lưu EnumType.STRING nằm ở Appointment.stateName, không nằm trên enum.

- **Luồng hoạt động**: create nhận BOOKED từ State; start/finish/cancel nhận mã mới và gán vào Appointment. Factory tra mã; AppointmentView tra màu badge và State lấy nhãn. AppointmentRepository loại CANCELLED khi tính giờ đã chiếm; LoyaltyService.earnAppointment chỉ nhận DONE. DashboardService dùng CANCELLED làm trạng thái loại khỏi phép đếm lịch trong ngày.

- **Phụ thuộc**: Không import phụ thuộc ứng dụng. Nơi dùng trực tiếp: src/main/java/com/petcare/domain/Appointment.java; domain/appointment/AppointmentState.java, AbstractAppointmentState.java, BookedState.java, InProgressState.java, AppointmentStateFactory.java; dto/AppointmentView.java; repository/AppointmentRepository.java; service/AppointmentService.java, SubscriptionService.java, LoyaltyService.java, DashboardService.java. Các đường dẫn rút gọn lấy gốc src/main/java/com/petcare/.

- **Quy tắc nghiệp vụ và ràng buộc**: Chỉ bốn giá trị trên, không có DRAFT/RESCHEDULED. DONE và CANCELLED là trạng thái kết thúc theo implementation State. Truy vấn trùng lịch loại CANCELLED, không loại DONE; việc lịch kết thúc không có nghĩa khoảng giờ lịch sử bị bỏ khỏi truy vấn xung đột.

- **Design pattern và kỹ thuật OOP**: Enum biểu diễn dữ liệu trạng thái, State object biểu diễn hành vi. Tách hai phần cho phép lưu mã đơn giản trong database trong khi dùng đa hình ở Java.

- **Bảo mật, đồng thời, thời gian, dữ liệu**: Enum không tự giới hạn người thao tác hoặc giờ chuyển. STRING tránh phụ thuộc vào vị trí ordinal khi lưu, nhưng đổi tên giá trị vẫn tác động dữ liệu cũ. AppointmentWebTest đối chiếu cột vật lý state_name có giá trị DONE; kiểm chứng đó ở H2 chưa thay kiểm tra SQL Server thật.

- **Test liên quan**: AppointmentStateTest.testsWholeTransitionTable duyệt AppointmentStatus.values; AppointmentWebTest.completeBookingJourneyAndSnapshotsSurviveServiceEdits kiểm tra cả enum DONE và giá trị SQL; overlapBoundarySameStaffDifferentStaffAndCancellationReleaseSlot xác nhận CANCELLED giải phóng slot. AppointmentDemoTest.seedsStaffAndStatesWithoutDuplicateOrBlockingCancelledSlots kiểm tra mẫu chứa đủ bốn mã.

- **Quan sát**: Nhãn tiếng Việt nằm trong từng State, màu nằm trong AppointmentView.COLORS; enum không đồng bộ tự động hai bảng này nếu thêm giá trị mới. Thứ tự khai báo không có nghĩa cho phép đi tuần tự BOOKED→IN_PROGRESS→DONE→CANCELLED.

- **Cách giải thích với giảng viên**: “AppointmentStatus là mã lưu của lịch, còn State quyết định hành vi. Factory dùng mã để chọn lớp thực thi, DTO dùng mã để chọn màu. Không thể suy ra chuyển đổi hợp lệ chỉ từ thứ tự các giá trị enum.”

### src/main/java/com/petcare/domain/appointment/BookedState.java

- **Loại và tầng**: Lớp State cụ thể final ở domain, kế thừa AbstractAppointmentState; biểu diễn lịch “Đã đặt”.

- **Mục đích**: Cho lịch mới đi vào BOOKED và cho lịch BOOKED bắt đầu thực hiện hoặc hủy. Chặn đặt lại và hoàn tất trực tiếp.

- **Tính năng và trách nhiệm**: Cung cấp nhánh khởi tạo có guard; cung cấp hai chuyển đổi hợp lệ; trả tên, nhãn và tập hành động để hiển thị.

- **Thành phần chính**: Không có trường/cột database hoặc constructor tự viết. public book(Appointment a): AppointmentStatus kiểm tra a.getStateName; nếu khác null ném invalid("đặt lại"), nếu null trả BOOKED. public start(Appointment a) trả IN_PROGRESS; public cancel(Appointment a) trả CANCELLED; cả hai không đọc/sửa a. getName(): String trả BOOKED; getLabel(): String trả Đã đặt; getAllowedActions(): Set<AppointmentAction> trả Set.of(START,CANCEL). finish(Appointment) kế thừa cách ném lỗi của lớp abstract.

- **Luồng hoạt động**: Appointment.create new lịch có stateName null, new BookedState rồi gọi book và gán BOOKED. Sau khi lưu, Appointment.getState lấy instance trong Factory; start trả IN_PROGRESS hoặc cancel trả CANCELLED để Context gán. Gọi Appointment.book lần nữa gặp guard và lỗi; gọi finish ngay từ BOOKED dùng cách từ chối kế thừa.

- **Phụ thuộc**: Appointment, AppointmentStatus, AppointmentAction, AbstractAppointmentState, Set. Nơi tạo trực tiếp: src/main/java/com/petcare/domain/Appointment.java và src/main/java/com/petcare/domain/appointment/AppointmentStateFactory.java. AppointmentStateTest kiểm tra lớp trả về và các chuyển đổi; AppointmentView sử dụng metadata gián tiếp qua getState.

- **Quy tắc nghiệp vụ và ràng buộc**: BOOKED có đúng hai thao tác người dùng START/CANCEL; khởi tạo book chỉ được khi mã chưa gán. Không có BOOKED→DONE. Điều kiện khách hủy trước ít nhất 2 giờ do AppointmentPolicy/AppointmentService kiểm tra; bản thân cancel không biết ai đang hủy hoặc còn bao lâu.

- **Design pattern và kỹ thuật OOP**: Concrete State ghi đè hành vi được phép và kế thừa từ chối phần còn lại. final ngăn mở thêm lớp con từ BookedState; Appointment gọi qua AppointmentState nên hành vi được chọn bằng đa hình.

- **Bảo mật, đồng thời, thời gian, dữ liệu**: Không giữ Appointment trong field, không Clock/transaction/khóa. State chỉ trả enum, không tự ghi DB hay hoàn lượt. Service kiểm tra quyền/khóa trước khi gọi. Guard book dựa vào stateName bảo vệ khởi tạo, không phải kiểm tra một request đã được xử lý đúng một lần trong database.

- **Test liên quan**: AppointmentStateTest.initialBookingSnapshotsPriceAndDuration kiểm tra lịch mới BOOKED và getState là BookedState. testsWholeTransitionTable kiểm tra book/finish lỗi, start/cancel thành công từ BOOKED. AppointmentWebTest.overlapBoundarySameStaffDifferentStaffAndCancellationReleaseSlot kiểm tra hủy giải phóng giờ; cancellationCutoffAndOwnershipAreEnforcedAtPostBoundary kiểm tra khách không đủ 2 giờ không được hủy nhưng nhân viên được giao vẫn hủy được.

- **Quan sát**: Hai lần tạo BookedState có vai trò khác nhau: new trực tiếp lúc khởi tạo và instance dùng chung trong Factory cho lịch đã có mã. start/cancel không tự kiểm tra a đang BOOKED; Context chịu chọn đúng State. Gọi trực tiếp một instance State với Appointment bất kỳ không có cùng hàng rào như gọi phương thức của Context. Chưa có Javadoc giải thích pattern theo quy ước dự án.

- **Cách giải thích với giảng viên**: “BookedState mở hai hướng: bắt đầu hoặc hủy. Đặt lại và hoàn tất ngay bị chặn, nên lịch phải bắt đầu trước khi kết thúc. Quy tắc hủy trước hai giờ nằm ở service/policy vì còn phụ thuộc người thao tác và Clock.”

### src/main/java/com/petcare/domain/appointment/CancelledState.java

- **Loại và tầng**: Lớp State cụ thể final ở domain lịch hẹn, kế thừa AbstractAppointmentState.

- **Mục đích**: Biểu diễn lịch “Đã hủy” như trạng thái kết thúc. Từ chối mọi thao tác tiếp theo qua hành vi kế thừa.

- **Tính năng và trách nhiệm**: Cung cấp tên CANCELLED và nhãn Đã hủy; giữ tập hành động rỗng; không mở lại, bắt đầu, hoàn tất hoặc hủy lần nữa.

- **Thành phần chính**: Không có trường hoặc constructor tự viết. public getName(): String trả CANCELLED; public getLabel(): String trả Đã hủy. book/start/finish/cancel nhận Appointment, có kiểu trả về AppointmentStatus nhưng đều ném InvalidStateTransitionException qua lớp abstract. getAllowedActions(): Set<AppointmentAction> kế thừa default rỗng từ interface qua lớp cha.

- **Luồng hoạt động**: Ở BOOKED, Appointment.cancel nhận CANCELLED rồi gán stateName. Lần getState tiếp theo Factory trả CancelledState; AppointmentView không có nút hành động. SubscriptionService.restoreUse được AppointmentService gọi sau chuyển trạng thái nếu lịch dùng gói; truy vấn tìm giờ trống loại mã CANCELLED.

- **Phụ thuộc**: AbstractAppointmentState và các hợp đồng kế thừa. Nơi new trực tiếp: src/main/java/com/petcare/domain/appointment/AppointmentStateFactory.java. Appointment.java/AppointmentView.java sử dụng gián tiếp qua interface. Repository/SubscriptionService so sánh AppointmentStatus.CANCELLED, không gọi trực tiếp lớp này.

- **Quy tắc nghiệp vụ và ràng buộc**: Đây là điểm kết thúc; không có chuyển CANCELLED→BOOKED. Hủy lặp báo lỗi, không mặc nhiên thành công. Giải phóng slot là hậu quả của điều kiện lọc trong AppointmentRepository, không phải thao tác xóa hàng hoặc gỡ khóa do CancelledState thực hiện.

- **Design pattern và kỹ thuật OOP**: Concrete State tối giản, tận dụng kế thừa để từ chối chung. Cùng hợp đồng AppointmentState nhưng hành vi khác BookedState nhờ đa hình.

- **Bảo mật, đồng thời, thời gian, dữ liệu**: Không kiểm tra role/Clock hoặc hoàn lượt trong lớp này. Hoàn lượt một lần cần cờ subscriptionUseRefunded trên Appointment và khóa lịch/gói trong service. Lịch đã hủy vẫn còn trong database và lịch sử; không có thao tác xóa entity tại đây.

- **Test liên quan**: AppointmentStateTest.testsWholeTransitionTable thử cả bốn thao tác từ CANCELLED, đều lỗi và không đổi mã. AppointmentWebTest.overlapBoundarySameStaffDifferentStaffAndCancellationReleaseSlot kiểm tra mã CANCELLED và slot được dùng lại. SubscriptionIntegrationTest.concurrentLastUseNeverNegativeAndDoubleCancellationRefundsOnce kiểm tra hai lần hủy tranh chấp chỉ một lần thành công, gói chỉ tăng lại một lượt.

- **Quan sát**: Trùng tên CancelledState với các package khác nhưng đây là com.petcare.domain.appointment.CancelledState; không mang quy tắc hoàn kho của đơn hàng hoặc hủy gói. File chưa có Javadoc giải thích State/lý do dùng. Empty actions không phải bộ lọc bảo mật nếu caller bỏ qua service.

- **Cách giải thích với giảng viên**: “CancelledState khóa luồng sau khi lịch đã hủy: mọi thao tác tiếp theo đều bị từ chối. Bản ghi vẫn giữ để xem lịch sử, còn truy vấn giờ trống bỏ qua trạng thái này. Nếu cần hoàn lượt gói thì service làm trong cùng giao dịch.”

### src/main/java/com/petcare/domain/appointment/DoneState.java

- **Loại và tầng**: Lớp State cụ thể final ở domain, biểu diễn lịch hoàn tất; kế thừa AbstractAppointmentState.

- **Mục đích**: Giữ lịch “Hoàn tất” ở trạng thái kết thúc. Không cho tiếp tục đổi trạng thái hoặc hủy sau khi đã xong.

- **Tính năng và trách nhiệm**: Trả tên DONE, nhãn Hoàn tất; kế thừa từ chối bốn thao tác và tập hành động rỗng.

- **Thành phần chính**: Không có trường/constructor tự viết hoặc mapping database. public getName(): String trả DONE; public getLabel(): String trả Hoàn tất. book/start/finish/cancel nhận Appointment, kiểu trả AppointmentStatus nhưng ném lỗi từ lớp cha; getAllowedActions(): Set<AppointmentAction> trả rỗng qua default.

- **Luồng hoạt động**: InProgressState.finish trả DONE, Context gán mã. Factory trả DoneState khi đọc tiếp, DTO hiển thị nhãn và không có nút. Khi chuyển qua AppointmentService.finish, service phát AppointmentCompletedEvent sau lời gọi entity; LoyaltyEventListener gọi LoyaltyService.earnAppointment và service này kiểm tra mã DONE trước khi cộng điểm.

- **Phụ thuộc**: AbstractAppointmentState và hợp đồng kế thừa. src/main/java/com/petcare/domain/appointment/AppointmentStateFactory.java new DoneState; Appointment.java và dto/AppointmentView.java dùng gián tiếp. src/main/java/com/petcare/service/LoyaltyService.java kiểm tra enum DONE, không gọi DoneState để cộng điểm.

- **Quy tắc nghiệp vụ và ràng buộc**: Không có DONE→CANCELLED hoặc bắt đầu lại. finish lặp bị từ chối, nên không thể hoàn tất lại qua Context hợp lệ. DONE vẫn được tính là lịch không hủy trong truy vấn xung đột; lớp này không xóa khoảng giờ lịch sử.

- **Design pattern và kỹ thuật OOP**: Concrete State thể hiện trạng thái kết thúc bằng kế thừa toàn bộ hành vi từ chối. Không gắn Observer vào State; sự kiện thuộc lớp điều phối service.

- **Bảo mật, đồng thời, thời gian, dữ liệu**: Không tự ghi thời điểm hoàn tất, gọi Clock hoặc cộng điểm. Appointment không có trường completedAt trong mã hiện tại. Chống phát/cộng điểm trùng thuộc service/listener và nguồn giao dịch điểm; không chỉ dựa vào nút đã ẩn.

- **Test liên quan**: AppointmentStateTest.testsWholeTransitionTable kiểm tra đủ bốn thao tác bị từ chối từ DONE. AppointmentWebTest.completeBookingJourneyAndSnapshotsSurviveServiceEdits kiểm tra giá trị SQL DONE, nhãn Hoàn tất và không có nút hủy. LoyaltyIntegrationTest.appointmentSnapshotsDiscountAndDonePublishesIdempotentEvent hoàn tất lịch rồi phát sự kiện lặp, mong chỉ một giao dịch cộng điểm và finalAmount vẫn 190000.

- **Quan sát**: “Hoàn tất” là nhãn trạng thái, “Hoàn tất” cũng là nhãn hành động FINISH; cùng chữ không có nghĩa DONE còn cho phép FINISH. Gọi entity.finish trong seeder không tự kích hoạt listener như gọi service. File chưa có Javadoc giải thích pattern/lý do dùng.

- **Cách giải thích với giảng viên**: “DoneState là trạng thái cuối sau khi dịch vụ hoàn tất. Nó không cho hủy hoặc hoàn tất lại, nên giữ lịch sử ổn định. Sự kiện cộng điểm được service phát khi đi vào DONE, không nằm trong lớp State này.”

### src/main/java/com/petcare/domain/appointment/InProgressState.java

- **Loại và tầng**: Lớp State cụ thể final ở domain, kế thừa AbstractAppointmentState; biểu diễn lịch đang thực hiện.

- **Mục đích**: Cho lịch đã bắt đầu được hoàn tất và chặn hủy/đặt lại/bắt đầu lại. Tách quy tắc của giai đoạn thực hiện khỏi BOOKED.

- **Tính năng và trách nhiệm**: Mở duy nhất finish; cung cấp tên IN_PROGRESS, nhãn Đang thực hiện và tập hành động chỉ chứa FINISH.

- **Thành phần chính**: Không có trường/cột hoặc constructor tự viết. public finish(Appointment a): AppointmentStatus trả DONE, không đọc/sửa a. public getName(): String trả IN_PROGRESS; public getLabel(): String trả Đang thực hiện; public getAllowedActions(): Set<AppointmentAction> trả Set.of(FINISH) không sửa được. book/start/cancel kế thừa cách ném InvalidStateTransitionException của lớp cha.

- **Luồng hoạt động**: Appointment.start khi BOOKED gán IN_PROGRESS. Factory chọn InProgressState cho lần gọi tiếp; AppointmentView chỉ xuất FINISH. StaffAppointmentController nhận POST finish, AppointmentService kiểm tra người được giao/ADMIN và khóa dữ liệu, entity gọi State.finish rồi gán DONE; service phát sự kiện.

- **Phụ thuộc**: Appointment, AppointmentStatus, AppointmentAction, AbstractAppointmentState, Set. Caller tạo trực tiếp: src/main/java/com/petcare/domain/appointment/AppointmentStateFactory.java. Appointment.java gọi finish qua interface; dto/AppointmentView.java nhận nhãn/hành động; controller/StaffAppointmentController.java và service/AppointmentService.java là luồng đi tới Context, không tự new lớp này.

- **Quy tắc nghiệp vụ và ràng buộc**: IN_PROGRESS chỉ đi DONE bằng finish, không hủy kể cả người thao tác là ADMIN. Không có guard so giờ hiện tại với startTime/endTime trong State hoặc hai phương thức start/finish của AppointmentService đã đọc; hệ thống hiện cho chuyển ngay khi đủ quyền và đúng trạng thái.

- **Design pattern và kỹ thuật OOP**: Ghi đè phương thức hợp lệ, kế thừa các phương thức còn lại; đa hình thay nhánh điều kiện theo trạng thái. Cùng interface với BookedState nhưng tập hành vi khác nhau.

- **Bảo mật, đồng thời, thời gian, dữ liệu**: State không lưu nhân viên hoặc Clock, không tự commit. Các khóa ở service và @Version ở Appointment bảo vệ cập nhật cùng lịch; quyền STAFF được giao/ADMIN kiểm tra bên ngoài. Không tự ghi actualStartTime hoặc actualEndTime; startTime/endTime của entity là khoảng đã đặt.

- **Test liên quan**: AppointmentStateTest.testsWholeTransitionTable kiểm tra finish thành công, book/start/cancel thất bại từ IN_PROGRESS. AppointmentWebTest.completeBookingJourneyAndSnapshotsSurviveServiceEdits kiểm tra chỉ còn nút finish sau start; adminCanManageVetAppointmentAssignedToAnotherStaffWithCsrf kiểm tra ADMIN bắt đầu/hoàn tất lịch nhân viên khác. Các test web dùng Clock cố định lúc 08:00 nhưng vẫn chuyển lịch 10:00 hoặc 14:00, phù hợp hành vi không có guard giờ bắt đầu.

- **Quan sát**: [CẦN XÁC MINH] Có cần cấm bắt đầu/hoàn tất sớm hơn giờ đã hẹn hay không là yêu cầu nghiệp vụ cần xác nhận; mã hiện tại và ca test cho phép, không nên tự mô tả là đã có hạn chế này. finish trả mã mới chứ không trực tiếp sửa Appointment. File chưa có Javadoc giải thích State theo quy ước.

- **Cách giải thích với giảng viên**: “InProgressState chỉ cho hoàn tất, không cho hủy sau khi đã bắt đầu. State trả mã DONE và Context lưu mã đó. Kiểm tra quyền, khóa và phát sự kiện vẫn nằm ở service; hiện code không buộc đợi đến giờ kết thúc mới được hoàn tất.”

## Đối chiếu trách nhiệm ngoài 12 file

Bảng dưới là các nguồn đã tra cứu để giải thích luồng; không phải phần giải thích đủ 12 mục cho những file này, nên không tăng số đã xong của chúng trong INDEX.

| Đường dẫn từ gốc repo | Phần đã đối chiếu |
| --- | --- |
| src/main/java/com/petcare/service/AppointmentService.java | Đặt lịch, xác nhận lại slot trong giao dịch, quyền chủ lịch/nhân viên/ADMIN, khóa và điều phối gói/event. |
| src/main/java/com/petcare/service/AppointmentPolicy.java | Clock giờ Việt Nam, điều kiện giờ làm việc, ít nhất 2 giờ khi khách hủy, công thức chồng lấn. |
| src/main/java/com/petcare/config/AppointmentHours.java | Bean cấu hình giờ, ngày làm việc và bước sinh slot; kiểm tra open<close, slotMinutes trong 1..600. |
| src/main/java/com/petcare/config/AppointmentClockConfig.java | Clock lịch hẹn giờ Việt Nam; healthClock riêng cho phần giả lập sức khỏe trong demo. |
| src/main/java/com/petcare/service/CommerceLocks.java | flush, tìm entity rồi refresh với PESSIMISTIC_WRITE; không tự mở giao dịch. |
| src/main/java/com/petcare/repository/AppointmentRepository.java | Query overlap, lịch của khách, lịch theo ngày/nhân viên, tham số loại CANCELLED. |
| src/main/java/com/petcare/repository/AppointmentServiceRepository.java | Query dịch vụ active thuộc GROOMING/VET. |
| src/main/java/com/petcare/dto/AppointmentForm.java | Validation ID dương/bắt buộc, startTime bắt buộc, petName tối đa 100, note tối đa 1000. |
| src/main/java/com/petcare/dto/AppointmentView.java | Nhãn/màu/nút từ State, thứ tự enum action, customerCanCancel kết hợp thời hạn và hành động CANCEL. |
| src/main/java/com/petcare/dto/AppointmentConfirmation.java | Gộp lựa chọn, gói dự kiến và báo giá LoyaltyQuote cho trang xác nhận. |
| src/main/java/com/petcare/dto/AppointmentServiceView.java | Chiếu dịch vụ sang dữ liệu hiển thị, bao gồm thời lượng/giá. |
| src/main/java/com/petcare/controller/AppointmentController.java | Trang danh mục dịch vụ, chọn slot, xác nhận, danh sách/chi tiết và POST đặt/hủy của khách. |
| src/main/java/com/petcare/controller/StaffAppointmentController.java | Danh sách/chi tiết nhân viên và POST start/finish/cancel. |
| src/main/java/com/petcare/controller/AppointmentExceptionHandler.java | Chuyển lỗi nghiệp vụ, dữ liệu binding và đồng thời thành flash error/redirect. |
| src/main/java/com/petcare/config/SecurityConfig.java | Trang danh mục dịch vụ công khai, khu lịch khách CUSTOMER, khu staff STAFF/ADMIN, CSRF. |
| src/main/resources/templates/appointments/fragments.html | Badge, nút theo actions cho nhân viên và customerCanCancel cho khách. |
| src/main/resources/templates/appointments/detail.html | Giá chốt, giảm giá, thanh toán qua bean money. |
| src/main/resources/templates/appointments/services.html | Giá/thời lượng dịch vụ và luồng đi đặt lịch. |
| src/main/resources/templates/appointments/slots.html | Khoảng giờ chọn và giá qua money.format. |
| src/main/resources/templates/appointments/confirm.html | Gói dự kiến dùng một lượt/giá dự kiến hoặc giá dịch vụ. |
| src/main/java/com/petcare/service/SubscriptionService.java | useOnce chọn gói hạn sớm nhất rồi ID, kiểm tra ngày/dịch vụ, khóa và trừ lượt; restoreUse sau hủy. |
| src/main/java/com/petcare/service/LoyaltyService.java | earnAppointment đòi DONE, tính từ finalAmount, gắn nguồn EARN:APPOINTMENT:id. |
| src/main/java/com/petcare/event/AppointmentCompletedEvent.java | Record mang appointmentId. |
| src/main/java/com/petcare/event/LoyaltyEventListener.java | Nhận event đồng bộ qua @EventListener, yêu cầu giao dịch sẵn có bằng MANDATORY. |
| src/main/java/com/petcare/service/DashboardService.java | Dùng CANCELLED làm trạng thái loại khỏi số đếm lịch trong ngày. |
| src/main/java/com/petcare/service/ProductDeletionPolicy.java | JPQL đếm lịch tham chiếu service khi quyết định xóa sản phẩm. |
| src/main/java/com/petcare/domain/PointTransaction.java | Quan hệ relatedAppointment được tìm thấy trong luồng ghi điểm; chưa giải thích toàn file ở nhóm này. |
| src/main/java/com/petcare/config/AppointmentDemoSeeder.java | Tạo năm mẫu đủ trạng thái, gán seedKey; bỏ qua tạo lịch nếu bảng đã có dữ liệu. |
| src/main/java/com/petcare/dto/ProductView.java | Cờ appointmentService lấy từ supports. |
| src/main/java/com/petcare/service/ProductService.java | Khóa và require các dịch vụ được chọn cho gói. |
| src/main/java/com/petcare/controller/ProductController.java | Bắt AppointmentException thành lỗi form khi lưu sản phẩm. |
| src/main/java/com/petcare/domain/MonthlyCarePackage.java | Kiểm tra các dịch vụ áp dụng qua require. |
| src/main/java/com/petcare/domain/subscription/PackageCoverage.java | Kiểm tra còn ít nhất một dịch vụ active/đúng loại qua supports. |
| src/main/resources/application.properties | Nhóm thuộc tính petcare.appointments và bật nationalized character data; không chép giá trị kết nối/bí mật. |

## Các mốc thời gian và dữ liệu dễ nhầm

- AppointmentHours và cấu hình hiện có quy định thứ Hai đến thứ Bảy, 08:00–18:00, sinh slot mỗi 30 phút. AppointmentPolicy kiểm tra toàn bộ khoảng nằm trong cùng ngày làm việc, start không trước now, thời lượng dương và không vượt chiều dài ca làm.
- Thời điểm bắt đầu đúng now được chấp nhận về điều kiện quá khứ. Khi now=08:00, khách hủy lịch 10:00 hợp lệ, 09:59:59 không hợp lệ; AppointmentPolicyTest dùng Clock.fixed để kiểm tra rõ ranh giới.
- Hai khoảng chồng lấn khi start<otherEnd và end>otherStart. Chạm đầu/cuối không chồng lấn: lịch 10:00–10:30 có thể cạnh 09:30–10:00 và 10:30–11:00 của cùng nhân viên. Hai nhân viên khác nhau có thể nhận cùng giờ.
- Bước 30 phút dùng để sinh danh sách slot. validateBooking không buộc phút bắt đầu thuộc lưới này; test cancellationCutoffAndOwnershipAreEnforcedAtPostBoundary đặt trực tiếp lịch 09:59. [CẦN XÁC MINH] Nếu yêu cầu nghiệp vụ muốn chỉ chấp nhận slot đã liệt kê, mã hiện tại chưa thể hiện ràng buộc đó ở POST.
- Hạn 2 giờ chỉ áp dụng khách hủy BOOKED. Nhân viên được giao/ADMIN vẫn có thể hủy BOOKED sát giờ; không ai được hủy IN_PROGRESS/DONE bằng luồng này.
- @Version không tự chống hai INSERT lịch khác nhau. AppointmentService khóa User nhân viên trước khi kiểm tra countOverlaps; việc mọi luồng tạo lịch tuân theo giao dịch/khóa là phần quan trọng của cơ chế chống trùng.
- Appointment chốt giá/endTime nhưng vẫn tham chiếu live tới customer/staff/service. Áp dụng gói đổi price/discountAmount/finalAmount thành 0.00; không phải giữ giá gốc rồi ghi một khoản giảm bằng giá gốc.
- Lịch cũ có discountAmount/finalAmount null được diễn giải bằng getter, không được tự ghi lại. Trạng thái lưu dưới dạng tên enum; đối tượng State chỉ tồn tại ở Java.
- SubscriptionService chọn gói có ownedPet null, dùng được ở cả ngày hiện tại và ngày hẹn, có quyền lợi dịch vụ; không phải mọi gói gắn thú đều dùng được cho Appointment. applySubscription đơn lẻ không tái thực hiện những điều kiện này.

## Bằng chứng test đã đọc

Tất cả đường dẫn dưới đây có gốc src/test/java/com/petcare/. Không có lệnh test nào được chạy trong công việc tài liệu.

| File test | Điều được source kiểm tra, không phải báo cáo chạy |
| --- | --- |
| AppointmentStateTest.java | Khởi tạo giá/thời lượng; toàn bảng 16 cặp State/action, 3 hợp lệ, 13 lỗi; nhãn, tên, allowedActions. |
| AppointmentPolicyTest.java | Giờ Việt Nam qua Clock cố định; ranh giới đúng 2 giờ; quá khứ, ngày nghỉ, biên mở/đóng cửa, thời lượng 0/600/601; overlap chạm đầu/cuối; cấu hình giờ/ngày khác. |
| AppointmentWebTest.java | Hành trình đặt lịch, snapshot qua sửa dịch vụ, lưu DONE dạng chuỗi; trùng giờ/cùng hay khác nhân viên; hủy giải phóng slot; quyền chủ lịch/nhân viên/ADMIN; CSRF; validation/ẩn/sai loại; hai khách tranh một slot; menu theo vai trò. |
| AppointmentDemoTest.java | seedsStaffAndStatesWithoutDuplicateOrBlockingCancelledSlots: ít nhất hai STAFF, năm lịch đủ bốn trạng thái, hai BOOKED cùng giờ khác nhân viên, gọi seed lại không tăng số. Không dùng ca seed loyalty trong cùng file để suy ra bao phủ riêng lịch hẹn. |
| SubscriptionIntegrationTest.java | concurrentLastUseNeverNegativeAndDoubleCancellationRefundsOnce: một lượt cuối chỉ cho một lịch miễn phí; hủy tranh chấp hoàn một lần. bookingAndCancellationRollbackTogetherWithUses: rollback việc đặt/hủy đi cùng số lượt/cờ. selectionUsesEarliestExpiryThenIdAndOnlyCoveredServicesWithinDates: chọn đúng gói/ngày/dịch vụ. |
| LoyaltyIntegrationTest.java | appointmentSnapshotsDiscountAndDonePublishesIdempotentEvent: giữ finalAmount sau đổi hạng và khi hoàn tất, phát event lặp chỉ cộng một giao dịch điểm. |
| ProductLifecycleIntegrationTest.java | appointmentBlocksServiceDeletion; hiddenServiceCannotBeBookedAndExistingAppointmentSurvives: giữ lịch sử, chặn xóa tham chiếu, chặn đặt mới dịch vụ ẩn. |
| PackageCoverageValidationTest.java | Lỗi form/service khi không chọn, dịch vụ thiếu/ẩn/sai loại; cấu hình VET hợp lệ và từ chối bỏ hết dịch vụ áp dụng. |
| PetHealthDemoTest.java | selectingTodayKeepsRealTimeAndDoesNotChangeAppointmentRules và helper assertAppointmentRulesUnchanged đối chiếu Clock/hủy 2 giờ/giờ làm việc của lịch hẹn khi thay ngày demo sức khỏe. |

Không coi việc đọc test là chứng nhận mọi nhánh đã được phủ hoặc test đang xanh. Bằng chứng chạy trên SQL Server và hành vi runtime của môi trường người dùng vẫn chưa có trong lượt này.

## Quan sát nổi bật và phần cần xác minh

| Mức đáng chú ý | Nội dung đã quan sát | Giới hạn hoặc việc cần xác minh |
| --- | --- | --- |
| Nghiệp vụ thời gian | start/finish không đợi giờ hẹn; validation POST không ràng buộc lưới slot 30 phút. Test hiện có cũng dùng các hành vi này. | [CẦN XÁC MINH] Chấp nhận xử lý sớm/giờ tùy chọn là chủ đích hay cần quy tắc khác. Chỉ ghi nhận, không sửa. |
| Dữ liệu demo | Appointment có seedKey ổn định nhưng không unique; seeder dừng tạo lịch nếu appointments.count()!=0. | Không khẳng định sẽ phục hồi mẫu thiếu theo key; cần đối chiếu cách này với yêu cầu seed của dự án. Không chạy seed để thử. |
| Dữ liệu lịch sử | Lịch dùng gói lưu cả ba số tiền bằng 0; lịch cũ đọc fallback qua getter; tên qua quan hệ vẫn có thể thay đổi. | Tránh trình bày như snapshot mọi thông tin hoặc giảm 100% giữ nguyên giá gốc. |
| Ranh giới domain | Helper không xử lý product null; snapshotDiscount có thể ném ArithmeticException; so sánh customer.id null có giả định caller đã persist. | [CẦN XÁC MINH] Chưa thấy test riêng cho các biên này trong nhóm test đã đọc; không kết luận chúng xảy ra qua form thông thường. |
| Thiết kế/OOP | State tách lớp rõ, test bảng chuyển đổi có sẵn; các file interface/abstract/factory/State hiện chưa có Javadoc tiếng Việt giải thích pattern/lý do dùng. | Đây là khoảng cách với quy ước AGENTS.md, được ghi nhận, không thêm comment vào code. |
| Giao dịch và SQL Server | Có @Version, khóa bi quan, transaction và test H2; cấu hình Hibernate bật nationalized strings. | [CẦN XÁC MINH] Kiểm tra khóa/ràng buộc/Unicode/nvarchar trên SQL Server thật; H2 không chứng minh đầy đủ hành vi SQL Server. |

## Kiểm chứng thủ công dành cho người dùng

Phần này chỉ ghi cách kiểm chứng sau; không phải các thao tác đã được thực hiện. Dùng database demo riêng và cấu hình DB_URL, DB_USERNAME, DB_PASSWORD theo README trong môi trường của người dùng, không ghi giá trị vào tài liệu. Lệnh có sẵn trong README để chạy profile demo:

```powershell
mvn spring-boot:run '-Dspring-boot.run.profiles=demo'
```

1. Trên SQL Server, xem schema appointments để xác nhận các cột chuỗi thực tế là nvarchar, tiền có precision/scale phù hợp, có version và hai index; đọc lại tên thú/ghi chú tiếng Việt có dấu.
2. Đặt lịch dịch vụ active cho một STAFF trong giờ làm; kiểm tra giờ kết thúc/giá chốt và nút theo trạng thái. Đổi giá/thời lượng danh mục rồi xem lịch cũ để xác nhận snapshot.
3. Dùng hai phiên khách khác nhau đặt cùng nhân viên/khoảng giờ; xác nhận chỉ một lịch thành công. Thử khoảng sát cạnh và nhân viên khác để phân biệt xung đột.
4. Kiểm tra khách chỉ xem/hủy lịch của mình; STAFF chỉ quản lý lịch được giao, ADMIN quản lý được lịch của STAFF khác. Thử hủy BOOKED trước/sát mốc 2 giờ, chuyển start rồi finish, và gửi lại thao tác đã hoàn tất để xem lỗi.
5. Với gói còn đúng một lượt phù hợp, đặt/hủy lịch rồi đối chiếu remainingUses và subscriptionUseRefunded; kiểm tra không hoàn hai lần. Các tình huống rollback/concurrency chi tiết hiện có trong test source, chưa được thực thi ở lượt tài liệu.
6. Trên database demo, ghi nhận số lịch trước/sau khởi động lại để kiểm tra không tạo bản sao; lưu ý seeder bỏ qua bảng đã có dữ liệu, không tự bù mọi mẫu bị thiếu. Không xóa dữ liệu đang dùng để thử.

## Điểm dừng của nhóm

Đã giải thích đủ 12/12 file trong nhóm này. Cộng hai nhóm trước: 51/457 file nguồn đã có phần giải thích, còn 406; domain đạt 51/95, còn 44. Nhóm tiếp theo theo INDEX là 14 file hồ sơ thú cưng và tiêm phòng trong 01-domain-04-thu-cung-tiem-phong.md. Các tài liệu tổng hợp cuối và COVERAGE.md chưa được lập vì toàn bộ dự án chưa hoàn tất.
