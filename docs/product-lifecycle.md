# Vòng đời sản phẩm

## Nguyên nhân đã xác minh

Trước thay đổi, `ProductController.manage` gọi `ProductService.search(..., true)`;
`ProductRepository.searchPage` có điều kiện `(:staff = true or p.active = true)`.
Vì vậy danh sách quản lý **đã bao gồm sản phẩm ẩn**, không phải chỉ lấy active.
Template dùng chung danh mục công khai, chưa có bộ lọc trạng thái hoặc thao tác hiện lại/xóa,
luôn hiện nút Ẩn, và dẫn Chi tiết sang `/products/{id}` (404 khi đã ẩn).
Phân trang 12 dòng cũng khiến sản phẩm cần tìm có thể nằm ở trang khác.

## Quy tắc

- STAFF/ADMIN quản lý qua menu **Quản lý sản phẩm** hoặc **Sản phẩm đã ẩn**;
  mặc định **Đang bán**, chọn **Đã ẩn** hoặc **Tất cả**. Bộ lọc được thực hiện trong
  JPQL trước phân trang; tham số lạ trở về Đang bán. Tìm kiếm, nhóm, sắp giá và bộ lọc
  được giữ trong liên kết phân trang. Số đã ẩn đếm toàn danh mục, không thay số liệu dashboard.
- Ẩn và hiện lại là POST + CSRF, nhận ID từ đường dẫn và version đã đọc.
  Không nhận `active` hoặc lệnh xóa từ ProductForm. Chỉ đổi `active`, giữ giá, tồn kho,
  PetStatus và hồ sơ. Đọc trạng thái hiện tại dưới khóa trước: nếu đã đúng trạng thái yêu cầu,
  trả thành công **Sản phẩm đã được ẩn rồi** / **Sản phẩm đang được hiển thị**, kể cả version cũ;
  không ghi và không tăng version. Chỉ khi thực sự cần đổi trạng thái mới kiểm tra version:
  version cũ trả 409 qua GlobalExceptionHandler: **Dữ liệu đã được thay đổi, vui lòng tải lại trang**.
  Quy tắc này chỉ áp dụng cho ẩn/hiện; sửa sản phẩm và xóa vĩnh viễn vẫn luôn kiểm tra version.
- Công khai chỉ thấy sản phẩm đang bán. URL công khai của sản phẩm ẩn trả 404;
  STAFF/ADMIN dùng `/staff/products/{id}` từ danh sách quản lý để xem.
- Sản phẩm ẩn còn trong giỏ có cảnh báo **không còn bán**; checkout bị từ chối,
  không tạo đơn hoặc trừ kho. POST **Xác nhận gỡ sản phẩm không còn bán** đọc lại trạng thái
  dưới khóa rồi chỉ gỡ dòng vẫn đang ẩn. Sản phẩm đã hiện lại được giữ trong giỏ.
- Policy mua hàng chỉ báo **Sản phẩm không còn bán.** Checkout từ giỏ bổ sung
  **Vui lòng gỡ khỏi giỏ hàng trước khi đặt hàng.** sau khi khóa và đọc lại sản phẩm.
  Xác nhận đơn và gia hạn Subscription không hướng dẫn gỡ giỏ; giữ nguyên quy tắc nghiệp vụ hiện có.
- Đơn và lịch hẹn đã có được giữ nguyên; chi tiết đơn sử dụng đơn giá đã chụp.
  Hiện OrderItem chưa chụp tên, nên tên trong đơn vẫn lấy từ Product như trước.
  Không đổi State hoặc quy tắc xác nhận đơn (đơn PENDING vẫn kiểm tra khả năng mua lúc confirm).
- Dịch vụ ẩn không nhận lịch mới và không xuất hiện ở dropdown. Gói ẩn không mua/gia hạn mới.
  Subscription đã cấp giữ quyền lợi đã chụp và dùng được cho dịch vụ còn bán, dù sản phẩm gói bị ẩn.
