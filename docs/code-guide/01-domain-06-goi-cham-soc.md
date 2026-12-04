# 01 — Domain: gói chăm sóc và State của đăng ký gói

Nhóm này giải thích 11 file: Subscription, SubscriptionGrant và 9 file trong domain/subscription. Đọc tiếp sau [thân thiết và giảm giá](01-domain-05-than-thiet-giam-gia.md); tiến độ ở [INDEX.md](INDEX.md). Các file service, repository, DTO, controller, event, scheduler, template và test chỉ được đối chiếu để xác nhận luồng, chưa tick như đã có phần giải thích riêng.

Đã đọc toàn bộ 11 file nguồn. Không chạy ứng dụng, Maven, test, seed hoặc công cụ sinh tài liệu. Tên test và các kết quả mong đợi dưới đây lấy từ source, không phải kết quả chạy mới.

## Thuật ngữ và các đối tượng cần phân biệt

| Thuật ngữ | Ý nghĩa trong nhóm |
| --- | --- |
| MonthlyCarePackage / Subscription | MonthlyCarePackage là sản phẩm gói trong danh mục; Subscription là quyền sử dụng đã cấp cho khách, có ngày và số lượt riêng. |
| SubscriptionBenefits / SubscriptionGrant | Benefits là dữ liệu quyền lợi dùng khi tạo/gia hạn; Grant là biên nhận ghi nhận một đơn đã xử lý cấp/gia hạn, không chứa toàn bộ các gói của đơn. |
| Entity, JPA, Hibernate | Entity ánh xạ bảng; JPA mô tả cột/quan hệ, Hibernate thực hiện tải và lưu. Annotation không tự mở giao dịch cho mọi lời gọi Java. |
| Controller, service, repository, DTO | Controller nhận request/chọn trang; service điều phối nghiệp vụ; repository truy cập dữ liệu; DTO mang dữ liệu giữa các tầng và giao diện. |
| LAZY, proxy | LAZY cho phép tải quan hệ muộn; proxy đại diện entity chưa tải. Đọc quan hệ cần ngữ cảnh persistence phù hợp. |
| State, Context, registry | State trả quyết định theo trạng thái; Context là Subscription, áp dụng mã và số lượt/ngày. Registry là bảng ánh xạ enum tới State. |
| Snapshot | Bản chốt số lượt, thời lượng và tập quan hệ dịch vụ tại lúc đặt đơn. Không phải bản sao sâu của mọi thuộc tính Product/ServiceItem. |
| @Transactional, rollback, flush | Giao dịch gom thay đổi; rollback hoàn tác ghi database; flush đồng bộ xuống database nhưng chưa đồng nghĩa commit. MANDATORY yêu cầu đã có giao dịch từ caller. |
| @Version và khóa bi quan | Version phát hiện cập nhật từ bản cũ; khóa PESSIMISTIC_WRITE qua CommerceLocks phối hợp thao tác cùng khách/gói/đơn. |
| Idempotent và sourceKey | Gọi lại không nhân đôi quyền lợi; sourceKey nhận diện ổn định từng nguồn cấp. Biên nhận Grant và khóa đơn còn cần cho gia hạn trên gói đã tồn tại. |
| @MapsId | Dùng khóa chính của entity liên quan làm khóa của entity hiện tại; SubscriptionGrant lấy id từ Order, không sinh số riêng. |
| Record, immutable collection | Record tự cung cấp accessor/equals/hashCode/toString cho các thành phần; Set.copyOf không cho đổi cấu trúc tập, nhưng entity bên trong vẫn có thể thay đổi. |
| Clock và LocalDate | Clock là nguồn thời gian inject ở service/scheduler; domain nhận LocalDate để kiểm tra biên ngày mà không tự gọi now. |
| Observer, CSRF, MockMvc | Observer nối sự kiện hoàn tất đơn với listener cấp gói; CSRF token bảo vệ POST; MockMvc mô phỏng request Spring MVC trong test. |

## Bản đồ trạng thái

| Mã | Dùng một lượt | expire | cancel | renew |
| --- | --- | --- | --- | --- |
| ACTIVE | Trong thời hạn, còn lượt; còn 1 thì trả EXPIRED, nhiều hơn thì ACTIVE | Chỉ khi qua endDate hoặc remainingUses=0 | CANCELLED nếu Context không chặn vì renewalPending | ACTIVE nếu tới cửa sổ gia hạn hoặc đã có yêu cầu chờ |
| EXPIRED | Từ chối | Từ chối | CANCELLED nếu không có yêu cầu chờ | ACTIVE |
| CANCELLED | Từ chối | Từ chối | Từ chối | Từ chối |

```mermaid
stateDiagram-v2
    [*] --> ACTIVE
    ACTIVE --> ACTIVE: useOnce con nhieu luot
    ACTIVE --> EXPIRED: useOnce luot cuoi
    ACTIVE --> EXPIRED: expire khi den dieu kien
    ACTIVE --> ACTIVE: renew hop le
    ACTIVE --> CANCELLED: cancel
    EXPIRED --> ACTIVE: renew
    EXPIRED --> CANCELLED: cancel
    EXPIRED --> ACTIVE: restoreUse con thoi han
    CANCELLED --> [*]
```

Cạnh restoreUse do chính Subscription xử lý, không phải phương thức trong SubscriptionState. Hoàn lượt cho gói CANCELLED vẫn tăng số lượt nếu chưa vượt trần nhưng không đổi mã; hoàn khi đã qua endDate không kích hoạt lại EXPIRED. Sơ đồ không mô tả rollback hay trạng thái đơn gia hạn.

Ngày cuối vẫn dùng được. Ví dụ test: bắt đầu 05/01/2026, thời lượng một tháng thì endDate=04/02/2026. Cửa sổ gia hạn ACTIVE mở khi today≥endDate.minusDays(7), gồm đúng mốc trừ 7 ngày và ngày cuối; hằng 7 nằm trong domain, không phải thuộc tính cấu hình riêng.

SubscriptionStateTest.transitionTable kiểm tra 3 trạng thái × 4 thao tác = 12 trường hợp ở dữ liệu/ngày cụ thể: 4 thành công, 8 bị từ chối. Các test riêng bổ sung ngày cuối, lượt cuối, hoàn lượt và cửa sổ gia hạn; không được hiểu bảng test đó đã bao phủ mọi tổ hợp ngày/số lượt.

Tên cột tường minh lấy từ annotation; nơi không khai báo JoinColumn/name, tài liệu chỉ nêu tên thuộc tính Java. @Getter sinh getter đúng kiểu, không setter; getter viết tay được giải thích riêng. Giá tiền không nằm trong Subscription: giá chốt thuộc Order/Appointment và hiển thị qua MoneyFormatter.

## Giải thích từng file

### src/main/java/com/petcare/domain/Subscription.java

1. **Loại và tầng:** Entity domain trong bảng subscriptions; Context của State và nơi giữ quyền lợi một gói đã cấp.

2. **Mục đích:** Liên kết khách, tùy chọn thú sở hữu và sản phẩm gói với thời hạn, số lượt và tập dịch vụ riêng. Bảo vệ dùng, hết hạn, hủy, đặt yêu cầu gia hạn, áp dụng gia hạn và hoàn lượt.

3. **Tính năng và trách nhiệm:** Tạo từ danh mục hoặc quyền lợi chốt; kiểm tra chủ/thú, ngày hiệu lực và dịch vụ; ủy quyền State; quản lý renewalPending; thay tập quyền lợi khi gia hạn. Không tự tạo đơn, lưu database, phân quyền phiên đăng nhập hoặc chọn gói cho lịch hẹn.

