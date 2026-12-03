# Rà soát điều hướng GĐ9 - 18/11/2026

Đã đối chiếu toàn bộ mapping trong các controller với menu, liên kết và form Thymeleaf. Kiểm thử `StageNineDemoTest.allFeatureGetRoutesAreReachableByFollowingLinksForTheirRoles` xuất phát từ `/`, duyệt các `href` nội bộ bằng MockMvc cho khách/CUSTOMER/STAFF/ADMIN và yêu cầu HTTP 200. Mỗi mẫu trang lấy một ID và một bộ query làm đại diện; kiểm thử module riêng kiểm tra những trạng thái khác. Chi tiết lịch sử quiz cần gửi quiz trước, được kiểm chứng trong `MatchingWebTest`.

Cập nhật giao diện quiz 03/12/2026: kết quả sau khi gửi quiz, liên kết **Kết quả quiz gần nhất** (`/quiz/results`) và chi tiết lịch sử (`/quiz/history/{id}`) đều dùng `matching/results.html`. Đã rà toàn bộ template và fragment: chỉ template này hiển thị ba phần giải thích điểm, nay đã gỡ; giữ nguyên menu, mọi liên kết và bảng lịch sử. Thẻ kết quả vẫn có thứ tự, phần trăm, thanh tiến độ, lý do và nút chi tiết theo tình trạng bán. Công thức vẫn nằm trong [matching-algorithm.md](matching-algorithm.md) và test thuật toán, chỉ không còn hiển thị cho người dùng; bản chụp vẫn giữ dữ liệu giải thích. `MatchingWebTest` kiểm tra cả HTML kết quả/chi tiết lịch sử và danh sách lịch sử không còn các phần đã gỡ; `details/summary` của menu chung vẫn được giữ.

**Kết quả:** không phát hiện trang nghiệp vụ mồ côi. Hai dashboard đã có menu từ trước nhưng thiếu liên kết trực tiếp trong phần nội dung trang chủ; đã bổ sung đúng vai trò. Dashboard quản trị mới có liên kết đến đơn hàng, lịch làm việc, cảnh báo tiêm phòng, sửa sản phẩm top 5 và thành viên. Các nút POST chỉ hiện khi vai trò/State cho phép.

404/403/500 là trang phản hồi lỗi, không phải chức năng cần gắn menu; đều dùng header/footer chung và có nút Về trang chủ. `/403` do Security chuyển tiếp, `/error` do Spring Boot xử lý. Không cung cấp route gây lỗi 500 trong mã production; test dùng controller giả trong test.

## Toàn bộ route ứng dụng

