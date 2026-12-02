# Tài khoản của tôi và danh bạ khách hàng

Cập nhật ngày 03/12/2026, theo giao diện hướng A. Không thêm thư viện, JavaScript, bảng nhật ký hoặc quyền sửa khách cho nhân viên.

## Đã có sẵn và dùng lại

- `User`: họ tên tối đa 100 ký tự, email, mật khẩu BCrypt, số điện thoại nullable, vai trò và ngày tạo. `UserTimestampListener` đã nhận `Clock`; tính năng này không tạo thêm quy tắc thời gian.
- `RegistrationRequest`, `PhoneNumber`, `ValidPhone` và `PhoneValidator`: quy tắc điện thoại duy nhất, dùng lại nguyên vẹn cho form hồ sơ. Cắt khoảng trắng hai đầu, gộp khoảng trắng liên tiếp; 8–20 chữ số, dấu `+` chỉ ở đầu; cho phép khoảng trắng, ngoặc, gạch nối; tổng tối đa 20 ký tự sau chuẩn hóa. Hồ sơ cho phép bỏ trống.
- Checkout đã có `recipientPhone` và một ô `shippingAddress` dạng văn bản. Không có mô hình địa chỉ bốn phần sẵn có để tái sử dụng. Giữ nguyên form/định dạng đặt hàng; `ProfileAddress` ghép bốn phần thành gợi ý văn bản chỉ khi đầy đủ, tuyệt đối không ghép họ tên.
- `Order.shippingAddress` và `recipientPhone` đã là bản sao khi đặt; không sửa domain đơn hay luồng chốt đơn. `OrderSummaryView` tiếp tục là projection không tải từng đơn; chỉ thêm `customerId` để liên kết hồ sơ.
- `LoyaltyAccount` có điểm hiện có/tích lũy. Hạng tính qua `LoyaltyProperties.tierFor(totalPoints)`, chính là logic của `LoyaltyAccount.currentTier`; không tin cột hạng cũ khi cấu hình ngưỡng đổi. Chưa có tài khoản điểm thì hiển thị 0 điểm/hạng Đồng, không tạo bản ghi khi xem.
- `CommerceAccess`, luật `/staff/**`, CSRF, global handler, header/menu, flash, card/form/table/responsive từ `petcare.css`. Header hiện hỗ trợ tên đăng nhập (email), chưa có họ tên trong principal nên giữ cơ chế này. Mọi tiền trên các trang liên quan vẫn qua `MoneyFormatter`.

## Lối vào tài khoản trên header

Ô tên/email cuối menu là thẻ `a` tới `/account`, dùng nguyên `sec:authentication="name"`. Không còn mục chữ **Tài khoản của tôi** riêng ở đầu header. CUSTOMER thấy **Gói của tôi → ô tên/email → Đăng xuất**; STAFF thấy **Nhân viên → ô tên/email → Đăng xuất**; ADMIN thấy **Gói đang hoạt động → ô tên/email → Đăng xuất**. Khách không thấy ô tài khoản.

Ô này có `aria-label="Tài khoản của tôi: [tên đăng nhập]"`, `title` chứa tên đầy đủ, con trỏ tay, màu hover, viền focus 3px theo bộ biến hiện có và ellipsis khi tên dài. `/account` và `/account/**` có `aria-current="page"` cùng class `pc-nav-current`; tiền tố gần giống như `/account-extra` không được đánh dấu. Trên điện thoại, mở **Menu** để thấy ô tài khoản ngay trước **Đăng xuất**. Nội dung `/account`, liên kết trong trang chủ, các mục khác và form đăng xuất/CSRF giữ nguyên.

## Dữ liệu một nơi và quyền truy cập

