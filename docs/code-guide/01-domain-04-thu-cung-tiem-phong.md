# 01 — Domain: hồ sơ thú cưng và tiêm phòng

Nhóm này giải thích 14 file: HealthRecord, OwnedPet, PetHealthValidation, VaccinationRecord và 10 file trong domain/vaccination. Đọc tiếp sau [nhóm lịch hẹn](01-domain-03-lich-hen.md); tiến độ toàn bộ ở [INDEX.md](INDEX.md). Những service, repository, DTO, controller, cấu hình, template và test được tra cứu bên dưới chỉ làm bằng chứng cho luồng gọi, chưa được đánh dấu là đã có phần giải thích riêng.

Đã đọc toàn bộ 14 file nguồn. Không chạy ứng dụng, Maven, test, seed hoặc công cụ sinh tài liệu; tên test và kết quả mong đợi trong bài là nội dung có trong source, không phải kết quả chạy mới. Lịch vaccine theo loài trong dự án được ghi rõ là dữ liệu mẫu, không phải tư vấn thú y.

## Thuật ngữ dùng trong nhóm

| Thuật ngữ | Ý nghĩa trong mã nguồn |
| --- | --- |
| Entity, JPA, Hibernate | Entity là đối tượng ánh xạ tới bảng; JPA mô tả quan hệ/cột, Hibernate thực hiện tải và lưu dữ liệu. |
| Controller, service, repository, DTO | Controller nhận request/chọn trang; service điều phối nghiệp vụ; repository truy cập dữ liệu; DTO mang dữ liệu ra/vào các tầng. |
| Bean và inject Clock | Bean là đối tượng Spring quản lý; inject là truyền đối tượng cộng tác vào constructor. Clock cung cấp thời gian thay được trong test; healthClock dành cho sức khỏe, tách khỏi đồng hồ lịch hẹn trong demo. |
| LAZY và persistence context | Quan hệ LAZY có thể được tải muộn; persistence context là tập entity Hibernate đang quản lý. Getter quan hệ không bảo đảm luôn đọc được ngoài giao dịch. |
| State và Context | State trả quyết định theo trạng thái; Context là VaccinationRecord, áp dụng ngày/trạng thái và ghi nhận sự kiện. |
| Factory, registry | Factory tạo bảng ánh xạ mã trạng thái tới lớp State; registry là bảng tra cứu. Không phải mọi lớp có chữ Template đều là Template Method pattern. |
| Enum và lớp trừu tượng | Enum giới hạn mã trạng thái; lớp trừu tượng gom hành vi chung, để lớp con bổ sung phần khác biệt. |
| @Transactional, commit, rollback, flush | Giao dịch gom thay đổi; commit xác nhận lưu, rollback hoàn tác ghi database, flush đồng bộ thay đổi nhưng chưa đồng nghĩa commit. |
| @Version, khóa lạc quan/bi quan | Version phát hiện cập nhật từ bản cũ; PESSIMISTIC_WRITE khóa bản ghi khi cần phối hợp thao tác tranh chấp. |
| Aggregate root, domain event, Observer | Aggregate root là đối tượng chủ có thể ghi nhận sự kiện nghiệp vụ. AbstractAggregateRoot giúp xếp sự kiện vào hàng đợi; Spring Data phát khi gọi save/saveAll phù hợp, listener nhận theo kiểu Observer. |
| Idempotent | Lặp lại không nhân đôi tác dụng. checkTime không đổi mã trả false; complete lặp bị từ chối. Chống trùng mũi kế tiếp còn cần service và khóa. |
| Snapshot | Dữ liệu chốt tại lúc tạo; OwnedPet.fromCompletedOrder sao chép thông tin Pet thành hồ sơ riêng. Event chốt ngày hẹn/tên vaccine lúc chuyển, không phải lúc listener đọc. |
| CSRF, MockMvc | CSRF token bảo vệ request thay đổi dữ liệu; MockMvc mô phỏng request qua Spring MVC trong test. |
| BigDecimal, precision, scale | Số thập phân chính xác; precision là tổng chữ số, scale là số chữ số phần lẻ. Trong HealthRecord đây là cân nặng, không phải tiền. |
| Optional, collection không sửa cấu trúc | Optional biểu thị có/không có kết quả; List.copyOf trả danh sách không thêm/bớt được, nhưng các entity bên trong vẫn có phương thức nghiệp vụ. |

## Bản đồ trạng thái và thao tác

Gọi d là số ngày từ today tới scheduledDate, N là dueSoonDays; cấu hình hiện có N=7.

| State | Nhãn | checkTime | complete / reschedule | Báo đổi trạng thái khi đi vào |
| --- | --- | --- | --- | --- |
| SCHEDULED | Đã lên lịch | d<0 → OVERDUE; 0≤d≤N → DUE_SOON; d>N giữ nguyên | Có / Có | Không |
| DUE_SOON | Sắp đến hạn | Qua ngày hẹn → OVERDUE; còn lại giữ nguyên | Có / Có | Có |
| OVERDUE | Quá hạn | Giữ nguyên | Có / Có | Có |
| COMPLETED | Đã tiêm | Giữ nguyên | Không / Không | Không |

```mermaid
stateDiagram-v2
    [*] --> SCHEDULED
    SCHEDULED --> DUE_SOON: checkTime trong nguong
    SCHEDULED --> OVERDUE: checkTime qua ngay hen
    DUE_SOON --> OVERDUE: checkTime qua ngay hen
    SCHEDULED --> COMPLETED: complete
    DUE_SOON --> COMPLETED: complete
    OVERDUE --> COMPLETED: complete
    COMPLETED --> [*]
```

Sơ đồ trên chỉ biểu diễn checkTime và complete. Khi schedule tạo mới, mã bắt đầu là SCHEDULED rồi được phân loại ngay nên giá trị trả ra có thể đã là DUE_SOON/OVERDUE. Đổi lịch từ bất kỳ State chưa hoàn tất đều kiểm tra ngày mới, lấy SCHEDULED làm điểm tính lại, rồi áp dụng trực tiếp kết quả cuối:

```mermaid
flowchart LR
    A["State chua hoan tat"] --> B["reschedule: kiem tra ngay moi"]
    B --> C["Phan loai ngay moi bang ScheduledState"]
    C --> D["SCHEDULED neu d > N"]
    C --> E["DUE_SOON neu 0 <= d <= N"]
    C --> F["OVERDUE neu d < 0"]
```

Không lưu hoặc phát sự kiện cho một trạng thái SCHEDULED trung gian khi đổi lịch. Chỉ khi mã cuối khác mã cũ và State đích yêu cầu thông báo thì entity mới đăng ký event. Domain cho phân loại cả ngày mới trong quá khứ sau ngày sinh; VaccinationService chặn ngày dời lịch trước today trên đường thao tác của người dùng.

Tên bảng/cột tường minh bên dưới lấy từ annotation; tên thuộc tính Java không được coi là tên cột SQL nếu source chưa chỉ định. @Getter sinh getter đúng kiểu cho trường, không sinh setter. Mọi ngày minh họa là dữ liệu code/test, không phải khuyến nghị lịch tiêm ngoài phần mềm.

### src/main/java/com/petcare/domain/HealthRecord.java

- **Loại và tầng**: Entity domain ánh xạ bảng health_records, lưu một lần ghi nhận sức khỏe của OwnedPet.

- **Mục đích**: Giữ ngày khám, loại hồ sơ, mô tả, cân nặng và tên bác sĩ. Tách lịch sử khám khỏi lịch tiêm và khỏi thông tin Pet bán trong danh mục.

- **Tính năng và trách nhiệm**: Gắn đúng hồ sơ thú, kiểm tra ngày không trước ngày sinh, chuẩn hóa chuỗi, kiểm tra cân nặng phù hợp cột. Chỉ có đường tạo và getter; không có phương thức sửa/xóa lịch sử trong file.

- **Thành phần chính**:
  - Long id: khóa chính IDENTITY. OwnedPet ownedPet: ManyToOne LAZY, optional=false, cột owned_pet_id không null. LocalDate date: cột record_date không null. Index idx_health_pet_date trên owned_pet_id,record_date.
  - String type: không null, length=100; String description: không null, length=2000; String vetName: length=100, có thể null ở database. BigDecimal weight: precision=7, scale=2, tùy chọn.
  - @NoArgsConstructor(PROTECTED) phục vụ JPA; @Getter sinh getId/getOwnedPet/getDate/getType/getDescription/getWeight/getVetName. Không có @Version hoặc cascade quan hệ.
  - public HealthRecord(OwnedPet ownedPet,LocalDate date,String type,String description,BigDecimal weight,String vetName): requireNonNull thú, sai ném NullPointerException; date null/trước birthDate ném IllegalArgumentException. type/description dùng required, vetName dùng optional của PetHealthValidation.
  - Nếu weight khác null, constructor setScale(2,UNNECESSARY), đổi ArithmeticException thành IllegalArgumentException nếu phải làm tròn; sau đó từ chối <=0 hoặc precision>7. Các lỗi thông báo tiếng Việt; constructor không lưu database.

- **Luồng hoạt động**: StaffPetHealthController nhận form; PetHealthService.addHealthRecord kiểm tra STAFF/ADMIN, khóa OwnedPet và từ chối ngày tương lai, rồi new HealthRecord và health.save. Constructor kiểm tra thêm biên ngày sinh/chữ/cân nặng. Khi xem chi tiết, service lấy lịch sử theo date giảm dần rồi id giảm dần, HealthRecordView.from chuyển getter ra template health/detail. Ví dụ test lưu 4.25 kg, loại “ Khám định kỳ ” thành “Khám định kỳ”, tên “ Bác sĩ A ” thành “Bác sĩ A”.

- **Phụ thuộc**: OwnedPet, PetHealthValidation, JPA/Lombok, BigDecimal/RoundingMode, LocalDate/Objects. Caller tạo trực tiếp: src/main/java/com/petcare/service/PetHealthService.java và config/PetHealthDemoSeeder.java; repository/HealthRecordRepository.java lưu/đọc; dto/HealthRecordView.java chiếu dữ liệu. Các path rút gọn lấy gốc src/main/java/com/petcare/. Test tạo trực tiếp có PetHealthDomainTest, PetHealthPersistenceTest.

- **Quy tắc nghiệp vụ và ràng buộc**: Ngày khám phải từ ngày sinh; ngày sinh được coi là hợp lệ. Không có today/Clock trong constructor nên tự nó không cấm ngày tương lai. Loại/mô tả bắt buộc; cân nặng được bỏ trống hoặc >0 và tối đa 99999.99 kg sau chuẩn hóa scale. Vượt hai chữ số lẻ cần làm tròn bị từ chối, không tự làm tròn dữ liệu.

- **Design pattern và kỹ thuật OOP**: Đóng gói trường private và khởi tạo có kiểm tra, tái sử dụng validation qua helper. Đây không phải State hoặc Strategy; bản ghi khám không có trạng thái riêng.

- **Bảo mật, đồng thời, thời gian, dữ liệu**: Entity không xác thực người nhập; service kiểm tra vai trò. Luồng thêm khóa OwnedPet trong giao dịch; HealthRecord không có version riêng vì API entity hiện chỉ tạo, nhưng không đồng nghĩa mọi cách sửa database đều bất biến. Service lấy today từ healthClock; template dùng th:text để hiển thị mô tả. Chuỗi dựa cấu hình nationalized của Hibernate, cần xác nhận nvarchar trên SQL Server thật. weight là kg nên không qua MoneyFormatter.