| Controller | HTTP / route | Vai trò | Đường dẫn vào / form |
| --- | --- | --- | --- |
| AppointmentController | `GET /appointments/services` | Công khai | Menu dịch vụ / lịch của tôi; chọn dịch vụ → khung giờ → xác nhận; danh sách → chi tiết |
| AppointmentController | `GET /appointments/slots` | CUSTOMER, chỉ dữ liệu của mình | Menu dịch vụ / lịch của tôi; chọn dịch vụ → khung giờ → xác nhận; danh sách → chi tiết |
| AppointmentController | `GET /appointments/confirm` | CUSTOMER, chỉ dữ liệu của mình | Menu dịch vụ / lịch của tôi; chọn dịch vụ → khung giờ → xác nhận; danh sách → chi tiết |
| AppointmentController | `POST /appointments` | CUSTOMER, chỉ dữ liệu của mình | Menu dịch vụ / lịch của tôi; chọn dịch vụ → khung giờ → xác nhận; danh sách → chi tiết |
| AppointmentController | `GET /appointments` | CUSTOMER, chỉ dữ liệu của mình | Menu dịch vụ / lịch của tôi; chọn dịch vụ → khung giờ → xác nhận; danh sách → chi tiết |
| AppointmentController | `GET /appointments/{id}` | CUSTOMER, chỉ dữ liệu của mình | Menu dịch vụ / lịch của tôi; chọn dịch vụ → khung giờ → xác nhận; danh sách → chi tiết |
| AppointmentController | `POST /appointments/{id}/cancel` | CUSTOMER, chỉ dữ liệu của mình | Menu dịch vụ / lịch của tôi; chọn dịch vụ → khung giờ → xác nhận; danh sách → chi tiết |
| AuthController | `GET /login` | Công khai | Menu khách / form đăng ký |
| AuthController | `GET /register` | Công khai | Menu khách / form đăng ký |
| AuthController | `POST /register` | Công khai | Menu khách / form đăng ký |
| CartController | `GET /cart` | CUSTOMER, chỉ dữ liệu của mình | Menu CUSTOMER; chi tiết sản phẩm; form giỏ hàng / thanh toán |
| CartController | `POST /cart/items` | CUSTOMER, chỉ dữ liệu của mình | Menu CUSTOMER; chi tiết sản phẩm; form giỏ hàng / thanh toán |
| CartController | `POST /cart/items/{id}/quantity` | CUSTOMER, chỉ dữ liệu của mình | Menu CUSTOMER; chi tiết sản phẩm; form giỏ hàng / thanh toán |
| CartController | `POST /cart/items/{id}/remove` | CUSTOMER, chỉ dữ liệu của mình | Menu CUSTOMER; chi tiết sản phẩm; form giỏ hàng / thanh toán |
| CartController | `GET /checkout` | CUSTOMER, chỉ dữ liệu của mình | Menu CUSTOMER; chi tiết sản phẩm; form giỏ hàng / thanh toán |
| CartController | `POST /checkout` | CUSTOMER, chỉ dữ liệu của mình | Menu CUSTOMER; chi tiết sản phẩm; form giỏ hàng / thanh toán |
| DemoDateController | `GET /admin/demo/health` | ADMIN | Menu và trang chủ Giả lập ngày tiêm phòng (chỉ demo); form chọn ngày |
| DemoDateController | `POST /admin/demo/health` | ADMIN | Menu và trang chủ Giả lập ngày tiêm phòng (chỉ demo); form chọn ngày |
| LoyaltyController | `GET /membership` | CUSTOMER, chỉ dữ liệu của mình | Menu Thẻ thành viên / Quản lý thành viên → chi tiết thẻ; form đổi voucher / điều chỉnh |
| LoyaltyController | `POST /membership/redeem` | CUSTOMER, chỉ dữ liệu của mình | Menu Thẻ thành viên / Quản lý thành viên → chi tiết thẻ; form đổi voucher / điều chỉnh |
| LoyaltyController | `GET /admin/members` | ADMIN | Menu Thẻ thành viên / Quản lý thành viên → chi tiết thẻ; form đổi voucher / điều chỉnh |
| LoyaltyController | `GET /admin/members/{id}` | ADMIN | Menu Thẻ thành viên / Quản lý thành viên → chi tiết thẻ; form đổi voucher / điều chỉnh |
| LoyaltyController | `POST /admin/members/{id}/adjust` | ADMIN | Menu Thẻ thành viên / Quản lý thành viên → chi tiết thẻ; form đổi voucher / điều chỉnh |
| MatchingController | `GET /quiz` | Công khai | Menu Quiz / Kết quả gần nhất / Lịch sử → chi tiết kết quả đã lưu; form gửi quiz |
| MatchingController | `POST /quiz` | Công khai | Menu Quiz / Kết quả gần nhất / Lịch sử → chi tiết kết quả đã lưu; form gửi quiz |
| MatchingController | `GET /quiz/results` | Công khai | Menu Quiz / Kết quả gần nhất / Lịch sử → chi tiết kết quả đã lưu; form gửi quiz |
| MatchingController | `GET /quiz/history` | Đã đăng nhập, chỉ lịch sử của mình | Menu Quiz / Kết quả gần nhất / Lịch sử → chi tiết kết quả đã lưu; form gửi quiz |
| MatchingController | `GET /quiz/history/{id}` | Đã đăng nhập, chỉ lịch sử của mình | Menu Quiz / Kết quả gần nhất / Lịch sử → chi tiết kết quả đã lưu; form gửi quiz |
| OrderController | `GET /orders` | CUSTOMER, chỉ dữ liệu của mình | Menu Đơn hàng của tôi → chi tiết; nút hủy khi State cho phép |
| OrderController | `GET /orders/{id}` | CUSTOMER, chỉ dữ liệu của mình | Menu Đơn hàng của tôi → chi tiết; nút hủy khi State cho phép |
| OrderController | `POST /orders/{id}/cancel` | CUSTOMER, chỉ dữ liệu của mình | Menu Đơn hàng của tôi → chi tiết; nút hủy khi State cho phép |
| OwnedPetController | `GET /my-pets` | CUSTOMER, chỉ dữ liệu của mình | Menu Thú cưng của tôi / Thêm thú cưng → hồ sơ → sửa; form đổi lịch trong timeline |
| OwnedPetController | `GET /my-pets/new` | CUSTOMER, chỉ dữ liệu của mình | Menu Thú cưng của tôi / Thêm thú cưng → hồ sơ → sửa; form đổi lịch trong timeline |
| OwnedPetController | `POST /my-pets` | CUSTOMER, chỉ dữ liệu của mình | Menu Thú cưng của tôi / Thêm thú cưng → hồ sơ → sửa; form đổi lịch trong timeline |
| OwnedPetController | `GET /my-pets/{id}` | CUSTOMER, chỉ dữ liệu của mình | Menu Thú cưng của tôi / Thêm thú cưng → hồ sơ → sửa; form đổi lịch trong timeline |
| OwnedPetController | `GET /my-pets/{id}/edit` | CUSTOMER, chỉ dữ liệu của mình | Menu Thú cưng của tôi / Thêm thú cưng → hồ sơ → sửa; form đổi lịch trong timeline |
| OwnedPetController | `POST /my-pets/{id}/edit` | CUSTOMER, chỉ dữ liệu của mình | Menu Thú cưng của tôi / Thêm thú cưng → hồ sơ → sửa; form đổi lịch trong timeline |
| OwnedPetController | `POST /my-pets/vaccinations/{id}/reschedule` | CUSTOMER, chỉ dữ liệu của mình | Menu Thú cưng của tôi / Thêm thú cưng → hồ sơ → sửa; form đổi lịch trong timeline |
| PageController | `GET /` | Công khai | Logo / menu và trang chủ theo vai trò; /403 do Security chuyển tiếp |
| PageController | `GET /admin/dashboard` | ADMIN | Logo / menu và trang chủ theo vai trò; /403 do Security chuyển tiếp |
| PageController | `GET /staff/dashboard` | STAFF, ADMIN | Logo / menu và trang chủ theo vai trò; /403 do Security chuyển tiếp |
| PageController | `GET /403` | Công khai | Logo / menu và trang chủ theo vai trò; /403 do Security chuyển tiếp |
| ProductController | `GET /products` | Công khai | Menu Danh mục / Quản lý sản phẩm → chi tiết / thêm / sửa; form lưu / ẩn |
| ProductController | `GET /products/{id}` | Công khai | Menu Danh mục / Quản lý sản phẩm → chi tiết / thêm / sửa; form lưu / ẩn |
| ProductController | `GET /staff/products` | STAFF, ADMIN | Menu Quản lý sản phẩm → bộ lọc Đang bán / Đã ẩn / Tất cả → chi tiết / thêm / sửa; form lưu / ẩn / hiện lại |
| ProductController | `GET /staff/products/new` | STAFF, ADMIN | Menu Danh mục / Quản lý sản phẩm → chi tiết / thêm / sửa; form lưu / ẩn |
| ProductController | `GET /staff/products/{id}/edit` | STAFF, ADMIN | Menu Danh mục / Quản lý sản phẩm → chi tiết / thêm / sửa; form lưu / ẩn |
| ProductController | `POST /staff/products/save` | STAFF, ADMIN | Menu Danh mục / Quản lý sản phẩm → chi tiết / thêm / sửa; form lưu / ẩn |
| ProductController | `POST /staff/products/{id}/hide` | STAFF, ADMIN | Menu Danh mục / Quản lý sản phẩm → chi tiết / thêm / sửa; form lưu / ẩn |
| StaffAppointmentController | `GET /staff/appointments` | STAFF, ADMIN | Menu Lịch làm việc → chi tiết; nút thao tác theo State |
| StaffAppointmentController | `GET /staff/appointments/{id}` | STAFF, ADMIN | Menu Lịch làm việc → chi tiết; nút thao tác theo State |
| StaffAppointmentController | `POST /staff/appointments/{id}/start` | STAFF, ADMIN | Menu Lịch làm việc → chi tiết; nút thao tác theo State |
| StaffAppointmentController | `POST /staff/appointments/{id}/finish` | STAFF, ADMIN | Menu Lịch làm việc → chi tiết; nút thao tác theo State |
| StaffAppointmentController | `POST /staff/appointments/{id}/cancel` | STAFF, ADMIN | Menu Lịch làm việc → chi tiết; nút thao tác theo State |
| StaffOrderController | `GET /staff/orders` | STAFF, ADMIN | Menu Quản lý đơn hàng → chi tiết; nút thao tác theo State |
| StaffOrderController | `GET /staff/orders/{id}` | STAFF, ADMIN | Menu Quản lý đơn hàng → chi tiết; nút thao tác theo State |
| StaffOrderController | `POST /staff/orders/{id}/confirm` | STAFF, ADMIN | Menu Quản lý đơn hàng → chi tiết; nút thao tác theo State |
| StaffOrderController | `POST /staff/orders/{id}/ship` | STAFF, ADMIN | Menu Quản lý đơn hàng → chi tiết; nút thao tác theo State |
| StaffOrderController | `POST /staff/orders/{id}/complete` | STAFF, ADMIN | Menu Quản lý đơn hàng → chi tiết; nút thao tác theo State |
| StaffOrderController | `POST /staff/orders/{id}/cancel` | STAFF, ADMIN | Menu Quản lý đơn hàng → chi tiết; nút thao tác theo State |
| StaffPetHealthController | `GET /staff/health` | STAFF, ADMIN | Menu Theo dõi tiêm phòng / Hồ sơ sức khỏe → hồ sơ → thêm bản ghi; form trong timeline |
| StaffPetHealthController | `GET /staff/health/pets` | STAFF, ADMIN | Menu Theo dõi tiêm phòng / Hồ sơ sức khỏe → hồ sơ → thêm bản ghi; form trong timeline |
| StaffPetHealthController | `GET /staff/health/pets/{id}` | STAFF, ADMIN | Menu Theo dõi tiêm phòng / Hồ sơ sức khỏe → hồ sơ → thêm bản ghi; form trong timeline |
| StaffPetHealthController | `GET /staff/health/pets/{id}/records/new` | STAFF, ADMIN | Menu Theo dõi tiêm phòng / Hồ sơ sức khỏe → hồ sơ → thêm bản ghi; form trong timeline |
| StaffPetHealthController | `POST /staff/health/pets/{id}/records` | STAFF, ADMIN | Menu Theo dõi tiêm phòng / Hồ sơ sức khỏe → hồ sơ → thêm bản ghi; form trong timeline |
| StaffPetHealthController | `POST /staff/health/vaccinations/{id}/complete` | STAFF, ADMIN | Menu Theo dõi tiêm phòng / Hồ sơ sức khỏe → hồ sơ → thêm bản ghi; form trong timeline |
| StaffPetHealthController | `POST /staff/health/vaccinations/{id}/reschedule` | STAFF, ADMIN | Menu Theo dõi tiêm phòng / Hồ sơ sức khỏe → hồ sơ → thêm bản ghi; form trong timeline |
| SubscriptionController | `GET /subscriptions` | CUSTOMER, chỉ dữ liệu của mình | Menu Gói của tôi / Gói đang hoạt động; form hủy / gia hạn trên danh sách |
| SubscriptionController | `GET /admin/subscriptions` | ADMIN | Menu Gói của tôi / Gói đang hoạt động; form hủy / gia hạn trên danh sách |
| SubscriptionController | `POST /subscriptions/{id}/cancel` | CUSTOMER, chỉ dữ liệu của mình | Menu Gói của tôi / Gói đang hoạt động; form hủy / gia hạn trên danh sách |
| SubscriptionController | `POST /subscriptions/{id}/renew` | CUSTOMER, chỉ dữ liệu của mình | Menu Gói của tôi / Gói đang hoạt động; form hủy / gia hạn trên danh sách |

