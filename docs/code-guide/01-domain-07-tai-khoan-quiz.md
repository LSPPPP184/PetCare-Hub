# 01 — Domain: tài khoản và quiz

Nhóm này giải thích 7 file còn lại của domain, tiếp sau [gói chăm sóc](01-domain-06-goi-cham-soc.md). Tiến độ ở [INDEX.md](INDEX.md). Đã đọc toàn bộ 7 file nguồn; caller và các ca test liên quan được đọc để đối chiếu, không tự tick như đã có phần giải thích riêng.

Không chạy ứng dụng, Maven, test, seed hay lệnh Git thay đổi trạng thái. Các test nêu dưới đây là bằng chứng từ source, không phải kết quả chạy mới. Không chép mật khẩu, hash hoặc giá trị kết nối vào tài liệu.

## Thuật ngữ và ranh giới trách nhiệm

| Thuật ngữ | Ý nghĩa trong nhóm |
| --- | --- |
| Entity / embeddable | User, QuizResult có identity và bảng riêng; QuizMatchSnapshot là giá trị được JPA nhúng trong collection của QuizResult, không có ID riêng. |
| Record / defensive copy | ProfileAddress là record gồm String bất biến; QuizResult sao QuizAnswers ở cả đầu vào và getter để caller không sửa ngược câu trả lời đã giữ. |
| Snapshot | Quiz lưu tên, điểm, lý do và lời giải thích lúc làm; đơn hàng lưu liên hệ giao hàng riêng. Sửa danh mục/hồ sơ không tự viết lại các bản chụp đó. |
| DTO / Bean Validation | DTO chứa dữ liệu form hoặc view; annotation và validator kiểm tra trước khi service cập nhật. Annotation cột database không thay thế validation nghiệp vụ. |
| Revision / cập nhật có điều kiện | profileRevision là số phiên bản riêng cho hồ sơ. UPDATE chỉ thành công khi ID và revision khớp; số dòng cập nhật cho biết có xung đột hay không. |
| @Version | Cơ chế phiên bản tự động của JPA. User không có annotation này; không được gọi profileRevision là phiên bản tự động của Hibernate. |
| @Modifying / clearAutomatically | Repository chạy câu lệnh UPDATE thay vì sửa entity qua setter, rồi clear persistence context để tránh đọc lại object cũ còn được quản lý. |
| LAZY / @ElementCollection / @OrderColumn | Quan hệ có thể tải muộn; collection lưu các giá trị phụ thuộc chủ; rank_index giữ thứ tự danh sách match đã chụp. |
| Principal / authority / CSRF | Principal nhận diện phiên đăng nhập; authority phục vụ kiểm tra quyền; CSRF bảo vệ POST. ID gửi kèm form không được dùng để chọn tài khoản cập nhật. |
| BCrypt / PasswordEncoder | Bộ mã hóa được gọi ở luồng đăng ký; constructor User chỉ nhận chuỗi đã được caller chuẩn bị, không tự mã hóa. |
| Strategy | MatchingService chọn thuật toán qua MatchingStrategy; QuizResult lưu key/label và kết quả, không tự chạy thuật toán. |
| Clock | Nguồn thời gian được inject vào listener/service. User và QuizResult nhận LocalDateTime đã tính, không tự gọi now(). |

Đường dẫn rút gọn trong phần phụ thuộc lấy gốc `src/main/java/com/petcare/`; tên test lấy gốc `src/test/java/com/petcare/`, riêng RegistrationRequestTest nằm trong `dto/`. Getter Lombok trả đúng kiểu field, không sinh setter. Chỉ nêu tên cột tường minh khi annotation có ghi name.

## Hai luồng cần phân biệt

```mermaid
sequenceDiagram
    actor U as Nguoi dung
    participant C as AccountController
    participant S as AccountService
    participant R as UserRepository
    participant DB as Database
    U->>C: POST form + profileRevision
    C->>C: Bind danh sach truong cho phep, validate
    C->>S: updateMine(form)
    S->>S: Lay tai khoan tu phien, validate lai
    S->>R: updateProfile(id tu phien, revision, cac truong ho so)
    R->>DB: UPDATE WHERE id va revision khop
    DB-->>R: So dong da cap nhat
    R-->>S: updated
    alt updated bang 1
        S-->>C: Thanh cong
        C-->>U: Chuyen ve /account
    else updated khac 1
        S-->>C: ProfileConflictException
        Note over C,U: GlobalExceptionHandler tra account/conflict, HTTP 409
    end
```

Sơ đồ mô tả nhánh form hợp lệ; lỗi validation hiển thị lại form, không vào UPDATE. Câu lệnh tăng revision nằm cùng UPDATE có điều kiện, không phải đọc rồi tăng bằng hai bước rời.

| Ngữ cảnh quiz | Cách giữ dữ liệu | Cách hiển thị sau khi thú bị ẩn/giữ chỗ/bán |
| --- | --- | --- |
| Khách chưa đăng nhập | QuizResult tạm có owner=null; chuyển thành QuizReport trong session latestQuiz, không save lịch sử | /quiz/results lọc các thú không còn bán, giữ điểm/thứ tự phần còn lại, không chấm lại. |
| CUSTOMER, STAFF, ADMIN đã đăng nhập | Lưu QuizResult có owner vào database và QuizReport vào session | Trang kết quả hiện tại vẫn lọc; trang lịch sử giữ nguyên snapshot, thêm nhãn “Không còn bán” và bỏ liên kết chi tiết cho thú tương ứng. |

QuizMatchSnapshot vẫn lưu explanation, nhưng template kết quả hiện tại không hiển thị công thức/điểm thành phần. Đây là dữ liệu phần trăm phù hợp, không phải tiền; quy tắc MoneyFormatter vẫn áp dụng cho các số tiền ở luồng khác.

## Giải thích từng file

### src/main/java/com/petcare/domain/PhoneNumber.java

1. **Loại và tầng:** Lớp tiện ích final trong domain, chứa quy tắc điện thoại dùng chung; không phải entity hoặc value object giữ một số cụ thể.

2. **Mục đích:** Thống nhất chuẩn hóa và kiểm tra điện thoại cho đăng ký, hồ sơ, checkout và các đường tạo đơn.

