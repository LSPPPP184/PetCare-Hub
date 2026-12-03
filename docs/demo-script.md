# Kịch bản demo 10 phút

Đối chiếu code ngày 22/11/2026; bổ sung số điện thoại khi đặt hàng ngày 01/12/2026. Đây là kịch bản thao tác dự kiến từ controller, template, seed và test; chưa xác nhận trên SQL Server của người trình bày. Không dùng dữ liệu của `docs/ui/preview` làm dữ liệu ứng dụng.

## Chuẩn bị trước giờ demo

1. Dùng Java 21, SQL Server và **database demo riêng còn trống**. DemoDataRunner chỉ seed khi tất cả bảng được kiểm tra đều trống; database đã có dữ liệu sẽ không tự bổ sung tài khoản/gói/lịch. Không xóa database đang dùng để chuẩn bị demo.
2. Khai báo `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` trong môi trường phiên chạy; không ghi mật khẩu DB vào tài liệu hay application.properties. Chạy từ thư mục gốc:

```powershell
mvn spring-boot:run '-Dspring-boot.run.profiles=demo'
```

3. Mở `http://localhost:8080/`; vào `/login`. Chuẩn bị ba phiên trình duyệt tách cookie cho CUSTOMER, STAFF, ADMIN để chuyển nhanh. Mỗi ID trong `{id}` phải lấy bằng bấm liên kết của dữ liệu thật, không giả định ID cố định.
4. Giao diện đang dùng hướng A “Nhà của những người bạn”: xanh trầm `#285444`, nền ấm `#FAF6EE`, header phân quyền, thẻ và bảng theo template Thymeleaf. CUSTOMER có Menu chứa chín mục phụ cả trên desktop; dưới 1280px, cùng nút Menu mở toàn bộ điều hướng. STAFF/ADMIN/khách giữ menu cũ. Bản preview tĩnh có dữ liệu khác nên không dùng trong demo nghiệp vụ.
5. Kiểm tra trước phụ kiện còn hàng, dịch vụ còn hoạt động, ngày làm việc tương lai và gói chưa bị dùng/hủy. Seed chạy lại giữ nguyên dữ liệu đã thao tác. Ngày T là ngày thực lúc seed; ngày H là ngày healthClock hiện trên trang giả lập.

## Thử riêng luồng mua thú cưng

1. CUSTOMER mở danh mục **Thú cưng**, chọn một Pet đang bán/AVAILABLE và bấm **Thêm vào giỏ**; không có bước chọn số lượng. Mở lại chi tiết: nút **Đã có trong giỏ** bị vô hiệu, liên kết **Xem giỏ hàng** vẫn bấm được.
2. Giỏ hiển thị **1 cá thể**, giá và **Xóa khỏi giỏ**, không có ô số lượng hoặc nút cập nhật cho Pet. Thêm phụ kiện và gói tháng hợp lệ để đối chiếu: các dòng này vẫn chọn/cộng/sửa số lượng bình thường.
3. Đặt hàng rồi xem chi tiết bằng CUSTOMER và STAFF: Pet vẫn là **1 cá thể**, tổng tiền đúng giá Pet một lần cộng các dòng khác. Kho và trạng thái chỉ đổi theo luồng xác nhận/hủy cũ.
4. Hai khách có thể cùng tạo đơn PENDING; chỉ một đơn được xác nhận mua Pet thành công. Muốn thử lại dùng một Pet AVAILABLE khác hoặc hủy đơn CONFIRMED theo luồng hợp lệ. Không cần tạo lại DB để dùng quy tắc số lượng mới; chỉ tạo database demo riêng nếu muốn bộ dữ liệu ban đầu còn trống.

Các request giả mạo, giỏ cũ và kiểm chứng SQL Server: [PET-QUANTITY.md](PET-QUANTITY.md). Khởi động lại với `mvn spring-boot:run '-Dspring-boot.run.profiles=demo'`; seed không nhân bản hoặc reset dữ liệu.

## Tài khoản mẫu trong code