Tổng: **71 mapping controller**. Ngoài ra Spring Security xử lý `POST /login` (form đăng nhập) và `POST /logout` (form header); cả hai có CSRF. Spring Boot xử lý `/error` theo mã HTTP.

## Rà soát quyền và liên kết

- Khách chỉ thấy đăng ký/đăng nhập và các trang công khai; không thấy đơn, thú sở hữu, lịch cá nhân, thẻ hay gói.
- CUSTOMER thấy dữ liệu của mình; đoán ID của đơn/lịch/thú/gói người khác bị service từ chối.
- STAFF xem lịch được giao; ADMIN xem mọi lịch. Khách và STAFF không có quyền dashboard/thành viên/gói quản trị.
- Các route thay đổi dữ liệu dùng POST; form Thymeleaf thêm `_csrf`. Thiếu token bị chặn trước controller.
- GET không biết đường dẫn được đưa tới 404 công khai; phương thức khác không khớp nhóm route cho phép bị từ chối. Dispatcher ERROR/FORWARD được phép để trang lỗi không quay vòng đăng nhập.
- Chỉ kiểm tra tự động nội dung HTML/HTTP và quyền; chưa thực hiện kiểm tra hình ảnh trên trình duyệt với SQL Server thật.

## Bỏ mục menu Sản phẩm đã ẩn — 03/12/2026

