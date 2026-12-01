# Số điện thoại khi đặt hàng

## Phạm vi và quyết định

- Chỉ thêm `Order.recipientPhone`, cột `orders.recipient_phone`: `nvarchar(20)`, cho phép NULL, `updatable=false`. Mọi đơn mới qua `Order.fromCart` phải có số hợp lệ; đơn cũ vẫn được đọc và chuyển trạng thái. Không thêm setter để sửa bản sao.
- Trích nguyên quy tắc của `RegistrationRequest` sang `domain/PhoneNumber`; `dto/validation/ValidPhone` và `PhoneValidator` gọi chung quy tắc. Đăng ký vẫn tùy chọn, checkout bắt buộc. Giữ cách chuẩn hóa cũ: `strip()` rồi gộp `\s+` thành một dấu cách, không tự đổi đầu số hoặc bỏ dấu ngoặc/gạch nối.
- Kiểm tra 8–20 chữ số ASCII, `+` chỉ ở đầu, chỉ chấp nhận chữ số/khoảng trắng/ngoặc/gạch nối, tối đa 20 ký tự sau chuẩn hóa. Form giữ nguyên chuỗi nhập khi lỗi; domain chỉ lưu bản chuẩn hóa.
- Điền sẵn số từ người dùng đang đăng nhập khi GET checkout; POST không lấy lại số hồ sơ để che lỗi thiếu trường. Không nhận chủ đơn từ form, không ghi số ngược về User, không ghi số ra log.
- Theo lựa chọn của người dùng, gia hạn gói lấy số từ hồ sơ. Thiếu/sai: báo “Hồ sơ cần có số điện thoại hợp lệ để gia hạn gói chăm sóc.”, giao dịch không tạo đơn/đánh dấu gia hạn. Dự án hiện chưa có trang sửa số hồ sơ; việc đổi hồ sơ trong test dùng SQL để chứng minh bản sao độc lập, không bổ sung chức năng hồ sơ ngoài phạm vi.
- Danh sách đã dùng `OrderSummaryView`, giữ nguyên projection và số truy vấn. Số chỉ hiển thị tại chi tiết của chủ đơn và chi tiết quản lý cho STAFF/ADMIN, dùng `th:text`; số NULL/rỗng hiển thị “Chưa có”. Không có trang mới; các liên kết hiện có đưa đến checkout/chi tiết.
- Giữ State, khóa/giao dịch, trừ/hoàn kho, giảm giá và MoneyFormatter. Không thêm thư viện, không đổi cấu hình DB hoặc mật khẩu.
- Seed lần đầu có 8 đơn có số và 2 đơn lịch sử NULL (`DEMO:ORDER:MONTH:4`, `DEMO:ORDER:MONTH:5`). Seed mô phỏng NULL bằng SQL nội bộ sau khi tạo, không mở một API tạo đơn thiếu số. Guard và khóa seed hiện có được giữ nguyên, chạy lại không tạo bản sao hoặc sửa đơn cũ.

## Tệp thay đổi

- Domain/validation: `domain/Order.java`, `domain/PhoneNumber.java`, `dto/validation/ValidPhone.java`, `dto/validation/PhoneValidator.java`, `dto/RegistrationRequest.java`, `dto/CheckoutForm.java`, `dto/OrderView.java`.
- Luồng ứng dụng: `controller/CartController.java`, `service/CommerceService.java`, `service/OrderService.java`, `service/SubscriptionService.java`.
- Giao diện: `templates/commerce/checkout.html`, `templates/commerce/order.html`; dùng lại `petcare.css` và các class form hiện có.
- Seed: `config/DataSeeder.java`, `config/OrderDemoSeeder.java`.
- Test mới: `CheckoutPhoneTest`, `OrderPhoneSchemaTest`, script `src/test/resources/schema/orders-before-recipient-phone.sql`; test mở rộng/điều chỉnh ở bảng dưới.
- Tài liệu: `README.md`, `docs/demo-script.md`, `docs/report/FACTS.md`, `docs/PLAN.md`, tài liệu này.