3. **Tính năng và trách nhiệm:** Chuẩn hóa khoảng trắng; hỗ trợ số tùy chọn hoặc bắt buộc; trả thông báo validation hoặc ném lỗi khi phải chốt điện thoại người nhận.

4. **Thành phần chính:** public static final int MAX_LENGTH=20. private static final Pattern FORMAT dùng lookahead đếm 8–20 chữ số ASCII [0-9], cho một dấu + tùy chọn ở đầu và các ký tự chữ số, dấu cách, ngoặc tròn, gạch nối; có nhánh chuỗi rỗng. Constructor private. normalize(String): String trả null nếu null; ngược lại strip đầu/cuối rồi replaceAll với regex \\s+ thành một dấu cách. validationError(String,boolean required): String chuẩn hóa, kiểm tra null/rỗng, độ dài tổng tối đa 20, rồi matcher.matches; trả null nếu hợp lệ, hoặc thông báo tương ứng “Vui lòng nhập số điện thoại người nhận.”, “Số điện thoại tối đa 20 ký tự.”, “Số điện thoại không hợp lệ.” requireRecipient(String): String gọi validationError với required=true, sai thì PurchaseException, đúng thì trả normalize(value).

5. **Luồng hoạt động:** RegistrationRequest.setPhone chuẩn hóa ngay khi nhận; PhoneValidator kiểm tra qua validationError. AccountForm giữ nguyên giá trị người dùng nhập để hiển thị lỗi, AccountService chỉ chuẩn hóa lúc lưu và đổi chuỗi trống thành null qua ProfileAddress.optional. CheckoutForm cũng giữ giá trị nhập; Order.fromCart gọi requireRecipient để lưu bản chụp đã chuẩn hóa. SubscriptionService kiểm tra điện thoại hồ sơ trước khi đặt đơn gia hạn.

6. **Phụ thuộc:** java.util.regex.Pattern, domain/purchase/PurchaseException.java. Caller: dto/RegistrationRequest.java, dto/validation/PhoneValidator.java, service/AccountService.java, service/SubscriptionService.java, domain/Order.java. Order dùng cả MAX_LENGTH cho cột recipient_phone. AccountForm/CheckoutForm dùng validator gián tiếp.

7. **Quy tắc nghiệp vụ và ràng buộc:** Đếm chữ số và giới hạn tổng ký tự là hai điều kiện cùng áp dụng: dấu +, ngoặc, gạch, khoảng trắng đều chiếm độ dài 20. Đăng ký/hồ sơ cho phép trống; người nhận đơn mới bắt buộc. normalize không bỏ ký tự định dạng và không chuyển đầu số quốc gia; đầu vào trắng thành chuỗi rỗng, không tự thành null.

8. **Design pattern và kỹ thuật OOP:** Đóng gói quy tắc trong utility với constructor private, field Pattern dùng chung và phương thức static. Không gán nhãn State/Strategy cho lớp này; các tầng dùng một bộ quy tắc để tránh khác biệt validation.

9. **Bảo mật, đồng thời, thời gian, dữ liệu:** Không xác thực quyền sở hữu số, không gửi OTP, không gọi mạng và không kiểm chứng số tồn tại. Không dùng Clock hoặc persistence. Thông báo không chèn lại giá trị điện thoại người dùng. Chỉ cho chữ số ASCII; việc escape HTML vẫn thuộc template, không dựa riêng vào regex.

10. **Test liên quan:** dto/RegistrationRequestTest.acceptsOptionalOrValidPhone, rejectsInvalidPhone, normalizesWhitespace; CheckoutPhoneTest.formAcceptsRegistrationFormatsAndOrderStoresNormalizedSnapshot và formAndDomainRejectMissingOrInvalidPhone; AccountWebTest.existingPhoneRuleRejectsInvalidValues, acceptedPhoneFormatsUseExactlyTheSharedNormalization. Các ca bao gồm tab/xuống dòng, dấu + sai vị trí, thiếu chữ số, quá chiều dài và chữ số toàn chiều rộng.

11. **Quan sát:** Đây là quy tắc cú pháp của dự án, không phải chuẩn hóa E.164 hay kiểm tra đầu số Việt Nam. Regex cho ngoặc tròn như ký tự cho phép, không kiểm tra ngoặc có cân bằng hay không. validationError không mutate form, nên vẫn có thể hiển thị lại nguyên văn đầu vào khi lỗi.

12. **Cách giải thích với giảng viên:** “PhoneNumber tập trung quy tắc chung cho mọi nơi dùng điện thoại. Nó tách chuẩn hóa, kiểm tra số tùy chọn và chốt số người nhận bắt buộc. Order gọi lại ở domain để không chỉ dựa vào validation trên giao diện.”

### src/main/java/com/petcare/domain/ProfileAddress.java

1. **Loại và tầng:** Record thuộc domain, mô tả địa chỉ hồ sơ bằng bốn phần; không có annotation @Embeddable hay bảng riêng.

2. **Mục đích:** Gom chuẩn hóa và phép kiểm tra đầy đủ để hồ sơ và gợi ý checkout dùng cùng cách hiểu địa chỉ.

3. **Tính năng và trách nhiệm:** Chuẩn hóa từng thành phần tùy chọn; phân biệt rỗng toàn bộ với đầy đủ; ghép chuỗi chỉ khi đủ bốn phần.

4. **Thành phần chính:** Bốn component String: street, ward, district, city; Java sinh accessor cùng tên, equals/hashCode/toString. Compact constructor áp dụng optional cho cả bốn. public static optional(String): String trả null nếu null hoặc isBlank, ngược lại strip; không gộp khoảng trắng bên trong. isEmpty(): boolean khi cả bốn đều null. isComplete(): boolean khi cả bốn khác null. formatted(): String nối street, ward, district, city bằng dấu phẩy và một dấu cách nếu complete; không đủ thì trả null.

5. **Luồng hoạt động:** User.getAddress dựng record mới từ bốn cột User. AccountProfileValidator dùng record để kiểm tra: trống hết thì hợp lệ, có phần nào thì phải đủ, đồng thời kiểm tra độ dài. AccountService tạo record rồi gửi component cho updateProfile. CommerceService.checkoutForm lấy formatted làm gợi ý giao hàng; người dùng được sửa riêng cho đơn.