STAFF/ADMIN vào **Quản lý sản phẩm → Đã ẩn** trên thanh bộ lọc ngay phía trên danh sách. Header không còn mục riêng **Sản phẩm đã ẩn**; thứ tự, nội dung và quyền của các mục khác giữ nguyên. CUSTOMER/khách vẫn không thấy mục này.

URL cũ `/staff/products?status=HIDDEN`, liên kết trong nội dung trang chủ, các trang tổng quan và thông báo flash không thay đổi. STAFF/ADMIN vẫn xem và hiện lại; chỉ ADMIN xóa vĩnh viễn. Bộ lọc, badge **Đã ẩn**, dòng **Sản phẩm đã ẩn: N** và nội dung trang quản lý giữ nguyên.

Menu lấy đường dẫn trong ứng dụng, không kèm query: các bộ lọc ACTIVE/HIDDEN/ALL và `/staff/products/**` đã đánh dấu đúng **Quản lý sản phẩm**. Bổ sung nhánh `/admin/products/` cho trang xác nhận xóa; dùng cùng `aria-current="page"` và class `pc-nav-current`. Cơ chế đánh dấu dashboard cha `/staff` hoặc `/admin` giữ nguyên, không đổi các mục khác.

| Test | Thay đổi và lý do |
| --- | --- |
| `ProductNavigationTest.guestSeesCatalogWithoutManagementLink` | Giữ assertion Danh mục/quyền cũ; thêm kiểm tra header không có nhãn hoặc URL menu sản phẩm ẩn ở khách. |
| `ProductNavigationTest.headerShowsManagementOnlyToStaffAndAdmin` | Giữ assertion quyền Quản lý sản phẩm cũ; thêm kiểm tra không còn mục sản phẩm ẩn cho CUSTOMER/STAFF/ADMIN, tách header khỏi liên kết trong nội dung. |
| `ProductNavigationTest.hiddenFilterAndLegacyUrlKeepActionsAndCount` (mới) | Với STAFF/ADMIN, tìm và đi theo liên kết **Đã ẩn** trong thanh bộ lọc, đồng thời mở URL cũ; yêu cầu 200, đúng sản phẩm/badge, nút hiện lại, dòng đếm chính xác, bộ lọc active và quyền nút xóa. |
| `ProductNavigationTest.hiddenListStillRejectsCustomerAndRedirectsGuestToLogin` (mới) | URL cũ vẫn trả 403 cho CUSTOMER, 302 tới đăng nhập cho khách. |
| `ProductNavigationTest.homeHiddenProductsLinkRemainsOutsideHeader` (mới) | Liên kết sản phẩm ẩn trong nội dung trang chủ vẫn tồn tại và mở được cho STAFF/ADMIN sau khi bỏ mục header. |
| `MenuNavigationTest.productFiltersKeepManagementCurrent` (mới) | Cả hai vai trò, ba bộ lọc đều có đúng tập liên kết mang `aria-current="page"` và `pc-nav-current`; không đánh dấu nhầm mục khác. |
| `MenuNavigationTest.hiddenProductChildrenKeepManagementCurrent` (mới) | Chi tiết và sửa sản phẩm đã ẩn vẫn thuộc Quản lý sản phẩm cho STAFF/ADMIN. |
| `MenuNavigationTest.hiddenProductDeleteConfirmationKeepsManagementCurrent` (mới) | Xác nhận xóa dưới `/admin/products/{id}/delete` thuộc Quản lý sản phẩm, kể cả ứng dụng đặt dưới `/petcare`. |
| `MenuNavigationTest.hiddenFilterPreservesSelectionWithApplicationContextPath` (mới) | URL có query HIDDEN và context path `/petcare` vẫn đánh dấu đúng cho STAFF/ADMIN. |