| Tài khoản | Mật khẩu demo | Vai trò và mục đích |
| --- | --- | --- |
| customer@petcare.vn | Customer@123 | CUSTOMER: đơn, hồ sơ Milo/Lucky, gói mẫu |
| staff@petcare.vn | Staff@123 | STAFF: xử lý đơn và lịch được giao |
| admin@petcare.vn | Admin@123 | ADMIN: giả lập ngày, dashboard, quản lý toàn bộ lịch |
| appointment.staff1@petcare.vn; appointment.staff2@petcare.vn | Staff@123 | STAFF phụ được seed cho lịch hẹn |
| loyalty.bronze@petcare.vn | Customer@123 | CUSTOMER: 490 điểm ban đầu, hạng Đồng, chưa có gói mẫu |
| loyalty.silver@petcare.vn | Customer@123 | CUSTOMER: 500 điểm, Bạc giảm 3%, có gói mẫu |
| loyalty.gold@petcare.vn | Customer@123 | CUSTOMER: 2.000 điểm, Vàng giảm 5%, có gói mẫu |
| loyalty.platinum@petcare.vn | Customer@123 | CUSTOMER: 5.000 điểm, nhãn giao diện “Kim cương”, giảm 10% |

Đây là mật khẩu công khai của seed demo, được BCrypt khi lưu; không phải thông tin đăng nhập production. Điểm/tỷ lệ trên theo application.properties mặc định; DB đã dùng có thể khác.

## Thao tác theo đúng thứ tự - tổng 10 phút