- `/quiz/results` đối chiếu toàn bộ ID trong bản chụp session bằng một truy vấn repository,
  chỉ giữ Pet active và AVAILABLE, áp dụng cho cả khách và người đăng nhập. Không tính lại điểm,
  giữ thứ tự tương đối và đánh số lại từ 1. Hết kết quả có thông báo tiếng Việt và liên kết **Làm lại quiz**.
  Không thay bản chụp session: sản phẩm hiện lại có thể xuất hiện ở vị trí cũ khi tải lại;
  làm quiz mới mới chấm điểm và chọn ứng viên lại.
- Lịch sử quiz giữ nguyên tên, điểm, thứ tự và giải thích tại thời điểm làm bài. Một truy vấn gộp
  trạng thái hiện tại chỉ quyết định nhãn **Không còn bán** và bỏ liên kết chi tiết cho mục
  đã ẩn/RESERVED/SOLD/không còn tồn tại; mục còn bán vẫn có liên kết. Không sửa dữ liệu lịch sử.
- Chỉ ADMIN được GET trang xác nhận và POST xóa tại `/admin/products/{id}/delete`.
  GET không xóa; trang xác nhận có tên được escape, cảnh báo **không thể khôi phục**, nút xác nhận/hủy.
  STAFF/CUSTOMER nhận 403, khách chưa đăng nhập được chuyển đăng nhập (POST hợp lệ cần CSRF).
  ID không tồn tại trả 404. Form cũ khi xóa cũng kiểm tra version.

## Danh sách tham chiếu đã rà toàn bộ entity

`ProductDeletionPolicy` là nơi duy nhất kiểm tra các nguồn dưới đây, không chỉ đơn đang xử lý:

| Nguồn | Trường/bảng | Quyết định |
| --- | --- | --- |
| Dòng đơn hàng | `OrderItem.product` / `order_items.product_id` | Từ chối, kể cả đơn hủy/hoàn tất; đây cũng là lịch sử tiêu/hoàn kho hiện có |
| Dòng giỏ hàng | `CartItem.product` / `cart_items.product_id` | Từ chối |
| Dịch vụ trong gói | `MonthlyCarePackage.coveredServices` / `monthly_package_services.service_id` | Từ chối xóa dịch vụ được gói áp dụng |
| Bản chụp gói trong đơn | `OrderItem.snapshotPackage` / `order_items.snapshot_package_id` | Từ chối |
| Bản chụp dịch vụ trong đơn | `OrderItem.snapshotServices` / `order_item_snapshot_services.service_id` | Từ chối |
| Gói đã cấp | `Subscription.carePackage` / `subscriptions.care_package_id` | Từ chối ở mọi trạng thái |
| Bản chụp dịch vụ đã cấp | `Subscription.coveredServices` / `subscription_services.service_id` | Từ chối |
| Lịch hẹn | `Appointment.service` / `appointments.service_id` | Từ chối ở mọi trạng thái |
| Lịch sử quiz | `QuizResult.matches[].petId` / `quiz_matches.pet_id` | Từ chối; tham chiếu scalar, không có FK |
| Trạng thái Pet | `Pet.status` | RESERVED/SOLD luôn từ chối dù chưa tìm thấy tham chiếu |

Các quan hệ sở hữu được phép xóa cùng sản phẩm: bảng kế thừa JOINED (`pet_products`,
`accessory_products`, `service_items`, `groomingservice_products`, `vetservice_products`,
`monthlycarepackage_products`), `Pet.profile` → `pet_profiles.pet_id` (cascade + orphanRemoval),
và dòng `monthly_package_services.package_id` do gói sở hữu. Xóa gói không xóa các dịch vụ.
Đây là cách hiểu “chưa có dữ liệu liên quan” loại trừ chính dữ liệu cấu tạo sản phẩm,
phù hợp yêu cầu dọn PetProfile/danh sách dịch vụ của gói.