4. **Thành phần chính:** Các trường và phương thức đều thuộc một class Subscription:
    - Long id sinh IDENTITY; long version có @Version. User customer và MonthlyCarePackage carePackage là ManyToOne LAZY optional=false, không ghi JoinColumn tường minh. OwnedPet ownedPet là ManyToOne LAZY tùy chọn; không khai báo cascade cho các quan hệ.
    - LocalDate startDate/endDate, int remainingUses/totalUses đều không null. boolean renewalPending không null, columnDefinition bit default 0. SubscriptionStatus stateName lưu STRING không null, length=20; ban đầu Java null tới khi create gán ACTIVE.
    - String sourceKey: cột source_key không null, length=100, updatable=false; unique uk_subscription_source ở bảng. @Check yêu cầu remaining_uses≥0 và ≤total_uses.
    - Set<ServiceItem> coveredServices khởi tạo HashSet, ManyToMany qua subscription_services với subscription_id/service_id. Constructor JPA protected; Lombok getter các field, isRenewalPending cho boolean. getCoveredServices() viết tay trả Collections.unmodifiableSet, không phải bản sao sâu.
    - static create(User,OwnedPet,MonthlyCarePackage,LocalDate start,int quantity,String key): Subscription gọi SubscriptionBenefits.capture rồi createFromBenefits. createFromBenefits(User,OwnedPet,SubscriptionBenefits,LocalDate,int,String) đòi CUSTOMER, benefits/start/key hợp lệ, key không trắng và ≤100, quantity>0; sai ném PurchaseException. Nếu có pet thì owner.id phải bằng customer.id. Gán startDate, endDate=start.plusMonths(durationMonths).minusDays(1), totalUses=Math.multiplyExact(includedUses,quantity), remainingUses=totalUses, sao tập dịch vụ, ACTIVE; trả entity chưa lưu.
    - @Transient getState(): SubscriptionState tra SubscriptionStates.from(stateName). isDue(LocalDate today): boolean khi today>endDate hoặc remainingUses=0. isUsableOn(LocalDate date): boolean yêu cầu ACTIVE, còn lượt, date nằm trong [startDate,endDate]. covers(Long serviceId): boolean dùng Objects.equals so ID từng ServiceItem.
    - canRenew(LocalDate today): boolean true khi EXPIRED hoặc ACTIVE và today không trước endDate-7 ngày; chưa xét renewalPending. useOnce(LocalDate today): void lấy mã từ State rồi giảm remainingUses một; expire(today): void chỉ gán mã State trả.
    - cancel(): void chặn renewalPending bằng InvalidStateTransitionException trước khi gọi State.cancel. requestRenewal(today): void chặn đã pending hoặc !canRenew, rồi bật cờ; chưa cộng lượt/ngày. releaseRenewal(): void đặt false, không tự kiểm tra State/quyền.
    - renew(LocalDate today,int quantity): void capture danh mục hiện tại rồi gọi overload renew(today,quantity,SubscriptionBenefits). Overload hỏi State trước, kiểm tra quantity>0/benefits khác null/cùng carePackage.id, tính added bằng multiplyExact. Nếu today>endDate thì bỏ số lượt còn lại cũ và startDate=today; nếu chưa qua hạn thì giữ lượt cũ. remainingUses là số giữ lại+added, totalUses luôn cộng added bằng addExact. endDate=(today nếu quá hạn, ngược lại endDate+1 ngày).plusMonths(durationMonths).minusDays(1). Xóa tập dịch vụ cũ, thay bằng benefits, gán mã ACTIVE được State trả và tắt pending.
    - restoreUse(LocalDate today): void từ chối remainingUses≥totalUses bằng PurchaseException; tăng một. Nếu mã EXPIRED và today≤endDate thì đổi ACTIVE; các trường hợp khác giữ mã. Không tự kiểm tra một lịch đã được hoàn hay chưa.
    - Math.multiplyExact/addExact có thể ném ArithmeticException; phép cộng tháng có thể ném lỗi ngày ngoài miền LocalDate. Những lỗi này không được đổi thành PurchaseException trong entity.

5. **Luồng hoạt động:** Luồng chính:
    1. OrderItem chốt SubscriptionBenefits khi đặt đơn. Khi Order COMPLETED, SubscriptionEventListener gọi SubscriptionService.grantOrder trong giao dịch hiện tại; listener không nằm trong entity.
    2. Với mua mới, service cấp một Subscription cho mỗi đơn vị hàng, truyền quantity=1 cùng key chứa order/item/unit. Ví dụ mua 2 đơn vị gói 4 lượt tạo 2 hồ sơ, mỗi hồ sơ 4 lượt. API create vẫn hỗ trợ quantity>1 để đọc/kiểm thử cách cấp cũ.
    3. Đặt lịch: service xét gói chưa gắn OwnedPet, dùng được ở cả hôm nay và ngày hẹn, có ID dịch vụ; ưu tiên endDate sớm rồi id nhỏ. Dưới khóa gói, useOnce trừ lượt; Appointment.applySubscription đặt giá bằng 0.
    4. Hủy lịch: AppointmentService đổi lịch sang CANCELLED, SubscriptionService khóa gói, restoreUse, rồi đánh dấu cờ đã hoàn trên Appointment trong cùng giao dịch.
    5. Gia hạn: requestRenewal chỉ giữ chỗ cho một đơn chờ; khi đơn hoàn tất mới renew với snapshot trên dòng đơn. Hủy đơn gọi releaseRenewal. Scheduler chọn gói ACTIVE đã tới điều kiện và gọi expireIfDue dưới khóa.
    6. SubscriptionView có thể hiển thị nhãn EXPIRED tính theo ngày/lượt dù mã lưu còn ACTIVE; việc đọc DTO không tự ghi entity.

6. **Phụ thuộc:** User/Role, OwnedPet, MonthlyCarePackage, ServiceItem, SubscriptionBenefits, State/Status/registry, PurchaseException, JPA/Lombok. Caller trực tiếp: src/main/java/com/petcare/service/SubscriptionService.java, config/SubscriptionDemoSeeder.java, dto/SubscriptionView.java; repository/SubscriptionRepository.java lưu/truy vấn. domain/Order.java, Appointment.java, SubscriptionGrant.java liên kết gói; service/ProductDeletionPolicy.java đếm tham chiếu bằng JPQL. Các State nhận Subscription làm tham số. Các đường dẫn rút gọn lấy gốc src/main/java/com/petcare/.

7. **Quy tắc nghiệp vụ và ràng buộc:** Số lượt nhân quantity, thời lượng không nhân quantity. endDate là ngày cuối có hiệu lực; EXPIRED biểu thị hết lượt hoặc hết thời gian. Gia hạn còn thời gian giữ lượt chưa dùng nhưng thay toàn bộ danh sách dịch vụ bằng snapshot mới; quá thời gian thì chỉ còn lượt mới, totalUses vẫn tích lũy. Hủy gói không hủy các lịch đã đặt. Không cho hủy khi đang chờ gia hạn. Chỉ matches ID, không dùng tên để xét covers.

8. **Design pattern và kỹ thuật OOP:** Đóng gói private/getter và phương thức nghiệp vụ; State xử lý quyền thao tác theo mã. Registry tách lựa chọn lớp. Snapshot quyền lợi tách khỏi dữ liệu danh mục; Observer ở service/event nối hoàn tất đơn với cấp/gia hạn, không tự phát từ entity.

9. **Bảo mật, đồng thời, thời gian, dữ liệu:** Entity chỉ kiểm tra vai trò của customer và ID chủ thú, không xác thực caller. Service kiểm tra sở hữu, khóa User/Order/Subscription, bọc giao dịch; @Version/unique/check là lớp bảo vệ thêm. Domain nhận ngày, service/scheduler dùng Clock được inject, không healthClock giả lập. Trạng thái/cột chuỗi dựa cấu hình nationalized của Hibernate; SQL Server cần kiểm chứng thực tế.

10. **Test liên quan:** SubscriptionStateTest.transitionTable, inclusiveExpiryAndLastUseAndRefund, refundNeverRevivesCancelledOrTimeExpiredPackage, renewalBoundaryPreservesUnusedRightsAndUsesCalendarMonths. SubscriptionIntegrationTest.concurrentLastUseNeverNegativeAndDoubleCancellationRefundsOnce, bookingAndCancellationRollbackTogetherWithUses, renewalCreatesDiscountedOrderAndAppliesExactlyOnceOnCompletion, cancellingRenewalOrderReleasesReservationAndRefundCannotStrandAcceptedRenewal, renewalReplacesOldServicesWithSnapshotForExpiredAndActivePackages và multipleUnitsReceiveSeparateSubscriptionsAndDistinctPackagesAreRejected.

11. **Quan sát:** restoreUse nằm ngoài hợp đồng State, nên CANCELLED vẫn có thể tăng lượt nhưng không dùng lại được; test xác nhận điều đó. Renew chưa đòi pending=true ở mọi đường, pending cho phép yêu cầu đã nhận tiếp tục khi hoàn lượt làm State quay ACTIVE trước cửa sổ. canRenew khác với nút thực tế vì DTO còn xét pending. Objects.equals với ID null dựa vào giả định các entity liên quan đã persist trong luồng thật. [CẦN XÁC MINH] renew gán remainingUses trước cộng totalUses và đổi ngày, nên lỗi tràn ở bước sau có thể để object Java đổi một phần nếu gọi ngoài transaction; các test đã đọc chưa phủ riêng mọi biên này.