- **Test liên quan**: PetHealthDomainTest.healthRecordPreservesDetailsAndRejectsInvalidWeightOrDate kiểm tra strip, null weight, 0/-1/1.234/100000, trước ngày sinh và loại rỗng. PetHealthPersistenceTest.registrationAutomaticallyPersistsTemplateAndHealthRecords lưu rồi tải lại quan hệ/ngày/cân nặng/bác sĩ. PetHealthWebTest.staffAndAdminCanAddHistoryWithDateValidationAndCustomerCannot kiểm tra ngày tương lai/trước sinh, quyền STAFF/ADMIN, chặn CUSTOMER và escape chuỗi chứa thẻ script.

- **Quan sát**: type và vetName là chuỗi tự do, không phải enum loại khám hoặc quan hệ tới tài khoản bác sĩ. File không liên kết Appointment; hoàn tất lịch hẹn không tự tạo HealthRecord qua constructor này. Không có kiểm tra ngày tương lai tại domain là sự phân chia trách nhiệm đã thấy, không nên mô tả constructor có quy tắc đó.

- **Cách giải thích với giảng viên**: “HealthRecord lưu từng lần ghi nhận sức khỏe của thú sở hữu. Constructor bảo vệ dữ liệu cơ bản, còn service kiểm tra nhân viên và ngày hiện tại. Lịch sử khám và lịch tiêm là hai loại bản ghi khác nhau.”

### src/main/java/com/petcare/domain/OwnedPet.java

- **Loại và tầng**: Entity domain trong bảng owned_pets, hồ sơ thú thuộc một CUSTOMER.

- **Mục đích**: Giữ thông tin thú đã được chủ đăng ký để quản lý sức khỏe. Hồ sơ độc lập với Pet là sản phẩm bán, không có khóa ngoại tới Product/Order trong file.

- **Tính năng và trách nhiệm**: Tạo hồ sơ từ dữ liệu nhập hoặc thông tin Pet của đơn đã hoàn tất; kiểm tra chủ/ngày sinh/chuỗi; chỉ cập nhật nhóm trường mô tả; gán seedKey một lần; cung cấp version chống ghi đè.

- **Thành phần chính**:
  - Long id: IDENTITY; long version: @Version, không null, columnDefinition bigint default 0. User owner: ManyToOne LAZY, optional=false, owner_id không null. Index idx_owned_pet_owner trên owner_id.
  - String name: không null, length=100; Species species: EnumType.STRING, không null, length=20; LocalDate birthDate: không null. String breed length=100, gender length=30, note length=2000; không bắt buộc ở database.
  - String seedKey: cột seed_key length=80, không unique hoặc updatable=false tường minh. @Getter đọc các trường; constructor JPA protected, không có setter sinh tự động.
  - assignSeedKey(String seedKey): void từ chối nếu đã có key bằng IllegalStateException, sau đó required/strip/tối đa 80. Không kiểm tra id, nên dùng được cho hồ sơ cũ đã lưu nhưng chưa có key.
  - updateDetails(String name,String breed,String gender,String note): void chuẩn hóa/gán lần lượt name bắt buộc tối đa 100, breed 100, gender 30, note 2000 tùy chọn. Không nhận owner, species, birthDate, version hoặc seedKey.
  - static create(User owner,String name,Species species,String breed,LocalDate birthDate,String gender,String note,LocalDate today): OwnedPet đòi chủ CUSTOMER; owner sai/null ném IllegalArgumentException. today/species null ném NullPointerException qua requireNonNull. birthDate null/tương lai ném IllegalArgumentException; chuỗi qua PetHealthValidation, trả entity chưa lưu.
  - static fromCompletedOrder(Order order,Pet pet,LocalDate birthDate,LocalDate today): OwnedPet đòi order khác null và COMPLETED, pet khác null, có dòng hàng cùng instance Pet hoặc cùng id Pet khác null. Sai ném IllegalArgumentException; hợp lệ gọi create với customer của đơn, tên/loài/giống/giới tính/healthNote hiện tại của Pet và ngày sinh caller cung cấp.

- **Luồng hoạt động**: PetHealthService.create lấy chủ từ phiên đăng nhập, tạo OwnedPet, gọi OwnedPetService.register. register kiểm tra quyền, chỉ nhận id null, lưu pet rồi sinh/lưu lịch mẫu trong cùng giao dịch. Khi sửa, PetHealthService khóa pet, so version của form và bảo đảm loài/ngày sinh không đổi rồi gọi updateDetails. Seeder dùng assignSeedKey cho mẫu mới hoặc nâng cấp mẫu cũ đã nhận diện; các repository/DTO đọc pet để hiển thị tên/chủ và liên kết lịch khám/tiêm.

- **Phụ thuộc**: User/Role, Species, Order/OrderStatus, Pet, PetHealthValidation, JPA/Lombok, LocalDate/Objects. Nơi dùng trực tiếp: src/main/java/com/petcare/service/PetHealthService.java, service/OwnedPetService.java, service/VaccinationService.java, config/PetHealthDemoSeeder.java, repository/OwnedPetRepository.java, dto/OwnedPetView.java, domain/HealthRecord.java, domain/VaccinationRecord.java, domain/Subscription.java, domain/vaccination/VaccinationScheduleTemplate.java. fromCompletedOrder chỉ thấy lời gọi ở src/test/java/com/petcare/PetHealthDomainTest.java khi tìm trong src/main và src/test; chưa có caller sản xuất. Path rút gọn lấy gốc src/main/java/com/petcare/.

- **Quy tắc nghiệp vụ và ràng buộc**: Chủ bắt buộc CUSTOMER; sinh hôm nay được chấp nhận, sinh sau today bị chặn. updateDetails không cho đổi loài/ngày sinh vì lịch tiêm đã được tạo từ chúng; service còn từ chối request cố thay hai trường. fromCompletedOrder kiểm tra thú thuộc đơn hoàn tất nhưng không có cơ chế chống tạo nhiều hồ sơ từ cùng một dòng hàng trong chính phương thức.

- **Design pattern và kỹ thuật OOP**: Đóng gói bằng private/getter/phương thức cập nhật có chọn lọc; phương thức tạo tĩnh bảo vệ điều kiện khởi tạo. OwnedPet không kế thừa Pet và không chia sẻ vòng đời bán hàng; việc sao chép dữ liệu giúp hồ sơ không đổi theo chỉnh sửa tên danh mục sau đó.

- **Bảo mật, đồng thời, thời gian, dữ liệu**: Kiểm tra owner.role không thay quyền người đăng nhập; service dùng CommerceAccess. version và khóa bảo vệ sửa form cũ; form không có ownerId/seedKey/stateName để gán trực tiếp. Entity nhận today thay vì gọi now, service dùng healthClock. Seeder khóa User chủ và kiểm tra ownerId+seedKey để tránh tạo trùng trong luồng seed; annotation entity chưa đặt unique cho cặp này.

- **Test liên quan**: PetHealthDomainTest.ownedPetRequiresCustomerAndValidBirthDate, staffAndAdminCannotBeCustomerPetOwners, completedPurchaseCanCreateIndependentPetWithoutChangingCatalogOrOrder. PetHealthPersistenceTest.registrationRequiresAuthentication, customerCannotRegisterAnotherCustomersPet, registrationRollsBackWhenSavingVaccinationsFailsWithoutOuterTransaction. PetHealthWebTest.createEditAndViewJourneyKeepsTemplateAndRejectsStaleForm và ownershipIsCheckedForReadEditAndReschedule kiểm tra quyền, version, giữ nguyên ID lịch tiêm khi sửa hồ sơ. PetHealthDemoTest.renamingSeededPetsDoesNotDuplicateAnyHealthData và upgradesRenamedLegacyDemoPetsWithoutCreatingNewRecords kiểm tra key ổn định sau đổi tên/nâng cấp.

- **Quan sát**: [CẦN XÁC MINH] fromCompletedOrder có test nhưng chưa được nối vào luồng hoàn tất đơn; không được mô tả là mua Pet tự sinh hồ sơ. Phương thức này sao chép từ Pet hiện tại, không phải snapshot OrderItem tại lúc mua, và caller tự cung cấp ngày sinh. updateDetails gán từng trường sau từng lần kiểm tra; nếu trường sau lỗi, đối tượng Java gọi trực tiếp có thể đã đổi trường trước. Luồng service có transaction rollback khi lỗi, nhưng điều đó không làm mọi lời gọi Java thành thao tác bất biến hoàn toàn.

- **Cách giải thích với giảng viên**: “OwnedPet là hồ sơ của thú thuộc khách hàng, khác Pet trong danh mục bán. Nó giữ ngày sinh để sinh lịch mẫu và chỉ cho sửa nhóm thông tin mô tả. Đường tạo từ đơn hoàn tất đã có ở domain và test, nhưng hiện chưa được service mua hàng gọi tự động.”

### src/main/java/com/petcare/domain/PetHealthValidation.java

- **Loại và tầng**: Lớp tiện ích final ở domain, có quyền truy cập package; chỉ các lớp cùng com.petcare.domain gọi trực tiếp.

- **Mục đích**: Dùng chung cách kiểm tra chuỗi bắt buộc/tùy chọn và bỏ khoảng trắng ngoài cùng. Giữ thông báo nhất quán cho hồ sơ thú, khám và lịch tiêm.

- **Tính năng và trách nhiệm**: Từ chối chuỗi bắt buộc null/trắng; chuẩn hóa chuỗi tùy chọn null thành rỗng; kiểm tra độ dài sau strip; thêm tên trường vào thông báo lỗi.

- **Thành phần chính**: Constructor private, không trường. static required(String value,int max,String label): String có quyền package, ném IllegalArgumentException nếu null/isBlank, còn lại gọi optional. static optional(String value,int max,String label): String trả "" nếu null; dùng value.strip, kiểm tra result.length()>max rồi trả result. Sai độ dài báo nhãn và giới hạn; không dùng Bean Validation hoặc cột database.

- **Luồng hoạt động**: OwnedPet.create/updateDetails/assignSeedKey gọi helper; HealthRecord constructor gọi cho type/description/vetName; VaccinationRecord.schedule gọi cho vaccineName/note. Ví dụ tên bác sĩ có khoảng trắng ngoài cùng được cắt trước khi kiểm tra giới hạn 100; note null trở thành chuỗi rỗng.

- **Phụ thuộc**: Chỉ String/IllegalArgumentException của Java. Tìm kiếm caller trực tiếp thấy đúng ba file: src/main/java/com/petcare/domain/OwnedPet.java, HealthRecord.java, VaccinationRecord.java trong cùng thư mục. DTO có annotation validation riêng, không gọi helper package này.

- **Quy tắc nghiệp vụ và ràng buộc**: max/label do caller truyền; helper không tự cố định giới hạn cho mọi trường. required kiểm tra trắng trước rồi mới chuẩn hóa; optional chấp nhận trắng và trả rỗng. Độ dài tính bằng String.length sau strip, không phải số ký tự hiển thị theo mọi quy tắc Unicode.

- **Design pattern và kỹ thuật OOP**: Đóng gói ở phạm vi package, tái sử dụng để tránh lặp validation. Đây không phải một State/Strategy/Factory; không tạo các entity.

- **Bảo mật, đồng thời, thời gian, dữ liệu**: Không giao dịch, Clock, quyền, hoặc trạng thái mutable. strip không lọc HTML và không thay escape ở template. Kiểm tra chuỗi Java không tự quyết định kiểu nvarchar của database.

- **Test liên quan**: PetHealthDomainTest.healthRecordPreservesDetailsAndRejectsInvalidWeightOrDate kiểm tra cắt khoảng trắng và type rỗng; ownedPetRequiresCustomerAndValidBirthDate kiểm tra name trắng. Các test web còn kiểm tra ràng buộc form và escape, là lớp bảo vệ khác. Chưa thấy test trực tiếp mang tên PetHealthValidationTest trong danh sách test đã tìm.

