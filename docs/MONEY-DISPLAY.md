# Kiểm chứng hiển thị tiền

## Quy ước và phạm vi

- Điểm định dạng của ứng dụng: `com.petcare.config.MoneyFormatter`, bean `money`, dùng `${@money.format(value)}` trong Thymeleaf và `MoneyFormatter.format(value)` trong Java.
- Nhóm nghìn bằng dấu chấm, không có phần lẻ, một khoảng trắng trước `VNĐ`; âm dùng dấu `-`. Ví dụ: **80.000 VNĐ**, **1.234.567 VNĐ**, **-10.000 VNĐ**.
- Giả định ghi trong Javadoc: `null` là **0 VNĐ**; làm tròn `HALF_UP` đến đồng chỉ lúc hiển thị. `DecimalFormatSymbols` dùng `Locale.ROOT` và các ký hiệu tường minh. Mỗi lần gọi tạo formatter riêng, không chia sẻ trạng thái giữa các request.
- Không sửa giá trị/cột database, kiểu `BigDecimal`, phép tính giá/giảm giá/điểm/doanh thu, route, điều kiện phân quyền/nghiệp vụ của Thymeleaf, CSRF hay tên/cách bind trường nhập.
- CSS `.money` giữ số tiền trên một dòng và dùng chữ số có chiều rộng đều; cột tiền căn phải. Nhãn biểu đồ dùng số tiền đầy đủ, chiều rộng cột thích ứng với nhãn trong vùng cuộn sẵn có; màu, chiều cao biểu đồ và công thức tỷ lệ cột giữ nguyên.

## Sửa bốn mục review

Kết quả sau sửa: **`mvn clean test` BUILD SUCCESS — 568 test, 0 thất bại, 0 lỗi, 0 bỏ qua** (01/12/2026, Java 21, 4 phút 10 giây). `git diff --check` đạt; domain không còn diff với main; đối chiếu 15 template hiện có xác nhận điều kiện, route và binding/input giữ nguyên.

- Domain được khôi phục đúng `main`. Theo lựa chọn của người dùng, giữ nguyên 18 import config/dto có sẵn ở `main` (`ad9df56`), liệt kê cụ thể theo file trong `DomainDependencyTest`. Cấm MoneyFormatter ở mọi file domain và cấm import config/dto/controller mới ngoài danh sách này; không refactor kiến trúc cũ trong tác vụ định dạng tiền.
- `GroomingDetailsViewTest` kiểm tra domain trả `950.50`, view trả **951 VNĐ**, chi tiết gốc và phép tính không đổi. `MoneyWebTest` chọn đúng `data-testid="product-surcharge"`, từng input theo `name`; POST giá `80000.75` và phụ phí `950.50`, flush/clear rồi đọc lại database, kiểm tra form giữ phần lẻ và view làm tròn.
- `MoneyTemplateTest` kiểm tra th:text/th:utext, nối chuỗi ngoài `${...}`, `[[...]]`, `[(...)]`, tiền viết trực tiếp, `.00` và formatter số riêng. Ngoại lệ có tên `QUIZ_SCORE_PERCENT` chỉ là đúng biểu thức `match.scorePercent` tại `matching/results.html`. Có 21 mẫu vi phạm và 6 mẫu hợp lệ, cộng kiểm tra giới hạn ngoại lệ; không bỏ qua cả trang quiz. Các số tiền fallback viết sẵn trong template được bỏ để formatter là nguồn hiển thị duy nhất.
- `MoneyFormatter.parts()` chỉ tách văn bản, không làm tròn hoặc sửa nội dung. Fragment `fragments/money.html` render từng mảnh bằng th:text; chỉ phần tiền nằm trong `.money`. Giữ khoảng trắng thường như formatter hiện tại, không đổi chuỗi lưu sang NBSP. Flash và lịch sử điểm có test nội dung chính xác, số tiền được bọc riêng, HTML người dùng được escape, mô tả đã lưu giữ nguyên.
- Không xóa test cũ hoặc nới lỏng assertion nghiệp vụ. `MoneyWebTest` đổi assertion câu lịch sử từ chuỗi HTML liền thành nội dung chính xác của ô có span.money; vẫn kiểm tra nguyên chuỗi lưu trong database. `MoneyFormatterTest` bổ sung kiểm tra ghép các mảnh trả lại đúng nguyên văn.