Không xóa, vô hiệu hóa hay nới lỏng assertion; giữ nguyên toàn bộ test ẩn/hiện lại/xóa trong `ProductLifecycleWebTest` và `ProductLifecycleIntegrationTest`. Các bước tự xem với SQL Server và lệnh chạy profile demo nằm trong [kịch bản demo](demo-script.md).

Kết quả `mvn -B -ntp clean test` trên Java 21.0.12.1: **852 test / 58 lớp, 0 thất bại, 0 lỗi, 0 bỏ qua; BUILD SUCCESS** (thêm 17 ca). `MenuNavigationTest`: 46 ca; `ProductNavigationTest`: 11 ca; hai lớp vòng đời giữ nguyên: 43 ca, tất cả đạt. Kiểm chứng HTML/HTTP bằng MockMvc với H2/profile test; chưa kiểm chứng trình duyệt hoặc SQL Server thật trong lần sửa này.

## Cập nhật lối vào tài khoản trên header — 03/12/2026

Phần dưới bổ sung cho bản rà soát GĐ9 ở trên, không thay đổi đường dẫn hay quyền truy cập:

- Bỏ mục chữ **Tài khoản của tôi** đầu header; ô tên/email cuối menu trở thành liên kết `/account`, giữ nguyên tên đăng nhập hiện có. Liên kết trong nội dung trang chủ giữ nguyên.
- CUSTOMER hiện dùng **Menu → ô tên/email → Đăng xuất** trên màn hình rộng (cập nhật bên dưới); trong Menu, mục cuối vẫn là **Gói của tôi**. STAFF: **Nhân viên → ô tên/email → Đăng xuất**. ADMIN: **Gói đang hoạt động → ô tên/email → Đăng xuất**. Khách không thấy liên kết tài khoản trong header.
- Liên kết có `aria-label="Tài khoản của tôi: [tên đăng nhập]"`, `title` đầy đủ, hover/focus và ellipsis. `/account` cùng `/account/**` có `aria-current="page"` và `pc-nav-current`; các trang khác không có. Giữ nguyên form POST đăng xuất và CSRF.
- Menu điện thoại vẫn dùng `details/summary`; mở **Menu** để thấy ô tài khoản ngay trước **Đăng xuất**, không thêm JavaScript hay thư viện.