6. **Phụ thuộc:** Chỉ dùng String trong Java. Caller: domain/User.java, dto/validation/AccountProfileValidator.java, service/AccountService.java; dto/AccountView.java giữ record để hiển thị, dto/AccountForm.java đọc component. service/CommerceService.java và config/AccountDemoSeeder.java dùng qua User.getAddress. optional cũng được AccountService dùng cho điện thoại đã chuẩn hóa.

7. **Quy tắc nghiệp vụ và ràng buộc:** Bản thân constructor chấp nhận địa chỉ thiếu phần; luật “trống hết hoặc đủ bốn phần” và giới hạn 200/100/100/100 nằm ở validator của AccountForm, không ở record. Địa chỉ không đầy đủ không được ghép thành gợi ý checkout. formatted không tự kiểm tra tên địa phương tồn tại hoặc escape HTML.

8. **Design pattern và kỹ thuật OOP:** Value object bằng record gồm các String bất biến; các phép kiểm tra tập trung giúp caller không lặp điều kiện bốn trường. Đây không phải entity có vòng đời hay State pattern.

9. **Bảo mật, đồng thời, thời gian, dữ liệu:** Không chứa ID người dùng, không tự kiểm tra quyền. Record không có Clock hoặc transaction. Dữ liệu tiếng Việt lưu ở các cột User có @Nationalized; record chỉ giữ giá trị. toString tự sinh có thể chứa địa chỉ, không nên coi là dữ liệu vô danh để log.

10. **Test liên quan:** AccountWebTest.normalizedProfilePersistsUnicodeAndClearingReallyStoresNull, invalidFieldsShowVietnameseErrorsAndKeepRawInput, fieldLengthsAreEnforcedOnServer, directoryAndCheckoutReflectUpdatesWhileExistingOrderKeepsDeliverySnapshot và checkoutOverridesAreSnapshotsAndNeverWriteBackToProfile. AccountSchemaTest.startupKeepsOldDataAndAddsOnlyNullableProfileColumns đối chiếu bản ghi cũ không có địa chỉ.

11. **Quan sát:** getAddress trả record mới nên sửa một AccountForm không tự đổi User. Địa chỉ hồ sơ là nguồn gợi ý cho đơn mới; Order đã có shippingAddress riêng không bị đổi khi hồ sơ được sửa. Không nhầm optional với PhoneNumber.normalize: một hàm chỉ strip, hàm kia còn gộp regex khoảng trắng.

12. **Cách giải thích với giảng viên:** “ProfileAddress là giá trị địa chỉ gồm bốn phần đã bỏ khoảng trắng ngoài. Record có thể biểu diễn địa chỉ trống hoặc thiếu, còn validator quyết định form có hợp lệ để lưu hay không. Checkout chỉ lấy chuỗi gợi ý khi địa chỉ đầy đủ.”

### src/main/java/com/petcare/domain/ProfileConflictException.java

1. **Loại và tầng:** Ngoại lệ domain kế thừa RuntimeException, dành cho xung đột lưu hồ sơ.

2. **Mục đích:** Báo form dùng revision cũ để giao diện yêu cầu tải lại, tránh ghi đè âm thầm dữ liệu vừa lưu.

3. **Tính năng và trách nhiệm:** Giữ thông báo cố định bằng tiếng Việt; không giữ form, User, revision hay dữ liệu cá nhân trong field.

4. **Thành phần chính:** Chỉ có public ProfileConflictException() gọi super với thông báo “Hồ sơ vừa được thay đổi. Vui lòng tải lại trang Tài khoản của tôi trước khi lưu.” Không field, constructor nhận dữ liệu hoặc phương thức riêng khác; getMessage và hành vi ngoại lệ kế thừa từ RuntimeException.

5. **Luồng hoạt động:** AccountService.updateMine nhận số dòng từ UserRepository.updateProfile. Khi updated!=1, service ném ngoại lệ. GlobalExceptionHandler.profileConflict trả view account/conflict và HTTP 409; template hiển thị lời giải thích riêng cùng liên kết /account, không đưa dữ liệu form cũ lên thông báo lỗi.

6. **Phụ thuộc:** java.lang.RuntimeException. Caller ném: service/AccountService.java; nơi xử lý HTTP: controller/GlobalExceptionHandler.java; trang tương ứng: src/main/resources/templates/account/conflict.html. Repository chỉ trả số dòng, không tự ném loại ngoại lệ này.

7. **Quy tắc nghiệp vụ và ràng buộc:** Thông báo của exception không tự thực hiện so sánh phiên bản; điều kiện nguyên tử nằm trong query. updated khác 1 được coi là xung đột, không chứng minh nguyên nhân duy nhất luôn là người dùng vừa lưu ở tab khác.

8. **Design pattern và kỹ thuật OOP:** Kế thừa RuntimeException để tạo loại lỗi nghiệp vụ riêng; đa hình/dispatch exception handler chọn trang cho đúng loại lỗi. Đây không phải State pattern hoặc cơ chế @Version.

9. **Bảo mật, đồng thời, thời gian, dữ liệu:** Nội dung lỗi không có địa chỉ, email, số điện thoại hay mật khẩu. Handler riêng không log exception/form và không đính kèm dữ liệu cá nhân. Transaction ở updateMine áp dụng quy tắc rollback của runtime exception; trang 409 không tự thử ghi lại với revision mới.

10. **Test liên quan:** AccountWebTest.staleFormGetsGlobalConflictAndDoesNotOverwriteNewData xác nhận HTTP 409, đúng view và dữ liệu mới không bị ghi đè. AccountConcurrencyTest.simultaneousSavesCannotSilentlyOverwriteEachOther kiểm tra hai giao dịch cùng revision chỉ một thành công.

11. **Quan sát:** Lỗi validation và xung đột là hai luồng khác nhau: form thiếu revision bị validation chặn, form có revision cũ đi tới query rồi nhận xung đột. Thông báo trong exception và văn bản template không giống nguyên văn nhau nhưng cùng hướng dẫn tải lại.

12. **Cách giải thích với giảng viên:** “ProfileConflictException báo rằng lần lưu với phiên bản đang có không thành công. Repository so revision ngay trong UPDATE, service chuyển kết quả không khớp thành ngoại lệ. Handler trả trang 409 để người dùng tải lại và kiểm tra thay đổi.”

### src/main/java/com/petcare/domain/QuizMatchSnapshot.java

