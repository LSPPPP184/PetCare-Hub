# Thú cưng là cá thể duy nhất, số lượng cố định 1

Thay đổi ngày 02/12/2026 (Asia/Saigon). Chỉ thay hành vi số lượng Pet trong luồng mua hàng; giữ kiểu cột, bảng, State, thời điểm xác nhận/trừ/hoàn kho và công thức tiền. Không thêm thư viện, JavaScript, style inline hoặc trang mới.

## Quy tắc và giả định

- Khi thêm Pet, policy bỏ qua hoàn toàn tham số `quantity`: `0`, `1`, `2`, `-1`, `999999`, chuỗi vượt int, `abc`, rỗng và thiếu đều cho một dòng số lượng 1 nếu Pet còn bán/AVAILABLE. `QuantityForm` vẫn binding/validation như cũ nhưng lỗi chỉ được đọc khi policy cần số lượng; không bỏ validation của phụ kiện/gói.
- Thêm lại cùng Pet trong giỏ báo **Thú cưng này đã có trong giỏ hàng**, không tăng số lượng hoặc tạo dòng. POST sửa số lượng Pet luôn báo **Thú cưng chỉ có thể mua 1 cá thể**, kể cả gửi 1, thiếu hoặc sai định dạng; giao dịch không đổi giỏ.
- `CartItem` mới lưu 1 cho Pet; `CartItem.getQuantity()` chuẩn hóa khi đọc. Giả định dữ liệu giỏ cũ chỉ sai số lượng, dòng vẫn tham chiếu đúng một Pet và ràng buộc duy nhất `(cart_id, product_id)` còn hiệu lực. Getter không sửa trường JPA, không phát sinh UPDATE khi GET. Checkout trực tiếp từ service cũng lấy 1 mà không cần mở giỏ trước.
- `Order.fromCart` lấy số lượng chuẩn hóa; constructor `OrderItem` kiểm tra policy và ném `PurchaseException` nếu Pet khác 1. Không tự sửa đơn cũ, không script vá dữ liệu. Đọc dòng Pet lịch sử giữ phép nhân `unitPrice × quantity` (kể cả số lượng lịch sử sai); `totalAmount`, `discountAmount`, `finalAmount` luôn giữ nguyên bản chụp. Nhãn giao diện vẫn là **1 cá thể**; đơn lịch sử sai có thể có số tiền khác giá một cá thể, cần đối chiếu dữ liệu lịch sử chứ không tính lại. Kiểm tra tạo mới không bị nới lỏng.
- Quy tắc đồng thời hiện có: thêm/đặt hàng khóa khách và sản phẩm; không giữ Pet khi tạo đơn PENDING. Hai khách có thể có hai đơn chờ; chỉ một đơn xác nhận thành công nhờ khóa sản phẩm và kiểm tra AVAILABLE. Giữ nguyên test này và bổ sung chạy hai khách thật. Không đổi thành giữ chỗ khi thêm giỏ/checkout.
- Seed giỏ/đơn hiện không chứa Pet: `OrderDemoSeeder` dùng giỏ tạm với phụ kiện, không lưu giỏ; các seeder khác không tạo dòng mua Pet. Vì vậy không sửa seed, không thêm dữ liệu không cần thiết. Runner và khóa ổn định hiện tại giữ nguyên.

## Rà soát trước sửa: mọi nơi phát hiện

Đường dẫn Java dưới đây tính từ `src/main/java/com/petcare/`; template tính từ `src/main/resources/templates/`.