Không có entity/bảng giao dịch kho riêng trong mã nguồn hiện tại. `Accessory.stockQuantity`
được tiêu/hoàn qua OrderService và OrderItem. Không dựng thêm sổ kho trong phạm vi này.
`OwnedPet` là hồ sơ độc lập, không lưu Product/Pet ID; HealthRecord/VaccinationRecord chỉ tham chiếu
OwnedPet. SubscriptionGrant, PointTransaction tham chiếu Order/Appointment/Subscription, đã được
bảo vệ qua các liên kết trên. User, LoyaltyAccount và các bảng còn lại không tham chiếu sản phẩm.
PetProfile là hồ sơ ghép đôi thuộc sản phẩm; **lịch sử quiz** mới là tham chiếu ngoài chặn xóa.

## Giao dịch và đồng thời

Kiểm tra version, chính sách và xóa/flush nằm trong cùng giao dịch. Khóa ghi sản phẩm dùng chung
`CommerceLocks` với thêm giỏ, checkout, confirm/cancel đơn, đặt lịch và gia hạn. Cấu hình dịch vụ
của gói khóa các ID theo thứ tự tăng; lưu quiz khóa ứng viên trước khi tạo bản chụp scalar.
Tham chiếu đã có khiến xóa thất bại; xóa thắng khóa khiến thao tác tạo tham chiếu không thể hoàn tất.
FK là hàng rào cuối với bên ghi ngoài ứng dụng; lỗi toàn vẹn khi xóa được chuyển thành từ chối
tiếng Việt và rollback. Không hỗ trợ bên ngoài ghi trực tiếp `quiz_matches.pet_id` bỏ qua khóa ứng dụng.

Log INFO chỉ phát sau commit, gồm định danh đăng nhập người xóa, ID sản phẩm và Instant từ Clock inject;
không ghi mật khẩu, thông tin form hay chuỗi kết nối. Rollback không ghi log xóa thành công.
Không thêm cột chuỗi/thư viện; cấu hình nationalized hiện có tiếp tục sinh nvarchar trên SQL Server.

## Demo và thử tay

Database demo trống có 31 sản phẩm: 27 sản phẩm cũ + `DEMO:LIFECYCLE:PET`, `ACCESSORY`, `SERVICE`
(ba sản phẩm ẩn), `DELETE` (Đồ chơi mẫu để thử xóa, không có tham chiếu).
`DEMO:PRODUCT:ACCESSORY:1` (Phụ kiện 1) đã có dòng đơn seed để thử từ chối.
Khóa ổn định, chạy seed lại không trùng hay reset trạng thái. Runner không seed lại database
đã có dữ liệu, nên sản phẩm đã xóa không được tái tạo khi khởi động ứng dụng.
Muốn bộ seed mới, tạo **database demo riêng mới**, không xóa database đang sử dụng.

```powershell
$env:DB_URL='jdbc:sqlserver://localhost:1433;databaseName=petcare_hub_demo;encrypt=true;trustServerCertificate=true'
$env:DB_USERNAME='<tài khoản SQL Server>'
$env:DB_PASSWORD='<mật khẩu của bạn>'
mvn spring-boot:run '-Dspring-boot.run.profiles=demo'
```

1. STAFF: menu Quản lý sản phẩm → Đã ẩn → xem Mèo Mướp tạm ẩn → Hiển thị lại.
   Kiểm tra xuất hiện trong Đang bán/danh mục. Ẩn lại; xem chi tiết từ quản lý vẫn được,
   URL công khai bằng phiên khách/CUSTOMER nhận 404. STAFF không thấy nút xóa.
2. ADMIN: thử xóa Phụ kiện 1 → xác nhận → bị từ chối bằng thông báo có lý do, đơn cũ vẫn xem được.
   Thử xóa Đồ chơi mẫu để thử xóa → Hủy (còn nguyên) → xác nhận lại (mất khỏi Tất cả).