1. **Loại và tầng:** Lớp @Embeddable thuộc domain, một phần tử kết quả chụp trong collection của QuizResult; không phải entity Pet hay bảng có ID riêng.

2. **Mục đích:** Giữ thông tin đã được tính lúc làm quiz, để thay đổi tên/hồ sơ/thông số thú sau đó không viết lại nội dung lịch sử.

3. **Tính năng và trách nhiệm:** Chuyển MatchResult thành ID tham chiếu và các giá trị tên, điểm, lý do, lời giải thích dạng văn bản.

4. **Thành phần chính:** Năm field private: Long petId không annotation quan hệ; String petName có @Column(length=255,nullable=false); double scorePercent; String reasons length=2000,nullable=false; String explanation length=3000,nullable=false. @Getter sinh getter các field; constructor JPA không tham số protected. public QuizMatchSnapshot(MatchResult result) lấy result.pet().getId()/getName(), scorePercent(); nối result.reasons() bằng ký tự xuống dòng; explanation là result.formula() + xuống dòng + các MatchComponent.explanation() nối xuống dòng qua Collectors.joining.

5. **Luồng hoạt động:** MatchingService lấy tối đa ba MatchResult theo Strategy rồi tạo QuizResult. Constructor QuizResult chuyển từng phần tử thành QuizMatchSnapshot theo thứ tự đầu vào; JPA lưu vào quiz_matches. QuizReport.from đọc getter, tách reasons theo xuống dòng thành danh sách, giữ explanation để mang dữ liệu chụp ra ngoài.

6. **Phụ thuộc:** dto/MatchResult.java trực tiếp; gọi các accessor/formula và MatchComponent.explanation thông qua kết quả. JPA, Lombok, Collectors. Caller trực tiếp domain/QuizResult.java; dto/QuizReport.java đọc dữ liệu; service/ProductDeletionPolicy.java truy vấn scalar petId thông qua q.matches để chặn xóa thú có lịch sử.

7. **Quy tắc nghiệp vụ và ràng buộc:** Đây là giá trị đã chụp, không tính lại điểm và không tham chiếu Pet bằng ManyToOne. scorePercent đã được MatchResult kiểm tra hữu hạn trong [0,100] ở luồng chuẩn; constructor snapshot không tự kiểm tra lại. Giới hạn số match nằm ở service, không phải ở lớp này.

8. **Design pattern và kỹ thuật OOP:** Đóng gói field và không setter công khai; snapshot tách kết quả khỏi entity danh mục đang thay đổi. Pattern Strategy tạo MatchResult ở tầng service, lớp này chỉ giữ kết quả. Phụ thuộc domain→DTO hiện có được DomainDependencyTest liệt kê ngoại lệ theo đúng file/import.

9. **Bảo mật, đồng thời, thời gian, dữ liệu:** petId chỉ là Long nên annotation không tạo FK sang Pet. Quy tắc chống xóa tham chiếu nằm ở ProductDeletionPolicy; không diễn giải sự tồn tại scalar thành bảo đảm referential integrity của database. Chuỗi có dấu dựa cấu hình nationalized chung; template dùng th:text cho tên/lý do. Không Clock, transaction hoặc phân quyền riêng trong snapshot.

10. **Test liên quan:** MatchingWebTest.authenticatedRolesSaveHistoryAndViewTheirOwnSnapshot, historyPreservesSnapshotButUnavailablePetsHaveBadgeAndNoDetailLink và resultCardKeepsHalfCentRoundingAndExplanationRemainsInSnapshotOnly kiểm tra giữ nội dung sau sửa danh mục, nhãn hiện tại và lời giải thích vẫn nằm trong snapshot. ProductLifecycleIntegrationTest.quizScalarReferenceBlocksPetDeletionAndKeepsProfile kiểm tra chặn xóa tham chiếu scalar. DomainDependencyTest.domainDoesNotDependOnMoneyFormatterOrIntroduceNewPresentationImports đối chiếu phụ thuộc hiện có.

11. **Quan sát:** [CẦN XÁC MINH] constructor không kiểm tra độ dài reasons/explanation trước khi lưu vào các cột 2000/3000; cần ca dữ liệu dài để kiểm chứng giới hạn thực tế, không khẳng định đang xảy ra lỗi. Dùng xuống dòng làm dấu phân tách không lưu cấu trúc lý do/điểm thành phần thành các bảng riêng. Giao diện hiện tại không hiện explanation dù dữ liệu được lưu.

12. **Cách giải thích với giảng viên:** “QuizMatchSnapshot lưu tên, điểm và lý do tại thời điểm làm quiz. Nó giữ ID thú như một số tham chiếu, không giữ entity Pet sống, nên sửa danh mục không đổi lịch sử. Lớp chỉ chụp kết quả; thuật toán ghép đôi nằm ở Strategy.”

### src/main/java/com/petcare/domain/QuizResult.java

1. **Loại và tầng:** Entity domain ánh xạ bảng quiz_results, chủ của bộ câu trả lời và danh sách snapshot kết quả.

2. **Mục đích:** Lưu một lần làm quiz cùng chủ sở hữu, thuật toán đã chọn và thời điểm, để đọc lại lịch sử đúng dữ liệu lúc làm.

3. **Tính năng và trách nhiệm:** Chụp câu trả lời, key/label Strategy và thứ tự match; cung cấp getter tránh sửa trực tiếp answers hoặc cấu trúc danh sách từ ngoài.

4. **Thành phần chính:** Long id có @Id/IDENTITY. User owner là ManyToOne LAZY optional=false, @JoinColumn(nullable=false) nhưng không khai báo name. @Embedded QuizAnswers answers. String strategyKey không null length=30; strategyLabel không null length=100. LocalDateTime createdAt không null. List<QuizMatchSnapshot> matches khởi tạo ArrayList, @ElementCollection qua @CollectionTable(name=quiz_matches,joinColumns=@JoinColumn(name=quiz_id)), @OrderColumn(name=rank_index). @Getter và constructor JPA protected. Public QuizResult(User,QuizAnswers,String key,String label,LocalDateTime,List<MatchResult>) gán owner/key/label/time, answers.copy(), map từng match thành QuizMatchSnapshot rồi addAll. getAnswers(): QuizAnswers trả answers.copy(); getMatches(): List<QuizMatchSnapshot> trả List.copyOf(matches), không copy từng snapshot.