- **Quan sát**: Form @Size thường kiểm tra chuỗi đầu vào trước khi domain strip, nên một request có quá nhiều khoảng trắng có thể bị form từ chối dù chuỗi sau strip ngắn. Helper không kiểm tra max/label có hợp lý hay không; các caller hiện truyền hằng số/nhãn nội bộ. [CẦN XÁC MINH] Các test đã đọc chưa kiểm tra riêng mọi biên độ dài sau strip của từng trường.

- **Cách giải thích với giảng viên**: “Helper gom hai cách xử lý chuỗi của domain: bắt buộc và tùy chọn. Nó chuẩn hóa trước khi giới hạn độ dài, còn form kiểm tra đầu vào tại web. Escape HTML và lưu Unicode là trách nhiệm khác, không phải tác dụng của strip.”

### src/main/java/com/petcare/domain/VaccinationRecord.java

- **Loại và tầng**: Entity domain ánh xạ vaccination_records, Context của State; kế thừa AbstractAggregateRoot<VaccinationRecord> của Spring Data để đăng ký domain event.

- **Mục đích**: Giữ một mũi vaccine đã lên lịch/thực hiện, áp dụng chuyển trạng thái có kiểm soát và tạo dữ liệu mũi nhắc kế tiếp khi phù hợp.

- **Tính năng và trách nhiệm**: Tạo lịch thường hoặc mũi hằng năm; phân loại theo thời gian; đổi ngày hẹn; xác nhận ngày đã tiêm; ngăn sửa lịch đã hoàn tất; ghi nhận sự kiện khi vào DUE_SOON/OVERDUE; đề xuất mũi nhắc kế tiếp. Không tự phân quyền, khóa, lưu hoặc kiểm tra mũi kế tiếp đã tồn tại trong database.

- **Thành phần chính**:
  - Long id: IDENTITY; long version: @Version. OwnedPet ownedPet: ManyToOne LAZY, optional=false, cột owned_pet_id không null. Index idx_vaccination_state trên state_name và idx_vaccination_pet trên owned_pet_id.
  - String vaccineName: không null, length=100; String note: length=2000. LocalDate scheduledDate không null; LocalDate administeredDate tùy chọn. Integer annualDoseYear có updatable=false, cho null; đây là số thứ tự năm tính từ mốc sinh+12 tuần, không phải năm dương lịch.
  - VaccinationStatus stateName=SCHEDULED: EnumType.STRING, không null, length=20. Không đặt tên cột tường minh tại field; index/test SQL dùng state_name. Không unique constraint trên ownedPet/vaccineName/annualDoseYear trong annotation file.
  - Constructor không tham số protected do Lombok sinh; @Getter cung cấp getter, không setter.
  - static schedule(OwnedPet pet,String vaccineName,LocalDate date,String note,LocalDate today,int dueSoonDays): VaccinationRecord require pet, chuẩn hóa tên/ghi chú, gọi State.reschedule để kiểm tra date, gán scheduledDate rồi checkTime để phân loại ngay. pet/today null ném NullPointerException; tên/ngày/ngưỡng sai có thể ném IllegalArgumentException. Không tự save.
  - static annualBooster(OwnedPet pet,String vaccineName,int year,String note,LocalDate today,int dueSoonDays): VaccinationRecord đòi year≥1, pet khác null; ngày hẹn=pet.birthDate.plusWeeks(12).plusYears(year), sau schedule mới gán annualDoseYear. Giá trị year không bị giới hạn 20 ở phương thức này.
  - nextAnnualBooster(LocalDate today,int dueSoonDays): Optional<VaccinationRecord> đòi stateName=COMPLETED, sai ném IllegalStateException. annualDoseYear null trả empty; nếu có thì tạo annualBooster với year+1, cùng pet/tên/note. Chưa kiểm tra trùng hoặc lưu; không lấy ngày đã tiêm/ngày đã dời làm mốc.
  - @Transient getState(): VaccinationState tạo Factory với DEFAULT_DUE_SOON_DAYS=7 rồi tra stateName. Getter này không tự kiểm tra ngày hiện tại hoặc đổi trạng thái.
  - checkTime(LocalDate today,int dueSoonDays): boolean require today, tạo Factory theo ngưỡng được truyền, lấy quyết định checkTime của State hiện tại, gọi transitionTo. Trả true chỉ khi mã đổi; false nếu giữ nguyên.
  - complete(LocalDate date,LocalDate today): void require today, gọi State.complete để kiểm tra khả năng/ngày không trước sinh; từ chối date sau today; chỉ sau các kiểm tra mới gán administeredDate và transitionTo(COMPLETED,today). Lỗi State là InvalidStateTransitionException; lỗi ngày là IllegalArgumentException.
  - reschedule(LocalDate newDate,LocalDate today,int dueSoonDays): void require today, tạo Factory để kiểm tra ngưỡng trước khi thay dữ liệu; gọi State.reschedule để lấy điểm bắt đầu SCHEDULED, gán scheduledDate rồi phân loại ngày mới bằng Factory và transitionTo một lần.
  - private transitionTo(VaccinationStatus next,LocalDate today): boolean nếu cùng stateName trả false. Nếu khác thì lưu previous, gán mã mới; khi State đích notifiesStatusChange=true, registerEvent(new VaccinationStatusChangedEvent(this,previous,next,today)); cuối cùng trả true.

- **Luồng hoạt động**:
  1. OwnedPetService.register lưu thú rồi VaccinationScheduleTemplate.generate tạo các record; vaccinations.saveAll lưu và phát event đã xếp nếu có. Event nhận id qua entity khi phát, nên record mới có thể được thông báo sau khi JPA cấp id.
  2. VaccinationScheduler lấy lịch chưa COMPLETED, gọi checkTime với LocalDate.now(healthClock) và ngưỡng cấu hình. Chỉ khi true mới gọi records.save để vừa lưu vừa phát/xóa hàng đợi event Spring Data.
  3. Khi dời lịch, VaccinationService khóa OwnedPet rồi VaccinationRecord, kiểm tra quyền/version và ngày mới từ today; entity phân loại lại ngay. Từ OVERDUE dời xa có thể về SCHEDULED, không cần đi qua các trạng thái lưu trung gian.
  4. Khi STAFF/ADMIN xác nhận, service khóa pet/record, gọi complete, save record. nextAnnualBooster đề xuất mũi tiếp theo; service kiểm tra tồn tại theo petId+tên vaccine+annualDoseYear rồi mới save, trong cùng giao dịch.
  5. Listener của VaccinationStatusChangedEvent hiện ghi log sau commit; không có email/SMS trong listener đã đọc. Complete không tạo event loại này vì COMPLETED không yêu cầu thông báo.
  6. DTO dùng mã để dựng nhãn/nút. Bản chi tiết lấy trạng thái lưu; trang cảnh báo có overload tính trạng thái hiển thị theo today và ngưỡng mà không ghi entity.

- **Phụ thuộc**: OwnedPet, PetHealthValidation, các lớp domain/vaccination, event/VaccinationStatusChangedEvent, JPA/Lombok, Spring Data AbstractAggregateRoot, LocalDate/Objects/Optional. Caller chính: src/main/java/com/petcare/service/VaccinationService.java, service/OwnedPetService.java, scheduler/VaccinationScheduler.java, config/PetHealthDemoSeeder.java, domain/vaccination/VaccinationScheduleTemplate.java; repository/VaccinationRecordRepository.java lưu/truy vấn; dto/VaccinationView.java đọc; event/VaccinationStatusChangedEvent.java giữ source. service/PetHealthService.java đọc danh sách qua repository; path rút gọn lấy gốc src/main/java/com/petcare/.

- **Quy tắc nghiệp vụ và ràng buộc**: Tên vaccine bắt buộc ≤100, note ≤2000 sau strip; ngày hẹn/ngày tiêm không trước birthDate. Ngày đã tiêm không sau today nhưng được phép trước scheduledDate; không có điều kiện phải đến hạn mới complete. Ba State chưa hoàn tất đều được complete/reschedule. COMPLETED kết thúc; không có hủy lịch tiêm. Mũi hằng năm kế tiếp luôn bám mốc gốc, kể cả mũi trước bị dời hoặc tiêm muộn.

- **Design pattern và kỹ thuật OOP**: Context ủy quyền qua interface State, Factory nối enum lưu với hành vi, AbstractAggregateRoot hỗ trợ Observer/domain event. State trả quyết định, entity áp dụng thay đổi/event cùng nhau; các phương thức public giữ trường private không bị form ghi thẳng.

- **Bảo mật, đồng thời, thời gian, dữ liệu**: Entity nhận today thay vì tự now; Clock được inject ở service/scheduler/template. @Version hỗ trợ phát hiện cập nhật cũ; chống sinh trùng mũi kế tiếp cần khóa OwnedPet và kiểm tra tồn tại ở service, không do annotation unique. Scheduler dùng version/giao dịch, không dùng khóa pet qua CommerceLocks trong vòng lặp. Guard State chặn complete lặp nhưng không tự xử lý quyền. Listener transactional chỉ ghi log sau commit; rollback không để log như đã xác nhận chuyển.

- **Test liên quan**: VaccinationStateTest phủ biên 8/7/1/0/-1 ngày, quyền theo bốn State, 16 tổ hợp dời lịch, ngày/ngưỡng sai không đổi một phần record, Factory. PetHealthPersistenceTest.reschedulePublishesOnlyFinalChangedStatusAndCompletionStaysFinal, schedulerPersistsStateNamesPublishesOnceAndLeavesCompletedUntouched, rollbackDoesNotLogUncommittedStatus kiểm tra event/persist. completingAnnualBoosterCreatesNextYearExactlyOnce, completionKeepsExistingRescheduledSuccessorWithoutDuplicatingIt, nextAnnualDoseUsesOriginalLeapDayEvenAfterRescheduling, failedSuccessorSaveRollsBackCompletionWithoutOuterTransaction và concurrentCompletionCreatesOneSuccessor kiểm tra nhắc năm, khóa và rollback.

- **Quan sát**: getState dùng ngưỡng mặc định 7 để cung cấp State; các đường checkTime/reschedule tạo Factory với ngưỡng thật, vì vậy không được kết luận cấu hình bị bỏ qua chỉ từ getter. Dời lịch mà vẫn cùng mã không phát event dù scheduledDate đã đổi. Event đã xếp trước đó không tự bị complete xóa; đó là lịch sử chuyển xảy ra trước lúc save, không bảo đảm currentState của event luôn bằng trạng thái entity khi listener chạy. [CẦN XÁC MINH] nextAnnualBooster có thể trả mũi vẫn quá hạn nếu hoàn tất rất muộn; đây là hệ quả công thức năm+1, không có bước nhảy thẳng tới năm tương lai.

- **Cách giải thích với giảng viên**: “VaccinationRecord là Context, giữ ngày và mã trạng thái, còn State trả quyết định hợp lệ. Nó xếp sự kiện khi thực sự đi vào sắp hạn hoặc quá hạn; repository và listener chịu phát, xử lý sau commit. Service phối hợp khóa và kiểm tra trùng khi sinh mũi nhắc tiếp theo.”

### src/main/java/com/petcare/domain/vaccination/AbstractVaccinationState.java

- **Loại và tầng**: Lớp trừu tượng domain triển khai một phần VaccinationState, làm nền cho các State tiêm phòng.

- **Mục đích**: Mặc định từ chối sửa lịch/hoàn tất và tắt khả năng hiển thị hai thao tác. Các State còn hiệu lực sẽ chủ động mở lại qua lớp ActiveVaccinationState.

- **Tính năng và trách nhiệm**: Tạo lỗi theo hành động/nhãn, cung cấp cách từ chối chung và các cờ khả năng mặc định false. Không phân loại ngày hoặc lưu mã trạng thái.