Các đường dẫn Java trên tính từ `src/main/java/com/petcare/`; template từ `src/main/resources/`; test Java từ `src/test/java/com/petcare/`.

## Lý do điều chỉnh từng test hiện có

Không xóa test, không `@Disabled`, không bỏ hoặc nới assertion. Những test có đầu vào thiếu trường mới được thêm số hợp lệ `0901234567` để tiếp tục chạm đúng hành vi cần kiểm tra. Helper được ghi rõ vì phục vụ nhiều ca kiểm thử.

| Test / helper thay đổi | Lý do và ý nghĩa được giữ |
| --- | --- |
| `CartPurchaseTest.orderSnapshotsPriceAndRejectsEmptyCartOrAddress` | Thêm số hợp lệ ở cả ba lần tạo đơn, để lỗi giỏ trống/địa chỉ trống vẫn là nguyên nhân bị từ chối và bản chụp giá vẫn được kiểm tra. |
| `OrderStateTest.order` | Fixture cần số hợp lệ; toàn bộ ma trận chuyển State và từ chối hành động giữ nguyên. |
| `OrderServiceIntegrationTest.place` | Các test kho, State, hủy và tranh chấp dùng đơn hợp lệ với trường bắt buộc mới. |
| `OrderServiceIntegrationTest.checkoutSnapshotsPriceAndConfirmationDeductsInventory` | Thêm số để tiếp tục kiểm tra chốt giá, chuẩn hóa địa chỉ và trừ kho. |
| `OrderServiceIntegrationTest.failedCheckoutPreservesCartAndDoesNotInsertOrder` | Thêm số để lỗi sản phẩm/giỏ vẫn gây rollback như trước. |
| `OrderServiceIntegrationTest.checksOwnerAndStaffAtServiceBoundary` | Gửi số hợp lệ để xác nhận lỗi phân quyền không bị thay bằng lỗi dữ liệu. |
| `OrderServiceIntegrationTest.concurrentCheckoutCannotCreateTwoOrdersFromOneCart` | Cả hai tác vụ có số hợp lệ để kiểm tra khóa giỏ vẫn cho đúng một đơn. |
| `CommerceWebTest.checkout` | Helper gửi đầy đủ dữ liệu checkout; các test State/kho/phân quyền vẫn tạo được đơn cần kiểm tra. |
| `CommerceWebTest.customerBuysThenStaffConfirmsShipsAndCompletes` | Thêm số vào POST địa chỉ trống và POST thành công; giữ assertion lỗi địa chỉ, tổng tiền, kho và toàn bộ State. |
| `CommerceWebTest.businessFailuresBecomeFlashAndDoNotMutateCartOrOrder` | Thêm số để request đến được lỗi nghiệp vụ sản phẩm ẩn/giỏ trống; không bị validation số chặn trước. |
| `CommerceWebTest.setup` | Khôi phục số hồ sơ mẫu ở đầu mỗi ca để các test mới sửa hồ sơ không ảnh hưởng ca khác. |
| `OrderSummaryRepositoryTest.place` | Fixture có số hợp lệ; giữ assertion chỉ một truy vấn, không tải entity/collection và đúng tóm tắt tiền. |
| `DashboardIntegrationTest.order` | Fixture có số hợp lệ; giữ nguyên kiểm tra doanh thu và số lượng bán. |
| `MoneyWebTest.catalogCartCheckoutAndBothOrderViewsOnlyRoundForDisplay` | Thêm số vào POST thành công; giữ kiểm tra số thập phân lưu DB và MoneyFormatter hiển thị. |
| `MoneyWebTest.revenueChartAndTableShowTheSameFullAmount` | Đơn fixture có số hợp lệ, không thay giá trị doanh thu/assertion định dạng. |
| `PetHealthDomainTest.completedPurchaseCanCreateIndependentPetWithoutChangingCatalogOrOrder` | Đơn fixture có số hợp lệ, tiếp tục kiểm tra bản sao thú sở hữu độc lập. |
| `LoyaltyIntegrationTest.place` | Helper chốt đơn hợp lệ; kiểm tra điểm/giảm giá giữ nguyên. |
| `LoyaltyIntegrationTest.failedCheckoutKeepsVoucherAndSmallOrderCannotBecomeNegative` | Thêm số cho cả lần thất bại/thành công để kiểm tra voucher và tiền, không mắc lỗi thiếu số. |
| `LoyaltyReviewIntegrationTest.place` | Helper tạo đơn hợp lệ để kiểm tra đọc thẻ và tích điểm. |
| `LoyaltyReviewIntegrationTest.openOrFilteredListDoesNotBlockCheckoutCompletionOrRedemption` | Checkout trong tác vụ đồng thời có số hợp lệ, giữ kiểm tra không bị danh sách khóa chặn. |
| `SubscriptionIntegrationTest.setup`, `purchase` | Hồ sơ fixture có số hợp lệ cho luồng gia hạn đã được người dùng chọn; helper mua gói truyền số bắt buộc. |
| `SubscriptionIntegrationTest.multipleUnitsReceiveSeparateSubscriptionsAndDistinctPackagesAreRejected` | Thêm số để giữ kiểm tra nhiều suất và từ chối nhiều loại gói. |
| `SubscriptionIntegrationTest.legacyOrder`, `legacyOrderLevelSourceKeysAndReceiptsRemainValid`, `existingUnitKeyIsPreservedWithoutBatchReceipt` | Tạo fixture có số hợp lệ; “cũ” ở các ca này là quy tắc cấp gói/biên nhận cũ, không liên quan việc thiếu số. |
| `SubscriptionIntegrationTest.checkoutRechecksCoverageAndConfigurationRestoresPurchasing` | Số hợp lệ để kiểm tra thiếu quyền lợi dịch vụ và khôi phục cấu hình gói. |
| `StageNineDemoTest.emptyDatabaseDemoHasAllStatesAndRerunDoesNotChangeAnything` | Bổ sung assertion 8 số hợp lệ/2 NULL đúng seedKey và số không đổi khi seed chạy lại; giữ mọi kiểm tra trước đó. |
| `UnicodePersistenceTest.sqlServerStringColumnsUseNationalizedTypesAndKeepLengths` | Bổ sung assertion DDL SQL Server: `nvarchar(20)`, nullable, không cập nhật bản sao; giữ audit mọi chuỗi cũ. |