5. **Luồng hoạt động:** MatchingService.submit validate câu trả lời, chọn Strategy, tra owner từ email nếu đã đăng nhập, lấy kết quả và limit(3), tính LocalDateTime.now(clock), tạo QuizResult. Có owner thì history.save; khách chưa đăng nhập chỉ dùng object tạm để tạo QuizReport, nên id/owner có thể null trong bộ nhớ mà không ghi database. Controller giữ report trong session. Đọc lịch sử dùng query theo owner.email; detail fetch matches rồi tạo DTO trong transaction readOnly.

6. **Phụ thuộc:** User, QuizMatchSnapshot, dto/QuizAnswers.java, dto/MatchResult.java và Java/JPA/Lombok. Caller tạo sản xuất: service/MatchingService.java. repository/QuizResultRepository.java lưu và lọc lịch sử; dto/QuizReport.java đọc; repository cũng dựng dto/QuizSummary.java cho trang tóm tắt. ProductDeletionPolicy kiểm tra các match scalar. Các import DTO của file nằm trong danh sách ngoại lệ hiện có của DomainDependencyTest.

7. **Quy tắc nghiệp vụ và ràng buộc:** Owner bắt buộc ở mapping khi persist, nhưng constructor cho object khách có owner=null. Constructor không tự giới hạn ba match, kiểm tra vai trò, key hợp lệ, ngày hay độ dài chuỗi; service và mapping chịu phần tương ứng. rank_index bảo toàn thứ tự đã chụp, không tự sắp xếp theo điểm khi đọc.

8. **Design pattern và kỹ thuật OOP:** Đóng gói và defensive copy bảo vệ QuizAnswers mutable ở cả lúc nhận và lúc trả. List.copyOf bảo vệ cấu trúc list; từng snapshot hiện chỉ có getter công khai. Không phải State; Strategy được chọn/chạy bên ngoài, entity chỉ ghi danh tính và kết quả thuật toán.

9. **Bảo mật, đồng thời, thời gian, dữ liệu:** Quyền xem lịch sử không nằm trong entity: controller lấy email từ Principal, repository detail lọc cả id và owner.email. Mọi vai trò đăng nhập có lịch sử riêng; không dùng quyền ADMIN để xem tùy ý lịch sử người khác ở endpoint này. Không @Version hoặc field chống submit lặp; mỗi submit đăng nhập là lần làm mới. Collection tải LAZY theo mặc định, không nên coi entity là DTO trả trực tiếp. Clock truyền từ service; entity không tự lấy giờ.

10. **Test liên quan:** MatchingServiceTest.configuredStrategyAndInjectedClockAreUsedWithoutSavingGuest xác nhận Clock/chiến lược mặc định và không save khách. MatchingWebTest.guestCompletesQuizGetsTopThreeCardsWithoutFormulaOrDatabaseHistory, authenticatedRolesSaveHistoryAndViewTheirOwnSnapshot và historyPreservesSnapshotButUnavailablePetsHaveBadgeAndNoDetailLink đối chiếu top ba, lưu theo vai trò, không xem lịch sử của người khác và tính ổn định snapshot.

11. **Quan sát:** Câu trả lời được copy rõ ràng; các test đã đọc chủ yếu chứng minh snapshot không đổi khi sửa danh mục. [CẦN XÁC MINH] chưa thấy ca trực tiếp cố sửa QuizAnswers đầu vào/getter hoặc List trả về để kiểm tra hợp đồng defensive copy trong nhóm test Matching đã tìm. currentResults tạo DTO lọc thú không còn bán, không xóa match khỏi entity lịch sử; hai cách đọc không mâu thuẫn.

12. **Cách giải thích với giảng viên:** “QuizResult lưu một lần làm quiz, gồm câu trả lời đã copy và kết quả đã chụp theo đúng thứ tự. Khách chưa đăng nhập chỉ dùng object tạm, còn tài khoản đăng nhập được lưu lịch sử có owner. Service chọn Strategy và thời gian; entity chịu trách nhiệm giữ dữ liệu của lần làm đó.”

### src/main/java/com/petcare/domain/Role.java

1. **Loại và tầng:** Enum domain biểu diễn vai trò tài khoản; không phải entity hoặc lớp quản lý session.

2. **Mục đích:** Cung cấp ba mã vai trò thống nhất để User lưu và các tầng kiểm tra quyền.

3. **Tính năng và trách nhiệm:** Đóng tập giá trị thành ADMIN, STAFF, CUSTOMER; không có GUEST và không có field nhãn tiếng Việt.

4. **Thành phần chính:** Khai báo public enum Role { ADMIN, STAFF, CUSTOMER }. Không constructor, field hoặc phương thức viết tay. Java sinh values(): Role[], valueOf(String): Role và kế thừa name(): String cùng hành vi enum. Thứ tự khai báo không tự tạo cấp bậc quyền.

5. **Luồng hoạt động:** User lưu role bằng EnumType.STRING. DatabaseUserDetailsService dùng user.getRole().name() đưa vào builder.roles để Spring Security tạo authority có tiền tố ROLE_. SecurityConfig dùng hasRole/hasAnyRole và CommerceAccess kiểm tra role lấy từ database. AccountView.getRoleLabel ánh xạ sang nhãn Việt; nhãn không nằm trong enum.

6. **Phụ thuộc:** Không import riêng. Được dùng bởi User, các domain yêu cầu CUSTOMER/STAFF, service/RegistrationService.java, service/CommerceAccess.java, service/AccountService.java, repository/UserRepository.java, dto/AccountView.java và các seeder. config/SecurityConfig.java dùng tên vai trò dạng chuỗi; service/DatabaseUserDetailsService.java chuyển mã từ User sang authority.

7. **Quy tắc nghiệp vụ và ràng buộc:** Đăng ký công khai gán CUSTOMER ở service, không nhận role từ form. Cả ba vai trò có /account và lịch sử quiz riêng. STAFF/ADMIN xem danh bạ khách; CUSTOMER không được. ADMIN không mặc nhiên được dùng các luồng chỉ hasRole(CUSTOMER); mỗi endpoint/service quyết định rõ.