- **Thành phần chính**: Không có trường. protected invalid(String action): InvalidStateTransitionException tạo thông báo “Không thể … lịch tiêm ở trạng thái ….” với getLabel đa hình. public complete(VaccinationRecord record,LocalDate date): VaccinationStatus ném invalid("hoàn tất"); reschedule(VaccinationRecord record,LocalDate newDate): VaccinationStatus ném invalid("đổi ngày"). canComplete()/canReschedule(): boolean đều false. checkTime/getName/getLabel chưa cài, lớp còn abstract; notifiesStatusChange kế thừa default false của interface.

- **Luồng hoạt động**: Factory trả State cho Context. Với CompletedState, complete/reschedule rơi vào cách từ chối này nên entity chưa sửa ngày. Với ba State chưa hoàn tất, ActiveVaccinationState ghi đè hai phương thức và hai cờ. invalid lấy nhãn lớp thực tế, ví dụ “Đã tiêm”.

- **Phụ thuộc**: VaccinationState, VaccinationRecord, LocalDate và com.petcare.domain.order.InvalidStateTransitionException. Hai lớp kế thừa trực tiếp: src/main/java/com/petcare/domain/vaccination/ActiveVaccinationState.java và CompletedState.java cùng thư mục. Context gọi gián tiếp; PetHealthExceptionHandler nhận lỗi chuyển trạng thái ở web.

- **Quy tắc nghiệp vụ và ràng buộc**: Hành động không được lớp con cho phép phải lỗi; cờ UI mặc định tắt. Không âm thầm bỏ qua complete lặp. Mặc định này không tự kiểm tra ngày null vì lỗi trạng thái đã được ném trước.

- **Design pattern và kỹ thuật OOP**: Kế thừa gom logic từ chối, trừu tượng buộc lớp con cung cấp phần còn thiếu, đa hình chọn nhãn thực tế. Javadoc tiếng Việt giải thích việc chỉ mở thao tác tại State chưa hoàn tất.

- **Bảo mật, đồng thời, thời gian, dữ liệu**: Không Clock/transaction/quyền/khóa hoặc dữ liệu mutable. Chặn thao tác sai trạng thái không thay phân quyền. Ngoại lệ phát trước thay đổi ngày ở Context trong đường complete/reschedule đã đọc.

- **Test liên quan**: VaccinationStateTest.completionAndCapabilitiesCoverEveryState kiểm tra COMPLETED có hai cờ false và complete lỗi; reschedulingClassifiesNewDateFromEveryState kiểm tra đổi ngày từ COMPLETED bị từ chối, giữ nguyên ngày/trạng thái. PetHealthWebTest.completeAndRescheduleUseStatePermissionsAndPersistDates kiểm tra cả nút và POST lặp bị chặn.

- **Quan sát**: Ngoại lệ được dùng lại từ package domain/order, không có lớp lỗi chuyển tiêm phòng riêng. Đây là lớp nền State, không tự suy ra thêm Template Method chỉ vì có các phương thức chung.

- **Cách giải thích với giảng viên**: “Lớp nền từ chối thay đổi trước, để State cụ thể chỉ mở điều hợp lệ. Vì CompletedState không mở lại, lịch đã tiêm không bị đổi ngày hoặc xác nhận lần hai. Thông báo dùng nhãn đúng của State nhờ đa hình.”

### src/main/java/com/petcare/domain/vaccination/ActiveVaccinationState.java

- **Loại và tầng**: Lớp State trừu tượng domain, kế thừa AbstractVaccinationState; nền chung cho ba trạng thái chưa hoàn tất.

- **Mục đích**: Dùng chung quyền hoàn tất và dời lịch của SCHEDULED/DUE_SOON/OVERDUE. Tránh lặp quy tắc ngày không trước ngày sinh trong ba lớp.

- **Tính năng và trách nhiệm**: Kiểm tra ngày thao tác, trả COMPLETED khi complete, trả SCHEDULED làm điểm tính lại khi reschedule; mở hai cờ khả năng.

- **Thành phần chính**: Không có field. public complete(VaccinationRecord record,LocalDate date): VaccinationStatus gọi validateDate rồi trả COMPLETED. public reschedule(VaccinationRecord record,LocalDate newDate): VaccinationStatus kiểm tra rồi trả SCHEDULED. private validateDate(record,date): void từ chối date null hoặc trước record.ownedPet.birthDate bằng IllegalArgumentException. canComplete()/canReschedule(): boolean đều true; checkTime/getName/getLabel do lớp cụ thể thực hiện.

- **Luồng hoạt động**: Context gọi thao tác trên một State active; ngày hợp lệ nhận quyết định. complete tại entity còn kiểm tra không ở tương lai rồi gán administeredDate; reschedule tại entity gán ngày mới và phân loại ngay với Factory/ngưỡng. ActiveVaccinationState không trực tiếp sửa ngày/trạng thái.

- **Phụ thuộc**: VaccinationRecord, LocalDate, VaccinationStatus và AbstractVaccinationState. Ba lớp con trực tiếp là src/main/java/com/petcare/domain/vaccination/ScheduledState.java, DueSoonState.java, OverdueState.java. VaccinationRecord.java gọi qua interface; DTO sử dụng cờ gián tiếp.

- **Quy tắc nghiệp vụ và ràng buộc**: Ngày bằng ngày sinh hợp lệ; trước sinh/null lỗi. “Active” ở đây nghĩa chưa hoàn tất, bao gồm OVERDUE. Không có kiểm tra date≤today hay date≥scheduledDate trong lớp này; chặn ngày hoàn tất tương lai nằm ở entity, chặn ngày dời lịch trước today nằm ở service.

- **Design pattern và kỹ thuật OOP**: Kế thừa nhiều tầng để dùng chung hành vi: interface → AbstractVaccinationState → ActiveVaccinationState → State cụ thể. Override hai thao tác/cờ nhưng vẫn để lớp con chuyên biệt hóa checkTime.

- **Bảo mật, đồng thời, thời gian, dữ liệu**: Không Clock hoặc phiên đăng nhập; canComplete=true không có nghĩa CUSTOMER được xác nhận. Service chỉ cho STAFF/ADMIN complete, khách được dời lịch của mình. Không transaction/khóa hoặc ghi DB tại State.

- **Test liên quan**: VaccinationStateTest.completionAndCapabilitiesCoverEveryState thử đủ ba State active; reschedulingClassifiesNewDateFromEveryState thử bốn mốc ngày cho mỗi State; invalidDatesAndThresholdNeverPartiallyChangeRecord kiểm tra ngày null/trước sinh và các guard ở Context.

- **Quan sát**: reschedule trả SCHEDULED là điểm khởi động tính lại, không bảo đảm trạng thái cuối sau dời là SCHEDULED. Lớp không guard record null hoặc ownedPet null; các đường thông thường dựa vào record hợp lệ được tạo qua domain/JPA.

- **Cách giải thích với giảng viên**: “Các lịch chưa tiêm đều được xác nhận hoặc dời, nên dùng chung lớp ActiveVaccinationState. Lớp này kiểm tra biên ngày sinh và trả quyết định. Context bổ sung ngày hiện tại và áp dụng thay đổi cuối cùng.”

### src/main/java/com/petcare/domain/vaccination/CompletedState.java

- **Loại và tầng**: Concrete State final ở domain, kế thừa AbstractVaccinationState; biểu diễn COMPLETED.

- **Mục đích**: Giữ lịch đã tiêm là trạng thái kết thúc, không đổi theo thời gian hoặc thao tác dời/hoàn tất lặp.

- **Tính năng và trách nhiệm**: Trả mã/nhãn đã tiêm, giữ nguyên khi checkTime; kế thừa từ chối complete/reschedule và hai cờ false.

- **Thành phần chính**: Không có trường hoặc constructor tự viết. checkTime(VaccinationRecord record,LocalDate today): VaccinationStatus luôn trả COMPLETED, không đọc tham số. getName(): String trả COMPLETED; getLabel(): String trả Đã tiêm. complete/reschedule kế thừa ném InvalidStateTransitionException; canComplete/canReschedule=false; notifiesStatusChange=false.

- **Luồng hoạt động**: Sau khi Context complete thành công, Factory chọn CompletedState. Các lần checkTime tiếp theo trả cùng mã nên transitionTo trả false. Scheduler còn loại COMPLETED ngay từ query; UI không hiển thị nút complete/reschedule. Service vẫn có thể tạo record mới cho mũi nhắc năm sau; record cũ không được mở lại.

- **Phụ thuộc**: AbstractVaccinationState, VaccinationRecord, VaccinationStatus và LocalDate. src/main/java/com/petcare/domain/vaccination/VaccinationStateFactory.java tạo trực tiếp; VaccinationRecord.java và dto/VaccinationView.java dùng gián tiếp qua interface. Test Factory kiểm tra class cụ thể.

- **Quy tắc nghiệp vụ và ràng buộc**: COMPLETED kết thúc ngay cả khi today rất xa tương lai. Không có chuyển lùi hoặc sửa administeredDate qua complete lần hai. Đi vào COMPLETED không đăng ký VaccinationStatusChangedEvent vì cờ mặc định false.

- **Design pattern và kỹ thuật OOP**: State cuối chỉ cài hành vi giữ mã/metadata, dùng kế thừa để khóa các thao tác. Không đồng nhất với CompletedState của đơn hàng ở package khác.

- **Bảo mật, đồng thời, thời gian, dữ liệu**: Không cần Clock trong lớp vì thời gian không đổi State cuối. Service/giao dịch và @Version của record vẫn cần cho hai request complete tranh chấp. Giữ nguyên record không đồng nghĩa từ chối mọi thao tác khác lên các entity liên quan.

- **Test liên quan**: VaccinationStateTest.checkingFarFuturePreservesTerminalStateAndExpiresActiveStates, completionAndCapabilitiesCoverEveryState và reschedulingClassifiesNewDateFromEveryState. PetHealthPersistenceTest.schedulerPersistsStateNamesPublishesOnceAndLeavesCompletedUntouched kiểm tra ngày đã tiêm và version của record COMPLETED không đổi; concurrentCompletionCreatesOneSuccessor kiểm tra một lần complete thành công, một lần bị State từ chối.

- **Quan sát**: Cờ thông báo false không xóa event đã xếp khi record từng vào DUE_SOON/OVERDUE trước đó. Entity.complete trực tiếp không sinh mũi kế tiếp; việc gọi nextAnnualBooster/save nằm ở VaccinationService.

- **Cách giải thích với giảng viên**: “CompletedState giữ lịch đã tiêm ổn định, không cho dời hoặc xác nhận lại. Đồng hồ đi tiếp cũng không biến nó thành quá hạn. Mũi nhắc tiếp là một bản ghi mới do service tạo, không phải mở lại bản ghi này.”

### src/main/java/com/petcare/domain/vaccination/DueSoonState.java

- **Loại và tầng**: Concrete State final ở domain, kế thừa ActiveVaccinationState; biểu diễn DUE_SOON.

- **Mục đích**: Giữ lịch sắp đến hạn, bao gồm đúng ngày hẹn, rồi chuyển quá hạn từ ngày kế tiếp. Bật thông báo khi Context thực sự đi vào trạng thái này.

- **Tính năng và trách nhiệm**: Kiểm tra đã qua ngày hẹn hay chưa; trả mã/nhãn; yêu cầu thông báo đổi trạng thái; kế thừa quyền hoàn tất/dời lịch.