| Nơi rà soát | Trước sửa | Xử lý |
| --- | --- | --- |
| `products/detail.html`, `commerce/purchase.html` | Chi tiết gọi fragment mua chung, tất cả sản phẩm mua được đều có input quantity | Sửa fragment: bỏ hẳn input của Pet, kể cả hidden; nút đã có trong giỏ + liên kết; giữ hiển thị ẩn/RESERVED/SOLD |
| `controller/ProductController`, `dto/ProductView` | Không biết Pet đã nằm trong giỏ riêng | Thêm cờ cá thể qua policy và truy vấn riêng cho khách hiện tại |
| `commerce/cart.html` | Mọi dòng đều có form sửa số lượng | Pet chỉ nhãn 1 cá thể + xóa; phụ kiện/gói giữ form; giữ đủ cột và table-responsive |
| `commerce/checkout.html` | Tên × số lượng cho mọi dòng | Pet hiển thị tên · 1 cá thể; các loại khác giữ nguyên |
| `commerce/order.html`, `controller/OrderController`, `controller/StaffOrderController` | Chi tiết khách/nhân viên dùng cùng bảng số lượng | Sửa template chung, controller đơn giữ nguyên; Pet hiện 1 cá thể |
| `commerce/orders.html`, `commerce/order-fragments.html`, `dto/OrderSummaryView` | Danh sách tóm tắt và nút State không có số lượng dòng | Giữ nguyên |
| `controller/CartController`, `CommerceExceptionHandler`, `dto/QuantityForm` | Validation chung chặn request trước khi biết sản phẩm | Trì hoãn đọc lỗi bằng IntSupplier; giữ form và thông báo lỗi cũ cho phụ kiện/gói; Pet do policy quyết định |
| `service/CartService`, `CommerceService`, `CommerceAccess`, `repository/CartRepository` | Thêm/sửa số lượng int; đọc giỏ riêng; không có truy vấn trạng thái nút mua | Overload nhận số lượng trì hoãn, từ chối sửa Pet dưới khóa; truy vấn tồn tại theo khách hiện tại; giữ API int |
| `domain/Cart`, `CartItem` | Cộng số lượng mọi loại; đọc nguyên quantity đã lưu | Policy chuẩn hóa Pet, từ chối trùng/sửa; getter xử lý giỏ cũ mà không ghi dữ liệu |
| `domain/Order.fromCart`, `OrderItem` | Dựng dòng từ giỏ; policy đã kiểm tra Pet = 1 | Giữ hàng rào domain, thêm Javadoc; đọc tiền dòng Pet cũ không áp lại kiểm tra tạo mới; giữ phép nhân và tổng đã lưu |
| `domain/purchase/ProductPurchasePolicy`, `PetPurchasePolicy` | Chỉ validate/consume/restore; sai quantity Pet bị từ chối khi thêm | Mở rộng đa hình số lượng; Pet bỏ qua request khi thêm, cấm cộng/sửa; giữ consume/restore |
| `AccessoryPurchasePolicy`, `PackagePurchasePolicy`, `AppointmentPurchasePolicy`, `TypedPurchasePolicy`, `PurchasePolicies` | Tồn kho, overflow số lượt, cấm dịch vụ vào giỏ, validate chung, chọn policy | Rà soát và giữ nguyên |
| `dto/CartView`, `OrderView`, `PurchaseAvailability` | Tạo dòng, nhân tiền, kiểm tra mua được | Hai view nhận cờ cá thể; CartView dùng getter chuẩn hóa; PurchaseAvailability giữ nguyên |
| `service/OrderService`, `CommerceLocks`, `domain/order/*` | Khóa, tạo đơn, kiểm tra cả đơn, tiêu/hoàn kho, State | Giữ nguyên; checkout đã hưởng getter CartItem mới |
| `service/SubscriptionService`, `domain/Subscription` | Số lượng gói quyết định số suất/quyền lợi/gia hạn | Giữ nguyên |
| `config/OrderDemoSeeder`, `ProductDemoSeeder`, `ProductLifecycleDemoSeeder`, `DemoDataRunner` và các seeder còn lại | Đơn mẫu chỉ phụ kiện; seed Pet là danh mục, không phải dòng mua | Không có dòng giỏ/đơn Pet cần sửa; giữ khóa, Unicode và tính lặp |
| `products/form.html`, `dto/ProductForm`, `domain/Accessory`, `Pet` | Tồn kho phụ kiện; trạng thái Pet trong catalog được bảo vệ | Không phải chọn số lượng Pet khi mua; giữ nguyên |
| `repository/OrderRepository`, `service/DashboardService`, `dto/DashboardView`, `admin.html` | Tổng hợp quantity lịch sử để xếp sản phẩm bán chạy | Giữ nguyên số liệu lịch sử |
| `static/css/petcare.css` | Bảng cuộn, layout điện thoại, form số lượng đã có | Thêm class không ngắt nhãn 1 cá thể, dùng lại bố cục hướng A |
| `docs/ui/preview/option-a/product.html`, `option-b/product.html`, `preview.js` | Form quantity trong bản mẫu tĩnh; preview.js đã ẩn ô và dùng 1 cho Pet, không phải ứng dụng Spring | Giữ bản thiết kế lịch sử; không thêm/chỉnh JavaScript preview |
| README, demo-script, FACTS, PLAN, STAGE3A/B, ERD/UML và tài liệu tiền/vòng đời | Nhắc số lượng, policy, schema hoặc mô tả giai đoạn cũ | Cập nhật README/demo-script/FACTS/PLAN và tài liệu này; giữ schema và tài liệu giai đoạn lịch sử |