| Thời gian | Đường dẫn và tài khoản | Thao tác | Kết quả mong đợi và điểm nhấn |
| --- | --- | --- | --- |
| 00:00–01:40 - Mua hàng, State đơn | CUSTOMER `customer@petcare.vn`: `/products?group=ACCESSORY` → `/products/{id}` → `/cart` → `/checkout` → `/orders/{id}`. STAFF `staff@petcare.vn`: `/staff/orders/{id}` | Chọn **Phụ kiện 8**, số lượng 1, giá seed 800.000 VNĐ; kiểm tra hoặc nhập **Số điện thoại người nhận** `0901234567`, nhập địa chỉ `12 Nguyễn Trãi, Thành phố Hồ Chí Minh`. CUSTOMER và STAFF đối chiếu số trên chi tiết đơn. Ghi ID đơn; nhân viên bấm Xác nhận → Giao hàng → Hoàn tất. | PENDING → CONFIRMED → SHIPPING → COMPLETED; kho giảm khi xác nhận; nút thay đổi theo State. Giá được chụp, đơn của customer mặc định chưa có giảm giá/voucher nên 800.000 VNĐ; hoàn tất nhận 80 điểm. Nhấn mạnh Factory tạo đúng lớp, đa hình giá, giao dịch và Observer. Nếu dữ liệu đã thay đổi, đọc giá/điểm thật thay vì khẳng định số mẫu. |
| 01:40–03:00 - Đặt lịch và quy tắc | CUSTOMER `loyalty.bronze@petcare.vn`: `/appointments/services` → `/appointments/slots?serviceId={id}&date={ngày}` → `/appointments/confirm?...` → `/appointments/{id}`; STAFF: `/staff/appointments?date={ngày}` | Chọn **Tắm tỉa 1**, ngày làm việc tương lai, nhân viên `staff@petcare.vn`, khung trống. Nhập tên thú cưng và loài; xác nhận. Mở lịch đúng ngày ở phiên STAFF, bấm Bắt đầu → Hoàn tất. | BOOKED → IN_PROGRESS → DONE. Không quá khứ, thứ Hai–thứ Bảy, 08:00–18:00, bước gợi ý 30 phút; trùng theo nhân viên bị từ chối, lịch sát nhau được phép. Khách chỉ hủy BOOKED trước ít nhất 2 giờ. Dùng bronze để tránh gói mẫu tự làm giá 0 VNĐ; giá seed Tắm tỉa 1 là 100.000 VNĐ, nhận 10 điểm và đạt 500 điểm/Bạc sau hoàn tất. |
| 03:00–05:00 - Hồ sơ tiêm và giả lập ngày | CUSTOMER `customer@petcare.vn`: `/my-pets` → `/my-pets/{id}` chọn **Milo bé (demo)**. ADMIN: `/admin/demo/health`; STAFF/ADMIN: `/staff/health` → `/staff/health/pets/{id}` | Xem lịch 6/8/12 tuần và mũi nhắc. Chọn một mũi còn SCHEDULED, ghi ngày hẹn D. ADMIN giả lập D−7 (nếu không trước H), sau đó D+1. STAFF xác nhận đã tiêm ở D+1. | D−7: DUE_SOON; D+1: OVERDUE; sau xác nhận: COMPLETED, không thể hoàn tất lần hai/đổi lịch mũi đã tiêm. Mũi hoàn tất mẫu giữ nguyên. Nói rõ chỉ healthClock tiến; lịch hẹn/gói không đổi ngày. MutableClock không cho lùi; nếu D−7 đã qua thì chọn mũi tương lai khác. |
| 05:00–06:00 - Quiz ghép đôi | CUSTOMER `customer@petcare.vn`: `/quiz` → `/quiz/results` → `/quiz/history` → `/quiz/history/{id}` | Nhập nhà nhỏ, có trẻ em, vận động 3/5, rảnh 2 giờ/ngày, ngân sách 3/5, không dị ứng, kinh nghiệm 2/5. Chạy “Cân bằng các tiêu chí”, rồi đổi “Ưu tiên ngân sách”. | Thuật toán vẫn lọc trước khi chấm; giao diện hiển thị tối đa ba thẻ với thứ tự, phần trăm, thanh tiến độ, lý do và nút chi tiết, không hiển thị công thức/điểm thành phần. Công thức vẫn nằm trong [matching-algorithm.md](matching-algorithm.md) và test thuật toán. Có seed Bông – chó Poodle, Mây – mèo Anh lông ngắn và các thú khác; không cam kết thứ hạng cố định vì hồ sơ/trạng thái có thể đổi. Cùng dữ liệu đầu vào, Strategy có thể thay thứ hạng; lịch sử giữ bản chụp đầy đủ. |
| 06:00–07:00 - Thẻ thành viên, giảm giá | CUSTOMER `loyalty.bronze@petcare.vn`: `/membership`, `/products?group=ACCESSORY`, `/cart` | Xem thẻ đã lên Bạc nhờ lịch vừa hoàn tất; đổi 100 điểm lấy voucher; thêm Phụ kiện 8 và xem giỏ. | totalPoints vẫn 500, currentPoints còn 400; hạng không giảm khi đổi điểm. Giá 800.000 VNĐ giảm hạng 24.000 VNĐ, voucher 10.000 VNĐ, còn 766.000 VNĐ nếu dữ liệu chưa đổi. Voucher dùng cho đơn kế tiếp, không cho lịch hẹn; xem giỏ chưa tiêu voucher, checkout mới chốt. |
| 07:00–09:00 - Gói chăm sóc | CUSTOMER `customer@petcare.vn`: `/subscriptions`; `/appointments/services` → xác nhận đặt lịch; `/subscriptions/{id}/renew` qua nút form. STAFF: `/staff/orders/{id}` | Xem ba gói mẫu ACTIVE/EXPIRED/CANCELLED; ghi lượt gói ACTIVE. Chọn dịch vụ nằm trong gói và ngày nằm trong hạn: trang xác nhận báo gói áp dụng/0 VNĐ; đặt lịch rồi kiểm tra giảm một lượt. Quay lại gói EXPIRED, bấm Gia hạn, nhân viên hoàn tất đơn qua ba bước. | Xem trước không trừ lượt; POST kiểm tra lại và trừ một lần. Hủy lịch hợp lệ hoàn lượt đúng một lần. Gia hạn lấy số hợp lệ từ hồ sơ để tạo đơn mô phỏng; thiếu/sai số thì báo lỗi và không tạo đơn. Chỉ khi COMPLETED mới cộng quyền lợi. Gói tháng seed là 1 tháng/4 lượt; gia hạn dùng bản chụp ở OrderItem, không đọc lại tùy tiện danh mục đã sửa. Nêu giới hạn: chọn gói chung theo hạn sớm nhất; gói gắn riêng OwnedPet chưa dùng ở luồng đặt lịch. |
| 09:00–10:00 - Dashboard admin | ADMIN `admin@petcare.vn`: `/admin`; liên kết `/admin/members`, `/admin/subscriptions`, `/staff/health` | Trình bày doanh thu, sản phẩm bán chạy, phân bố hạng, cảnh báo và các liên kết quản trị. | Doanh thu tổng hợp đơn COMPLETED theo finalAmount và createdAt; dữ liệu seed có sáu tháng, không phải biểu đồ tĩnh. Số cảnh báo sức khỏe có thể đổi do bước giả lập. Menu/route theo vai trò; chốt bằng bốn tính chất OOP và ba pattern bắt buộc. |