8. **Design pattern và kỹ thuật OOP:** Enum cung cấp tập giá trị có kiểu và so sánh bằng ==. Đây là dữ liệu phân quyền, không phải State chuyển đổi vòng đời; dự án không có phương thức đổi Role trong enum.

9. **Bảo mật, đồng thời, thời gian, dữ liệu:** Khách chưa đăng nhập là trạng thái phiên, không phải giá trị GUEST trong database. Không đặt niềm tin vào role do request gửi: allowlist binder và service đăng ký quyết định trường được phép. Enum không tự xác thực, mã hóa, giữ khóa hoặc lấy giờ.

10. **Test liên quan:** StageOneTest.registrationAndDuplicate và rolesAndPublicPages kiểm tra role CUSTOMER bất chấp tham số yêu cầu nâng quyền, cùng quyền ADMIN/STAFF. AccountWebTest.allRolesSeeAndEditOnlyOwnAccountEvenWhenAnotherIdIsSubmitted và customerDirectoryPermissionsAndReadOnlyRoutes kiểm tra hồ sơ/danh bạ. MatchingWebTest.authenticatedRolesSaveHistoryAndViewTheirOwnSnapshot kiểm tra cả ba vai trò có lịch sử riêng.

11. **Quan sát:** Mã lưu là ADMIN/STAFF/CUSTOMER, authority là ROLE_ADMIN/ROLE_STAFF/ROLE_CUSTOMER; không thêm tiền tố vào giá trị enum. Không suy ra thứ tự ưu tiên hoặc quan hệ kế thừa quyền từ ordinal. Đổi tên enum phải xem lại dữ liệu và chuỗi cấu hình đang dùng.

12. **Cách giải thích với giảng viên:** “Role là ba mã vai trò có kiểu, không phải cơ chế xác thực tự thân. Spring Security và service dùng chúng để quyết định quyền cho từng luồng. Khách chưa đăng nhập không có một Role GUEST trong User.”

### src/main/java/com/petcare/domain/User.java

1. **Loại và tầng:** Entity domain trong bảng users, lưu tài khoản và thông tin hồ sơ dùng chung cho các luồng.

2. **Mục đích:** Giữ identity, tên, email, giá trị mật khẩu đã mã hóa từ caller, điện thoại, địa chỉ, revision hồ sơ, vai trò và ngày tạo.

3. **Tính năng và trách nhiệm:** Ánh xạ dữ liệu tài khoản; cung cấp getter, ghi ngày tạo một lần nếu chưa có và dựng ProfileAddress. Không tự đăng ký, mã hóa, xác thực hay cập nhật hồ sơ theo form.

4. **Thành phần chính:** Các thành phần đầy đủ:
    - Long id có @Id/IDENTITY. String fullName không null length=100; String email không null unique=true length=254; String password không null length=60; String phone nullable length=20.
    - String street length=200, ward/district/city mỗi trường length=100; cả bốn nullable, có @Nationalized. Long profileRevision nullable, không @Version; Javadoc giải thích dành riêng cho hồ sơ và tương thích bảng cũ.
    - Role role lưu EnumType.STRING không null length=20. LocalDateTime createdAt không null, updatable=false.
    - @EntityListeners(UserTimestampListener.class); @Getter sinh getter cho các field, kể cả password và revision; @NoArgsConstructor(PROTECTED) dành cho JPA, không @Setter.
    - public User(String fullName,String email,String password,String phone,Role role) chỉ gán năm tham số; các phần địa chỉ, revision, createdAt chưa được gán và mặc định null. Không normalize, kiểm tra BCrypt, validate độ dài hoặc save trong constructor.
    - recordCreatedAt(LocalDateTime time): void chỉ gán khi createdAt==null; nếu đã có giá trị thì giữ nguyên. Không kiểm tra time null; truyền null lúc chưa có vẫn để null.
    - getAddress(): ProfileAddress dựng record mới từ street/ward/district/city; không tự cập nhật bốn field hoặc map record thành cột nhúng.

5. **Luồng hoạt động:** Đăng ký: RegistrationService chuẩn hóa email về chữ thường với Locale.ROOT, strip tên, PasswordEncoder.encode rồi tạo/saveAndFlush User với Role.CUSTOMER. UserTimestampListener @PrePersist lấy thời gian từ Clock và gọi recordCreatedAt. Đăng nhập: DatabaseUserDetailsService tra email và dựng principal/authority từ getter. Sửa hồ sơ: AccountService lấy currentUser theo phiên, validate, gửi ID từ phiên và revision form cho UPDATE chỉ các trường hồ sơ. Query dùng coalesce(profileRevision,0), khớp thì tăng một; mismatch thành ProfileConflictException. Không gọi setter trên User để ghi đè toàn bộ bản ghi.

6. **Phụ thuộc:** JPA, Lombok, Hibernate @Nationalized, LocalDateTime, Role, ProfileAddress, event/UserTimestampListener.java. repository/UserRepository.java là nơi truy vấn/cập nhật. Caller quan trọng: service/RegistrationService.java, DatabaseUserDetailsService.java, CommerceAccess.java, AccountService.java, CommerceService.java và config/AccountDemoSeeder.java. Các entity Cart, Order, Appointment, OwnedPet, Subscription, LoyaltyAccount và QuizResult liên kết User theo vai trò trong từng nghiệp vụ.

7. **Quy tắc nghiệp vụ và ràng buộc:** Email unique ở database, còn chuẩn hóa đầu vào do service; constructor không tự bảo đảm chữ thường. profileRevision null của dữ liệu cũ được view/query hiểu là 0; lần lưu đầu thành 1. UPDATE hồ sơ chỉ đổi fullName, phone, bốn phần địa chỉ và revision; không đổi email/password/role/createdAt hoặc điểm ở LoyaltyAccount. Hồ sơ điện thoại/địa chỉ có thể bỏ trống theo validation; đơn hàng mới có quy tắc liên hệ riêng.

8. **Design pattern và kỹ thuật OOP:** Đóng gói field và không setter công khai; getter/getAddress cung cấp dữ liệu đọc. Tách hồ sơ khỏi LoyaltyAccount và snapshot đơn hàng tránh ghi đè trách nhiệm khác. Entity không triển khai UserDetails, không là State hoặc Strategy; phối hợp listener JPA để lấy thời gian bên ngoài domain.