| Đường dẫn | Khách chưa đăng nhập | CUSTOMER | STAFF / ADMIN |
| --- | --- | --- | --- |
| GET `/account` | Chuyển `/login` | Hồ sơ của chính mình | Hồ sơ của chính mình |
| POST `/account` | Cần đăng nhập và CSRF | Chỉ sửa họ tên, điện thoại, địa chỉ của mình | Chỉ sửa họ tên, điện thoại, địa chỉ của mình |
| GET `/staff/customers` | Chuyển `/login` | 403 | Danh sách CUSTOMER chỉ đọc |
| GET `/staff/customers/{id}` | Chuyển `/login` | 403 | Chi tiết CUSTOMER chỉ đọc; không có/khác vai trò: 404 |

`SecurityConfig` chỉ thêm một matcher cho `/account` và `/account/**`; mọi luật cũ giữ nguyên. Khách vào `/staff/orders`, `/staff/appointments`, `/admin/**` tiếp tục chuyển đăng nhập. POST thiếu CSRF tiếp tục bị từ chối theo cơ chế cũ.

Hồ sơ được lưu ở `users`, không sao chép sang bảng khác. Bốn cột mới: `street nvarchar(200)`, `ward/district/city nvarchar(100)`; tất cả nullable. Họ tên cắt khoảng trắng và bắt buộc; địa chỉ được cắt khoảng trắng từng phần, phải đủ cả bốn hoặc trống toàn bộ. Xóa điện thoại/địa chỉ qua form thực sự ghi SQL NULL, không giữ chuỗi rỗng. Lỗi xuất hiện cạnh từng ô, dữ liệu nhập ban đầu được giữ nguyên.

Email, vai trò, mật khẩu, ngày tạo, điểm/hạng chỉ đọc. Form DTO không có ID, email, role, password, points hoặc tier; binder cho phép đúng các trường hồ sơ và phiên bản. Service lấy chủ hồ sơ từ phiên, không nhận ID cần sửa. Chuỗi người dùng đi qua `th:text`/`th:field`, không render HTML thô và không log dữ liệu cá nhân.

STAFF/ADMIN đọc dữ liệu mới từ DB, không cache hồ sơ. Danh bạ tìm tên/email/điện thoại ở repository bằng projection và LEFT JOIN điểm, không khóa ghi. Mỗi trang tối đa 100 khách; page âm về 0, size ngoài khoảng về biên; không phải số/quá lớn cho kiểu int dùng mặc định 0/20. Page số hợp lệ giới hạn 1.000.000; truy vấn tìm dài giới hạn 254 ký tự, ký tự wildcard được escape. Trang rỗng có liên kết về trang đầu. Không thêm thao tác sửa/xóa khách.

Checkout gợi ý điện thoại từ hồ sơ, địa chỉ chỉ khi đủ bốn phần. Người dùng vẫn thay cho từng đơn; dữ liệu đặt hàng không ghi ngược hồ sơ. Đơn cũ luôn giữ địa chỉ/số điện thoại giao hàng cũ dù hồ sơ thay đổi. Chi tiết đơn ghi rõ **Thông tin giao hàng của đơn này**; danh sách/chi tiết đơn nhân viên có **Xem hồ sơ khách** để xem thông tin hiện tại.

## Chống ghi đè đồng thời

Không thêm `@Version` toàn entity `User`: User đang được khóa/đọc trong giỏ, điểm, lịch hẹn và gói. Thay đổi version toàn entity sẽ mở rộng ảnh hưởng sang các luồng này, đồng thời cột version bắt buộc dễ gây khó cho bảng cũ.

`profile_revision` là BIGINT nullable, không phải JPA `@Version`; NULL được coi là 0. Một câu UPDATE trong transaction chỉ ghi họ tên, điện thoại, bốn phần địa chỉ và tăng phiên bản, với điều kiện ID lấy từ phiên và phiên bản form bằng phiên bản hiện tại. Hai form cùng phiên bản chỉ một form ghi được. Không ghi email/password/role hay dữ liệu điểm/đơn. Không khớp phiên bản trả HTTP 409 qua `GlobalExceptionHandler`, có thông báo tiếng Việt và nút tải lại hồ sơ. Người dùng cần đối chiếu và nhập lại thay đổi sau khi tải lại; không tự ghi đè dữ liệu mới.