### File riêng của đợt sửa review

- Khôi phục: `src/main/java/com/petcare/domain/GroomingService.java` (không còn diff với main).
- Hiển thị Java: `src/main/java/com/petcare/dto/ProductView.java`, `src/main/java/com/petcare/config/MoneyFormatter.java`.
- Template: `src/main/resources/templates/products/detail.html`, `fragments/layout.html`, `fragments/money.html` (mới), `loyalty/card.html`, `loyalty/fragments.html`, `appointments/confirm.html` (các đường dẫn rút gọn cùng nằm dưới `templates`).
- Test: `src/test/java/com/petcare/DomainDependencyTest.java` (mới), `GroomingDetailsViewTest.java` (mới), `MoneyFormatterTest.java`, `MoneyTemplateTest.java`, `MoneyWebTest.java` (các tên rút gọn cùng nằm dưới `src/test/java/com/petcare`).
- Báo cáo: `docs/MONEY-DISPLAY.md`.

## Các nhóm đã rà và đổi

Đã tìm các mẫu `VNĐ`, `VND`, `đ`, `₫`, `formatDecimal`, `#numbers`, `.00`, `price`, `amount`, `total`, `giá`, `tiền`, `giảm`, `doanh thu` trong templates, static, Java và tài liệu nguồn.

| Nhóm | Kết quả |
| --- | --- |
| Danh mục/chi tiết/quản lý sản phẩm | Giá sản phẩm dùng formatter; phụ phí được định dạng trên bản sao trong `ProductView.from()`, còn `GroomingService.getDetails()` giữ chuỗi thô đúng như main. Hai ô giá/phụ phí vẫn `type="number"`, `step="0.01"`; thêm gợi ý hiển thị bên cạnh. |
| Giỏ, checkout, đơn hàng | Đơn giá, tổng từng dòng, tạm tính, giảm giá và số phải thanh toán; danh sách/chi tiết đơn của cả khách và nhân viên. |
| Lịch hẹn | Giá dịch vụ, khung giờ, xác nhận, báo giá theo hạng, giá chốt và **0 VNĐ** khi dùng gói. |
| Gói chăm sóc | Giá nằm trong danh mục/chi tiết và đơn mua/gia hạn, dùng các template chung đã sửa; danh sách gói chỉ có ngày, lượt và trạng thái. |
| Thành viên | Voucher, giảm theo hạng, quy đổi điểm, dấu âm của voucher; flash trong controller và mô tả giao dịch đổi điểm tạo mới dùng formatter Java. |
| Dashboard | Nhãn biểu đồ và bảng doanh thu đều hiển thị tiền đầy đủ bằng cùng formatter. Dashboard nhân viên chỉ có số lượng công việc, không có tiền. |
| Quiz | Ngân sách là thang 1–5 và điểm phù hợp là phần trăm, không phải tiền. Giữ nguyên `#numbers.formatDecimal` duy nhất dùng cho điểm phù hợp. |
| Thông báo/lỗi/email | Hai chuỗi Java có tiền cố định nằm ở đổi voucher đã sửa. Không tìm thấy email hoặc exception message chứa số tiền cần đổi trong mã nguồn hiện tại. |
| Tài liệu và preview | Sửa ví dụ ở demo-script, FACTS, hướng dẫn GĐ7/GĐ8, nguồn sinh tài liệu và các trang preview A/B/C. JS chỉ tồn tại trong preview tài liệu, đã có sẵn: giữ locale `vi-VN` tường minh, không phần lẻ, `halfExpand` tương ứng HALF_UP, null là 0 và đơn vị VNĐ. Ứng dụng không được thêm JS. |

## Kiểm thử và lý do sửa assertion cũ