9. **Bảo mật, đồng thời, thời gian, dữ liệu:** PasswordEncoder bean trong SecurityConfig là BCrypt; bảo đảm mã hóa đến từ caller, không từ cột dài 60 hay constructor. AccountView không chứa mật khẩu; controller bind DTO allowlist, không bind User trực tiếp. User không có @Version: chống ghi đè hồ sơ nhờ UPDATE nguyên tử theo revision; không suy rộng thành chống mọi thay đổi User ở mọi đường. Ngày tạo từ Clock inject qua listener; updatable=false hạn chế ORM cập nhật cột, không phải lệnh cấm mọi SQL bên ngoài. Bốn cột địa chỉ nationalized tường minh, các chuỗi khác dựa cấu hình Hibernate chung.

10. **Test liên quan:** StageOneTest.registrationAndDuplicate kiểm tra mã hóa, CUSTOMER, ngày tạo và email trùng. AccountConcurrencyTest.simultaneousSavesCannotSilentlyOverwriteEachOther, loyaltyChangesDoNotInvalidateProfileFormOrGetOverwritten, serviceEnforcesValidationEvenWithoutController. AccountSchemaTest.startupKeepsOldDataAndAddsOnlyNullableProfileColumns, addedStringColumnsAreNullableNvarcharOnSqlServer. AccountDemoTest.repeatedSeedPreservesUserEditsIncludingExplicitlyClearedOptionalFields và legacyChangesBeforeProfileFeatureAreNotOverwritten đối chiếu seed không ghi đè hồ sơ.

11. **Quan sát:** Revision là cơ chế riêng, AccountSchemaTest còn khẳng định metadata User không có version của Hibernate. Cập nhật điểm không làm stale form hồ sơ. Getter password tồn tại để tầng xác thực dùng; việc không lộ dữ liệu trên web phụ thuộc DTO/template. [CẦN XÁC MINH] test schema dùng H2 và metadata SQLServerDialect, chưa thay thế kiểm tra migration, unique email, nvarchar và hai phiên lưu hồ sơ trên SQL Server thật.

12. **Cách giải thích với giảng viên:** “User giữ tài khoản và hồ sơ, còn đăng ký, mã hóa và kiểm tra quyền nằm ở service/security. Hồ sơ dùng revision riêng trong UPDATE có điều kiện để tránh ghi đè mà không đụng tới điểm hay quyền. Ngày tạo do listener lấy từ Clock, nên entity không tự phụ thuộc giờ hệ thống.”

## Quan sát mới và các điểm cần xác minh

| Điểm | Căn cứ và giới hạn |
| --- | --- |
| Revision hồ sơ không phải @Version | User có Long nullable; UserRepository so sánh và tăng revision trong một UPDATE. Test đồng thời kiểm tra một thắng, một xung đột; test schema xác nhận không có metadata version. |
| Form hồ sơ không chọn tài khoản bằng ID client | AccountController bind allowlist; AccountService dùng ID từ CommerceAccess.currentUser. Test cả CUSTOMER/STAFF/ADMIN gửi ID/role khác vẫn chỉ đổi hồ sơ của chính mình. |
| Điện thoại và địa chỉ có hai kiểu chuẩn hóa | PhoneNumber gộp regex khoảng trắng; ProfileAddress chỉ strip và đổi blank thành null. Đăng ký/hồ sơ cho phép điện thoại trống, người nhận đơn mới thì bắt buộc. |
| Địa chỉ hồ sơ không phải snapshot giao hàng | Checkout lấy gợi ý khi đủ bốn phần. Sửa thông tin cho một đơn không ghi ngược hồ sơ; sửa hồ sơ không đổi đơn cũ. |
| Quiz khách không save entity owner=null | Mapping owner không null áp dụng khi persist; MatchingService chỉ save khi đã tìm được tài khoản. Ba vai trò đăng nhập đều có lịch sử riêng. |
| Snapshot không có FK sang Pet | petId là scalar; ProductDeletionPolicy kiểm tra tham chiếu trước khi xóa. Test quizScalarReferenceBlocksPetDeletionAndKeepsProfile chứng minh chốt chặn ở luồng service, không phải FK tự sinh. |
| Kết quả hiện tại khác cách đọc lịch sử | currentResults lọc thú không còn bán nhưng giữ điểm/thứ tự phần còn lại; detail giữ snapshot và dùng tập ID còn bán để điều khiển nhãn/liên kết. Không chấm lại lịch sử. |
| Dữ liệu giải thích vẫn được giữ | Snapshot lưu formula và từng component explanation; template results hiện chỉ dùng tên, phần trăm, lý do và liên kết. Không nhầm “không hiển thị” với “không lưu”. |
| Phụ thuộc domain→DTO là hiện trạng đã được liệt kê | QuizMatchSnapshot/QuizResult có import DTO trong danh sách ngoại lệ cố định của DomainDependencyTest; không khẳng định domain hoàn toàn độc lập DTO, cũng không sửa cấu trúc package trong phiên tài liệu. |
| [CẦN XÁC MINH] Giới hạn nội dung snapshot | Cột reasons/explanation có giới hạn 2000/3000; constructor không tự kiểm tra độ dài. Cần ca dài và kiểm chứng persistence, chưa kết luận lỗi với dữ liệu hiện tại. |
| [CẦN XÁC MINH] Ca kiểm thử defensive copy | Source có answers.copy và List.copyOf; chưa thấy test trực tiếp sửa đầu vào/getter trong phần Matching đã tìm. Đây là khoảng trống kiểm thử cần xem xét, không phải bằng chứng implementation sai. |
| [CẦN XÁC MINH] SQL Server thực tế | Test AccountSchema dùng H2 và metadata dialect; cần kiểm tra schema nâng cấp, Unicode, unique email và cạnh tranh revision trên SQL Server thật. Phiên này không chạy test hoặc kết nối database. |

## Test đối chiếu và kiểm chứng thủ công

Đã đọc các ca liên quan trong AccountWebTest, AccountConcurrencyTest, AccountSchemaTest, AccountDemoTest, CheckoutPhoneTest, dto/RegistrationRequestTest, StageOneTest, MatchingServiceTest, MatchingWebTest, ProductLifecycleIntegrationTest và DomainDependencyTest. Không tuyên bố đã chạy hoặc mọi test đang xanh.