- **Thành phần chính**: Không field/constructor tự viết. checkTime(VaccinationRecord record,LocalDate today): VaccinationStatus trả OVERDUE nếu today.isAfter(record.scheduledDate), ngược lại DUE_SOON. getName(): String là DUE_SOON; getLabel(): String là Sắp đến hạn; notifiesStatusChange(): boolean true. complete/reschedule và cờ true kế thừa ActiveVaccinationState.

- **Luồng hoạt động**: ScheduledState phân loại một lịch vào DUE_SOON khi còn từ 0 đến N ngày. Context gán mã mới, thấy cờ thông báo true rồi xếp event. Những ngày sau, DueSoonState chỉ xét đã qua ngày hẹn; đúng ngày vẫn DUE_SOON, qua một ngày trả OVERDUE. Dời lịch đi qua đường phân loại lại riêng của entity.

- **Phụ thuộc**: ActiveVaccinationState, VaccinationRecord, VaccinationStatus, LocalDate. Caller tạo là src/main/java/com/petcare/domain/vaccination/VaccinationStateFactory.java; Context src/main/java/com/petcare/domain/VaccinationRecord.java gọi checkTime/notifiesStatusChange, DTO đọc nhãn/cờ qua Factory.

- **Quy tắc nghiệp vụ và ràng buộc**: Không dùng dueSoonDays trong lớp này; ngưỡng vào trạng thái đã được ScheduledState xử lý. today bằng scheduledDate chưa quá hạn. Đi vào trạng thái khác mã cũ mới tạo event, không phát nhắc lại hằng ngày chỉ vì vẫn DUE_SOON.

- **Design pattern và kỹ thuật OOP**: Concrete State bổ sung checkTime và metadata; kế thừa thao tác từ ActiveVaccinationState. Cờ notifiesStatusChange là hành vi đa hình để Context không if theo enum khi quyết định xếp event.

- **Bảo mật, đồng thời, thời gian, dữ liệu**: today do caller truyền; không tự đọc hệ thống hoặc gửi thông báo. Ghi mã và phát event cần entity/repository/transaction. Cờ khả năng không thay quyền của người gọi service.

- **Test liên quan**: VaccinationStateTest.dueSoonIncludesAppointmentDayAndThenBecomesOverdue kiểm tra đúng ngày, hôm sau, lặp không đổi. scheduledChecksExactDateBoundaries kiểm tra 7/1/0 ngày. PetHealthPersistenceTest.reschedulePublishesOnlyFinalChangedStatusAndCompletionStaysFinal kiểm tra hai lần dời trong DUE_SOON không nhân event.

- **Quan sát**: checkTime không tự đưa DUE_SOON về SCHEDULED nếu caller lùi today hoặc giảm ngưỡng. Với đồng hồ đi tới đây là hành vi giữ tiến trình; đường reschedule có thể phân loại lại. [CẦN XÁC MINH] Nếu muốn giảm ngưỡng cấu hình và phân loại lại toàn bộ lịch đã DUE_SOON, code hiện tại không tự làm việc đó.

- **Cách giải thích với giảng viên**: “DueSoonState bao gồm cả ngày hẹn và chỉ quá hạn từ ngày sau. State bật cờ thông báo, còn Context chỉ xếp sự kiện khi mã thật sự đổi. Vì thế scheduler chạy lại cùng ngày không tạo nhắc trùng cho cùng trạng thái.”

### src/main/java/com/petcare/domain/vaccination/OverdueState.java

- **Loại và tầng**: Concrete State final ở domain, kế thừa ActiveVaccinationState; biểu diễn OVERDUE.

- **Mục đích**: Giữ mũi đã qua ngày hẹn ở trạng thái quá hạn cho tới khi hoàn tất hoặc dời lịch có chủ đích.

- **Tính năng và trách nhiệm**: Giữ nguyên OVERDUE khi kiểm tra thời gian; cung cấp nhãn và cờ thông báo; vẫn mở complete/reschedule theo lớp active.

- **Thành phần chính**: Không field/constructor tự viết. checkTime(VaccinationRecord record,LocalDate today): VaccinationStatus luôn OVERDUE, không đọc tham số. getName(): String trả OVERDUE; getLabel(): String trả Quá hạn; notifiesStatusChange(): boolean true. complete/reschedule/canComplete/canReschedule kế thừa ActiveVaccinationState.

- **Luồng hoạt động**: ScheduledState có thể chuyển thẳng OVERDUE nếu bỏ lỡ nhiều ngày, hoặc DueSoonState chuyển khi qua ngày hẹn. Context xếp event khi mới vào. Các lần checkTime tiếp giữ mã và trả false ở Context; người có quyền có thể complete hoặc reschedule để entity phân loại lại.

- **Phụ thuộc**: ActiveVaccinationState, VaccinationRecord, VaccinationStatus, LocalDate. src/main/java/com/petcare/domain/vaccination/VaccinationStateFactory.java tạo lớp; VaccinationRecord.java và dto/VaccinationView.java dùng gián tiếp qua interface.

- **Quy tắc nghiệp vụ và ràng buộc**: Quá hạn không đồng nghĩa tự hoàn tất hoặc tự xóa. Không có giới hạn số ngày quá hạn để chặn complete/reschedule trong lớp. Notifies=true chỉ là chính sách đi vào, không phải gửi event mỗi lần checkTime.

- **Design pattern và kỹ thuật OOP**: State cụ thể với hành vi giữ nguyên, kết hợp kế thừa quyền xử lý của lịch còn hiệu lực. Đa hình giúp Context không viết nhánh riêng cho “quá hạn thì vẫn được thao tác”.

- **Bảo mật, đồng thời, thời gian, dữ liệu**: Không gửi email/SMS, không Clock/transaction. Nhân viên xác nhận ngày đã tiêm qua service; khách chỉ dời lịch của mình. Event chỉ được listener ghi log sau commit; mã OVERDUE không thể hiện đã tiêm hay chưa ngoài administeredDate và State hiện có.

- **Test liên quan**: VaccinationStateTest.checkingFarFuturePreservesTerminalStateAndExpiresActiveStates, completionAndCapabilitiesCoverEveryState và reschedulingClassifiesNewDateFromEveryState. VaccinationSchedulerTest.injectedClockUsesVietnamDateAndSchedulerIsIdempotent kiểm tra lịch OVERDUE chỉ được save khi chuyển lần đầu. PetHealthPersistenceTest.schedulerPersistsStateNamesPublishesOnceAndLeavesCompletedUntouched kiểm tra event/log quá hạn.

- **Quan sát**: Clock lùi đơn lẻ không làm OVERDUE trở lại DUE_SOON/SCHEDULED. Demo MutableClock chặn ngày lùi; domain vẫn giả định caller truyền ngày phù hợp, không tự cấm today quá khứ trong checkTime. reschedule là đường chính thức để thay ngày và tính lại mã.

- **Cách giải thích với giảng viên**: “OverdueState không tự coi mũi đã tiêm và không tự mất đi. Nó giữ quá hạn để người dùng có quyền xử lý bằng dời lịch hoặc xác nhận. Kiểm tra lặp cùng trạng thái không tạo thêm sự kiện.”

### src/main/java/com/petcare/domain/vaccination/ScheduledState.java

- **Loại và tầng**: Concrete State final ở domain, kế thừa ActiveVaccinationState; biểu diễn SCHEDULED.

- **Mục đích**: Phân loại một ngày hẹn còn xa thành đã lên lịch, sắp hạn hoặc quá hạn dựa trên ngưỡng được truyền. Hỗ trợ chuyển thẳng quá hạn khi scheduler bỏ lỡ nhiều ngày.

- **Tính năng và trách nhiệm**: Giữ ngưỡng không âm; tính số ngày còn lại; chọn mã phù hợp; cung cấp nhãn và kế thừa quyền complete/reschedule.

- **Thành phần chính**: private final int dueSoonDays. public ScheduledState(int dueSoonDays) từ chối số âm bằng IllegalArgumentException, còn lại gán field. checkTime(VaccinationRecord record,LocalDate today): VaccinationStatus dùng ChronoUnit.DAYS.between(today,record.getScheduledDate()) trả long remaining; <0 trả OVERDUE, ≤dueSoonDays trả DUE_SOON, còn lại SCHEDULED. getName(): String trả SCHEDULED; getLabel(): String trả Đã lên lịch; notifiesStatusChange mặc định false. Không có getter ngưỡng tự viết hoặc cột DB.

- **Luồng hoạt động**: Factory dựng ScheduledState với ngưỡng cho checkTime/reschedule. Khi record đang SCHEDULED, Context gọi checkTime và nhận mã; nếu mã đổi, Context áp dụng. Khi reschedule từ State active khác, entity cũng dùng ScheduledState để đánh giá ngày mới mà không lưu SCHEDULED trung gian. Với N=7, còn 8 ngày giữ nguyên, 7/1/0 ngày sắp hạn, -1 ngày quá hạn.

- **Phụ thuộc**: ActiveVaccinationState, VaccinationRecord, VaccinationStatus, LocalDate, ChronoUnit. Nơi new trực tiếp: src/main/java/com/petcare/domain/vaccination/VaccinationStateFactory.java. Context src/main/java/com/petcare/domain/VaccinationRecord.java sử dụng qua Factory; các test kiểm tra class và biên.

- **Quy tắc nghiệp vụ và ràng buộc**: Ngưỡng 0 vẫn hợp lệ: chỉ đúng ngày hẹn là DUE_SOON, trước đó còn một ngày là SCHEDULED. Constructor không có trần 365; trần cấu hình đó thuộc VaccinationProperties. Nhánh remaining<0 chạy trước nên ngày quá hạn không thể bị coi là sắp hạn chỉ vì nhỏ hơn ngưỡng.

- **Design pattern và kỹ thuật OOP**: State cụ thể chứa tham số bất biến và quy tắc theo thời gian. Các if ở đây xét điều kiện số ngày của chính State, không phải switch lựa chọn lớp đối tượng; quyền thao tác được kế thừa.

- **Bảo mật, đồng thời, thời gian, dữ liệu**: Không gọi LocalDate.now trực tiếp; nhận today giúp test mốc biên rõ. State không đổi record hoặc publish event. Dữ liệu/ngày null có thể làm phép tính lỗi nếu caller bỏ qua Context; Context checkTime đã require today, record hợp lệ có scheduledDate.

- **Test liên quan**: VaccinationStateTest.scheduledChecksExactDateBoundaries; configurableThresholdAndZeroDaysWorkOnCreationAndReschedule thử N=10/0; factoryRebuildsAllConcreteStatesAndRejectsMissingState thử ngưỡng âm; checkingFarFuturePreservesTerminalStateAndExpiresActiveStates thử đi thẳng OVERDUE. VaccinationSchedulerTest.schedulerUsesConfiguredThresholdAndHandlesEmptyRepository kiểm tra ngưỡng cấu hình 10.

- **Quan sát**: notifies=false của ScheduledState không làm mất thông báo khi đi SCHEDULED→DUE_SOON/OVERDUE, vì Context hỏi State đích. Sau dời lịch về SCHEDULED không phát event loại cảnh báo. Ngưỡng được lưu trong đối tượng State của từng Factory, không phải field riêng trên bản ghi tiêm.

- **Cách giải thích với giảng viên**: “ScheduledState tính số ngày còn lại và chọn một trong ba mã theo ngưỡng. Nó xét quá hạn trước và cho phép chuyển thẳng quá hạn nếu bỏ lỡ lần chạy scheduler. State chỉ trả quyết định, entity mới lưu mã và xếp sự kiện.”

### src/main/java/com/petcare/domain/vaccination/VaccinationScheduleTemplate.java

- **Loại và tầng**: Lớp final ở domain, bộ sinh danh sách VaccinationRecord từ loài, ngày sinh, Clock và cấu hình.

