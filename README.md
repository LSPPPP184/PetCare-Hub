# PetCare Hub

Bài tập lớn Lập trình hướng đối tượng Java: cửa hàng thú cưng, đặt lịch dịch vụ, hồ sơ sức khỏe/tiêm phòng, quiz ghép đôi, thành viên thân thiết và gói chăm sóc tháng. Giao diện tiếng Việt dùng Thymeleaf và Bootstrap 5 CDN, không có framework JavaScript.

Mọi số tiền hiển thị qua `MoneyFormatter`: `80000.00` → **80.000 VNĐ**, `null` → **0 VNĐ**, phần lẻ làm tròn `HALF_UP` đến đồng chỉ khi hiển thị. Giá trị `BigDecimal`, dữ liệu lưu, phép tính và ô nhập số giữ nguyên. Xem [phạm vi thay đổi và kiểm tra giao diện tiền](docs/MONEY-DISPLAY.md).

## Yêu cầu

- Java **21**, Maven 3.9+; kiểm tra bằng `java -version` và `mvn -version`.
- Spring Boot **3.5.16** cố định; Spring Data JPA/Hibernate, Spring Security, Lombok.
- SQL Server cho chạy ứng dụng/dev/demo; H2 **chỉ dùng trong kiểm thử**.
- SQL Server bật TCP/IP; tài khoản DB có quyền tạo/cập nhật bảng trong database của dự án.
- Internet ở lần tải Maven đầu tiên và để trình duyệt tải Bootstrap CDN.

## Tạo database và cấu hình

Trong SQL Server Management Studio, dùng tài khoản có quyền tạo database:

```sql
CREATE DATABASE petcare_hub;
GO
```

Trong PowerShell tại thư mục dự án:

```powershell
$env:DB_URL='jdbc:sqlserver://localhost:1433;databaseName=petcare_hub;encrypt=true;trustServerCertificate=true'
$env:DB_USERNAME='<tài khoản SQL Server>'
$env:DB_PASSWORD='<mật khẩu SQL Server của bạn>'
mvn spring-boot:run '-Dspring-boot.run.profiles=demo'
```