| Test | Thay đổi và lý do |
| --- | --- |
| `CommerceWebTest.customerBuysThenStaffConfirmsShipsAndCompletes` | Đổi kỳ vọng `300.00 VNĐ` thành `300 VNĐ` ở giỏ, checkout và chi tiết đơn. Giữ toàn bộ assertion trạng thái, tồn kho, quyền và thao tác. |
| `CommerceWebTest.missingQuantityKeepsCartUnchangedAndValidUpdateStillSucceeds` | Đổi kỳ vọng tiền trên giỏ sau lỗi nhập thiếu số lượng; giữ assertion lỗi, số lượng và tồn kho. |
| `LoyaltyIntegrationTest.cartAndBookingPreviewShowCurrentTierDiscount` | Kỳ vọng **3.000 VNĐ** và **97.000 VNĐ** thay chuỗi tiền thô; kiểm tra toàn bộ câu hiển thị sau khi bỏ thẻ HTML vì số tiền nay nằm trong `span.money`. Giữ nguyên hạng và giá trị giảm/thanh toán kỳ vọng. |
| `SubscriptionIntegrationTest.previewShowsSelectedPackageAndZeroPriceWithoutMutatingAnything` | Kỳ vọng phần tử `strong.money` chứa **0 VNĐ**, đồng thời loại trừ câu báo giá thường theo markup/định dạng mới. Giữ kiểm tra gói được chọn, lượt, version, trạng thái, số lịch và lượt sau khi đặt. |
| `SubscriptionIntegrationTest.previewWithoutApplicablePackageShowsUsualPriceAndDoesNotMutate` (5 tình huống) | Kỳ vọng **100.000 VNĐ**, loại trừ phần tử giá gói **0 VNĐ** theo markup mới. Giữ mọi kiểm tra không thay đổi dữ liệu gói. |
| `MoneyFormatterTest` mới | Các giá trị 0, 1, 950, 999, 1000, 80000, 80000.00, 1234567, 1000000000, âm, null, phần lẻ dương/âm HALF_UP, chuyển nhóm nghìn, số rất lớn; đổi locale en_US/de_DE/vi_VN rồi khôi phục, chạy đồng thời và kiểm tra đầu vào không đổi. |
| `MoneyWebTest` mới | MockMvc qua template thật cho danh mục/chi tiết, giỏ, checkout, đơn khách/staff, dashboard, thành viên/flash/lịch sử, dịch vụ/đặt lịch/gói, form giá. Kiểm tra phần lẻ của giá trị lưu vẫn nguyên. |
| `MoneyTemplateTest` mới | Quét mọi template để cấm đơn vị cũ, phần lẻ trước VNĐ, ghép tiền thô và formatter riêng; ngoại lệ duy nhất là phần trăm quiz. Regex dùng nhận diện từ Unicode để không nhầm chữ “điểm” thành đơn vị tiền. |

Không thể cấm chuỗi con `.00` một cách máy móc vì **80.000 VNĐ** cũng chứa nó. Kiểm thử cấm **phần thập phân hai chữ số ở cuối số tiền**, ví dụ `80000.00 VNĐ`, đồng thời kiểm tra các giá trị đúng cụ thể.

Kết quả trước đợt sửa review, ngày 01/12/2026: **`mvn clean test` thành công — 534 kiểm thử, 0 thất bại, 0 lỗi, 0 bỏ qua**, chạy bằng Java 21 và Spring Boot 3.5.16, không thêm dependency. Báo cáo chi tiết Maven ở `target/surefire-reports`.

Kiểm tra bổ sung của đợt định dạng ban đầu đã đạt: `git diff --check`; đối chiếu 14 template đã sửa với HEAD xác nhận điều kiện, route, binding, thuộc tính input và công thức tỷ lệ biểu đồ giữ nguyên; cú pháp và tương tác JS của preview, số âm/null/HALF_UP trong formatter JS, HTML/liên kết nội bộ/tương phản CSS của preview. Không ghi đè báo cáo kiểm chứng preview lịch sử.

## Dữ liệu cũ và giới hạn

- Không tìm thấy số tiền viết sẵn trong mô tả/ghi chú nguồn seed nên không có nguồn seed cần sửa. Các giá seed dạng số giữ nguyên.
- Mô tả giao dịch đổi điểm **đã lưu trước thay đổi** có thể còn `10.000đ`. Mã mới chỉ tạo mô tả mới; không sửa các bản ghi cũ. Không có script migration dữ liệu.
- Mô tả sản phẩm, ghi chú, lý do điều chỉnh điểm do người dùng nhập hoặc dữ liệu SQL Server hiện hữu có thể chứa đơn vị cũ. Chưa có quyền truy cập/đăng nhập SQL Server để kiểm kê nội dung này; không tự ý diễn giải hoặc ghi lại văn bản tự do.
- Không cần tạo lại database để áp dụng định dạng cho các cột tiền. Để demo sạch cả **chuỗi lịch sử cũ**, dùng database demo mới hoặc xóa và tạo lại **chỉ database demo có thể bỏ**, chạy seed rồi tạo một giao dịch đổi điểm mới. Chạy lại ứng dụng trên database có dữ liệu không tự thay các chuỗi cũ.
- Các báo cáo build/coverage và ảnh minh chứng cũ là ảnh chụp lịch sử, không được sửa để giả lập một lần kiểm chứng mới.
- MockMvc kiểm tra HTML và dữ liệu H2. SQL Server thật và trình bày ở các kích thước màn hình cần kiểm tra thủ công bên dưới.