- **Mục đích**: Tạo lịch minh họa cho chó/mèo khi thêm hồ sơ, với quy tắc riêng cho đăng ký muộn. Không tự tạo lịch cho loài chưa có dữ liệu và không suy diễn mũi đã tiêm.

- **Tính năng và trách nhiệm**: Tra tên vaccine theo loài; giữ các mốc cơ bản chưa qua; chọn mũi nhắc hằng năm gần nhất đã đến hạn nếu có; thêm số mũi nhắc tương lai theo annualBoosterYears; phân loại trạng thái ngay khi tạo; giữ ngày năm nhuận bằng mốc gốc.

- **Thành phần chính**:
  - static final Map<Species,String> VACCINES: DOG → Vaccine tổng hợp cho chó (mẫu), CAT → Vaccine tổng hợp cho mèo (mẫu). static final List<Integer> INITIAL_WEEKS=6,8,12; static final String NOTE là “Dữ liệu mẫu, không phải tư vấn thú y.”.
  - private final int annualBoosterYears và private final Clock clock. Constructor VaccinationScheduleTemplate(int annualBoosterYears,Clock clock) đòi số năm từ 1 đến 20, sai ném IllegalArgumentException; clock null ném NullPointerException.
  - public generate(OwnedPet pet,int dueSoonDays): List<VaccinationRecord> đọc LocalDate.now(clock), tra VACCINES từ pet.species; loài không có trả List.of() rỗng. Với loài hỗ trợ, tạo ArrayList, gọi schedule/annualBooster cho từng mốc rồi trả List.copyOf(records).
  - Các phần kiểm tra thú/ngày/tên/ngưỡng được thực hiện khi tạo VaccinationRecord. generate không save, không kiểm tra một hồ sơ đã có những record nào; danh sách trả ra không sửa cấu trúc được nhưng record còn phương thức nghiệp vụ.

- **Luồng hoạt động**:
  1. OwnedPetService.register hoặc PetHealthDemoSeeder dựng template với cấu hình và healthClock. today được lấy một lần cho một lượt generate.
  2. Với từng mốc 6,8,12 tuần từ birthDate, chỉ thêm nếu date không trước today. Đúng ngày hẹn vẫn giữ, không tự đánh dấu đã tiêm.
  3. lastInitialDose=birthDate.plusWeeks(12). latestDueYear lấy max(0,today.year-lastInitialDose.year), rồi giảm một nếu mốc kỷ niệm của năm tính ra còn sau today. Nếu latestDueYear>0, thêm đúng một mũi nhắc gần nhất đã đến hạn.
  4. Thêm các năm latestDueYear+1 tới latestDueYear+annualBoosterYears. Mỗi annualBooster tính từ mốc sinh+12 tuần gốc, không cộng năm liên tiếp từ ngày đã bị ép về 28/02.
  5. Tên mũi nhắc thêm hậu tố “ - nhắc lại”; record giữ NOTE, annualDoseYear và trạng thái phân loại theo today/dueSoonDays. Trả danh sách để caller lưu trong giao dịch.
  6. Test với ngày sinh 01/01/2024, Clock ngay ngày sinh, annualBoosterYears=3 cho các ngày 12/02, 26/02, 25/03/2024 và 25/03 các năm 2025–2027. Với thú sinh 13/11/2021, today=13/11/2026 và annualBoosterYears=3, chỉ có mũi năm thứ 4 ngày 05/02/2026 cùng ba mũi tương lai 2027–2029; mũi đầu OVERDUE, không tự coi đã tiêm.

- **Phụ thuộc**: OwnedPet, Species, VaccinationRecord, Clock/LocalDate, Map/List/ArrayList/Objects. Caller sản xuất trực tiếp: src/main/java/com/petcare/service/OwnedPetService.java và src/main/java/com/petcare/config/PetHealthDemoSeeder.java. Test trực tiếp: src/test/java/com/petcare/VaccinationScheduleTemplateTest.java; test persistence/web đi qua đăng ký.

- **Quy tắc nghiệp vụ và ràng buộc**: Chỉ DOG/CAT có mẫu; BIRD/FISH/OTHER trả rỗng. Mũi cơ bản đã qua bị bỏ, không tạo toàn bộ lịch sử quá hạn. Mũi nhắc gần nhất đã đến hạn được giữ để không giả định đã thực hiện, cộng số mũi tương lai theo annualBoosterYears. Đây là số mũi tương lai sinh trong lần đăng ký, không phải tuổi tối đa của thú hoặc giới hạn số năm nhắc suốt đời. Mặc định cấu hình là 3; dueSoonDays được truyền riêng, mặc định cấu hình 7.

- **Design pattern và kỹ thuật OOP**: Registry dữ liệu theo Species tránh switch theo loài; lớp đóng gói thuật toán sinh và các trường cấu hình final. Tên Template nghĩa là mẫu lịch dữ liệu, không phải Template Method với chuỗi thuật toán được subclass override; lớp này final và không có hệ phân cấp như vậy.

- **Bảo mật, đồng thời, thời gian, dữ liệu**: Clock là phụ thuộc constructor, không đọc ngày hệ thống ngầm; test thay bằng Clock.fixed. Không phân quyền/khóa/save. OwnedPetService kiểm tra chủ và id null rồi lưu pet+records cùng giao dịch; gọi generate hai lần thuần Java vẫn tạo hai bộ object, không tự idempotent. Nội dung mẫu tiếng Việt cần Unicode ở database. Không có số tiền trong file.

- **Test liên quan**: VaccinationScheduleTemplateTest.generatesInitialWeeksAndAnnualDatesForBothSpecies, annualDatesUseCalendarYearsIncludingLeapDay, fiveYearOldPetsGetOnlyLatestDueBoosterAndConfiguredFutureDoses, registrationOnAnniversaryDoesNotMarkTodaysDoseOverdue, lateRegistrationBeforeFirstAnnualDoseDoesNotInventOverdueInitialDoses, partiallyElapsedInitialScheduleRetainsOnlyTodayAndFutureInitialDoses, templateUsesConfiguredDueSoonBoundary, unsupportedSpeciesHaveNoInventedSchedule, rejectsUnboundedOrMissingAnnualHorizon. PetHealthPersistenceTest.registeringFiveYearOldPetPersistsLatestDueAndFutureBoosters kiểm tra thật việc lưu theo cấu hình 2 năm trong test.

- **Quan sát**: Mốc 29/02/2024 từ ngày sinh 07/12/2023 tạo 28/02 ở năm không nhuận rồi trở lại 29/02/2028 nhờ luôn cộng từ gốc. Số record không cố định 6: phụ thuộc tuổi, loài và annualBoosterYears; 6 chỉ là trường hợp đủ ba mũi cơ bản cộng ba mũi tương lai. Ngưỡng âm chỉ bị phát hiện khi tạo record qua Factory; nhánh loài không hỗ trợ trả rỗng trước bước đó. Mẫu bỏ mũi cơ bản đã qua và giữ một mũi nhắc là giả định mô phỏng đã được Javadoc/test xác nhận; tài liệu chỉ mô tả phần mềm, không xác nhận chính sách chuyên môn thú y.

- **Cách giải thích với giảng viên**: “Template sinh lịch mẫu từ loài, ngày sinh và Clock được truyền vào. Khi đăng ký muộn, nó không bịa lịch sử đã tiêm: bỏ các mũi cơ bản đã qua, giữ mũi nhắc gần nhất đã đến hạn và số mũi tương lai theo cấu hình. Ngày nhắc luôn tính từ mốc gốc để không bị trôi ngày năm nhuận.”

### src/main/java/com/petcare/domain/vaccination/VaccinationState.java

- **Loại và tầng**: Interface domain, hợp đồng State của lịch tiêm.

- **Mục đích**: Tách quyết định theo thời gian/quyền thao tác khỏi việc cập nhật record và đăng ký event. Cho Context/DTO sử dụng các State qua cùng một kiểu.

- **Tính năng và trách nhiệm**: Định nghĩa kiểm tra thời gian, hoàn tất, đổi ngày, mã/nhãn và hai cờ thao tác; cung cấp cờ thông báo mặc định false.

- **Thành phần chính**: checkTime(VaccinationRecord record,LocalDate today), complete(VaccinationRecord record,LocalDate date), reschedule(VaccinationRecord record,LocalDate newDate) đều public abstract, trả VaccinationStatus. getName()/getLabel(): String; canComplete()/canReschedule(): boolean là các phương thức trừu tượng. default notifiesStatusChange(): boolean trả false. Không trường/constructor/mapping DB và không khai báo checked exception.

- **Luồng hoạt động**: VaccinationRecord.getState hoặc Factory theo ngưỡng cung cấp interface. Context gọi method, nhận enum rồi áp dụng ngày/mã/event. DTO gọi getLabel/canComplete/canReschedule để dựng nút. transitionTo hỏi notifiesStatusChange của State đích, nên các State cảnh báo tự quyết định có cần event hay không.

- **Phụ thuộc**: VaccinationRecord, VaccinationStatus và LocalDate. Nơi dùng kiểu trực tiếp: src/main/java/com/petcare/domain/VaccinationRecord.java, src/main/java/com/petcare/domain/vaccination/AbstractVaccinationState.java, VaccinationStateFactory.java cùng package vaccination. dto/VaccinationView.java sử dụng đối tượng trả về gián tiếp; bốn State cụ thể triển khai qua lớp cha.

- **Quy tắc nghiệp vụ và ràng buộc**: Javadoc quy định State trả quyết định, Context áp dụng; reschedule trả SCHEDULED làm điểm tính lại chứ không phát event cho trạng thái trung gian. Interface không buộc bằng hệ thống kiểu rằng các cờ phải khớp method; test cần bảo đảm chúng thống nhất. Không có thao tác cancel trong hợp đồng tiêm phòng.

- **Design pattern và kỹ thuật OOP**: Trừu tượng hóa qua interface, đa hình qua implementation; Context không cần biết lớp cụ thể. Cờ thông báo cho phép kết hợp State với Observer mà không liệt kê enum trong transitionTo.

- **Bảo mật, đồng thời, thời gian, dữ liệu**: Ngày là tham số, không đọc Clock ở interface. Không role/CSRF/transaction/version; canComplete không đại diện cho quyền tài khoản. Các implementation hiện đọc record và trả quyết định, không tự persist.

- **Test liên quan**: VaccinationStateTest.completionAndCapabilitiesCoverEveryState đối chiếu mã/nhãn và hai cờ với việc complete; reschedulingClassifiesNewDateFromEveryState kiểm tra đường reschedule qua hợp đồng. PetHealthPersistenceTest.reschedulePublishesOnlyFinalChangedStatusAndCompletionStaysFinal kiểm tra cách phối hợp event sau quyết định cuối.

- **Quan sát**: checkTime của các State không phải một hàm phân loại thuần từ ngày cho mọi mã: DUE_SOON/OVERDUE có cách giữ tiến trình riêng. Javadoc tại interface đã giải thích ranh giới quyết định/áp dụng và lý do không có event trung gian, phù hợp vai trò tài liệu pattern trong dự án.

- **Cách giải thích với giảng viên**: “Interface định nghĩa những quyết định mà một State tiêm phòng cần cung cấp. Context giữ dữ liệu và áp dụng kết quả, còn các lớp State quyết định dựa trên trạng thái hiện tại. Cách tách này làm rõ trừu tượng và đa hình.”

### src/main/java/com/petcare/domain/vaccination/VaccinationStateFactory.java

- **Loại và tầng**: Lớp final domain, Factory dựng registry mã trạng thái → đối tượng State có ngưỡng phù hợp.

- **Mục đích**: Khôi phục hành vi từ enum được lưu trong database và truyền dueSoonDays vào ScheduledState. Giữ việc chọn implementation tập trung.