12. **Cách giải thích với giảng viên:** “Subscription là quyền sử dụng đã cấp, khác sản phẩm gói trong danh mục. State kiểm soát dùng, hết hạn, hủy và gia hạn; Context cập nhật lượt/ngày theo quyết định đó. Service giữ giao dịch và khóa để việc cấp, dùng hoặc hoàn lượt không bị nhân đôi.”

### src/main/java/com/petcare/domain/SubscriptionGrant.java

1. **Loại và tầng:** Entity domain trong subscription_grants, biên nhận xử lý cấp/gia hạn theo đơn.

2. **Mục đích:** Đánh dấu một Order đã được xử lý quyền lợi để phát lại sự kiện không cấp hoặc gia hạn thêm lần nữa.

3. **Tính năng và trách nhiệm:** Giữ khóa đơn và một liên kết Subscription đại diện; hỗ trợ service kiểm tra tồn tại theo orderId.

4. **Thành phần chính:** Long id có @Id, không @GeneratedValue. Order order: @MapsId, OneToOne LAZY optional=false, JoinColumn order_id; ID được ánh xạ từ Order. Subscription subscription: ManyToOne LAZY optional=false, không đặt tên JoinColumn tường minh. @Getter và constructor không tham số protected; public SubscriptionGrant(Order,Subscription) chỉ gán quan hệ, không validate/quyền/State. Không @Version hoặc cascade tự khai báo.

5. **Luồng hoạt động:** SubscriptionService.grantOrder khóa Order, đòi COMPLETED rồi kiểm tra grants.existsById(orderId) hoặc key đơn cũ ORDER:id. Nếu chưa xử lý, tạo/gia hạn mọi gói cần thiết, giữ firstGranted rồi saveAndFlush một Grant cuối cùng. Đơn không có quyền lợi gói không ghi Grant; phát lại gặp biên nhận thì trả về sớm. Với nhiều đơn vị, subscription trỏ gói đầu tiên, không chứa danh sách toàn lô.

6. **Phụ thuộc:** Order, Subscription, JPA/Lombok. Caller sản xuất trực tiếp src/main/java/com/petcare/service/SubscriptionService.java; src/main/java/com/petcare/repository/SubscriptionGrantRepository.java extends JpaRepository<SubscriptionGrant,Long>. SubscriptionIntegrationTest tạo trực tiếp để mô phỏng biên nhận cũ.

7. **Quy tắc nghiệp vụ và ràng buộc:** Một khóa chính theo đơn bảo vệ một biên nhận/đơn. Một Subscription có thể được nhiều đơn gia hạn tham chiếu qua ManyToOne. Biên nhận không tự kiểm tra tất cả dòng đã được cấp đúng; service chỉ ghi nó sau xử lý đầy đủ trong giao dịch.

8. **Design pattern và kỹ thuật OOP:** Đóng gói dữ liệu đánh dấu xử lý và dùng identity chung qua @MapsId. Đây không phải State hay lịch sử chi tiết của mọi lần dùng; phối hợp Observer ở listener để có xử lý lặp an toàn.

9. **Bảo mật, đồng thời, thời gian, dữ liệu:** Khóa Order và transaction bao quanh tránh hai event cùng xử lý lần đầu; PK là ràng buộc cuối. Nếu lỗi, Grant/quyền lợi/điểm/hoàn tất đơn cùng rollback theo luồng tích hợp. Entity không có thời gian riêng, không dùng Clock.

10. **Test liên quan:** SubscriptionIntegrationTest.firstConcurrentDeliveryCreatesExactlyOneSubscription, rollbackCompletionRollsBackGrantAndPoints, concurrentFirstEventsForLegacyOrderAndRollbackAreAtomic, legacyOrderLevelSourceKeysAndReceiptsRemainValid và existingUnitKeyIsPreservedWithoutBatchReceipt. Các ca kiểm tra biên nhận có/không, replay, rollback và bảo toàn gói đã cấp.

11. **Quan sát:** Không được hiểu một Grant nghĩa đơn chỉ cấp đúng một gói: field subscription là firstGranted. Đơn cũ có key ORDER:id được service coi đã xử lý ngay cả khi không có Grant; test giữ nguyên cách cấp cũ chứ không phân chia lại. Constructor không tự xác nhận order đã lưu/COMPLETED.

12. **Cách giải thích với giảng viên:** “SubscriptionGrant là biên nhận theo ID đơn để chống xử lý lại cả lô quyền lợi. Nó trỏ một gói đại diện, còn từng gói có sourceKey riêng. Service ghi biên nhận sau khi xử lý hết trong cùng giao dịch.”

### src/main/java/com/petcare/domain/subscription/AbstractSubscriptionState.java

1. **Loại và tầng:** Lớp trừu tượng trong domain/subscription, cài đặt hợp đồng SubscriptionState.

2. **Mục đích:** Cung cấp mặc định từ chối cho mọi thao tác để lớp trạng thái cụ thể chỉ mở những chuyển đổi hợp lệ.

3. **Tính năng và trách nhiệm:** Dùng chung cách tạo lỗi; hiện thực bốn phương thức thao tác bằng hành vi ném lỗi. Không đọc repository, không đổi Subscription.

4. **Thành phần chính:** Không có field. protected invalid(): InvalidStateTransitionException tạo lỗi mới với thông báo “Thao tác không hợp lệ với trạng thái hoặc thời hạn của gói.” Public useOnce(Subscription,LocalDate), expire(Subscription,LocalDate), cancel(Subscription), renew(Subscription,LocalDate) có kiểu trả SubscriptionStatus nhưng đều throw invalid(); tham số chưa được dùng ở lớp cơ sở. Chữ ký/override thực hiện interface; không phải abstract method trống.

5. **Luồng hoạt động:** Subscription gọi getState() rồi thao tác. Nếu lớp con không override thao tác đó, Java chọn phương thức kế thừa ở đây và ném lỗi; phép gán stateName ở Context không xảy ra. Ví dụ CancelledState kế thừa toàn bộ nên cả bốn lệnh bị từ chối.

6. **Phụ thuộc:** SubscriptionState, SubscriptionStatus, Subscription, LocalDate và src/main/java/com/petcare/domain/order/InvalidStateTransitionException.java. ActiveState, ExpiredState, CancelledState kế thừa trực tiếp. Dùng lại ngoại lệ từ package order, không định nghĩa ngoại lệ riêng cho gói.

7. **Quy tắc nghiệp vụ và ràng buộc:** Mặc định đóng quyền thao tác; thêm một State mà không override không tự cho phép dùng/hủy/gia hạn. Lớp không kiểm tra null đầu vào vì luôn từ chối; điều kiện ngày/lượt do các override và Context đảm nhận.

8. **Design pattern và kỹ thuật OOP:** Trừu tượng qua interface và abstract class; kế thừa hành vi mặc định; đa hình lựa chọn override lúc chạy. Đây là lớp hỗ trợ State, không phải Template Method có một khung thuật toán nhiều bước.

9. **Bảo mật, đồng thời, thời gian, dữ liệu:** Không lưu state dùng chung, không xử lý phiên đăng nhập hay giao dịch. LocalDate được truyền vào nhưng lớp cơ sở chưa dùng; không gọi now(). Việc lỗi có rollback database hay không còn tùy transaction của caller.

10. **Test liên quan:** SubscriptionStateTest.transitionTable đi qua những thao tác không được override: dùng/expire của EXPIRED và cả bốn thao tác của CANCELLED; renew ACTIVE quá sớm bị override ActiveState từ chối bằng cùng invalid(). Test khẳng định kiểu ngoại lệ, không nên suy ra mọi thông báo đã được kiểm tra.

11. **Quan sát:** Không có Javadoc tiếng Việt giải thích State trong file này dù AGENTS.md yêu cầu pattern có Javadoc. Đây là quan sát để rà soát sau, không sửa code. Việc dùng ngoại lệ trong domain.order tạo phụ thuộc giữa hai nhóm domain.

12. **Cách giải thích với giảng viên:** “Lớp trừu tượng mặc định từ chối mọi lệnh. Mỗi State chỉ override các lệnh mà nó cho phép, nên trạng thái hủy chỉ cần một lớp rỗng. Java chọn hành vi bằng đa hình thay vì Context tự phân nhánh tất cả trạng thái.”