3. Hai tab quản lý cùng version: cả hai cùng gửi Ẩn (hoặc Hiển thị lại) → một thao tác đổi trạng thái,
   thao tác kia thành công và báo trạng thái hiện tại; version chỉ tăng một lần.
   Tải hai tab sửa/ẩn, tab A sửa tên rồi tab B gửi Ẩn khi sản phẩm vẫn đang bán → 409 tiếng Việt.
   Gửi lại đúng POST đã thành công cũng trả thông báo trạng thái hiện tại, không tăng version.
   Form sửa và xóa mang version cũ vẫn bị từ chối như trước.
4. CUSTOMER thêm phụ kiện còn kho vào giỏ; STAFF ẩn nó. CUSTOMER tải lại thấy cảnh báo,
   checkout không tạo đơn; xác nhận gỡ chỉ bỏ dòng ẩn. Đối chiếu tồn kho trước/sau ẩn/hiện/gỡ.
5. Ẩn dịch vụ: không còn trong trang dịch vụ/dropdown và không đặt lịch mới từ form cũ.
   Lịch cũ còn nguyên. Ẩn gói đã cấp: không mua/gia hạn mới, vẫn dùng lượt của Subscription
   cho dịch vụ còn bán. Xem đơn cũ với sản phẩm ẩn và giá đã chụp.
6. Kiểm tra trên điện thoại 390 px, bàn phím Tab/Enter: tab trạng thái, tên dài, nút quản lý,
   trang xác nhận, cảnh báo giỏ. Không có JavaScript confirm hoặc CSS inline.
7. SQL Server thật: kiểm tra `INFORMATION_SCHEMA.COLUMNS` không có cột chuỗi varchar/char/text;
   lưu/tải lại các tên tiếng Việt trên, kiểm tra không mất dấu. Đối chiếu FK bảng nối và không còn
   PetProfile/dòng dịch vụ mồ côi sau xóa. Kiểm tra log INFO và khởi động lại để xác nhận không sinh bản sao.
8. Kiểm tra SQL Server đồng thời: dùng hai phiên CUSTOMER/ADMIN cùng sản phẩm chưa liên quan;
   một bên thêm giỏ/đặt đơn và bên kia xác nhận xóa. Chỉ một bên được hoàn tất;
   bên còn lại nhận từ chối/không tìm thấy, không có đơn nửa chừng. Nếu sản phẩm đã có sẵn
   trong giỏ thì xóa luôn bị chặn ngay từ CartItem.
9. Làm quiz ở phiên khách và phiên CUSTOMER; giữ trang kết quả mở. STAFF ẩn một thú cưng trong
   top 3 rồi tải lại `/quiz/results` bằng từng phiên: mục ẩn biến mất, điểm các mục còn lại không đổi,
   vị trí liên tục từ 1. Ẩn hết các mục để thử thông báo trống và **Làm lại quiz**. Hiện lại và làm
   quiz mới để kiểm tra sản phẩm xuất hiện. Mở lịch sử CUSTOMER: tên/điểm cũ giữ nguyên,
   mục không còn bán có badge và không có liên kết chi tiết. Kiểm tra cả thú RESERVED/SOLD.
10. Tạo đơn PENDING rồi ẩn sản phẩm: STAFF xác nhận nhận **Sản phẩm không còn bán.**, không nhắc giỏ.
    Gói đã cấp đủ điều kiện gia hạn nhưng sản phẩm gói bị ẩn cũng nhận thông báo này.
    Checkout với dòng giỏ bị ẩn vẫn có hướng dẫn gỡ, không tạo đơn hoặc trừ kho.

## Kiểm thử và thay đổi test cũ

Trước vòng sửa sau review ngày 02/12/2026: `mvn -B -ntp clean test` bằng Java 21.0.12.1 **BUILD SUCCESS**:
**675 test / 52 lớp, 0 thất bại, 0 lỗi, 0 bỏ qua** (gồm 38 ca mới về vòng đời sản phẩm).
`git diff --check` sạch. Trình duyệt kiểm thử không kết nối được localhost (timeout),
nên chưa xác nhận trực quan responsive; nội dung trang/form/quyền được kiểm chứng bằng MockMvc.
Chưa chạy SQL Server thật do không có thông tin kết nối.