Các ca mới kiểm tra form/domain/service với thiếu/rỗng/khoảng trắng/quá ngắn/chữ/`+` sai vị trí/ký tự lạ/HTML, số hợp lệ và chuẩn hóa, rollback, không ghi ngược hồ sơ, bản sao độc lập, CSRF, không nhận chủ đơn từ POST, quyền xem của ba vai trò, người khác không lộ số, NULL cũ, escape dữ liệu đầu vào và dữ liệu lưu sẵn. Gia hạn được kiểm tra số hồ sơ hợp lệ/không hợp lệ. Test schema tạo bảng orders **chưa có cột** và một đơn có tiếng Việt bằng SQL trước khi Spring Boot khởi tạo Hibernate `update`; sau khởi động đọc/sửa đơn cũ và lưu đơn mới.

## Kết quả kiểm chứng ngày 01/12/2026

Chạy `mvn -B -ntp clean test` bằng Java 21.0.12.1 / Maven 3.9.16: **BUILD SUCCESS**, 637 test trong 50 lớp, 0 thất bại, 0 lỗi, 0 bỏ qua; thời gian 2 phút 28 giây. Đây là toàn bộ bộ test sau thay đổi, gồm cả test cũ về State, tồn kho, gói, điểm, định dạng tiền, phân quyền và điều hướng. Test đăng ký cũ chạy nguyên vẹn 20 ca.