### src/main/java/com/petcare/domain/subscription/ActiveState.java

1. **Loại và tầng:** Lớp final của domain/subscription, kế thừa AbstractSubscriptionState; State cho gói ACTIVE.

2. **Mục đích:** Quyết định dùng, hết hạn, hủy và gia hạn khi mã lưu của gói là ACTIVE.

3. **Tính năng và trách nhiệm:** Override đủ bốn thao tác; chỉ trả mã kế tiếp hoặc ném lỗi. Không tự trừ lượt, đổi ngày hay lưu dữ liệu.

4. **Thành phần chính:** Không có field. useOnce(Subscription s,LocalDate today): nếu !s.isUsableOn(today) thì throw invalid(); còn đúng một lượt trả EXPIRED, nếu nhiều hơn trả ACTIVE. expire(s,today): đòi s.isDue(today), trả EXPIRED. cancel(s): trả CANCELLED. renew(s,today): nếu vừa !s.canRenew(today) vừa !s.isRenewalPending() thì throw invalid(); còn lại trả ACTIVE. Tất cả phương thức public, trả SubscriptionStatus.

5. **Luồng hoạt động:** Ví dụ còn 1 lượt trong hạn: Subscription.useOnce gọi ActiveState.useOnce khi số lượt vẫn là 1, nhận EXPIRED rồi giảm xuống 0. Với gia hạn, yêu cầu ban đầu được Subscription.requestRenewal kiểm tra và đặt pending; lúc đơn hoàn tất, ActiveState vẫn chấp nhận yêu cầu đang chờ nếu hoàn lượt đã đưa gói trở lại ACTIVE trước cửa sổ gia hạn.

6. **Phụ thuộc:** Dùng các predicate isUsableOn, isDue, canRenew và getter isRenewalPending của Subscription; mã SubscriptionStatus; invalid kế thừa. SubscriptionStates tạo một instance dùng chung và Context lấy qua registry.

7. **Quy tắc nghiệp vụ và ràng buộc:** Dùng ngày cuối được phép; trước startDate hoặc sau endDate không dùng được. expire không được gọi sớm chỉ vì còn ít lượt. pending cho phép hoàn tất yêu cầu gia hạn đã nhận; không có nghĩa client tùy ý bật pending. cancel ở State không kiểm tra pending: Context và service thực hiện chốt chặn đó.

8. **Design pattern và kỹ thuật OOP:** Concrete State cài đặt khác biệt của ACTIVE; thừa kế cách báo lỗi từ abstract class và được gọi qua interface. final ngăn lớp con thay đổi thêm hành vi. Đối tượng không giữ tham chiếu Subscription nên có thể dùng chung.

9. **Bảo mật, đồng thời, thời gian, dữ liệu:** Ngày truyền vào không được tự thay bằng thời gian hệ thống. Không khóa dữ liệu; việc đọc remainingUses rồi trừ ở Context cần giao dịch/khóa ở service khi có cạnh tranh. Gọi trực tiếp State không cập nhật gói và cũng bỏ qua một số chốt chặn ở Context.

10. **Test liên quan:** SubscriptionStateTest.transitionTable, inclusiveExpiryAndLastUseAndRefund và renewalBoundaryPreservesUnusedRightsAndUsesCalendarMonths. SubscriptionIntegrationTest.cancellingRenewalOrderReleasesReservationAndRefundCannotStrandAcceptedRenewal xác nhận nhánh pending sau hoàn lượt; concurrentLastUseNeverNegativeAndDoubleCancellationRefundsOnce đối chiếu khóa ngoài State.

11. **Quan sát:** ACTIVE là mã lưu, không đảm bảo hiện tại còn hạn/còn lượt: isUsableOn/isDue vẫn phải kiểm tra dữ liệu ngày và lượt. renew trả ACTIVE chỉ là quyết định đầu tiên; Context còn kiểm tra quantity, benefits, ID gói rồi mới cập nhật. File chưa có Javadoc giải thích pattern.

12. **Cách giải thích với giảng viên:** “ActiveState quyết định thao tác nào hợp lệ cho gói đang hoạt động. Lượt cuối trả EXPIRED trước khi Context giảm lượt về không. Yêu cầu gia hạn đã chấp nhận được hoàn tất nhờ cờ pending, kể cả khi một lần hoàn lượt làm trạng thái quay lại ACTIVE.”

### src/main/java/com/petcare/domain/subscription/CancelledState.java

1. **Loại và tầng:** Lớp final trong domain/subscription, kế thừa AbstractSubscriptionState; State cho gói đã hủy.

2. **Mục đích:** Biểu diễn việc gói CANCELLED không cho phép bốn thao tác của hợp đồng State.

3. **Tính năng và trách nhiệm:** Không khai báo field hoặc phương thức riêng. Kế thừa useOnce, expire, cancel, renew đều từ chối.

4. **Thành phần chính:** Khai báo class CancelledState extends AbstractSubscriptionState là toàn bộ nội dung nghiệp vụ. Không constructor viết tay, không override. Bốn phương thức kế thừa vẫn có chữ ký như SubscriptionState và ném InvalidStateTransitionException qua invalid().

5. **Luồng hoạt động:** SubscriptionStates.from(CANCELLED) trả instance này. Context gọi useOnce/expire/cancel/renew thì hành vi kế thừa ném lỗi. Một lời gọi cancel lần hai cũng bị từ chối; đây không phải thao tác hủy idempotent ở cấp entity.

6. **Phụ thuộc:** AbstractSubscriptionState cung cấp toàn bộ hành vi; registry SubscriptionStates tạo instance. Subscription và các test gọi gián tiếp qua getState().

7. **Quy tắc nghiệp vụ và ràng buộc:** Không dùng tiếp hoặc gia hạn gói đã hủy qua hợp đồng State. Tuy nhiên Subscription.restoreUse nằm ngoài interface: hủy lịch cũ vẫn có thể hoàn một lượt, trạng thái gói vẫn CANCELLED. Hủy gói không tự hủy các lịch đã tồn tại.

8. **Design pattern và kỹ thuật OOP:** Concrete State tối giản nhờ kế thừa mặc định từ chối. Lớp rỗng vẫn có ý nghĩa đa hình: lựa chọn nó chính là lựa chọn tập hành vi không cho phép.

9. **Bảo mật, đồng thời, thời gian, dữ liệu:** Không thời gian, repository, Clock hoặc kiểm tra quyền. Tính an toàn đồng thời không đến từ lớp rỗng; service vẫn kiểm tra chủ sở hữu và giữ khóa khi thao tác gói.

10. **Test liên quan:** SubscriptionStateTest.transitionTable kiểm tra cả bốn lệnh ở CANCELLED. refundNeverRevivesCancelledOrTimeExpiredPackage kiểm tra hoàn lượt không hồi sinh gói đã hủy. SubscriptionDemoTest.stableKeysPreserveVietnameseAndDoNotResetUsedOrCancelledPackages đối chiếu dữ liệu demo không bị seed lại thành ACTIVE.

11. **Quan sát:** Không gọi CANCELLED là “không thể thay đổi bất kỳ field nào”: restoreUse có thể tăng remainingUses và releaseRenewal có thể tắt cờ từ Context. Chỉ bốn lệnh State bị đóng. File chưa có Javadoc giải thích lựa chọn kế thừa.

12. **Cách giải thích với giảng viên:** “CancelledState không cần viết lại bốn phương thức vì hành vi mặc định đã là từ chối. Gói đã hủy không dùng hoặc gia hạn lại được. Hoàn lượt của lịch cũ vẫn được Context ghi nhận nhưng không làm gói hoạt động lại.”

### src/main/java/com/petcare/domain/subscription/ExpiredState.java

1. **Loại và tầng:** Lớp final trong domain/subscription, kế thừa AbstractSubscriptionState; State cho gói hết hạn hoặc hết lượt.

2. **Mục đích:** Cho phép gia hạn hoặc hủy gói EXPIRED và chặn việc tiếp tục dùng hay expire lại.

3. **Tính năng và trách nhiệm:** Override renew và cancel, giữ hành vi từ chối của useOnce/expire.