- **Tính năng và trách nhiệm**: Dựng đủ bốn State, tra theo mã, chặn mã null; công bố ngưỡng mặc định để những caller chỉ cần metadata có thể dựng Factory.

- **Thành phần chính**: public static final int DEFAULT_DUE_SOON_DAYS=7; private final Map<VaccinationStatus,VaccinationState> states. Constructor VaccinationStateFactory(int dueSoonDays) tạo Map.of với SCHEDULED→new ScheduledState(dueSoonDays), DUE_SOON→new DueSoonState(), OVERDUE→new OverdueState(), COMPLETED→new CompletedState(). from(VaccinationStatus status): VaccinationState requireNonNull với thông báo tiếng Việt rồi map.get; null ném NullPointerException. Ngưỡng âm bị ScheduledState constructor từ chối bằng IllegalArgumentException.

- **Luồng hoạt động**: Entity gọi getState để đọc State/khả năng; checkTime/reschedule tạo Factory theo dueSoonDays của caller; event listener tạo Factory để lấy nhãn event; VaccinationView tạo Factory để lấy nhãn/cờ cho status hiển thị. Mỗi lần new Factory tạo bộ bốn State mới; trong một Factory, gọi from cùng mã trả cùng instance trong map.

- **Phụ thuộc**: VaccinationStatus, VaccinationState, ScheduledState, DueSoonState, OverdueState, CompletedState, Map/Objects. Caller trực tiếp: src/main/java/com/petcare/domain/VaccinationRecord.java, src/main/java/com/petcare/dto/VaccinationView.java, src/main/java/com/petcare/event/VaccinationStatusChangedListener.java; test trực tiếp ở src/test/java/com/petcare/VaccinationStateTest.java.

- **Quy tắc nghiệp vụ và ràng buộc**: Đủ ánh xạ bốn enum hiện tại; null không mặc định thành SCHEDULED. Ngưỡng không âm, nhưng Factory không tự giới hạn 365 như bean cấu hình. DEFAULT_DUE_SOON_DAYS là hằng 7, không tự đọc application.properties; caller checkTime/reschedule phải truyền cấu hình thực tế.

- **Design pattern và kỹ thuật OOP**: Simple Factory/registry trả interface để giấu lớp cụ thể. Map không sửa được, dueSoonDays của ScheduledState final. Đây không phải singleton dùng chung toàn ứng dụng hoặc bean Spring tự cấu hình.

- **Bảo mật, đồng thời, thời gian, dữ liệu**: Không DB/Clock/transaction hoặc dữ liệu record riêng. State chứa ngưỡng có thể tái sử dụng cho nhiều record trong cùng Factory vì không giữ record làm field. Factory không tự đánh giá ngày khi from được gọi.

- **Test liên quan**: VaccinationStateTest.factoryRebuildsAllConcreteStatesAndRejectsMissingState kiểm tra mapping bốn class, null status, ngưỡng -1. configurableThresholdAndZeroDaysWorkOnCreationAndReschedule xác nhận ngưỡng 10/0 đi qua các đường Context; các test State khác kiểm tra hành vi sau tra cứu.

- **Quan sát**: Nếu thêm enum mà quên map, from có thể trả null cho mã đó; bảng hiện tại đầy đủ. VaccinationView dùng literal 7 và listener dùng hằng 7 để lấy metadata; không phải chính bước phân loại ngày theo ngưỡng của cảnh báo, vốn đã tính trước. Không nên mô tả mọi Factory đều tự nhận cấu hình Spring.

- **Cách giải thích với giảng viên**: “Factory nối mã trạng thái lưu trong DB với lớp có hành vi. Nó nhận ngưỡng từ caller để dựng ScheduledState đúng cấu hình. Entity và DTO chỉ làm việc qua interface, không tự switch để chọn lớp.”

### src/main/java/com/petcare/domain/vaccination/VaccinationStatus.java

- **Loại và tầng**: Enum domain, mã lưu của bốn trạng thái tiêm phòng.

- **Mục đích**: Cung cấp tập mã hữu hạn, dùng thống nhất giữa entity, Factory, truy vấn, event và giao diện. Hành vi không đặt trực tiếp trong enum.

- **Tính năng và trách nhiệm**: Khai báo SCHEDULED, DUE_SOON, OVERDUE, COMPLETED theo thứ tự trong file; giúp so sánh/truyền trạng thái bằng kiểu thay vì chuỗi tùy ý.

- **Thành phần chính**: Không field hoặc method tự viết. Java cung cấp values(): VaccinationStatus[], valueOf(String): VaccinationStatus, name(): String; valueOf đòi tên chính xác. EnumType.STRING đặt tại VaccinationRecord.stateName, không nằm trong file enum.

- **Luồng hoạt động**: Record khởi tạo SCHEDULED rồi State trả mã mới. Factory tra mã; event lưu previousState/currentState; repository dùng COMPLETED để loại record đã tiêm và lọc cảnh báo; StaffPetHealthController nhận tham số status; VaccinationView chọn màu/nhãn. DashboardService dùng ngày và điều kiện chưa COMPLETED để đếm cảnh báo.

- **Phụ thuộc**: Không import ứng dụng. Nơi dùng trực tiếp gồm src/main/java/com/petcare/domain/VaccinationRecord.java; domain/vaccination/VaccinationState.java, AbstractVaccinationState.java, ActiveVaccinationState.java, ScheduledState.java, DueSoonState.java, OverdueState.java, CompletedState.java, VaccinationStateFactory.java; repository/VaccinationRecordRepository.java; scheduler/VaccinationScheduler.java; service/PetHealthService.java, DashboardService.java; dto/VaccinationView.java; event/VaccinationStatusChangedEvent.java; controller/StaffPetHealthController.java. Các path rút gọn lấy gốc src/main/java/com/petcare/.

- **Quy tắc nghiệp vụ và ràng buộc**: COMPLETED kết thúc; không có CANCELLED. Thứ tự enum không phải quy tắc chỉ được đi lần lượt: SCHEDULED có thể sang thẳng OVERDUE/COMPLETED, còn dời lịch có thể đưa State active về SCHEDULED.

- **Design pattern và kỹ thuật OOP**: Enum là dữ liệu của State pattern, các lớp State là hành vi. Javadoc tiếng Việt nêu rõ sự phân biệt này. Việc đổi hành vi nằm ở implementation, không phải chỉ thêm một giá trị enum.

- **Bảo mật, đồng thời, thời gian, dữ liệu**: Lưu STRING tránh phụ thuộc ordinal nhưng đổi tên mã có thể ảnh hưởng dữ liệu cũ. Enum không tự phân quyền, chuyển giờ hoặc khóa. Mã lưu có thể chưa được scheduler cập nhật tới hôm nay; trang cảnh báo có cách tính status hiển thị từ ngày mà không ghi entity.

- **Test liên quan**: VaccinationStateTest duyệt values để kiểm tra quyền/complete/reschedule/checkTime; PetHealthPersistenceTest.schedulerPersistsStateNamesPublishesOnceAndLeavesCompletedUntouched đọc SQL state_name=DUE_SOON. PetHealthWebTest.filtersCoverAllStorePetsAndAllStatuses kiểm tra đủ bộ lọc/màu/nút, PetHealthDemoTest.seededProfilesAndAdminDateSimulationPersistBoundaryTransitions kiểm tra mẫu có đủ bốn mã.

- **Quan sát**: Nhãn ở State, màu ở VaccinationView.COLORS; thêm enum cần đối chiếu các nơi này và query, không chỉ sửa file enum. Chuỗi ALERTS trong query là chế độ lọc tổng hợp của repository, không phải giá trị VaccinationStatus.

- **Cách giải thích với giảng viên**: “Enum giữ mã trạng thái được lưu, còn các lớp State xử lý hành vi. Nó được dùng chung cho Factory, truy vấn và sự kiện. Thứ tự enum không mô tả toàn bộ các chuyển đổi hợp lệ.”

## Những ranh giới cần đọc cùng nhau

| Ranh giới | Hành vi thực tế đã đối chiếu |
| --- | --- |
| Pet và OwnedPet | Pet là sản phẩm bán; OwnedPet là hồ sơ độc lập. fromCompletedOrder có kiểm tra và unit test, chưa thấy caller sản xuất tự động tạo hồ sơ khi hoàn tất mua. |
| Ngày sinh và ngày ghi nhận | OwnedPet.create đòi birthDate≤today; HealthRecord đòi date≥birthDate, service thêm date≤today; VaccinationRecord.complete đòi birthDate≤date≤today. |
| Ngày dời lịch | Domain cho phép sau/ngay ngày sinh kể cả đã qua today; VaccinationService yêu cầu ngày mới≥today và version còn khớp. |
| “Có thể hoàn tất” và quyền | Ba State active đều canComplete=true; chỉ STAFF/ADMIN được gọi complete qua service. CUSTOMER được xem/dời lịch của chính mình. |
| Mã lưu và mã hiển thị | Chi tiết dùng VaccinationView.from(record) theo mã lưu; cảnh báo dùng overload theo today/ngưỡng và query ngày. Hai cách đọc có thể khác nếu scheduler chưa cập nhật hoặc cấu hình ngưỡng đã thay. |
| Event và thông báo khách hàng | Entity chỉ xếp event khi đổi mã vào DUE_SOON/OVERDUE; repository phát; listener hiện ghi log sau commit. Không có email/SMS hay lưu thông báo khách trong listener đã đọc. |
| Mũi nhắc và idempotency | nextAnnualBooster chỉ tạo đề xuất năm+1. Service khóa pet/record, kiểm tra petId+tên vaccine+năm rồi mới lưu; annotation entity chưa có unique cho bộ này. |
| Đồng hồ thật và demo | Ngoài demo healthClock dùng Clock thật; trong demo MutableClock riêng chỉ tiến tới. DemoDateService chạy scheduler thành công/commit rồi mới công bố ngày, lỗi giữ Clock và DB trước đó. |
| Sinh lịch mẫu và lịch sử | Không suy diễn đã tiêm; administeredDate chỉ có khi complete. annualBoosterYears=3 là số mũi tương lai tạo lúc đăng ký, không giới hạn ba mũi cho cả đời thú. |
| Tiền và cân nặng | BigDecimal weight là kg, không dùng MoneyFormatter; nhóm domain này không chứa giá thanh toán. |

## Đường dẫn phụ thuộc đã đối chiếu

Các file sau được đọc hoặc tìm đúng lời gọi liên quan; không được tick thêm trong INDEX ở nhóm này.