Kết quả từng ca nằm ở `target/surefire-reports/`; báo cáo độ phủ tại `target/site/jacoco/index.html`. `git diff --check` không có lỗi khoảng trắng. Test schema H2 và metadata DDL SQL Server đã qua; chưa chạy kết nối SQL Server thật hoặc xác nhận bố cục bằng trình duyệt.

## Chạy và thử tay trên SQL Server

```powershell
mvn clean test
mvn spring-boot:run '-Dspring-boot.run.profiles=demo'
```

Dùng Java 21 và khai báo `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` trong môi trường theo README. H2 chỉ dùng cho test. Chưa kiểm chứng kết nối/migration trên SQL Server thật trong môi trường thực hiện.

1. **Nâng cấp DB cũ:** dùng bản sao database demo có đơn cũ, chạy ứng dụng với `ddl-auto=update` hiện có. Không cần tạo lại database để thêm cột. Trong SSMS kiểm tra:

   ```sql
   SELECT COLUMN_NAME, DATA_TYPE, CHARACTER_MAXIMUM_LENGTH, IS_NULLABLE
   FROM INFORMATION_SCHEMA.COLUMNS
   WHERE TABLE_SCHEMA = 'dbo' AND TABLE_NAME = 'orders' AND COLUMN_NAME = 'recipient_phone';
   ```

   Mong đợi `recipient_phone`, `nvarchar`, `20`, `YES`. Mở đơn cũ: “Chưa có”, tiền/địa chỉ/State giữ nguyên; thử xác nhận/hủy đúng State như trước.
2. **Seed đầy đủ:** nếu muốn bộ mẫu mới, tạo database demo riêng còn trống và đổi `DB_URL`, rồi chạy profile demo. Không xóa DB đang sử dụng. Có 8 đơn có số và 2 đơn cũ “Chưa có”; khởi động lại không đổi số đơn hoặc số liên hệ.
3. **CUSTOMER:** thêm phụ kiện vào giỏ → Đặt hàng. Kiểm tra số từ hồ sơ được điền sẵn; khách đăng ký không có số thì ô trống. Dùng Tab: số điện thoại → địa chỉ → nút đặt; thử trên màn hình điện thoại.
4. Nhập `  +84  901 234 567  ` và địa chỉ có dấu, đặt hàng. Chi tiết phải là `+84 901 234 567`; mở checkout mới để kiểm tra hồ sơ vẫn giữ số ban đầu. Thử `1234567`, `090abc4567`, `090+1234567`, `<b>0901234567</b>`: lỗi tiếng Việt cạnh ô, giữ số và địa chỉ vừa nhập, không tạo đơn. Trường trống bị trình duyệt chặn bởi `required`; kiểm thử server cho trường thiếu đã có trong MockMvc.
5. **STAFF và ADMIN:** từ Quản lý đơn → mở đúng đơn; thấy số và xử lý theo State như trước. Danh sách giữ tóm tắt, không có cột số điện thoại. Mỗi vai trò mở một đơn cũ để thấy “Chưa có”.
6. **Khách khác/đăng xuất:** mở URL chi tiết đơn ở phiên khác; CUSTOMER khác bị 403, khách chưa đăng nhập được đưa đến đăng nhập, không thấy số.
7. **Bản sao độc lập:** trên DB demo riêng, người quản lý đổi `users.phone` của khách sau khi đã đặt (hiện chưa có form sửa hồ sơ), tải lại đơn: số nhận hàng cũ giữ nguyên; GET checkout mới điền số hồ sơ mới. Không sửa trực tiếp `orders.recipient_phone`.
8. **Gia hạn:** với gói đã đến hạn, hồ sơ có số hợp lệ tạo được đơn chứa bản sao chuẩn hóa. Hồ sơ thiếu/sai số thì báo lỗi tiếng Việt trên trang gói, không có đơn mới và không bị kẹt “đang gia hạn”.

Bootstrap vẫn dùng CDN hiện có. Kiểm tra trực quan responsive/bàn phím và migration SQL Server thật cần người dùng xác nhận; MockMvc không thay thế các bước này.