## Demo và giả định

- Không sửa các seeder hiện có. `AccountDemoSeeder` chạy sau các runner ở sự kiện ứng dụng sẵn sàng, chỉ với profile `demo`; không tạo tài khoản, không thêm mật khẩu, không tạo bảng đánh dấu.
- Dùng email ổn định của customer/staff/admin và `loyalty.bronze`/`loyalty.silver` để bổ sung điện thoại/địa chỉ tiếng Việt. Các tài khoản Vàng/Kim cương giữ hồ sơ còn trống để minh họa.
- Chỉ bổ sung nếu đúng vai trò, họ tên/số điện thoại gốc, chưa có địa chỉ và `profileRevision` còn NULL. Các giá trị gốc chỉ kiểm tra hồ sơ chưa bị sửa, không dùng làm khóa tìm seed. Sau lần đầu phiên bản tăng, lần sau không làm gì; người dùng đã xóa địa chỉ/số điện thoại cũng không bị điền lại.
- Trên DB cũ, hồ sơ đã khác dữ liệu mẫu được giữ nguyên. Không cần tạo lại DB để nâng cấp chức năng. Muốn đủ bộ demo gốc nhưng DB hiện tại thiếu tài khoản/mẫu, tạo **database demo riêng mới**, đổi `DB_URL`; không xóa database đang dùng.
- Bốn phần địa chỉ giữ đúng yêu cầu bài tập, gồm quận/huyện. Tính năng không thêm danh mục địa giới hoặc tự sửa địa chỉ đã nhập.

## Kiểm thử