4. **Thành phần chính:** Không có field. public renew(Subscription s,LocalDate today): SubscriptionStatus trả ACTIVE, không đọc s/today. public cancel(Subscription s): SubscriptionStatus trả CANCELLED. useOnce(s,today) và expire(s,today) kế thừa throw invalid(). Không phương thức phân biệt lý do hết hạn.

5. **Luồng hoạt động:** Context có mã EXPIRED tra registry lấy State này. renew nhận ACTIVE rồi Context quyết định còn trong thời gian hay đã qua endDate để tính lượt và mốc mới. cancel vẫn phải qua chốt renewalPending của Subscription trước khi State được gọi.

6. **Phụ thuộc:** AbstractSubscriptionState, SubscriptionStatus, Subscription, LocalDate; được tạo trong SubscriptionStates. SubscriptionService dùng Context trong giao dịch khi hoàn tất đơn gia hạn hoặc hủy gói.

7. **Quy tắc nghiệp vụ và ràng buộc:** EXPIRED bao gồm hết lượt sớm và hết thời gian. State cho renew ngay, không áp cửa sổ endDate-7 của ACTIVE. Việc giữ lượt cũ, cộng tháng và kiểm tra cùng sản phẩm gói không nằm ở đây. restoreUse còn hạn có thể đưa Context về ACTIVE mà không gọi phương thức nào của ExpiredState.

8. **Design pattern và kỹ thuật OOP:** Concrete State override đúng các thao tác hợp lệ, tận dụng kế thừa để đóng phần còn lại. Mã trạng thái là enum; đối tượng hành vi là class riêng, giúp phân biệt dữ liệu lưu và chính sách chuyển đổi.

9. **Bảo mật, đồng thời, thời gian, dữ liệu:** Không tự validate ngày/null, quantity, snapshot hoặc chủ sở hữu; Context/service giữ các trách nhiệm đó. Không transaction hoặc nguồn Clock ở class này.

10. **Test liên quan:** SubscriptionStateTest.transitionTable, refundNeverRevivesCancelledOrTimeExpiredPackage và renewalBoundaryPreservesUnusedRightsAndUsesCalendarMonths. SubscriptionIntegrationTest.renewalCreatesDiscountedOrderAndAppliesExactlyOnceOnCompletion xác nhận gói EXPIRED vẫn chờ đến khi đơn hoàn tất mới tăng quyền lợi.

11. **Quan sát:** Trả ACTIVE không đồng nghĩa ngay tại lời gọi State đã có lượt mới: State không mutate entity. Nếu Context kiểm tra tiếp thất bại thì gia hạn chưa hoàn tất. File chưa có Javadoc mô tả State như quy ước dự án.

12. **Cách giải thích với giảng viên:** “ExpiredState cho phép gia hạn và hủy, còn dùng hoặc hết hạn lại đều bị từ chối. Cả hết lượt và hết ngày dùng chung mã EXPIRED. Context mới là nơi quyết định cách tính thời hạn và số lượt sau gia hạn.”

### src/main/java/com/petcare/domain/subscription/PackageCoverage.java

1. **Loại và tầng:** Lớp tiện ích final thuộc domain/subscription, kiểm tra tập dịch vụ áp dụng của sản phẩm gói.

2. **Mục đích:** Tập trung điều kiện tối thiểu để gói được bán hoặc để quyền lợi gói được tạo: có ít nhất một dịch vụ hỗ trợ đặt lịch đang hoạt động.

3. **Tính năng và trách nhiệm:** Cung cấp predicate trả boolean và phương thức báo lỗi nghiệp vụ bằng tiếng Việt. Không sửa cấu hình gói hoặc tự bỏ dịch vụ không hợp lệ khỏi tập.

4. **Thành phần chính:** Không có field; constructor private ngăn khởi tạo từ ngoài. public static isValid(Collection<ServiceItem> services): boolean trả false khi collection null, ngược lại dùng stream.anyMatch(AppointmentServices::supports). public static requireValid(Collection<ServiceItem> services): void gọi isValid; false thì ném PurchaseException với thông báo “Gói tạm ngừng bán: cần cấu hình ít nhất một dịch vụ áp dụng hợp lệ.”

5. **Luồng hoạt động:** PackagePurchasePolicy kiểm tra coverage khi mua; SubscriptionBenefits kiểm tra lại khi xây dữ liệu quyền lợi; ProductView dùng isValid để quyết định khả năng mua. AppointmentServices.supports xét dịch vụ active và loại GROOMING hoặc VET. Có một phần tử thỏa là đủ; không duyệt để ép mọi phần tử đều hợp lệ.

6. **Phụ thuộc:** ServiceItem, AppointmentServices, PurchaseException, Collection. Caller trực tiếp: src/main/java/com/petcare/domain/purchase/PackagePurchasePolicy.java, domain/subscription/SubscriptionBenefits.java và dto/ProductView.java. MonthlyCarePackage.configureServices dùng AppointmentServices.require cho từng dịch vụ, là kiểm tra riêng chặt hơn, không gọi helper này.

7. **Quy tắc nghiệp vụ và ràng buộc:** null, rỗng hoặc chỉ có dịch vụ bị ẩn/không hỗ trợ thì không bán được. Một tập trộn dịch vụ hợp lệ và không hợp lệ vẫn có thể qua anyMatch. Không kiểm tra giá, số lượt, thời lượng, tồn kho hay trạng thái chính sản phẩm gói.

8. **Design pattern và kỹ thuật OOP:** Tách một quy tắc dùng chung thành utility có constructor private; method reference truyền predicate cho Stream. Không phải State/Strategy riêng: không có interface chiến lược hay chọn implementation ở đây.

9. **Bảo mật, đồng thời, thời gian, dữ liệu:** Không Clock, dữ liệu persistence hoặc kiểm tra quyền. Kết quả phụ thuộc trạng thái active hiện tại của ServiceItem. Không có guard cho phần tử null: nếu Stream gặp null trước khi short-circuit thì AppointmentServices.supports có thể ném NullPointerException; SubscriptionBenefits dùng Set.copyOf để từ chối phần tử null trước helper.

10. **Test liên quan:** SubscriptionIntegrationTest.unconfiguredPackageCannotBeAddedToCart, checkoutRechecksCoverageAndConfigurationRestoresPurchasing, hiddenOnlyCoveredServiceAlsoStopsSales, renewalOfUnconfiguredPackageIsRejectedWithoutLeavingReservation và emptyServiceSnapshotDoesNotFallBackToLaterCatalogConfiguration. PackageCoverageValidationTest đối chiếu lớp form/service cấu hình: missingOrEmptySelectionReturnsVietnameseFormError, nonexistentHiddenOrNonBookableServiceReturnsFormError, configuredPackageCanBeSavedAndCannotHaveAllServicesRemoved; không đồng nhất các test này với unit test riêng cho anyMatch.

11. **Quan sát:** anyMatch có nghĩa “tồn tại ít nhất một”, khác “mọi dịch vụ đều hợp lệ”. Vì vậy không khẳng định helper lọc sạch tập hoặc đảm bảo tất cả dịch vụ còn active. Quy tắc cấu hình mới và quy tắc đọc quyền lợi cũ cần được giải thích tách biệt.

12. **Cách giải thích với giảng viên:** “PackageCoverage trả lời gói có ít nhất một dịch vụ đặt lịch hợp lệ hay không. requireValid biến kết quả đó thành lỗi nghiệp vụ tiếng Việt. Quy tắc này được dùng lại lúc mua và tạo quyền lợi, còn form cấu hình kiểm tra từng dịch vụ.”

### src/main/java/com/petcare/domain/subscription/SubscriptionBenefits.java

1. **Loại và tầng:** Java record thuộc domain/subscription, mang dữ liệu quyền lợi; không phải entity, DTO HTTP hoặc Spring bean.

2. **Mục đích:** Đóng gói sản phẩm gói, số lượt, số tháng và dịch vụ áp dụng để tạo/gia hạn từ dữ liệu đã chốt thay vì luôn đọc danh mục mới nhất.

3. **Tính năng và trách nhiệm:** Validate quyền lợi khi khởi tạo, sao cấu trúc tập dịch vụ sang dạng không sửa được và cung cấp capture để lấy dữ liệu từ MonthlyCarePackage.