## Dữ liệu và lưu ý để demo không bị gián đoạn

- `OrderDemoSeeder`: 8 đơn có số hợp lệ; 2 đơn cũ `DEMO:ORDER:MONTH:4`/`DEMO:ORDER:MONTH:5` hiển thị **Chưa có**. Tài khoản customer mẫu có số để điền sẵn/gia hạn. DB đã có dữ liệu không được backfill; chỉ cần database demo mới nếu muốn bộ seed mới, không cần tạo lại DB để thêm cột.
- `ProductDemoSeeder`: 6 Pet, 8 Accessory, 2 GroomingService, 2 VetService, 1 MonthlyCarePackage; MatchingDemoSeeder thêm 8 Pet và hồ sơ. OrderDemoSeeder tiêu kho Phụ kiện 1–6 trong đơn lịch sử, nên dùng **Phụ kiện 8** cho demo mua. Không giả định Phụ kiện 1 còn tồn kho.
- `PetHealthDemoSeeder`: Milo bé sinh T−6 tuần+3 ngày, Lucky lớn sinh T−5 năm, khóa `health-demo-milo`/`health-demo-lucky`; có bản ghi khám và mũi đã tiêm mẫu. Ngày được tính lúc seed, không tính lại mỗi lần khởi động.
- `SubscriptionDemoSeeder`: sourceKey `DEMO:SUBSCRIPTION:ACTIVE`, `EXPIRED`, `CANCELLED`, thêm MEMBER:silver/gold. Gói seed chọn theo ID nhỏ nhất, phủ các dịch vụ đặt được khi tập áp dụng còn rỗng.
- Phím/nút POST phải thao tác qua form để giữ CSRF. Không mở đường dẫn POST bằng thanh địa chỉ. STAFF chỉ thao tác lịch được giao; ADMIN có thể xử lý tất cả nếu chọn nhầm nhân viên.
- Không có reset demo bằng giao diện; MutableClock nằm trong bộ nhớ nhưng trạng thái tiêm đã cập nhật nằm trong DB. Khởi động lại không phục hồi dữ liệu demo ban đầu. Nếu cần trình diễn lặp, chuẩn bị database demo riêng trước buổi, không sửa dữ liệu trực tiếp lúc trình bày.

## Vòng đời sản phẩm: ẩn, hiện lại và thử xóa