| Đường dẫn từ gốc repo | Vai trò liên quan |
| --- | --- |
| src/main/java/com/petcare/service/OwnedPetService.java | Đăng ký đúng chủ, kiểm tra id null, lưu hồ sơ+lịch mẫu cùng giao dịch. |
| src/main/java/com/petcare/service/PetHealthService.java | Tạo/sửa/xem hồ sơ, thêm lịch khám, cảnh báo và kiểm tra phiên bản. |
| src/main/java/com/petcare/service/VaccinationService.java | Khóa pet rồi record; dời lịch, complete, chống trùng mũi nhắc kế tiếp. |
| src/main/java/com/petcare/service/CommerceLocks.java | Cơ chế khóa PESSIMISTIC_WRITE được các service sức khỏe gọi; đã đối chiếu trong nhóm lịch hẹn. |
| src/main/java/com/petcare/service/DashboardService.java | Đếm mũi/thú sắp hạn, quá hạn theo ngày và mã chưa COMPLETED. |
| src/main/java/com/petcare/service/DemoDateService.java | ADMIN giả lập ngày healthClock; điều phối scheduler và xử lý lỗi. |
| src/main/java/com/petcare/repository/OwnedPetRepository.java | Tìm hồ sơ theo chủ, seedKey và dấu nhận diện dữ liệu demo cũ. |
| src/main/java/com/petcare/repository/HealthRecordRepository.java | Lịch sử khám theo ngày giảm dần, id giảm dần. |
| src/main/java/com/petcare/repository/VaccinationRecordRepository.java | Timeline/cảnh báo, tra pet ID để khóa, kiểm tra mũi nhắc đã có. |
| src/main/java/com/petcare/scheduler/VaccinationScheduler.java | checkTime trong giao dịch, save khi mã đổi; bỏ COMPLETED. |
| src/main/java/com/petcare/config/VaccinationProperties.java | dueSoonDays mặc định 7, khoảng cấu hình 0..365; annualBoosterYears mặc định 3, khoảng 1..20. |
| src/main/java/com/petcare/config/AppointmentClockConfig.java | Clock giờ Việt Nam và healthClock theo profile. |
| src/main/java/com/petcare/config/MutableClock.java | Ngày demo không lùi; ngày tạm theo thread, chỉ công bố sau tác vụ thành công. |
| src/main/java/com/petcare/config/PetHealthDemoSeeder.java | Khóa chủ; nhận diện mẫu bằng key, nâng cấp mẫu cũ; tạo pet, lịch và hồ sơ khám minh họa. |
| src/main/java/com/petcare/event/VaccinationStatusChangedEvent.java | Lưu snapshot mã trước/sau, ngày quan sát, ngày hẹn, tên vaccine; ID đọc từ source sau persist. |
| src/main/java/com/petcare/event/VaccinationStatusChangedListener.java | @TransactionalEventListener ghi log sau commit. |
| src/main/java/com/petcare/dto/OwnedPetForm.java | Trường được nhập/sửa, version; không chứa ownerId hoặc seedKey. |
| src/main/java/com/petcare/dto/OwnedPetView.java | Dữ liệu hiển thị hồ sơ và chuyển sang form. |
| src/main/java/com/petcare/dto/HealthRecordForm.java | Validation ngày, chuỗi và cân nặng. |
| src/main/java/com/petcare/dto/HealthRecordView.java | Dữ liệu một lần khám từ getter entity. |
| src/main/java/com/petcare/dto/VaccinationView.java | Mã/nhãn/màu/khả năng, hai cách đọc status lưu hoặc tính theo ngày. |
| src/main/java/com/petcare/controller/OwnedPetController.java | Trang /my-pets và POST dời lịch của khách. |
| src/main/java/com/petcare/controller/StaffPetHealthController.java | /staff/health, thêm lịch khám, complete và dời lịch. |
| src/main/java/com/petcare/controller/PetHealthExceptionHandler.java | Chuyển lỗi nghiệp vụ/dữ liệu/xung đột sang thông báo và redirect. |
| src/main/java/com/petcare/controller/DemoDateController.java | Trang giả lập ngày /admin/demo/health chỉ có profile demo. |
| src/main/resources/templates/health/detail.html | Thông tin hồ sơ, timeline và lịch sử khám bằng th:text. |
| src/main/resources/templates/health/vaccination.html | Nút complete chỉ cho staff và canComplete; form dời gửi version, ngày tối thiểu today. |
| src/main/resources/application.properties | Cấu hình ngưỡng, số năm, scheduler và nationalized strings; không chép giá trị kết nối/bí mật. |
| src/main/java/com/petcare/domain/Subscription.java | Có quan hệ tùy chọn OwnedPet; không giải thích toàn bộ gói trong nhóm này. |

## Bằng chứng kiểm thử trong source

Các file test dưới đây thuộc src/test/java/com/petcare/. Tài liệu chỉ đối chiếu mã, chưa chạy lại test.

| File | Nhóm ca đã đối chiếu |
| --- | --- |
| PetHealthDomainTest.java | Chủ CUSTOMER/ngày sinh; chuẩn hóa dữ liệu khám/cân nặng; tạo hồ sơ độc lập từ đúng Pet trong đơn COMPLETED. |
| VaccinationStateTest.java | Biên ngày 8/7/1/0/-1; complete/cờ theo bốn State; 4 State × 4 mốc dời lịch = 16 tổ hợp, trong đó 4 từ COMPLETED bị từ chối; ngưỡng 0/10; dữ liệu sai không đổi record; Factory. |
| VaccinationScheduleTemplateTest.java | DOG/CAT, mốc 6/8/12 tuần, nhắc năm và 29/02; thú lớn đăng ký muộn; đúng ngày nhắc; giữ mũi cơ bản hôm nay/tương lai; loài không hỗ trợ; giới hạn 1..20. |
| VaccinationSchedulerTest.java | Clock cố định lúc UTC còn ngày trước nhưng Việt Nam sang ngày sau; save chỉ khi đổi mã; ngưỡng cấu hình và repository rỗng. |
| PetHealthPersistenceTest.java | Đăng ký+lưu lịch nguyên tử và quyền chủ; event có id; scheduler/lặp/rollback log; complete sinh mũi kế tiếp một lần, giữ mũi kế tiếp đã dời, rollback khi save lỗi; hai lần complete đồng thời. |
| PetHealthWebTest.java | Tạo/xem/sửa hồ sơ; form cũ, không đổi loài/ngày sinh, quyền sở hữu; complete/reschedule; thêm lịch sử; escape HTML, CSRF, bộ lọc và menu theo vai trò. |
| PetHealthDemoTest.java | Seed đủ bốn trạng thái; giả lập biên ngày; Clock sức khỏe tách lịch hẹn; lỗi scheduler rollback dữ liệu/không công bố ngày; đổi tên/nâng cấp key không tạo bản sao; ADMIN-only demo. |

Test H2 với MODE=MSSQLServer mô phỏng môi trường lưu trữ cho kiểm thử, không chứng minh toàn bộ hành vi khóa/cột Unicode trên SQL Server thật. Không đánh dấu các file test là đã giải thích xong chỉ vì chúng được đối chiếu ở đây.

## Quan sát nổi bật và việc cần xác minh

| Mức đáng chú ý | Quan sát | Phần cần xác minh |
| --- | --- | --- |
| Luồng nghiệp vụ chưa nối | fromCompletedOrder chỉ thấy caller ở unit test, chưa có service sản xuất gọi tự động. | [CẦN XÁC MINH] Có yêu cầu mua Pet phải tự sinh OwnedPet hay phương thức hiện chỉ là điểm mở rộng. |
| Thời gian và cấu hình | DUE_SOON/OVERDUE không tự lùi qua checkTime; trang cảnh báo tính theo ngày/ngưỡng, chi tiết đọc mã lưu. | [CẦN XÁC MINH] Khi đổi ngưỡng trong lúc chạy hoặc scheduler bị chậm, yêu cầu đồng nhất hai màn hình là gì. |
| Nhắc hằng năm | Năm+1 bám ngày sinh+12 tuần, không bám ngày thực tiêm; mũi sinh mới có thể vẫn quá hạn khi hoàn tất rất muộn. | [CẦN XÁC MINH] Đây có đúng ý đồ mô phỏng cho trường hợp bỏ lỡ nhiều năm; không tự diễn giải thành quy tắc thú y thực tế. |
| Domain và service | Domain cho reschedule ngày quá khứ sau sinh; service chặn trước today. HealthRecord tự nó chưa cấm tương lai; service có cấm. | Ranh giới đã có code/test; không ghi thành lỗi đã xác nhận hoặc âm thầm bổ sung quy tắc. |
| Tính nguyên tử Java | OwnedPet.updateDetails gán lần lượt, có thể đổi trường trước khi trường sau lỗi nếu gọi trực tiếp. | [CẦN XÁC MINH] Chưa thấy test riêng cho lỗi ở trường sau của updateDetails; rollback DB không phải hoàn tác mọi object ngoài giao dịch. |
| Event | Chỉ thông báo đổi mã vào sắp hạn/quá hạn, listener ghi log sau commit; giữ event đã xếp trước khi complete. | Không gọi đây là nhắc khách bằng email/SMS hoặc bảo đảm event luôn phản ánh mã cuối tại lúc xử lý. |
| Đồng thời và dữ liệu | Có version, khóa pet/record, kiểm tra tồn tại mũi năm; seed dùng key+khóa chủ nhưng entity chưa có unique cho key hoặc bộ mũi năm. | [CẦN XÁC MINH] Kiểm chứng tranh chấp/Unicode/nvarchar trên SQL Server thật; các luồng ghi trực tiếp bỏ qua service không được bảo đảm bởi riêng entity. |

## Kiểm chứng thủ công dành cho người dùng

Đây là hướng dẫn để người dùng kiểm chứng sau, không phải thao tác đã chạy. Dùng database demo riêng và cấu hình DB_URL, DB_USERNAME, DB_PASSWORD trong môi trường theo README, không chép giá trị thật vào tài liệu. Lệnh profile demo đã có trong README:

```powershell
mvn spring-boot:run '-Dspring-boot.run.profiles=demo'
```

1. Trên SQL Server, xem schema owned_pets, health_records, vaccination_records: kiểu nvarchar cho chuỗi, version, các khóa ngoại/index, precision/scale cân nặng. Nhập tên/mô tả tiếng Việt rồi đọc lại để kiểm tra dấu.
2. Với CUSTOMER, tạo hồ sơ DOG/CAT có ngày sinh phù hợp; đối chiếu số/mốc lịch với Clock và cấu hình. Thử thú lớn để thấy chỉ mũi nhắc gần nhất đã đến hạn cùng N mũi tương lai; loài không có mẫu không bị sinh lịch giả.
3. Mở hai form sửa cùng hồ sơ, lưu một rồi lưu bản cũ để kiểm tra lỗi version; thử đổi loài/ngày sinh và truy cập hồ sơ khách khác, xác nhận server từ chối.
4. Với STAFF/ADMIN, thêm bản ghi khám hợp lệ, thử ngày trước sinh/tương lai và cân nặng sai. Xác nhận khách chỉ xem lịch sử, không được thêm hoặc xác nhận đã tiêm.
5. Dời một lịch chưa hoàn tất, kiểm tra ngày mới từ today, trạng thái phân loại lại, version và nút. Complete rồi gửi lại thao tác, xác nhận bị từ chối và ngày đã tiêm giữ nguyên.
6. Complete mũi hằng năm từ hai phiên gần đồng thời; kiểm tra chỉ một mũi kế tiếp cho cùng pet/tên vaccine/năm, mũi đã có hoặc đã dời không bị ghi đè. Kiểm tra ngày năm nhuận bằng dữ liệu demo riêng phù hợp.
7. Trong demo, ADMIN dùng trang giả lập tiến tới ngưỡng 7 ngày, đúng ngày hẹn và ngày sau; so mã lưu/màu/nút và log sau commit. Lịch đã COMPLETED giữ nguyên; đồng hồ lịch hẹn không bị đổi. Không có chức năng lùi ngày demo qua luồng này.
8. Đổi tên thú mẫu rồi khởi động lại với demo để kiểm tra không tăng số hồ sơ/lịch khám/lịch tiêm theo seedKey. Không xóa dữ liệu đang dùng để thử. Các ca lỗi giả lập và rollback chi tiết có trong test source; lượt tài liệu này không thực thi chúng.

## Điểm dừng của nhóm

Đã giải thích đủ 14/14 file của nhóm. Cộng ba nhóm trước: 65/457 file nguồn đã có phần giải thích, còn 392; domain đạt 65/95, còn 30. Nhóm tiếp theo trong INDEX là 12 file thân thiết và giảm giá trong 01-domain-05-than-thiet-giam-gia.md. Tài liệu tổng hợp cuối và COVERAGE.md chưa được lập vì toàn bộ dự án chưa hoàn tất.