4. **Thành phần chính:** Bốn record component: MonthlyCarePackage carePackage, int includedUses, int durationMonths, Set<ServiceItem> coveredServices; Java sinh accessor carePackage(), includedUses(), durationMonths(), coveredServices(), cùng equals/hashCode/toString. Compact constructor public từ chối package null, uses≤0, months≤0 hoặc set null bằng PurchaseException “Thông tin quyền lợi gói chăm sóc không hợp lệ.” Sau đó Set.copyOf(coveredServices) và PackageCoverage.requireValid. public static capture(MonthlyCarePackage pack): SubscriptionBenefits từ chối pack null hoặc getter includedUses/durationMonths null rồi gọi constructor với các getter của pack.

5. **Luồng hoạt động:** Đặt đơn: OrderItem capture quyền lợi và lưu các trường snapshot/quan hệ dịch vụ. Hoàn tất đơn: OrderItem.subscriptionBenefits() dựng record từ snapshot đã lưu; chỉ khi thiếu marker snapshotPackage của dữ liệu cũ mới fallback capture danh mục hiện tại. SubscriptionService truyền record cho Subscription.createFromBenefits hoặc renew. Record tự nó không ánh xạ bảng và không lưu lịch sử.

6. **Phụ thuộc:** MonthlyCarePackage, ServiceItem, PurchaseException, Set và PackageCoverage. Caller trực tiếp: src/main/java/com/petcare/domain/OrderItem.java và domain/Subscription.java. SubscriptionService nhận record từ OrderItem để cấp/gia hạn.

7. **Quy tắc nghiệp vụ và ràng buộc:** Uses/tháng phải dương và có ít nhất một dịch vụ hỗ trợ còn active. Set.copyOf làm tập độc lập về cấu trúc, không cho thêm/xóa qua accessor, không chấp nhận phần tử null. Snapshot rỗng khi marker vẫn có không tự chuyển sang danh mục mới; tái tạo record sẽ bị coverage từ chối.

8. **Design pattern và kỹ thuật OOP:** Record giảm mã giữ dữ liệu và bất biến ở các tham chiếu component; static capture là hàm tạo từ danh mục, không phải ProductFactory của dự án. Snapshot tách thời điểm mua khỏi thời điểm cấp quyền. Đây là sao chép nông: MonthlyCarePackage và từng ServiceItem vẫn là entity có thể thay đổi.

9. **Bảo mật, đồng thời, thời gian, dữ liệu:** Không xác thực khách hoặc tính tiền/chiết khấu. Các entity LAZY trong snapshot cần được truy cập trong persistence context phù hợp ở caller. Không dùng Clock vì quyền lợi chỉ chứa số tháng; ngày bắt đầu/kết thúc do Subscription tính. Không nên xem toString tự sinh là chính sách log an toàn cho mọi dữ liệu liên quan.

10. **Test liên quan:** SubscriptionIntegrationTest.purchaseSnapshotsPackageUsesMonthsAndServicesBeforeCatalogChanges, renewalSnapshotsRightsAndReplayedEventsDoNotReadEditedCatalog, renewalReplacesOldServicesWithSnapshotForExpiredAndActivePackages, emptyServiceSnapshotDoesNotFallBackToLaterCatalogConfiguration và legacyMissingSnapshotFallsBackToCurrentBenefits. Các ca xác nhận snapshot số lượt/tháng/tập dịch vụ và quy tắc fallback, không chứng minh mọi thuộc tính entity đều bị đóng băng.

11. **Quan sát:** Snapshot giữ ID/quan hệ dịch vụ chứ không sao tên hay trạng thái active của ServiceItem. [CẦN XÁC MINH] khi dịch vụ hợp lệ cuối cùng trong snapshot bị ẩn sau đặt đơn, OrderItem dựng lại record sẽ kiểm tra coverage theo active hiện tại và có thể chặn hoàn tất; đây là suy luận từ constructor/caller, chưa thấy test riêng cho đúng biến thể này trong các test đã đọc. Việc sửa danh sách dịch vụ của sản phẩm sau mua khác với ẩn chính ServiceItem mà snapshot tham chiếu.

12. **Cách giải thích với giảng viên:** “SubscriptionBenefits mang quyền lợi chốt tại thời điểm đặt đơn. Record giữ số lượt, số tháng và tập dịch vụ không sửa cấu trúc được, giúp cấp hoặc gia hạn đúng dữ liệu đã mua. Tuy nhiên các dịch vụ bên trong vẫn là entity, nên đây không phải bản sao sâu toàn bộ danh mục.”

### src/main/java/com/petcare/domain/subscription/SubscriptionState.java

1. **Loại và tầng:** Interface của tầng domain/subscription, hợp đồng hành vi cho State của Subscription.

2. **Mục đích:** Cho Context gọi một bộ thao tác thống nhất mà không cần biết đang dùng ActiveState, ExpiredState hay CancelledState.

3. **Tính năng và trách nhiệm:** Khai báo bốn thao tác trả mã trạng thái kế tiếp; không chứa field, default method hay phần thân thuật toán.

4. **Thành phần chính:** useOnce(Subscription subscription,LocalDate today), expire(Subscription subscription,LocalDate today), renew(Subscription subscription,LocalDate today) và cancel(Subscription subscription) đều trả SubscriptionStatus. Phương thức interface mặc nhiên public abstract. Không khai báo throws bắt buộc; InvalidStateTransitionException là lỗi được implementation dùng khi từ chối.

5. **Luồng hoạt động:** Subscription.getState lấy implementation từ SubscriptionStates. Các phương thức nghiệp vụ của Context gọi interface, nhận mã rồi cập nhật stateName; riêng useOnce còn giảm lượt, renew còn cập nhật quyền lợi/ngày. Nếu implementation ném lỗi, phép gán tương ứng chưa hoàn thành.

6. **Phụ thuộc:** Subscription, SubscriptionStatus, java.time.LocalDate. AbstractSubscriptionState implements interface; ActiveState/ExpiredState/CancelledState cung cấp hành vi qua kế thừa. Registry có giá trị kiểu SubscriptionState.

7. **Quy tắc nghiệp vụ và ràng buộc:** Hợp đồng này không chứa requestRenewal, releaseRenewal, restoreUse, canRenew hoặc getLabel. Cờ pending, hoàn lượt và nhãn enum được xử lý ở các lớp khác; không nói mọi thay đổi Subscription đều đi qua bốn hàm State.

8. **Design pattern và kỹ thuật OOP:** Trừu tượng là hợp đồng interface; đa hình là cùng lời gọi cho hành vi khác nhau; kế thừa ở abstract/concrete State; đóng gói dữ liệu ở Context. Interface tách quyết định chuyển trạng thái khỏi nơi lưu số lượt/ngày.

9. **Bảo mật, đồng thời, thời gian, dữ liệu:** Không bảo đảm transaction, đồng thời hay phân quyền chỉ bằng kiểu trả về. Domain nhận LocalDate do caller truyền; cancel không cần ngày. Không annotation persistence hay bean lifecycle.

10. **Test liên quan:** SubscriptionStateTest.transitionTable đi qua interface gián tiếp bằng Context để kiểm tra cả ba State và bốn thao tác. inclusiveExpiryAndLastUseAndRefund và renewalBoundaryPreservesUnusedRightsAndUsesCalendarMonths bổ sung điều kiện thời gian/lượt ngoài bảng cơ bản.

11. **Quan sát:** Kiểu trả chỉ là enum, không phải một object chứa cả ngày/lượt mới. Interface cũng không cấm implementation mutate tham số về mặt ngôn ngữ, nhưng các implementation hiện có chỉ đọc/trả mã hoặc ném lỗi. File chưa có Javadoc tiếng Việt về State.

12. **Cách giải thích với giảng viên:** “SubscriptionState là hợp đồng bốn thao tác dùng chung cho mọi trạng thái gói. Subscription gọi qua interface, Java chọn implementation phù hợp và trả mã kế tiếp. Dữ liệu lượt và ngày vẫn được cập nhật trong Context để tránh rải ở từng State.”

### src/main/java/com/petcare/domain/subscription/SubscriptionStates.java

1. **Loại và tầng:** Lớp registry final thuộc domain/subscription, ánh xạ mã enum sang đối tượng State.

2. **Mục đích:** Khôi phục hành vi từ SubscriptionStatus mà entity lưu trong database.

3. **Tính năng và trách nhiệm:** Giữ ba instance State không có dữ liệu riêng và trả instance tương ứng khi Context yêu cầu.

4. **Thành phần chính:** Constructor private. private static final Map<SubscriptionStatus,SubscriptionState> STATES = Map.of với ACTIVE→new ActiveState(), EXPIRED→new ExpiredState(), CANCELLED→new CancelledState(). public static from(SubscriptionStatus status): SubscriptionState trả STATES.get(status). Không phương thức đăng ký động hay sửa map.