Kiểm thử điều hướng được cập nhật và bổ sung:

| Test | Thay đổi và lý do |
| --- | --- |
| `AccountWebTest.navigationVisibilityAndCurrentPageFollowRole` | Giữ các assertion quyền, trang chủ, dashboard và active cũ; bổ sung kiểm tra riêng header để liên kết trong nội dung trang chủ không che lỗi menu. Mỗi vai trò có đúng một thẻ `a` tài khoản mang tên đăng nhập, nhãn truy cập/title đúng, không còn mục chữ riêng; khách không thấy. Kiểm tra ngay sau mục cuối theo vai trò, ngay trước form POST đăng xuất có CSRF và nằm trong menu thu gọn; active ở hồ sơ, không active ở trang chủ. |
| `MenuNavigationTest.customerCurrentPageAndOtherLinksRemainInactive` | Thêm `/account` vào bảng tham số để xác nhận chỉ liên kết tài khoản có cả `aria-current` và class active, các mục khác không bị đánh dấu nhầm. Giữ nguyên mọi ca cũ. |
| `AccountWebTest.accountSelectionIncludesChildrenButNotSimilarPrefixes` (mới) | Kiểm tra cả ba vai trò với `/account/`, `/account/preferences`, `/account-extra`: khớp đúng ranh giới đường dẫn; dùng header trang 404 thật vì chưa có route con, không thêm route nghiệp vụ. |
| `AccountWebTest.accountLinkPreservesApplicationContextPath` (mới) | Kiểm tra cả ba vai trò khi ứng dụng đặt dưới `/petcare`: liên kết và trạng thái active vẫn đúng nhờ `th:href`/đường dẫn trong ứng dụng. |
| `AccountWebTest.longAccountNameKeepsFullTextAndEscapedAccessibleAttributes` (mới) | Kiểm tra cả ba vai trò với tên dài, tiếng Việt, dấu nháy và ký tự HTML: nội dung/title/nhãn giữ đủ tên, được escape; chỉ CSS cắt phần hiển thị. |