Đã chạy lại `mvn -B -ntp clean test` (tương đương `mvn clean test`) trên Java 21 ngày 03/12/2026 sau khi đổi menu: **835 test, 0 failure, 0 error, 0 skipped; BUILD SUCCESS**. Giữ đủ 819 ca trước đó (751 ca trước tính năng tài khoản và 68 ca tài khoản), bổ sung 16 ca tham số về menu. Hai test điều hướng được tăng assertion/thêm tham số; lý do từng thay đổi được ghi trong [NAVIGATION-AUDIT.md](NAVIGATION-AUDIT.md#cập-nhật-lối-vào-tài-khoản-trên-header--03122026). Báo cáo JUnit trong `target/surefire-reports`, độ phủ trong `target/site/jacoco/index.html`. `git diff --check` không báo lỗi whitespace.

- `AccountWebTest`: đủ vai trò/khách, hồi quy chuyển đăng nhập các đường cũ; sửa đúng chủ, gửi ID khác/các trường cấm, CSRF, HTML escape; lỗi giữ dữ liệu; chuẩn hóa/giới hạn, xóa NULL sau khi đã lưu đầy đủ; hạng live theo cấu hình; danh bạ mới ngay, tìm/phân trang/tham số sai/404, menu/aria-current; checkout gợi ý và ghi bản sao, không ghi ngược; form cũ 409.
- `AccountConcurrencyTest`: hai transaction độc lập cùng phiên bản chỉ một thắng; cập nhật điểm không làm hỏng form và không bị hồ sơ ghi đè; validation khi gọi service trực tiếp.
- `CustomerDirectoryRepositoryTest`: xóa persistence context rồi đo SQL với 1 và 20 khách/trang: đều 2 truy vấn, không tải entity/collection hoặc ghi entity.
- `AccountSchemaTest`: tạo bảng users cũ trước khi Hibernate khởi động với `ddl-auto=update`, kiểm tra thêm cột nullable/giữ dữ liệu/ghi hồ sơ; metadata dialect SQL Server kiểm tra nvarchar và độ dài. Đây không phải kiểm chứng kết nối SQL Server thật.
- `AccountDemoTest`: hồ sơ tiếng Việt cho ba vai trò, có khách đủ/thiếu thông tin, chạy lặp không thêm bản sao, giữ sửa/xóa của người dùng và thay đổi từ trước khi có tính năng.
- Không xóa, bỏ qua hoặc nới lỏng assertion cũ. `AccountWebTest.navigationVisibilityAndCurrentPageFollowRole` bổ sung kiểm tra riêng header, ô tên, thứ tự và CSRF; `MenuNavigationTest.customerCurrentPageAndOtherLinksRemainInactive` thêm ca `/account`. Assertion HTML giải mã entity trước khi so sánh nội dung thuộc tính, vì Thymeleaf có thể escape ký tự tiếng Việt và ký tự đặc biệt.
- Kiểm tra menu bằng Edge headless trên profile `test`/H2: 24 tổ hợp ba vai trò × tám độ rộng 320–1440px đều đạt, JavaScript tắt, giảm chuyển động bật. Ô tên dài được giả lập trong DOM kiểm tra, không ghi hồ sơ; ellipsis, title, hover, focus bàn phím và không tràn ngang đã được xác minh. Chi tiết và vị trí ảnh/kết quả tạm trong `NAVIGATION-AUDIT.md`.

## Thử tay trên web và SQL Server

Thiết lập `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` bằng thông tin SQL Server của bạn rồi chạy:

```powershell
java -version
mvn -version
mvn spring-boot:run '-Dspring-boot.run.profiles=demo'
```

1. Khi chưa đăng nhập, mở `/account`, `/staff/customers`, `/staff/orders`, `/staff/appointments`, `/admin/members`: chuyển đăng nhập. Đăng nhập CUSTOMER mở `/staff/customers`: 403. STAFF mở `/admin`: vẫn 403.
2. Mỗi vai trò bấm **ô tên/email cuối menu**, ngay trước **Đăng xuất**, để mở **Tài khoản của tôi**; xem email/vai trò/ngày tạo đúng chủ. Chỉ CUSTOMER thấy hạng/điểm và các liên kết Thẻ thành viên, Đơn hàng của tôi, Thú cưng của tôi. STAFF/ADMIN thấy **Khách hàng** trên menu, trang chủ và tổng quan `/staff`; kiểm tra ô tài khoản được đánh dấu ở `/account` và hết đánh dấu khi chuyển trang khác. Kiểm tra hover, Tab/Enter, tooltip đầy đủ của tên dài và thứ tự cuối menu theo vai trò như trên.
3. CUSTOMER lưu `Nguyễn Văn Đạt`, ` +84  901 234 567 `, `12 Nguyễn Trãi`, `Phường Hạ Đình`, `Quận Thanh Xuân`, `Thành phố Hà Nội`; tải lại, kiểm tra chuẩn hóa và dấu tiếng Việt. Nhập số sai, tên trống hoặc một phần địa chỉ: lỗi cạnh từng ô, dữ liệu giữ nguyên. Sau đó xóa điện thoại và cả bốn phần địa chỉ, kiểm tra hiển thị **Chưa cập nhật** và DB là NULL.
4. Mở hồ sơ ở hai tab, lưu tab A rồi tab B với dữ liệu khác: tab B nhận trang xung đột 409, liên kết tải lại; thay đổi A còn nguyên. Thử cùng lúc cập nhật điểm/đặt đơn để xác minh hành vi khóa trên SQL Server thật.
5. Sau khi lưu hồ sơ đầy đủ, CUSTOMER thêm phụ kiện và mở checkout: có điện thoại/địa chỉ gợi ý, không có tên trong địa chỉ. Sửa thông tin giao hàng riêng rồi đặt; hồ sơ không đổi. Tiếp tục sửa hồ sơ, mở đơn trước đó: vẫn thông tin giao hàng lúc đặt.
6. STAFF/ADMIN mở danh bạ, tìm tên/email/điện thoại, phân trang, thử `?page=abc&size=-1` và tìm không có kết quả. Xem chi tiết khách vừa sửa: thông tin mới; hạng/điểm đúng thẻ hiện hành; không có nút sửa. ID thiếu hoặc ID nhân viên: 404. Từ danh sách/chi tiết đơn bấm **Xem hồ sơ khách**, so sánh hồ sơ hiện tại với bản sao đơn.
7. Thử cửa sổ 320px và desktop: menu mở bằng bàn phím; ô tên/email vẫn thấy và bấm được gần **Đăng xuất** trong menu mở, tên dài có ellipsis, không tràn ngang. Label/ô nhập khớp nhau, bảng cuộn ngang riêng, form/nút không tràn, thông báo dễ đọc. Các trang dùng chung breakpoint hướng A; không có JS mới hoặc inline style.
8. Khởi động lại demo hai lần: tổng số tài khoản không tăng, các thông tin đã sửa/xóa không bị reset. Nếu cần toàn bộ mẫu ban đầu, dùng DB demo riêng mới như trên.
9. Trước khi nâng cấp, dùng bản sao DB cũ chưa có cột mới và ghi lại người dùng/đơn mẫu. Chạy ứng dụng rồi xác nhận dữ liệu cũ còn nguyên. Trong SSMS kiểm tra chỉ đọc:

```sql
SELECT COLUMN_NAME, DATA_TYPE, CHARACTER_MAXIMUM_LENGTH, IS_NULLABLE
FROM INFORMATION_SCHEMA.COLUMNS
WHERE TABLE_SCHEMA = 'dbo' AND TABLE_NAME = 'users'
  AND COLUMN_NAME IN ('phone', 'street', 'ward', 'district', 'city', 'profile_revision');

SELECT full_name, phone, street, ward, district, city, profile_revision
FROM dbo.users WHERE email = N'customer@petcare.vn';
```

Các cột địa chỉ phải là nvarchar đúng độ dài, cho phép NULL; profile_revision bigint nullable. Đọc lại `Nguyễn Văn Đạt`, `Phường Hạ Đình`, `Thành phố Hà Nội` đủ dấu. Không đưa kết quả chứa thông tin cá nhân vào log/commit.

## Phạm vi file thay đổi

- Domain: `User.java`, mới `ProfileAddress.java`, `ProfileConflictException.java`.
- DTO/validation: mới `AccountForm.java`, `AccountView.java`, `CustomerSummaryView.java`, `ValidAccountProfile.java`, `AccountProfileValidator.java`; thêm ID khách cho liên kết trong `OrderView.java`, `OrderSummaryView.java`.
- Repository/service: `UserRepository.java`, `OrderRepository.java`, `CommerceAccess.java`, `CommerceService.java`; mới `AccountService.java`, `CustomerDirectoryService.java`.
- Controller/config: mới `AccountController.java`, `StaffCustomerController.java`, `AccountDemoSeeder.java`; chỉ thêm matcher trong `SecurityConfig.java`, handler xung đột trong `GlobalExceptionHandler.java`.
- Giao diện: mới `templates/account/{profile,customers,customer,conflict,fragments}.html`; menu `fragments/layout.html`, `home.html`, liên kết `staff.html`, `commerce/orders.html`, `commerce/order.html`; thêm màu badge hạng vào `static/css/petcare.css`.
- Kiểm thử tính năng tài khoản: năm lớp mới nêu trên và `src/test/resources/schema/users-before-account.sql`. Đợt đổi menu cập nhật `AccountWebTest.java`, `MenuNavigationTest.java` theo bảng lý do trong tài liệu rà soát điều hướng.
- Tài liệu: `README.md`, `docs/demo-script.md`, `docs/report/FACTS.md`, `docs/PLAN.md`, mới `docs/ACCOUNT.md`.