## Chạy demo và tự kiểm tra trên web

1. Dùng Java 21. Nếu cần dữ liệu sạch, tạo database mới bằng SSMS: `CREATE DATABASE petcare_hub_money_demo;`. Nếu chọn xóa/tạo lại, dừng ứng dụng, xác nhận database chỉ chứa dữ liệu demo có thể bỏ, xóa đúng database đó trong SSMS rồi tạo lại; không xóa database đang sử dụng thật.
2. Tại thư mục dự án, chạy PowerShell:

   ```powershell
   $env:DB_URL='jdbc:sqlserver://localhost:1433;databaseName=petcare_hub_money_demo;encrypt=true;trustServerCertificate=true'
   $env:DB_USERNAME='<tài khoản SQL Server>'
   $env:DB_PASSWORD='<mật khẩu SQL Server của bạn>'
   mvn spring-boot:run '-Dspring-boot.run.profiles=demo'
   ```

3. Mở `http://localhost:8080`, dùng các tài khoản mẫu trong README. Tại danh mục/chi tiết, xem phụ kiện, dịch vụ và gói tháng. Với STAFF, tạo/sửa sản phẩm giá `80000.50`, phụ phí `950.50`: ô nhập vẫn là số thô; gợi ý làm tròn, chi tiết hiển thị đủ dấu. Mở lại form để xác nhận phần lẻ vẫn còn.
4. CUSTOMER: thêm sản phẩm vào giỏ → checkout → lịch sử/chi tiết đơn. STAFF: quản lý đơn → chi tiết. Xem cột đơn giá/thành tiền căn phải, không tách số và VNĐ. Hoàn tất đơn rồi kiểm tra ADMIN `/admin`: nhãn cột và bảng doanh thu khớp nhau.
5. Khách Bạc: vào thẻ thành viên, đổi 100 điểm. Kiểm tra flash và dòng lịch sử có **10.000 VNĐ**; giỏ có giảm theo hạng và voucher **-10.000 VNĐ**; số điểm và hạng tuân theo quy tắc cũ.
6. Đặt lịch dịch vụ: xem danh sách, khung giờ, xác nhận và chi tiết. Thử khách không có gói và khách có gói còn lượt đúng dịch vụ/ngày để thấy **0 VNĐ**. Gia hạn gói qua đơn để kiểm tra giá gói.
7. Xem ở chiều rộng 375px và 1440px; bảng/biểu đồ dùng vùng cuộn sẵn có, nhãn không chồng nhau. So sánh giá trị tiền trong SQL Server bằng truy vấn chỉ đọc trước/sau khi **chỉ xem trang**; phần lẻ và số lượng bản ghi phải giữ nguyên, tiếng Việt không mất dấu. Không dùng thao tác checkout/đổi điểm cho bước so sánh chỉ đọc này vì chúng có ghi dữ liệu theo nghiệp vụ sẵn có.

## Danh sách file thay đổi

51 file mới hoặc thay đổi so với main cho toàn bộ giai đoạn (bao gồm sửa review); domain không còn diff:

### Mã Java

- [src/main/java/com/petcare/config/MoneyFormatter.java](../src/main/java/com/petcare/config/MoneyFormatter.java)
- [src/main/java/com/petcare/controller/LoyaltyController.java](../src/main/java/com/petcare/controller/LoyaltyController.java)
- [src/main/java/com/petcare/dto/ProductView.java](../src/main/java/com/petcare/dto/ProductView.java)
- [src/main/java/com/petcare/service/LoyaltyService.java](../src/main/java/com/petcare/service/LoyaltyService.java)

### Giao diện và CSS