Các bước dưới đây chỉ dành cho người dùng tự kiểm tra trên dữ liệu thử:

1. Với SQL Server demo riêng, cấu hình kết nối bằng biến môi trường theo README. Lệnh profile demo: `mvn spring-boot:run '-Dspring-boot.run.profiles=demo'`. Không chép mật khẩu, hash hoặc giá trị kết nối vào kết quả kiểm tra chia sẻ. Phiên viết tài liệu không chạy lệnh này.
2. Kiểm tra bảng users cũ được giữ dữ liệu, các cột street/ward/district/city/profile_revision thêm dạng nullable. Kiểm tra nvarchar(200) cho street, nvarchar(100) cho ba phần còn lại, Unicode của các cột chuỗi khác và unique email. Với dữ liệu cũ revision null, lần lưu hồ sơ đầu phải thành 1.
3. Mở hai phiên/tab cùng revision, lưu tên khác nhau: chỉ một lần ghi thành công, lần còn lại nhận trang 409 và dữ liệu mới không bị mất. Đối chiếu email, role, giá trị mã hóa đang lưu và ngày tạo không đổi; không in giá trị nhạy cảm vào log. Thay đổi điểm thành viên không làm ghi đè hồ sơ hoặc bị form hồ sơ ghi đè.
4. Kiểm tra địa chỉ trống hết được lưu null; thiếu một phần báo lỗi; dấu tiếng Việt còn đúng. Điện thoại có tab/khoảng trắng được chuẩn hóa; số thiếu chữ số hoặc sai vị trí dấu + bị từ chối. Hồ sơ được để trống điện thoại, checkout vẫn bắt buộc điện thoại người nhận.
5. Kiểm tra mỗi vai trò sửa hồ sơ của chính mình; tham số ID/email/role gửi thêm không đổi quyền/tài khoản khác. STAFF/ADMIN xem danh bạ ở chế độ chỉ đọc, CUSTOMER bị chặn. Thiếu CSRF trên POST phải bị từ chối.
6. Làm quiz khi chưa đăng nhập: có kết quả session nhưng không thêm lịch sử database. Với từng vai trò đăng nhập: chỉ xem được lịch sử của mình. Sửa tên/ẩn thú sau quiz: lịch sử giữ tên/điểm cũ, hiện nhãn không còn bán và bỏ link; kết quả hiện tại lọc thú đó, không chấm lại điểm các thú còn lại.
7. Đối chiếu quiz_results và quiz_matches: owner bắt buộc khi lưu, quiz_id/rank_index giữ đúng quan hệ/thứ tự, các chuỗi tiếng Việt và giới hạn cột hoạt động đúng. Luồng xóa sản phẩm phải từ chối thú đã có trong lịch sử, dù petId trong snapshot không khai báo FK.
8. Trên dữ liệu thử, chạy lại demo để xác nhận không tạo thêm User và không phục hồi địa chỉ/điện thoại người dùng đã chủ động xóa. AccountDemoSeeder dùng email ổn định để tìm tài khoản, revision và dữ liệu ban đầu để quyết định có điền bổ sung hay không.

## Đường dẫn đối chiếu chính

Các file ngoài nhóm chỉ được đọc để giải thích phụ thuộc/luồng, chưa tick là đã viết phần riêng:

- `src/main/java/com/petcare/service/AccountService.java`, `src/main/java/com/petcare/repository/UserRepository.java`, `src/main/java/com/petcare/controller/AccountController.java`.
- `src/main/java/com/petcare/dto/AccountForm.java`, `src/main/java/com/petcare/dto/AccountView.java`, `src/main/java/com/petcare/dto/validation/AccountProfileValidator.java`.
- `src/main/java/com/petcare/dto/RegistrationRequest.java`, `src/main/java/com/petcare/dto/validation/PhoneValidator.java`, `src/main/java/com/petcare/service/RegistrationService.java`.
- `src/main/java/com/petcare/service/CommerceAccess.java`, `src/main/java/com/petcare/service/CommerceService.java`, `src/main/java/com/petcare/service/DatabaseUserDetailsService.java`.
- `src/main/java/com/petcare/config/SecurityConfig.java`, `src/main/java/com/petcare/event/UserTimestampListener.java`, `src/main/java/com/petcare/config/AccountDemoSeeder.java`.
- `src/main/java/com/petcare/controller/GlobalExceptionHandler.java`, `src/main/resources/templates/account/conflict.html`.
- `src/main/java/com/petcare/service/MatchingService.java`, `src/main/java/com/petcare/repository/QuizResultRepository.java`, `src/main/java/com/petcare/controller/MatchingController.java`.
- `src/main/java/com/petcare/dto/QuizAnswers.java`, `src/main/java/com/petcare/dto/QuizReport.java`, `src/main/java/com/petcare/dto/MatchResult.java`, `src/main/java/com/petcare/dto/MatchComponent.java`.
- `src/main/java/com/petcare/service/ProductDeletionPolicy.java`, `src/main/resources/templates/matching/results.html`.
- `src/test/java/com/petcare/AccountConcurrencyTest.java`, `src/test/java/com/petcare/AccountSchemaTest.java`, `src/test/java/com/petcare/AccountWebTest.java`, `src/test/java/com/petcare/AccountDemoTest.java`.
- `src/test/java/com/petcare/CheckoutPhoneTest.java`, `src/test/java/com/petcare/dto/RegistrationRequestTest.java`, `src/test/java/com/petcare/StageOneTest.java`.
- `src/test/java/com/petcare/MatchingServiceTest.java`, `src/test/java/com/petcare/MatchingWebTest.java`, `src/test/java/com/petcare/ProductLifecycleIntegrationTest.java`, `src/test/java/com/petcare/DomainDependencyTest.java`.

## Điểm dừng của nhóm

Đã giải thích 7/7 file tài khoản và quiz, mỗi file đủ 12 mục; INDEX cập nhật sau từng file. Domain hoàn tất 95/95 file. Toàn dự án đã xong 95/457 file, còn 362. Theo thứ tự đã chốt, tiếp theo là 16 file repository trong `03-repository.md`, rồi DTO và event. Chưa đến bước hoàn thiện `00-TONG-QUAN.md`, `10-LUONG-NGHIEP-VU.md`, `11-CAU-HOI-GIANG-VIEN.md` và `COVERAGE.md`.