## Danh sách file thay đổi

Không xóa file. Loại bỏ bằng điều kiện render toàn bộ input/form/nút sửa của Pet; không có form riêng cho Pet để xóa. `QuantityForm` còn dùng cho phụ kiện/gói; thông báo Pet cũ được thay bằng thông báo thống nhất, không còn chuỗi mồ côi.

- Domain (6): `Cart.java`, `CartItem.java`, `Order.java`, `OrderItem.java`, `purchase/ProductPurchasePolicy.java`, `purchase/PetPurchasePolicy.java`.
- Service/repository (4): `CartService.java`, `CommerceService.java`, `CommerceAccess.java`, `CartRepository.java`.
- Controller (3): `CartController.java`, `CommerceExceptionHandler.java`, `ProductController.java`.
- DTO (4): `CartView.java`, `OrderView.java`, `ProductView.java`, `QuantityForm.java`.
- Giao diện (5): `commerce/purchase.html`, `commerce/cart.html`, `commerce/checkout.html`, `commerce/order.html`, `static/css/petcare.css`.
- Test (4): sửa `CartPurchaseTest.java`, bổ sung ca trong `CommerceWebTest.java`, `OrderServiceIntegrationTest.java`; thêm `domain/PetQuantityTest.java`.
- Tài liệu (5): `README.md`, `docs/demo-script.md`, `docs/report/FACTS.md`, `docs/PLAN.md`; thêm `docs/PET-QUANTITY.md`.

## Kiểm thử và lý do đổi assertion cũ

Chỉ sửa kỳ vọng cũ tại `CartPurchaseTest.petHasOneUnitAndMustBeAvailable`: `cart.add(pet, 2)` trước đây phải ném lỗi; nay phải thêm thành 1 theo quy tắc bỏ qua request. Lần thêm thứ hai vẫn phải ném lỗi và được siết kiểm tra đúng thông báo. Giữ tất cả assertion về một dòng, quantity = 1, SOLD/AVAILABLE/RESERVED và tiêu/hoàn kho. Không xóa, tắt, nới lỏng test phụ kiện/gói.

- `PetQuantityTest`: mọi giá trị int, constructor CartItem, sửa qua Cart/CartItem, constructor OrderItem sai quantity, policy không đọc supplier, giỏ cũ, nhiều dòng Pet/phụ kiện/gói và tổng tiền.
- `CommerceWebTest`: bảng giá trị request gồm thiếu, rỗng, số âm/0/1/2/lớn, `abc`, tràn int; thêm trùng và POST sửa với đúng thông báo, DB không đổi. Kiểm tra HTML từng dòng, nút riêng theo khách, xóa rồi thêm lại, RESERVED/SOLD/ẩn; dòng phụ kiện/gói vẫn có form và thêm/cộng/sửa thành 4; checkout và hai trang chi tiết; giỏ cũ và đơn COMPLETED cũ giữ dữ liệu/tiền. Các test sẵn có giữ nguyên kỳ vọng.
- `OrderServiceIntegrationTest`: gọi service trực tiếp, checkout giỏ cũ chưa mở web, hai request thêm cùng giỏ, hai khách thêm/đặt/confirm đồng thời. Giữ nguyên toàn bộ test cũ về khóa, rollback, trừ/hoàn kho, State, chống checkout trùng.
- Bộ đầy đủ còn kiểm tra quyền/CSRF/IDOR, MoneyFormatter, phụ kiện vượt tồn, gói nhiều suất/quyền lợi, Unicode và seed chạy lặp.

Đã chạy `mvn -B -ntp clean test` với Java **21.0.12.1**, Spring Boot **3.5.16** ngày 02/12/2026: **BUILD SUCCESS, 751 test, 0 failures, 0 errors, 0 skipped** (thêm 58 ca so với 693 ca trước thay đổi). Nhóm tập trung trước đó: 139 ca đạt. Kết quả ở `target/surefire-reports`, báo cáo JaCoCo ở `target/site/jacoco/index.html`; `git diff --check` đạt. H2 chỉ dùng trong test. Chưa có thông tin đăng nhập để kiểm chứng SQL Server thật; quan sát responsive trên trình duyệt cần thực hiện các bước dưới đây.

## Tự thử trên web và SQL Server

Không cần tạo lại DB hoặc migration cho thay đổi này. Nếu DB demo đã dùng hết Pet AVAILABLE và cần bộ demo ban đầu, tạo **database demo riêng mới** trong SQL Server rồi đổi DB_URL; không xóa DB đang sử dụng. Runner không tự reset/backfill dữ liệu cũ.