Không xóa, `@Disabled` hay nới lỏng assertion cũ. `mvn -B -ntp clean test` trên Java 21: **835 test, 0 failure, 0 error, 0 skipped; BUILD SUCCESS**.

Đã kiểm tra Edge headless trên ứng dụng thật với profile `test`/H2, tắt JavaScript và bật giảm chuyển động để đo ổn định: **24 tổ hợp** (CUSTOMER/STAFF/ADMIN × 320, 375, 640, 768, 959, 960, 1024, 1440px) đều đạt. Có kiểm tra mở liên kết `/account`, menu thu gọn, Tab/focus 3px, hover/con trỏ, ellipsis, title đầy đủ và không tràn ngang. Tên dài được thay trong DOM kiểm tra, không ghi DB; MockMvc riêng đã xác minh giữ/escape tên principal dài. Kết quả nằm trong `target/menu-browser-results.json`, ảnh trong `target/menu-*-desktop.png` và `target/menu-*-mobile-long.png`; đây là tệp kiểm chứng tạm, có thể bị xóa khi chạy `clean`. Chưa kiểm tra SQL Server thật; các bước tự xem ở [kịch bản demo](demo-script.md) và [ACCOUNT.md](ACCOUNT.md).

## Gom menu CUSTOMER — 03/12/2026

Chỉ đổi header CUSTOMER trong `fragments/layout.html` và CSS header. Nhánh header cũ của khách, STAFF, ADMIN cùng các fragment dùng ở trang chủ giữ nguyên. Không đổi controller, nghiệp vụ, quyền, URL, CSRF hoặc nội dung trang.

- Từ 1280px: một hàng **logo → Danh mục → Quiz chọn thú cưng → Đặt lịch dịch vụ → Giỏ hàng → Menu → ô tên/email → Đăng xuất**. Ô tài khoản vẫn dẫn `/account`, tên dài có ellipsis và title đầy đủ.
- Dưới 1280px: chỉ logo và một nút **Menu** khi đóng; mở nút này hiện chín mục phụ, bốn liên kết chính, tài khoản và Đăng xuất. Nhóm chín mục nằm liền sau summary để thứ tự Tab khớp vị trí hiển thị trên mobile. Không nhân đôi liên kết hoặc lồng nút Menu. Bốn liên kết chính và tài khoản/form là anh em của `details` trong DOM; CSS `:has(details[open])` điều khiển cùng vùng thu gọn trên màn hình hẹp.
- `details/summary` dùng lại viền tròn và mũi tên native; Enter/Space mở/đóng, không JavaScript. `nav`, `ul/li`, nhãn **Menu tài khoản**, `aria-controls`, vùng bấm ít nhất 44px, hover/focus dùng token hướng A. Trình duyệt hỗ trợ `reading-flow: grid-rows` đọc/Tab theo bố cục mobile; fallback CSS cho trình duyệt chưa hỗ trợ giữ bố cục theo thứ tự DOM (bốn mục chính trước summary khi mở), vẫn truy cập đủ liên kết bằng Tab/Shift+Tab.
- Dropdown nền trắng, viền, bóng và bo góc từ token sẵn có, ngay dưới nút; căn trái, chuyển căn phải ở khoảng desktop 1280–1399px để chừa mép màn hình. Mobile dùng khối trong luồng trang.
- Link hiện tại giữ `aria-current="page"`/`pc-nav-current`. Khi thuộc một trong chín mục, summary có `pc-customer-menu-current`; summary không có `aria-current`. Danh mục, Quiz, đặt dịch vụ, Giỏ hàng, Tài khoản và trang chủ không làm nổi bật nhóm phụ.

Đúng chín mục trong `details`, theo thứ tự:

| Mục | URL giữ nguyên |
| --- | --- |
| Kết quả quiz gần nhất | `/quiz/results` |
| Lịch sử quiz của tôi | `/quiz/history` |
| Thú cưng của tôi | `/my-pets` |
| Thêm thú cưng | `/my-pets/new` |
| Lịch hẹn của tôi | `/appointments` |
| Đặt hàng | `/checkout` |
| Đơn hàng của tôi | `/orders` |
| Thẻ thành viên | `/membership` |
| Gói của tôi | `/subscriptions` |