1. STAFF → menu **Quản lý sản phẩm** → bộ lọc **Đã ẩn**: thấy Mèo Mướp tạm ẩn, Vòng cổ tạm ẩn, Tắm thảo dược tạm ẩn. Mở chi tiết từ quản lý, bấm **Hiển thị lại**, kiểm tra danh mục công khai rồi **Ẩn** lại. Giữ nguyên tồn kho 7 của Vòng cổ. Thử Đang bán/Đã ẩn/Tất cả, tìm tên và chuyển trang.
2. ADMIN → **Quản lý sản phẩm** → **Tất cả**: chọn **Phụ kiện 1** → **Xóa vĩnh viễn** → trang cảnh báo không thể khôi phục → xác nhận. Có thông báo từ chối vì đã có đơn, lịch sử đơn vẫn xem được.
3. Chọn **Đồ chơi mẫu để thử xóa** → trang xác nhận → **Hủy** để kiểm tra còn nguyên; vào lại và xác nhận xóa. Khởi động lại không tái tạo mẫu đã xóa. STAFF không có nút xóa và gọi trực tiếp đường dẫn ADMIN nhận 403.
4. CUSTOMER thêm phụ kiện vào giỏ; STAFF ẩn; CUSTOMER thấy **không còn bán**, checkout bị chặn. Bấm **Xác nhận gỡ sản phẩm không còn bán**; chỉ dòng ẩn bị gỡ, không tạo đơn/trừ kho.
5. Mở hai tab quản lý cùng version, cùng gửi Ẩn/Hiển thị lại: một thao tác thay đổi, thao tác còn lại thành công và báo trạng thái hiện tại, version chỉ tăng một lần. Nếu tab A sửa tên rồi tab B gửi Ẩn khi sản phẩm vẫn đang bán thì nhận 409 với thông báo tải lại. Sửa/xóa vẫn từ chối version cũ. Ẩn dịch vụ/gói để kiểm tra chặn lịch/mua/gia hạn mới; lịch cũ, đơn cũ và quyền lợi đã cấp vẫn còn.
6. Làm quiz ở phiên khách và CUSTOMER, STAFF ẩn thú cưng trong kết quả rồi tải lại cùng session: mục ẩn biến mất, điểm/thứ tự tương đối giữ nguyên. Ẩn hết thì có thông báo và liên kết Làm lại quiz. Hiện lại rồi làm quiz mới; mở lịch sử cũ thấy tên/điểm được giữ, mục không còn bán có nhãn và không có liên kết chi tiết.
7. Checkout có sản phẩm ẩn hướng dẫn gỡ khỏi giỏ; xác nhận đơn PENDING và gia hạn gói ẩn chỉ báo Sản phẩm không còn bán, không nhắc giỏ. Xem thêm các bước trong [Vòng đời sản phẩm](product-lifecycle.md).

Seed vòng đời dùng khóa `DEMO:LIFECYCLE:*`; database trống có 31 sản phẩm. Database đã dùng cần **database demo riêng mới** nếu muốn bốn mẫu mới (không cần tạo lại để dùng chức năng). Chạy `mvn spring-boot:run '-Dspring-boot.run.profiles=demo'` sau khi cấu hình DB_URL, DB_USERNAME, DB_PASSWORD. Quy tắc/nguồn tham chiếu và kịch bản SQL Server chi tiết ở [Vòng đời sản phẩm](product-lifecycle.md).

## Kiểm tra menu sau khi bỏ mục Sản phẩm đã ẩn — 03/12/2026