Chạy `mvn clean test` bằng Java 21. `ProductLifecycleIntegrationTest` kiểm tra từng nguồn
tham chiếu độc lập, xóa quan hệ sở hữu, rollback, hai thứ tự thắng khóa giữa tạo đơn/xóa,
giỏ ẩn, đơn cũ, gói ẩn, lịch hẹn và quiz. `ProductLifecycleWebTest` kiểm tra bốn vai trò,
CSRF, 404, 409, escape tên, filter/phân trang và nội dung nút hợp lệ.

- `ProductFlowTest.staffCreatesEditsAndHidesEachSubtype`: gửi version của sản phẩm vào POST Ẩn,
  theo hợp đồng mới phát hiện form cũ; giữ mọi assertion subtype/giá/tồn/trạng thái.
- `ProductFlowTest.repositoryFiltersVisibilityAndLiteralNameAcrossSubtypes`: dựng fixture ẩn bằng
  domain để test tập trung vào truy vấn repository; luồng service có kiểm tra quyền được test riêng.
- `ProductDemoTest.seedsExpectedCountsAndDoesNotDuplicate`: đếm chính xác 31, gồm 15 Pet,
  10 Accessory, 3 Grooming, 2 Vet, 1 Monthly; thêm kiểm tra tên có dấu và chạy lại seeder vòng đời.
- `CommerceWebTest`: assertion cảnh báo đổi thành “Sản phẩm không còn bán” và nút xác nhận gỡ,
  giữ kiểm tra từ chối checkout/tồn kho trước đó.
- `MatchingDemoTest.stableKeysDiverseProfilesVietnameseAndNoResetOnRerun`: so tập ID toàn bộ Pet
  trước/sau seeder thay vì so toàn bộ với tập ứng viên active; demo nay có thêm Pet ẩn hợp lệ.
  Giữ so sánh tập ID chính xác và thêm kiểm tra ứng viên đều active, Pet ẩn đúng khóa seed.

Vòng sửa sau review chỉ thay ba quy tắc đã thống nhất, không thêm thư viện hoặc đổi schema:

Kết quả cuối ngày 02/12/2026: `mvn -B -ntp clean test` bằng Java 21.0.12.1
**BUILD SUCCESS — 693 test / 52 lớp, 0 thất bại, 0 lỗi, 0 bỏ qua** (thêm 18 ca).
Không xóa hoặc vô hiệu hóa test; các assertion cũ thay đổi được giải thích bên dưới.

- `MatchingServiceTest`: xác nhận một truy vấn ID gộp, không gọi lại Strategy, giữ nguyên điểm/thứ tự
  và bản chụp; session trống/danh sách trống không phát sinh truy vấn sản phẩm.
- `MatchingWebTest`: thêm ca cùng session cho khách/CUSTOMER, hiện lại rồi làm quiz mới, RESERVED/SOLD,
  lịch sử có badge/không có liên kết, lọc hết kết quả. Assertion cũ `emptyResultsAndMissingSessionAreNavigable`
  đổi sang thông báo trống mới và kiểm tra thêm **Làm lại quiz**; vẫn kiểm tra session thiếu và HTTP 200.
  Fixture dùng Clock cố định; so sánh toàn bộ trường bản chụp, gồm đáp án và thời điểm, không phụ thuộc
  định danh đối tượng Java hoặc độ chính xác phần lẻ giây của đồng hồ thật/database.
- `ProductLifecycleIntegrationTest.hideShowAndRepeatedActionsPreserveAllCatalogAndStockFields`: đổi
  assertion sang đúng hai thông báo trạng thái mới, bổ sung lặp với version cũ và giữ kiểm tra version,
  toàn bộ thông tin sản phẩm/tồn kho. Ca gói ẩn gia hạn yêu cầu thông báo chính xác, không còn chỉ kiểm tra chuỗi con.