5. **Luồng hoạt động:** Entity nạp stateName dạng enum; getState() gọi from(stateName), nhận đối tượng dùng chung. Các lần gọi cùng mã dùng cùng instance hiện có, không new State mỗi lần chuyển trạng thái.

6. **Phụ thuộc:** Map, SubscriptionStatus, SubscriptionState, ba lớp State cụ thể. Caller sản xuất trực tiếp là src/main/java/com/petcare/domain/Subscription.java qua getState().

7. **Quy tắc nghiệp vụ và ràng buộc:** Mọi enum hiện tại có ánh xạ. Map.of không sửa được sau khởi tạo; muốn thêm trạng thái phải bổ sung enum, implementation và registry đồng bộ. from không đưa thông báo nghiệp vụ cho đầu vào null hoặc thiếu ánh xạ.

8. **Design pattern và kỹ thuật OOP:** Registry phục vụ State, tập trung việc lựa chọn implementation. Đây không phải Spring DI và không phải ProductFactory; có thể xem là điểm tra cứu đối tượng hành vi có sẵn. Chia sẻ instance phù hợp vì các State hiện tại không giữ field biến đổi.

9. **Bảo mật, đồng thời, thời gian, dữ liệu:** Map bất biến và State không có dữ liệu riêng tránh trộn trạng thái của các khách; điều đó không thay thế khóa/giao dịch trên Subscription. Không Clock và không truy cập database. Map.of không chấp nhận null key; không mô tả from(null) như một cơ chế fallback an toàn.

10. **Test liên quan:** SubscriptionStateTest.transitionTable gián tiếp xác nhận ánh xạ hiện hành cho đủ ba mã khi tạo/hủy/dùng hết gói qua Context. Không thấy test riêng khẳng định hành vi thân thiện cho from(null) hoặc kiểm tra tự động mọi enum tương lai trong các test đã đọc.

11. **Quan sát:** Nếu mở rộng enum sau này, cần kiểm tra registry có đủ ánh xạ; mã hiện tại không có guard riêng báo thiếu State. Không tự kết luận đang thiếu ánh xạ: cả ba mã hiện có đã được khai báo. File chưa có Javadoc mô tả registry hỗ trợ State.

12. **Cách giải thích với giảng viên:** “SubscriptionStates là bảng tra từ mã trạng thái đã lưu sang đối tượng có hành vi. Ba đối tượng được dùng chung vì không giữ dữ liệu của từng gói. Khi thêm trạng thái, phải cập nhật cả enum, lớp hành vi và bảng tra này.”

### src/main/java/com/petcare/domain/subscription/SubscriptionStatus.java

1. **Loại và tầng:** Enum thuộc domain/subscription, biểu diễn mã trạng thái và nhãn tiếng Việt.

2. **Mục đích:** Giữ tập mã ổn định cho lưu trữ/truy vấn và cung cấp nhãn để DTO/giao diện hiển thị.

3. **Tính năng và trách nhiệm:** Khai báo ACTIVE, EXPIRED, CANCELLED; không xử lý quyền chuyển trạng thái hoặc tính số lượt.

4. **Thành phần chính:** Ba hằng: ACTIVE("Đang hoạt động"), EXPIRED("Đã hết hạn / hết lượt"), CANCELLED("Đã hủy"). private final String label; constructor SubscriptionStatus(String label) gán field. public getLabel(): String trả nhãn. Java cung cấp name(), values(), valueOf(String) cho enum; không có phương thức phân tích nhãn tiếng Việt viết riêng.

5. **Luồng hoạt động:** Subscription lưu stateName với @Enumerated(EnumType.STRING), tức tên mã ACTIVE/EXPIRED/CANCELLED. Registry dùng mã làm khóa; State trả mã mới. SubscriptionView chọn trạng thái hiệu lực rồi getLabel để hiển thị trong template; nhãn có thể phản ánh quá hạn dù entity chưa được scheduler đổi mã.

6. **Phụ thuộc:** Enum chỉ dùng String, không phụ thuộc service/repository. Caller: Subscription, các State trực tiếp trả mã, SubscriptionStates; src/main/java/com/petcare/dto/SubscriptionView.java, service/SubscriptionService.java, repository/SubscriptionRepository.java dùng mã/nhãn trong xử lý hoặc truy vấn. CancelledState không cần trực tiếp tham chiếu enum vì kế thừa mọi hành vi.

7. **Quy tắc nghiệp vụ và ràng buộc:** EXPIRED gộp hai nguyên nhân hết lượt và hết thời gian; không có PENDING_RENEWAL. Chờ gia hạn là boolean trên Subscription. Đổi nhãn không đồng nghĩa đổi mã lưu; đổi tên enum cần đánh giá dữ liệu và truy vấn hiện có.

8. **Design pattern và kỹ thuật OOP:** Enum đóng tập giá trị; label final đóng gói dữ liệu hiển thị. State pattern nằm ở các class/interface riêng, không phải một switch trong enum.

9. **Bảo mật, đồng thời, thời gian, dữ liệu:** Không Clock, khóa hoặc kiểm tra quyền. Tên mã lưu STRING có length=20 ở Subscription; nhãn tiếng Việt không phải giá trị stateName lưu trong cột đó. Kiểm tra Unicode cần phân biệt mã trạng thái ASCII với tên gói/dịch vụ/khách thực sự lưu tiếng Việt trong database.

10. **Test liên quan:** SubscriptionStateTest.transitionTable khẳng định các mã kết quả. SubscriptionIntegrationTest.schedulerWithFixedClockIncludesBoundaryAndZeroUses, ownerChecksCsrfAndVietnameseRendering và SubscriptionDemoTest.stableKeysPreserveVietnameseAndDoNotResetUsedOrCancelledPackages đối chiếu sử dụng mã/nhãn qua luồng tích hợp và demo.

11. **Quan sát:** Nhãn EXPIRED cố ý ghi cả “hết hạn / hết lượt”, không đủ để suy ra nguyên nhân nếu chỉ đọc chuỗi hiển thị; cần xem ngày và remainingUses. Danh sách enum hiện tại khớp đủ ba entry trong registry.

12. **Cách giải thích với giảng viên:** “SubscriptionStatus là mã dữ liệu, còn các State class là hành vi. Enum cung cấp nhãn tiếng Việt cho giao diện và lưu tên mã ổn định trong database. Cờ chờ gia hạn không thêm một mã thứ tư mà được quản lý riêng trên Subscription.”

## Luồng xuyên tầng cần nhớ khi trình bày

1. Khách đặt đơn chứa gói: dòng đơn chốt quyền lợi; chưa cấp Subscription. Tổng tiền và giảm giá nằm ở Order, không ở State.
2. Hoàn tất đơn phát sự kiện đồng bộ. SubscriptionEventListener có thứ tự -10, gọi grantOrder trong transaction bắt buộc có sẵn. Service khóa đơn, kiểm tra receipt/key cũ rồi cấp từng đơn vị hoặc gia hạn gói hiện có; ghi Grant sau cả lô.
3. Đặt lịch tìm gói theo endDate rồi id; phải dùng được ở ngày hiện tại và ngày hẹn, có dịch vụ tương ứng, đồng thời ownedPet==null theo bộ lọc hiện tại. Preview chỉ đọc, POST kiểm tra lại dưới khóa; preview miễn phí không giữ chỗ một lượt.
4. Khi sử dụng gói, giá lịch về 0 và trừ một lượt. Hủy lịch hoàn đúng một lần nhờ trạng thái lịch/cờ refunded và khóa ở service; State của gói không tự cung cấp tính idempotent.
5. Gia hạn tạo một Order có liên kết renewalSubscription và bật pending; thanh toán/hoàn tất mới áp quyền lợi. Hủy đơn giải phóng pending. Không mô tả thao tác bấm gia hạn như lập tức kéo dài gói.
6. Scheduler dùng Clock inject, chọn gói đến hạn rồi gọi expireIfDue từng gói. DTO có thể tính nhãn hết hạn khi đọc, nên nhãn trang và mã lưu có thể khác trước khi scheduler chạy.

## Quan sát mới và các điểm cần xác minh