Sau khi cấu hình `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, chạy `mvn spring-boot:run '-Dspring-boot.run.profiles=demo'` với Java 21 và SQL Server demo. Dùng dữ liệu thử trong các bước ẩn/hiện lại/xóa ở trên.

1. Đăng nhập STAFF rồi ADMIN: header không có mục **Sản phẩm đã ẩn**, các mục còn lại giữ nguyên thứ tự. Trên điện thoại, mở **Menu** để kiểm tra tương tự.
2. Bấm **Quản lý sản phẩm → Đã ẩn**. Bộ lọc nằm trên danh sách, thấy badge **Đã ẩn**, nút **Hiển thị lại**, dòng **Sản phẩm đã ẩn: N**. Mục **Quản lý sản phẩm** nổi bật và có `aria-current="page"` khi xem HTML.
3. Mở trực tiếp `/staff/products?status=HIDDEN`, rồi mở chi tiết sản phẩm đã ẩn: cả STAFF/ADMIN vẫn xem được và mục **Quản lý sản phẩm** vẫn nổi bật. Với ADMIN, mở **Xóa vĩnh viễn** để kiểm tra trang xác nhận cũng đánh dấu mục này; bấm **Hủy** nếu chỉ kiểm tra menu. STAFF không có nút xóa.
4. Thử liên kết **Sản phẩm đã ẩn** trong nội dung trang chủ và các lối vào đang dùng từ `/staff`, `/admin`; chúng vẫn hoạt động. Kiểm tra ẩn/hiện lại và thông báo flash theo phần vòng đời phía trên; dòng đếm phải thay đổi đúng.
5. Với CUSTOMER, URL danh sách ẩn trả 403; với phiên chưa đăng nhập, URL chuyển tới đăng nhập. Cả hai không thấy mục sản phẩm ẩn trong header.
6. Kiểm tra tên sản phẩm và các nhãn tiếng Việt còn đủ dấu trên SQL Server; khởi động lại không nhân bản dữ liệu demo hoặc đặt lại trạng thái đã thao tác.

## Kiểm tra giao diện kết quả quiz — 03/12/2026

Sau khi cấu hình `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` cho SQL Server, chạy Java 21 với `mvn spring-boot:run '-Dspring-boot.run.profiles=demo'`. Không cần tạo lại database cho thay đổi giao diện này.

1. Từ menu **Quiz chọn thú cưng**, gửi đáp án theo kịch bản trên ở phiên khách rồi ở tài khoản CUSTOMER. Tại `/quiz/results`, các thẻ nằm ngay dưới **Kết quả ghép đôi thú cưng**; vẫn có số thứ tự, tên, phần trăm, thanh tiến độ, lý do dạng dấu chấm và **Xem thông tin thú cưng**.
2. Mở **Kết quả quiz gần nhất**, rồi **Lịch sử quiz của tôi** → **Xem điểm và giải thích** của lần vừa gửi và một lần cũ. Cả ba lối vào không còn **Đáp án và cách tính điểm**, **Vì sao được điểm này?**, **Xem công thức và điểm thành phần**, dòng lọc hoặc khung công thức; không có khoảng trống hay mục xổ xuống công thức. Bảng lịch sử, liên kết và dữ liệu lưu giữ nguyên. Công thức vẫn nằm trong [matching-algorithm.md](matching-algorithm.md) và test, chỉ không còn hiển thị cho người dùng.
3. So sánh tên, thứ tự, phần trăm, thanh tiến độ và toàn bộ lý do của lần quiz vừa gửi giữa kết quả gần nhất và chi tiết lịch sử. Mở ở chiều rộng 320–390px và màn hình máy tính: thẻ xuống một cột trên điện thoại, không tràn ngang; menu, dấu tiếng Việt và nút chi tiết đọc/bấm được.
4. Trên dữ liệu demo thử nghiệm, STAFF ẩn một thú trong kết quả rồi khách/CUSTOMER tải lại **Kết quả quiz gần nhất**: thú ẩn bị loại, các mục còn lại giữ điểm/thứ tự tương đối. Chi tiết lịch sử giữ thẻ cũ, có nhãn **Không còn bán** và không có nút chi tiết cho thú đó. Ẩn hết các gợi ý để kiểm tra thông báo rỗng và **Làm lại quiz**, sau đó hiện lại sản phẩm đã dùng để thử.
5. Tải lại và khởi động lại ứng dụng, mở lại lịch sử đã lưu: tên/lý do tiếng Việt còn đủ dấu, bản chụp giữ điểm/thứ tự, dữ liệu demo không nhân bản. Phiên khách mới chưa làm quiz vẫn có thông báo chưa có kết quả và liên kết làm lại.

## SQL Server: các bước người dùng tự xác minh

1. Chạy bằng lệnh profile demo ở trên với biến môi trường đã cấu hình; xác nhận log kết nối SQL Server, không chạy H2/profile test để thay cho dev/demo.
2. Đăng nhập ba vai trò, kiểm tra tên `Quản trị viên`, `Phụ kiện`, `Milo bé (demo)` và địa chỉ có dấu sau lưu/tải lại. Trong SSMS kiểm tra cột chuỗi bằng truy vấn chỉ đọc:

```sql
SELECT TABLE_NAME, COLUMN_NAME, DATA_TYPE
FROM INFORMATION_SCHEMA.COLUMNS
WHERE TABLE_SCHEMA = 'dbo'
  AND DATA_TYPE IN ('varchar', 'char', 'text', 'nvarchar', 'nchar', 'ntext')