Mở [PetCare Hub](http://localhost:8080). Mật khẩu DB lấy từ biến môi trường, mặc định để trống; không ghi mật khẩu thật vào mã nguồn hoặc commit. `trustServerCertificate=true` dành cho môi trường phát triển; khi triển khai thật dùng chứng chỉ hợp lệ và `trustServerCertificate=false`.

Chạy bình thường sau khi có dữ liệu:

```powershell
mvn spring-boot:run
```

Profile thường không tự tạo tài khoản có mật khẩu mẫu. Profile `test` chỉ phục vụ JUnit, không dùng để chạy demo. `ddl-auto=update` phục vụ bài tập, chưa thay thế một quy trình migration production.

## Dữ liệu và tài khoản demo

`DemoDataRunner` chỉ chạy với profile `demo`, kiểm tra các bảng gốc đều trống rồi tạo toàn bộ dữ liệu trong một giao dịch. Nếu database đã có dữ liệu, runner bỏ qua toàn bộ; không bổ sung lại bản ghi đã xóa, không đặt lại trạng thái/tồn kho/điểm. Muốn xem bộ demo GĐ9 đầy đủ trên dữ liệu cũ, tạo **database demo mới**, đổi `DB_URL` rồi chạy lại. Không cần và không nên xóa database đang sử dụng.

Bộ demo tạo 9 tài khoản, 31 sản phẩm (gồm 3 sản phẩm ẩn và 1 mẫu chưa có liên quan để thử xóa), 10 đơn đủ 5 trạng thái (6 đơn hoàn tất trải qua 6 tháng), 5 lịch hẹn đủ 4 trạng thái, 2 thú sở hữu với 12 lịch tiêm đủ 4 trạng thái, 4 thẻ ở đủ 4 hạng, 5 gói đăng ký trong đó 3 gói hoạt động. Ngày được tính theo `Clock` khi khởi tạo. Lịch đang thực hiện nằm hôm nay nếu là ngày làm việc, hoặc ngày làm việc kế tiếp nếu cửa hàng nghỉ. Các khóa email/seedKey/sourceKey ổn định giúp nhận diện dữ liệu mẫu, không dựa vào tên hiển thị.

## Vòng đời sản phẩm

STAFF/ADMIN vào **Quản lý sản phẩm**: Đang bán (mặc định), Đã ẩn, Tất cả; có thể ẩn/hiện lại mà không đổi tồn kho. Chỉ ADMIN được xóa qua trang xác nhận, khi chưa có tham chiếu từ giỏ, đơn, gói/quyền lợi, lịch hẹn hoặc quiz và Pet chưa RESERVED/SOLD. Sản phẩm ẩn không còn bán công khai, giỏ cảnh báo và yêu cầu xác nhận gỡ; đơn/lịch cũ và Subscription đã cấp được giữ. Form cũ nhận thông báo xung đột phiên bản tiếng Việt.

Chi tiết nguyên nhân, danh sách đầy đủ tham chiếu, đồng thời và bước thử tay: [Vòng đời sản phẩm](docs/product-lifecycle.md). Demo: **Đồ chơi mẫu để thử xóa** xóa được; **Phụ kiện 1** đã có đơn nên bị từ chối. Database cũ vẫn dùng chức năng mới; chỉ tạo database demo riêng mới nếu cần bộ seed bổ sung.

| Vai trò / hạng | Email | Mật khẩu mẫu công khai |
| --- | --- | --- |
| ADMIN | admin@petcare.vn | Admin@123 |
| STAFF | staff@petcare.vn | Staff@123 |
| STAFF bổ sung | appointment.staff1@petcare.vn, appointment.staff2@petcare.vn | Staff@123 |
| CUSTOMER | customer@petcare.vn | Customer@123 |
| Đồng | loyalty.bronze@petcare.vn | Customer@123 |
| Bạc | loyalty.silver@petcare.vn | Customer@123 |
| Vàng | loyalty.gold@petcare.vn | Customer@123 |
| Kim cương | loyalty.platinum@petcare.vn | Customer@123 |

Đây là mật khẩu minh họa, lưu trong DB bằng BCrypt. Không dùng các tài khoản/mật khẩu mẫu cho môi trường thật. Chỉ chạy một instance trong lần khởi tạo demo đầu tiên. Tài khoản CUSTOMER chính có đơn, hồ sơ thú và gói; khách Bạc/Vàng cũng có gói hoạt động. Tài khoản chính được mở thẻ Đồng khi truy cập chức năng thành viên; số thẻ trên dashboard có thể tăng sau thao tác này.

## Luồng sử dụng và dashboard

- Khách: danh mục, chi tiết sản phẩm, dịch vụ, quiz, đăng ký/đăng nhập.
- CUSTOMER: giỏ hàng/đơn, lịch hẹn, thú cưng, thẻ thành viên, gói đã mua, lịch sử quiz của mình.
- STAFF: quản lý sản phẩm/đơn/sức khỏe và lịch được giao.
- ADMIN: các trang STAFF, toàn bộ lịch hẹn, dashboard, quản lý thành viên và gói đang hoạt động; trong demo có giả lập ngày tiêm phòng.

Kết quả quiz (`/quiz/results`, cả lối vào **Kết quả quiz gần nhất**, và chi tiết `/quiz/history/{id}`) chỉ hiển thị các thẻ gợi ý với thứ tự, phần trăm, thanh tiến độ, danh sách lý do và liên kết còn hợp lệ. Không hiển thị thẻ đáp án/cách tính điểm, tiêu đề “Vì sao được điểm này?” hay mục xổ xuống công thức. Công thức vẫn nằm trong [docs/matching-algorithm.md](docs/matching-algorithm.md), được kiểm chứng trong `MatchingStrategyTest`; thuật toán, lọc sản phẩm không còn bán, thứ hạng và dữ liệu bản chụp/lịch sử giữ nguyên. Xem [các bước kiểm tra giao diện quiz](docs/demo-script.md#kiểm-tra-giao-diện-kết-quả-quiz--03122026).

Dashboard có bảng HTML doanh thu 12 tháng gần nhất, lịch hẹn hôm nay (trừ lịch hủy), số thú sắp đến hạn/quá hạn tiêm, top 5 sản phẩm và số thẻ theo hạng. Quy ước: doanh thu là `finalAmount` sau giảm giá của **đơn đã hoàn tất**, nhóm theo **tháng tạo đơn**, chưa tính thu từ lịch hẹn. Top 5 theo số lượng trong đơn hoàn tất toàn thời gian; khi bằng nhau xếp theo ID sản phẩm. Mỗi nhóm cảnh báo đếm thú riêng biệt; một thú có thể có cả mũi sắp đến hạn và quá hạn. Số thẻ theo ngưỡng tổng điểm hiện hành, không tính khách chưa mở thẻ.


## Số lượng thú cưng

Thú cưng là cá thể duy nhất: số lượng cố định **1**, không có ô chọn/sửa số lượng. Thêm lại cùng thú báo **Thú cưng này đã có trong giỏ hàng**; trang chi tiết hiện nút **Đã có trong giỏ** và liên kết tới giỏ riêng. Giỏ, checkout và chi tiết đơn của khách/nhân viên thống nhất nhãn **1 cá thể**. Phụ kiện và gói chăm sóc vẫn thêm/cộng/sửa số lượng như trước.

Server bỏ qua mọi tham số `quantity` khi thêm Pet (kể cả thiếu, âm hoặc `abc`); cập nhật số lượng Pet luôn bị từ chối. Giỏ cũ được đọc với số lượng 1 mà không ghi sửa DB; đơn lịch sử giữ số lượng và tiền đã lưu. Không thay schema hay seed nên **không cần tạo lại database** cho thay đổi này. Quy tắc, rà soát đầy đủ và bước thử SQL Server: [Số lượng thú cưng](docs/PET-QUANTITY.md).

## Số điện thoại khi đặt hàng

Checkout bắt buộc nhập **Số điện thoại người nhận**, điền sẵn từ hồ sơ nếu có và cho phép sửa riêng cho đơn. Quy tắc dùng chung với đăng ký: cắt khoảng trắng hai đầu, gộp khoảng trắng liên tiếp; 8–20 chữ số, dấu `+` chỉ ở đầu, cho phép khoảng trắng/ngoặc/gạch nối, tổng tối đa 20 ký tự sau chuẩn hóa. Đăng ký vẫn cho phép để trống.

Đơn lưu bản sao chuẩn hóa tại `orders.recipient_phone` (`nvarchar(20)`, cho phép NULL, không cập nhật theo hồ sơ). Chủ đơn, STAFF và ADMIN xem số ở chi tiết đơn; danh sách vẫn dùng DTO tóm tắt. Đơn cũ hiển thị **Chưa có** và tiếp tục xử lý bình thường. Gia hạn gói lấy số từ hồ sơ; thiếu/sai thì báo lỗi tiếng Việt, không tạo đơn hoặc đánh dấu đang gia hạn. Người dùng cập nhật số tại **Tài khoản của tôi**; ô checkout không cập nhật hồ sơ.

`ddl-auto=update` tự thêm cột vào DB đang dùng, **không cần tạo lại DB để nâng cấp**. Muốn xem seed mới (8 đơn có số, 2 đơn cũ không có số, tài khoản customer mẫu có số), tạo database demo riêng mới và đổi `DB_URL`; seed không bổ sung/reset DB đã có dữ liệu. Xem [kiểm thử, lý do sửa test và các bước thử tay](docs/CHECKOUT-PHONE.md).

## Tài khoản của tôi và Khách hàng

Mọi người dùng đã đăng nhập vào **Tài khoản của tôi** (`/account`) để sửa họ tên, số điện thoại và địa chỉ bốn phần của chính mình. Email/vai trò/ngày tạo chỉ đọc; CUSTOMER xem thêm hạng và điểm trực tiếp từ tài khoản thân thiết. Form cũ có xung đột nhận HTTP 409 và hướng dẫn tải lại. Điện thoại/địa chỉ được xóa về NULL nếu để trống.

STAFF/ADMIN có **Khách hàng** (`/staff/customers`): tìm kiếm, phân trang và xem hồ sơ hiện tại chỉ đọc. Quản lý/chi tiết đơn có liên kết đến hồ sơ; thông tin giao hàng trên đơn vẫn là bản sao lúc đặt. Checkout gợi ý từ hồ sơ, chỉ ghép địa chỉ khi đủ bốn phần, không ghi ngược thay đổi của đơn.

Không cần tạo lại database để nâng cấp; Hibernate thêm các cột nullable. `AccountDemoSeeder` bổ sung hồ sơ cho tài khoản mẫu còn nguyên gốc sau runner demo, không tạo thêm tài khoản và không ghi đè sửa/xóa của người dùng. DB thiếu bộ mẫu gốc thì dùng database demo riêng mới để trình diễn đầy đủ.

Tính năng **Tài khoản của tôi** và danh bạ **Khách hàng**: xem [quy tắc, phạm vi file, kiểm thử và hướng dẫn thử tay](docs/ACCOUNT.md).

## Kiểm thử và độ phủ

```powershell
mvn clean test
```

JUnit 5/Mockito và các kiểm thử tích hợp tự bật profile `test`, dùng H2 ở chế độ MSSQLServer, không cần tài khoản SQL Server. JaCoCo đã được chấp thuận bổ sung; báo cáo được tạo ngay trong pha `test`:

- `target/site/jacoco/index.html`: báo cáo HTML theo package/class/dòng.
- `target/site/jacoco/jacoco.csv` và `jacoco.xml`: dữ liệu máy đọc.
- `target/surefire-reports/`: kết quả JUnit.


Kiểm thử gồm State/Strategy/Factory, giao dịch và tranh chấp dữ liệu, Clock giả ở các mốc thời gian, phân quyền/CSRF/IDOR, Unicode, demo lặp lại, truy vấn dashboard và duyệt liên kết HTML từ trang chủ theo từng vai trò. H2 không thay thế kiểm chứng SQL Server thật; các bước thủ công nằm trong báo cáo.

## Pattern → file → lý do dùng

Đường dẫn dưới đây tính từ `src/main/java/com/petcare/`.

| Pattern | File / package chính | Lý do dùng | Kiểm thử |
| --- | --- | --- | --- |
| State - Order | `domain/order/OrderState.java`, `PendingState.java`, `ConfirmedState.java`, `ShippingState.java`, `CompletedState.java`, `CancelledState.java` | Mỗi trạng thái quyết định hành động được phép và hoàn kho khi hủy | `OrderStateTest`, `OrderServiceIntegrationTest` |
| State - Appointment | `domain/appointment/AppointmentState.java`, `BookedState.java`, `InProgressState.java`, `DoneState.java`, `CancelledState.java` | Ngăn chuyển bước lịch hẹn trái phép | `AppointmentStateTest`, `AppointmentWebTest` |
| State - VaccinationRecord | `domain/vaccination/VaccinationState.java`, `ScheduledState.java`, `DueSoonState.java`, `OverdueState.java`, `CompletedState.java` | Tách quy tắc thời gian, đổi lịch và hoàn tất mũi tiêm | `VaccinationStateTest`, `VaccinationSchedulerTest` |
| State - Subscription | `domain/subscription/SubscriptionState.java`, `ActiveState.java`, `ExpiredState.java`, `CancelledState.java` | Kiểm soát dùng lượt, hết hạn, hủy và gia hạn | `SubscriptionStateTest`, `SubscriptionIntegrationTest` |
| Strategy - Matching | `service/matching/MatchingStrategy.java`, `WeightedScoreStrategy.java`, `BudgetFirstStrategy.java` | Hoán đổi thuật toán ghép đôi mà không phân nhánh theo loại | `MatchingStrategyTest`, `MatchingServiceTest` |
| Strategy - Discount | `domain/discount/DiscountStrategy.java`, `BronzeDiscount.java`, `SilverDiscount.java`, `GoldDiscount.java`, `PlatinumDiscount.java` | Mỗi hạng cung cấp một chính sách giảm giá | `LoyaltyDomainTest`, `LoyaltyIntegrationTest` |
| Factory - Product | `domain/factory/ProductFactory.java` | Bảng hàm tạo đúng lớp sản phẩm, tránh switch theo loại | `ProductFactoryTest` |
| Policy / Adapter mua hàng | `domain/purchase/ProductPurchasePolicy.java`, `PurchasePolicies.java` | Tách quy tắc mua/trừ/hoàn tồn của từng sản phẩm | `CartPurchaseTest` |
| Observer - sự kiện Spring | `event/LoyaltyEventListener.java`, `SubscriptionEventListener.java`, `VaccinationStatusChangedListener.java` | Tích điểm/cấp gói/thông báo sau hành vi nghiệp vụ, giữ các module tách biệt | `LoyaltyIntegrationTest`, `SubscriptionIntegrationTest`, `VaccinationSchedulerTest` |

Bốn tính chất OOP: entity đóng gói trạng thái và không mở setter nghiệp vụ; `Product`/`ServiceItem` thể hiện kế thừa và trừu tượng; cách tính giá, policy, State và Strategy thể hiện đa hình. Các class pattern có Javadoc tiếng Việt.