| Điểm | Căn cứ và giới hạn kết luận |
| --- | --- |
| Một đơn vị sản phẩm → một Subscription ở luồng mua mới | Vòng lặp unit trong grantOrder; test multipleUnitsReceiveSeparateSubscriptionsAndDistinctPackagesAreRejected. API domain vẫn nhận quantity>1, dữ liệu key ORDER:id cũ được giữ nguyên, không tự chia lại. |
| Receipt theo cả đơn, không phải danh sách gói | SubscriptionGrant dùng @MapsId từ Order, trỏ firstGranted; sourceKey từng đơn vị cùng transaction bảo vệ cấp cả lô. Các test event đồng thời và rollback kiểm tra luồng này. |
| Gia hạn thay dịch vụ, có thể giữ lượt | Khi chưa quá endDate, remainingUses giữ phần chưa dùng, nhưng coveredServices bị clear rồi lấy snapshot mới; test renewalReplacesOldServicesWithSnapshotForExpiredAndActivePackages xác nhận cả hai trường hợp quá/chưa quá hạn. |
| Pending khác State | requestRenewal giữ chỗ; ActiveState.renew chấp nhận pending sau hoàn lượt; canRenew không kiểm tra pending nhưng DTO và requestRenewal có kiểm tra. |
| Hoàn lượt ngoài interface State | CANCELLED vẫn có thể tăng lượt, không hoạt động lại; EXPIRED chỉ trở về ACTIVE nếu chưa qua ngày cuối. Test refundNeverRevivesCancelledOrTimeExpiredPackage xác nhận giới hạn này. |
| Quy tắc coverage tối thiểu | PackageCoverage dùng anyMatch, không allMatch. Cấu hình danh mục kiểm tra từng dịch vụ ở MonthlyCarePackage/AppointmentServices là tầng kiểm tra khác. |
| Javadoc của phần State | Interface, abstract class, concrete State và registry trong nhóm chưa có Javadoc tiếng Việt giải thích pattern theo AGENTS.md. Chỉ ghi nhận, không sửa mã nguồn. |
| [CẦN XÁC MINH] Dịch vụ snapshot bị ẩn trước hoàn tất | Record được dựng lại và kiểm tra active hiện tại. Cần test riêng biến thể dịch vụ hợp lệ cuối cùng bị ẩn sau checkout; không đồng nhất với test thay danh sách dịch vụ của sản phẩm. |
| [CẦN XÁC MINH] Tràn số/ngày ở API domain | multiplyExact/addExact và LocalDate có thể ném lỗi; renew có các phép gán trước bước tính tiếp theo. Cần kiểm chứng trạng thái object khi caller dùng ngoài transaction và các ca biên tương ứng; không khẳng định luồng production đã lỗi. |
| [CẦN XÁC MINH] Schema và khóa trên SQL Server thật | Annotation/source và các test đã đọc chưa thay thế kiểm chứng schema production: unique source_key, PK/FK Grant, check số lượt, version, kiểu nvarchar và hành vi khóa. Phiên này không kết nối database hay chạy test. |

## Test đã đối chiếu và cách tự kiểm chứng

Các tên test trong từng mục là chứng cứ từ mã kiểm thử, không phải tuyên bố test đang xanh trong phiên này. Đã đọc SubscriptionStateTest, SubscriptionIntegrationTest, SubscriptionDemoTest và PackageCoverageValidationTest để đối chiếu nhóm. PackageCoverageValidationTest kiểm tra cả validation form/service; không phải mọi kết quả của nó đều đi qua helper PackageCoverage trực tiếp.

Các bước dưới đây dành cho người dùng tự kiểm tra sau, không được thực thi trong công việc viết tài liệu này:

1. Trên database demo riêng, cấu hình kết nối bằng biến môi trường theo README; không ghi giá trị kết nối/mật khẩu vào tài liệu. Lệnh profile demo được README hướng dẫn: `mvn spring-boot:run '-Dspring-boot.run.profiles=demo'`. Nếu tự chạy, dùng dữ liệu thử vì demo có seed.
2. Kiểm tra schema SQL Server: subscriptions có unique source_key, check remaining_uses trong [0,total_uses], version; subscription_grants có khóa dùng chung từ Order và các FK đúng. Kiểm tra các cột chuỗi dùng nvarchar theo cấu hình dự án và dữ liệu tên khách/gói/dịch vụ tiếng Việt còn nguyên dấu.
3. Mua hai đơn vị cùng gói, hoàn tất đơn: đối chiếu hai Subscription với sourceKey riêng và một receipt. Kiểm tra bằng công cụ kiểm thử phù hợp việc xử lý lại/cạnh tranh không cấp thêm; chỉ kiểm tra trên dữ liệu thử, không phát lại sự kiện vào đơn thật.
4. Dùng lượt cuối cho lịch trong thời hạn: gói về EXPIRED, lịch giá 0. Hủy lịch một lần được hoàn một lượt; yêu cầu hủy lặp không làm tăng thêm. Hủy gói rồi hủy lịch cũ phải giữ gói CANCELLED.
5. Đối chiếu biên ngày bằng Clock kiểm thử hoặc cơ chế thử đã có, không sửa đồng hồ hệ thống: ngày cuối còn hiệu lực, ngày kế tiếp hết hạn; endDate-8 chưa được gia hạn ACTIVE, endDate-7 được. healthClock giả lập cho sức khỏe không đại diện Clock của gói.
6. Gia hạn: tạo đơn chỉ bật pending; lần yêu cầu thứ hai bị chặn; hủy đơn giải phóng pending. Hoàn tất đơn mới đổi lượt/ngày; kiểm tra trường hợp chưa qua hạn giữ lượt cũ nhưng thay dịch vụ và trường hợp quá hạn bỏ lượt cũ.
7. Kiểm tra CUSTOMER chỉ xem/hủy/gia hạn gói của mình; ADMIN xem danh sách quản trị; STAFF không có quyền trang này. POST phải có CSRF. Kiểm tra preview không làm đổi version/lượt và POST kiểm tra lại khi lượt cuối đã bị lịch khác sử dụng.
8. Chạy lại demo trên dữ liệu thử: các sourceKey ổn định không tạo trùng hoặc đặt lại gói đã dùng/hủy; tên tiếng Việt và nhãn trạng thái hiển thị đúng. Giá đơn/lịch phải qua MoneyFormatter; bản thân Subscription không lưu giá tiền.

## Đường dẫn đối chiếu chính

Các đường dẫn sau thuộc mã nguồn đã đọc để giải thích nhóm; không tự tick chúng trong INDEX nếu chưa có phần tài liệu riêng:

- `src/main/java/com/petcare/service/SubscriptionService.java`, `src/main/java/com/petcare/service/AppointmentService.java`.
- `src/main/java/com/petcare/repository/SubscriptionRepository.java`, `src/main/java/com/petcare/repository/SubscriptionGrantRepository.java`.
- `src/main/java/com/petcare/domain/OrderItem.java`, `src/main/java/com/petcare/domain/Order.java`, `src/main/java/com/petcare/domain/Appointment.java`.
- `src/main/java/com/petcare/domain/purchase/PackagePurchasePolicy.java`, `src/main/java/com/petcare/domain/appointment/AppointmentServices.java`.
- `src/main/java/com/petcare/dto/SubscriptionView.java`, `src/main/java/com/petcare/dto/ProductView.java`.
- `src/main/java/com/petcare/config/SubscriptionDemoSeeder.java`, `src/main/java/com/petcare/controller/SubscriptionController.java`.
- `src/main/java/com/petcare/event/SubscriptionEventListener.java`, `src/main/java/com/petcare/scheduler/SubscriptionScheduler.java`.
- `src/main/resources/templates/subscriptions/list.html`.
- `src/test/java/com/petcare/SubscriptionStateTest.java`, `src/test/java/com/petcare/SubscriptionIntegrationTest.java`, `src/test/java/com/petcare/SubscriptionDemoTest.java`, `src/test/java/com/petcare/PackageCoverageValidationTest.java`.

## Điểm dừng của nhóm

Đã giải thích 11/11 file gói chăm sóc, mỗi file đủ 12 mục; INDEX cập nhật sau từng file. Tổng dự án 88/457 file đã xong, còn 369; domain 88/95, còn 7. Nhóm tiếp theo là 7 file tài khoản/quiz trong `01-domain-07-tai-khoan-quiz.md`. Chưa đến bước hoàn thiện tài liệu tổng quan, luồng nghiệp vụ tổng hợp, câu hỏi giảng viên và COVERAGE.