```powershell
$env:DB_URL='jdbc:sqlserver://localhost:1433;databaseName=petcare_hub;encrypt=true;trustServerCertificate=true'
$env:DB_USERNAME='<tài khoản SQL Server>'
$env:DB_PASSWORD='<mật khẩu SQL Server của bạn>'
mvn spring-boot:run '-Dspring-boot.run.profiles=demo'
```

1. Mở `http://localhost:8080`, đăng nhập CUSTOMER từ README, theo menu danh mục → Thú cưng → một Pet AVAILABLE. Không có input quantity, chỉ nút Thêm vào giỏ. Bấm một lần rồi quay lại: Đã có trong giỏ bị vô hiệu, Xem giỏ hàng hoạt động. Mở cùng Pet bằng CUSTOMER khác: vẫn có nút thêm. Khách/STAFF/ADMIN giữ quyền cũ.
2. Giỏ có nhãn **1 cá thể**, giá đúng và **Xóa khỏi giỏ**, không có nút cập nhật Pet. Xóa rồi quay lại chi tiết thấy nút Thêm vào giỏ. Thêm phụ kiện/gói hợp lệ: chọn 2, thêm 1 lần nữa, sửa thành 4; vượt tồn phụ kiện bị từ chối. Đặt đơn hỗn hợp; đối chiếu một giá Pet + các dòng còn lại và giảm giá nếu có.
3. CUSTOMER và STAFF mở chi tiết đơn qua menu. Pet là 1 cá thể; phụ kiện/gói vẫn là số lượng đã chốt, tiền qua MoneyFormatter. STAFF xác nhận → giao → hoàn tất; kho phụ kiện và Pet đổi đúng như trước. Hủy một đơn CONFIRMED riêng để thử hoàn kho đúng một lần.
4. Dùng công cụ mạng của trình duyệt phát lại POST có cookie/CSRF của chính phiên, với `quantity` lần lượt `0`, `1`, `2`, `-1`, `999999`, `abc`, chuỗi rất lớn và bỏ tham số. Mỗi ca thêm lần đầu vào giỏ trống chỉ có một Pet = 1; lần hai báo trùng. Phát lại POST `/cart/items/{productId}/quantity` với cùng các giá trị: đúng thông báo cố định, giỏ không đổi, không 500. Phụ kiện/gói vẫn từ chối request thiếu/sai như trước.
5. Hai phiên CUSTOMER thêm và đặt cùng Pet; dùng hai phiên STAFF xác nhận hai đơn gần đồng thời. Chỉ một đơn CONFIRMED, bên còn lại báo không còn sẵn sàng; không bán Pet hai lần. Cùng một khách gửi thêm Pet đồng thời: chỉ một dòng giỏ. Cùng một giỏ gửi checkout đồng thời: một đơn được tạo.
6. Nếu DB đã có giỏ Pet quantity khác 1: mở giỏ/checkout, thấy 1 cá thể và giá một lần; truy vấn chỉ đọc `cart_items` để đối chiếu giá trị lưu chưa bị sửa bởi GET. Đặt hàng tạo `order_items.quantity=1`. Nếu có đơn COMPLETED lịch sử sai quantity, đọc chi tiết hai vai trò vẫn được, quantity và tổng/giảm giá/thanh toán trong DB không đổi. Không cần tự tạo lỗi dữ liệu trong DB để chạy demo; các fixture lỗi đã có trong test.
7. Thử Pet ẩn/RESERVED/SOLD: trang ẩn trả 404 như cũ, Pet không còn sẵn sàng giữ thông báo cũ, không hiện nút mua hoặc trạng thái đã trong giỏ thay cho thông báo đó. Đổi tên có dấu, lưu và tải lại; kiểm tra tiếng Việt và metadata chuỗi SQL Server vẫn `nvarchar`.
8. Thu nhỏ trình duyệt về khoảng 375px: bảng cuộn ngang trong vùng bảng, các cột vẫn thẳng hàng, nhãn 1 cá thể không bị tách, form checkout và nút xóa dùng được. Dùng Tab tới liên kết/nút/input; input phụ kiện/gói và nút xóa có nhãn rõ, nút vô hiệu không nhận thao tác.
9. Khởi động demo lại hai lần với cùng DB: đối chiếu ID/seedKey/số bản ghi và dữ liệu đã thao tác không bị nhân bản/reset. Không seed thêm đơn Pet mới và không thay cấu trúc cột quantity.