- `ProductLifecycleWebTest`: gửi lại nguyên POST ẩn/hiện thành công, version không tăng; giữ ca 409
  khi phải đổi trạng thái với version cũ. Integration test thêm hai POST đồng thời qua MockMvc,
  kiểm tra đúng một thông báo thay đổi, một thông báo trạng thái và version tăng đúng 1;
  sửa/xóa vẫn từ chối form cũ sau thao tác ẩn lặp.
- `CommerceWebTest`, `SubscriptionIntegrationTest`: thông báo đúng ngữ cảnh ở checkout/xác nhận đơn/
  gia hạn; thất bại không tạo đơn, trừ kho, đổi State hay để lại cờ gia hạn chờ.

H2 MODE=MSSQLServer chỉ là kiểm thử tự động; không thay thế kiểm chứng nvarchar, kế hoạch khóa
và thao tác thực trên SQL Server. Các bước 7–8 cần người dùng có thông tin kết nối thực hiện.

## Các file thay đổi

Riêng vòng sửa ba mục sau review:

| Phạm vi | File |
| --- | --- |
| Quiz | `controller/MatchingController.java`, `service/MatchingService.java`, `repository/MatchingPetRepository.java`, `templates/matching/results.html` |
| Thông báo mua hàng | `domain/purchase/TypedPurchasePolicy.java`, `service/OrderService.java` |
| Quy tắc ẩn/hiện | `service/ProductService.java` |
| Kiểm thử | `MatchingServiceTest.java`, `MatchingWebTest.java`, `CommerceWebTest.java`, `SubscriptionIntegrationTest.java`, `ProductLifecycleIntegrationTest.java`, `ProductLifecycleWebTest.java` |
| Tài liệu | `docs/PLAN.md`, `docs/product-lifecycle.md`, `docs/demo-script.md`, `docs/report/FACTS.md` |

Danh sách của toàn giai đoạn vòng đời sản phẩm (bao gồm thay đổi trước review):

Đường dẫn Java dưới `src/main/java/com/petcare/`:

| Nhóm | File |
| --- | --- |
| Nghiệp vụ | `service/ProductService.java`, `service/ProductDeletionPolicy.java` (mới), `service/CommerceLocks.java`, `service/CartService.java`, `service/CommerceService.java`, `service/SubscriptionService.java` (Javadoc) |
| Domain/DTO | `domain/Product.java`, `domain/Pet.java`, `domain/ProductVisibility.java` (mới), `domain/ProductDeletionException.java` (mới), `domain/purchase/TypedPurchasePolicy.java`, `dto/ProductView.java`, `dto/CartView.java` |
| Truy vấn/controller | `repository/ProductRepository.java`, `repository/MatchingPetRepository.java`, `controller/ProductController.java`, `controller/CartController.java`, `controller/GlobalExceptionHandler.java` |
| Seed | `config/DemoDataRunner.java`, `config/ProductLifecycleDemoSeeder.java` (mới) |

Giao diện dưới `src/main/resources/`: `templates/products/list.html`, `detail.html`,
`delete.html` (mới), `templates/commerce/cart.html`, `templates/fragments/layout.html`,
`templates/home.html`, `static/css/petcare.css`.

Kiểm thử dưới `src/test/java/com/petcare/`: `ProductLifecycleIntegrationTest.java` và
`ProductLifecycleWebTest.java` (mới), `ProductFlowTest.java`, `ProductDemoTest.java`, `CommerceWebTest.java`, `MatchingDemoTest.java`.

Tài liệu: `README.md`, `docs/demo-script.md`, `docs/report/FACTS.md`, `docs/PLAN.md`,
`docs/product-lifecycle.md` (mới). Không sửa pom.xml, cấu hình kết nối hay State của Order.