| Test | Thay đổi và lý do |
| --- | --- |
| `AccountWebTest.navigationVisibilityAndCurrentPageFollowRole` (sửa) | CUSTOMER: đổi vị trí ô tên thành ngay sau `</details>`, trước form POST logout có CSRF. STAFF/ADMIN giữ nguyên assertion cấu trúc cũ; giữ mọi kiểm tra quyền, tên, nhãn, active và trang chủ. Lý do: tài khoản nằm ngoài dropdown desktop, cùng vùng thu gọn bằng CSS mobile. |
| `MenuNavigationTest.customerCurrentPageAndOtherLinksRemainInactive` (sửa) | Giữ mọi ca/assertion cũ; thêm trang chủ, Danh mục, Quiz, kết quả quiz và kiểm tra lớp summary trên tất cả ca. Lý do: summary biểu thị nhóm hiện tại nhưng không có `aria-current`. Helper `current` chỉ trả thêm HTML đã kiểm tra, không bớt assertion. |
| `customerHeaderSeparatesExactlyNineMenuItemsFromPrimaryAndAccount` (mới) | Chính xác tên/URL/thứ tự chín mục trong Menu, logo/bốn mục/tài khoản ngoài Menu, semantic list, một details/summary, logout/CSRF, không script/inline style; cả context gốc và `/petcare`. |
| `customerMenuChildrenStayCurrentWithContextPath` (mới) | Trang con đơn, lịch sử quiz, hồ sơ thú và gói giữ active đúng nhóm với `/petcare`; dùng header lỗi thật, không thêm route nghiệp vụ. |
| `customerMenuDoesNotMatchSimilarPrefixes` (mới) | Tiền tố gần giống không đánh dấu nhầm link hoặc nút Menu. |
| `otherRolesKeepOriginalHeaderDestinationsAndOrder` (mới) | Đối chiếu đầy đủ nhãn/URL/thứ tự khách, STAFF, ADMIN với bản trước; giữ class bố cục cũ, logo ngoài details, không có nhánh CUSTOMER. Các test demo sẵn có tiếp tục kiểm tra mục giả lập riêng ADMIN/demo. |

Không xóa test, không `@Disabled`, không nới lỏng assertion. Lần này chạy `mvn -B -ntp clean test` trên Java 21.0.12.1: **869 test / 58 lớp, 0 thất bại, 0 lỗi, 0 bỏ qua; BUILD SUCCESS** (thêm 17 ca). `MenuNavigationTest`: 63 ca; `AccountWebTest`: 74 ca. Hoàn tất ngày 03/12/2026, thời gian Maven 2 phút 48 giây. Log cục bộ: `logs/customer-header/clean-test.log`. Các số đếm phía trên là lịch sử của từng lần sửa.

Kiểm chứng trình duyệt lần này: Edge 158 chạy ẩn trên ứng dụng thật với profile `test`/H2, **tắt JavaScript**, đạt **21 tổ hợp vai trò/viewport**: CUSTOMER ở 320, 360, 768, 1024, 1279, 1280, 1366, 1440, 1920px; STAFF/ADMIN/khách ở 360, 768, 960, 1440px. Kiểm tra mở/đóng bằng Enter/Space, Tab qua đủ link theo vị trí hiển thị, focus 3px, dropdown không làm tăng chiều cao header desktop, giới hạn mép màn hình, tên tài khoản dài, active và đăng xuất thật. Không tràn ngang; header desktop CUSTOMER cao 88px. Các cặp màu chữ/nền của menu đạt tương phản ít nhất **7,19:1**. Đã xem ảnh desktop/mobile. Kết quả tạm: `logs/customer-header/browser-results.json`; ảnh `logs/customer-header/customer-{360,1280,1440}-open.png` (không đưa vào Git).

Đối chiếu nguồn xác nhận markup menu cũ của khách/STAFF/ADMIN nguyên vẹn và mọi nội dung ngoài header trong `layout.html` giữ nguyên. Chưa kiểm tra SQL Server thật; các bước tự xem có trong [demo-script.md](demo-script.md#tự-kiểm-tra-header-customer--03122026).