ORDER BY TABLE_NAME, ORDINAL_POSITION;
```

3. Kiểm tra PK/FK JOINED qua `products`, `service_items`, các bảng con; `orders.state_name`, `appointments.state_name`, `vaccination_records.state_name`, `subscriptions.state_name` lưu chữ. Đối chiếu bảng nối và ràng buộc trong [erd.md](erd.md).
4. Khởi động lại trên cùng DB: số seed không tăng và thao tác trước không bị reset. Với DB đã có một phần dữ liệu, xác nhận runner bỏ qua seed toàn bộ.
5. Dùng hai phiên đặt cùng nhân viên/khung giờ; chỉ một lần thành công. Thử hai lần dùng lượt cuối và hủy lặp: không âm lượt/không hoàn hai lần. Xác nhận khóa và giao dịch trên SQL Server thực tế, vì test H2 không thay thế kiểm tra hệ quản trị này.
6. Thử hồ sơ/thẻ/đơn không thuộc khách: bị chặn; thử form sửa sản phẩm đã cũ: báo xung đột, không ghi đè tồn kho/trạng thái bán. Dùng bản dữ liệu demo riêng cho thử đồng thời.

Nguồn chính: `config/*DemoSeeder.java`, `config/DemoDataRunner.java`, `controller/*Controller.java`, `service/AppointmentPolicy.java`, `service/LoyaltyService.java`, `service/SubscriptionService.java`, `templates/`, `static/css/petcare.css`; test: StageNineDemoTest, PetHealthDemoTest, SubscriptionIntegrationTest, LoyaltyIntegrationTest.

## Kiểm tra bổ sung số điện thoại nhận hàng

Làm theo [CHECKOUT-PHONE.md](CHECKOUT-PHONE.md): thử số thiếu/sai và giữ dữ liệu form; xác minh cột `orders.recipient_phone` là `nvarchar(20)` nullable trên DB cũ; kiểm tra chi tiết ở cả ba vai trò, bản sao sau khi hồ sơ đổi, phân quyền và gia hạn. Form dùng lại giao diện hướng A và CSRF hiện có.

## Tài khoản của tôi và Khách hàng chỉ đọc

1. CUSTOMER → bấm **ô tên/email cuối menu**, ngay sau **Gói của tôi** và trước **Đăng xuất**, để vào **Tài khoản của tôi**: sửa họ tên, số điện thoại, bốn phần địa chỉ; thử số sai/địa chỉ nhập dở, xem lỗi cạnh ô. Lưu `Nguyễn Văn Đạt`, `Phường Hạ Đình`, `Thành phố Hà Nội` và kiểm tra dấu sau tải lại. Thử xóa điện thoại/cả địa chỉ rồi lưu lại đầy đủ.
2. Mở hai tab hồ sơ, lưu khác nhau: tab cũ nhận 409 và hướng dẫn tải lại. Thẻ/điểm hiển thị live, không có ô sửa email/vai trò/mật khẩu/điểm.
3. CUSTOMER mở checkout: nhận gợi ý hồ sơ, có thể đổi riêng cho đơn; sau đặt, sửa hồ sơ rồi kiểm tra đơn vẫn giữ thông tin giao hàng cũ.
4. STAFF/ADMIN → **Khách hàng** từ menu/trang chủ/tổng quan; tìm tên/email/số điện thoại, chuyển trang, xem hồ sơ hiện tại không có nút sửa. Từ quản lý/chi tiết đơn bấm **Xem hồ sơ khách**. STAFF/ADMIN bấm **ô tên/email cuối menu**, sau mục quản lý cuối cùng và trước **Đăng xuất**, để vào **Tài khoản của tôi**, chỉ sửa chính mình.
5. Khách chưa đăng nhập vào đường bảo vệ được chuyển đăng nhập; CUSTOMER vào danh bạ bị 403. Khởi động lại demo không reset hồ sơ đã sửa/xóa và không thêm tài khoản.
6. Cả ba vai trò không còn mục chữ **Tài khoản của tôi** riêng ở đầu header. Ô tên/email giữ nguyên tên đăng nhập, có nhãn truy cập **Tài khoản của tôi: [tên đăng nhập]** và tooltip đầy đủ; ở `/account` được đánh dấu đang mở, chuyển sang Danh mục thì hết đánh dấu. Dùng Tab/Enter kiểm tra viền focus và mở tài khoản. Thu cửa sổ xuống 320px, mở **Menu**, kiểm tra ô tên vẫn bấm được gần **Đăng xuất**, tên dài có dấu ba chấm và không tràn ngang. Khách không thấy ô này. Liên kết tài khoản trong nội dung trang chủ giữ nguyên.

`AccountDemoSeeder` bổ sung hồ sơ cho các email mẫu còn nguyên gốc sau runner demo, không sửa seeder cũ. Customer/staff/admin và khách Đồng/Bạc có địa chỉ; khách Vàng/Kim cương có trường chưa cập nhật. Nâng cấp không cần tạo lại DB. Muốn đầy đủ bộ mẫu khi DB cũ thiếu dữ liệu, dùng database demo riêng mới, cấu hình biến môi trường rồi chạy `mvn spring-boot:run '-Dspring-boot.run.profiles=demo'`. Chi tiết kiểm chứng schema SQL Server và responsive: [ACCOUNT.md](ACCOUNT.md).

## Tự kiểm tra header CUSTOMER — 03/12/2026

Dùng Java 21 và SQL Server demo của bạn; khai báo `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` trong môi trường rồi chạy từ thư mục gốc:

```powershell
mvn spring-boot:run '-Dspring-boot.run.profiles=demo'
```

1. Đăng nhập `customer@petcare.vn`, mở Danh mục. Từ 1280px, kiểm tra một hàng theo thứ tự: logo, **Danh mục**, **Quiz chọn thú cưng**, **Đặt lịch dịch vụ**, **Giỏ hàng**, **Menu**, tên tài khoản, **Đăng xuất**.
2. Mở **Menu**: đúng chín mục theo [bảng điều hướng](NAVIGATION-AUDIT.md#gom-menu-customer--03122026); thử **Đơn hàng của tôi**. Link này và nút Menu nổi bật; chỉ link có `aria-current="page"`. Trở về Danh mục: nút Menu hết nổi bật. Thử các trang con, đường dẫn giữ nguyên.
3. Thử Tab/Shift+Tab và Enter/Space để mở/đóng Menu; viền focus rõ, mũi tên đổi trạng thái, mỗi link bấm được. Menu đóng khi bấm lại hoặc chuyển trang; không yêu cầu tự đóng bằng Esc/bấm bên ngoài.
4. Thu xuống 1024, 768, 360 và 320px: chỉ một Menu; đóng thì ẩn toàn bộ điều hướng ngoài logo; mở thấy đủ bốn mục chính, chín mục phụ, tên tài khoản và Đăng xuất. Không có menu lồng hoặc tràn ngang. Tắt JavaScript và làm lại. Tên tài khoản dài vẫn có tooltip và ellipsis.
5. Bấm tên để mở `/account`, kiểm tra active chỉ ở ô tên; thử Đăng xuất (POST có CSRF). Kiểm tra chữ tiếng Việt đủ dấu trong cả header và dữ liệu seed trên SQL Server thật.
6. Đăng nhập STAFF, ADMIN và thử khách: đối chiếu menu cũ, nguyên thứ tự và số hàng; không có Menu mới của CUSTOMER. Nội dung trang và liên kết trang chủ giữ nguyên.