- [src/main/resources/static/css/petcare.css](../src/main/resources/static/css/petcare.css)
- [src/main/resources/templates/admin.html](../src/main/resources/templates/admin.html)
- [src/main/resources/templates/appointments/confirm.html](../src/main/resources/templates/appointments/confirm.html)
- [src/main/resources/templates/appointments/detail.html](../src/main/resources/templates/appointments/detail.html)
- [src/main/resources/templates/appointments/services.html](../src/main/resources/templates/appointments/services.html)
- [src/main/resources/templates/appointments/slots.html](../src/main/resources/templates/appointments/slots.html)
- [src/main/resources/templates/commerce/cart.html](../src/main/resources/templates/commerce/cart.html)
- [src/main/resources/templates/commerce/checkout.html](../src/main/resources/templates/commerce/checkout.html)
- [src/main/resources/templates/commerce/order.html](../src/main/resources/templates/commerce/order.html)
- [src/main/resources/templates/commerce/orders.html](../src/main/resources/templates/commerce/orders.html)
- [src/main/resources/templates/fragments/layout.html](../src/main/resources/templates/fragments/layout.html)
- [src/main/resources/templates/fragments/money.html](../src/main/resources/templates/fragments/money.html)
- [src/main/resources/templates/loyalty/card.html](../src/main/resources/templates/loyalty/card.html)
- [src/main/resources/templates/loyalty/fragments.html](../src/main/resources/templates/loyalty/fragments.html)
- [src/main/resources/templates/products/detail.html](../src/main/resources/templates/products/detail.html)
- [src/main/resources/templates/products/form.html](../src/main/resources/templates/products/form.html)
- [src/main/resources/templates/products/list.html](../src/main/resources/templates/products/list.html)

### Kiểm thử

- [src/test/java/com/petcare/CommerceWebTest.java](../src/test/java/com/petcare/CommerceWebTest.java)
- [src/test/java/com/petcare/DomainDependencyTest.java](../src/test/java/com/petcare/DomainDependencyTest.java)
- [src/test/java/com/petcare/GroomingDetailsViewTest.java](../src/test/java/com/petcare/GroomingDetailsViewTest.java)
- [src/test/java/com/petcare/LoyaltyIntegrationTest.java](../src/test/java/com/petcare/LoyaltyIntegrationTest.java)
- [src/test/java/com/petcare/MoneyFormatterTest.java](../src/test/java/com/petcare/MoneyFormatterTest.java)
- [src/test/java/com/petcare/MoneyTemplateTest.java](../src/test/java/com/petcare/MoneyTemplateTest.java)
- [src/test/java/com/petcare/MoneyWebTest.java](../src/test/java/com/petcare/MoneyWebTest.java)
- [src/test/java/com/petcare/SubscriptionIntegrationTest.java](../src/test/java/com/petcare/SubscriptionIntegrationTest.java)

### Quy ước và tài liệu

- [AGENTS.md](../AGENTS.md)
- [README.md](../README.md)
- [docs/GD7-MANUAL.md](GD7-MANUAL.md)
- [docs/MONEY-DISPLAY.md](MONEY-DISPLAY.md)
- [docs/STAGE8.md](STAGE8.md)
- [docs/_verification/generate_docs.py](_verification/generate_docs.py)
- [docs/demo-script.md](demo-script.md)
- [docs/report/FACTS.md](report/FACTS.md)
- [docs/ui/build_previews.py](ui/build_previews.py)
- [docs/ui/preview/option-a/catalog.html](ui/preview/option-a/catalog.html)
- [docs/ui/preview/option-a/dashboard.html](ui/preview/option-a/dashboard.html)
- [docs/ui/preview/option-a/index.html](ui/preview/option-a/index.html)
- [docs/ui/preview/option-a/product.html](ui/preview/option-a/product.html)
- [docs/ui/preview/option-b/catalog.html](ui/preview/option-b/catalog.html)
- [docs/ui/preview/option-b/dashboard.html](ui/preview/option-b/dashboard.html)
- [docs/ui/preview/option-b/index.html](ui/preview/option-b/index.html)
- [docs/ui/preview/option-b/product.html](ui/preview/option-b/product.html)
- [docs/ui/preview/option-c/catalog.html](ui/preview/option-c/catalog.html)
- [docs/ui/preview/option-c/dashboard.html](ui/preview/option-c/dashboard.html)
- [docs/ui/preview/option-c/index.html](ui/preview/option-c/index.html)
- [docs/ui/preview/option-c/product.html](ui/preview/option-c/product.html)
- [docs/ui/preview/preview.js](ui/preview/preview.js)
