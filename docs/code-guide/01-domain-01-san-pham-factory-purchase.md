# 01 — Domain: sản phẩm, Factory và chính sách mua

Phần này giải thích đầy đủ 24 file đã đánh dấu trong [INDEX.md](INDEX.md). Các file ngoài nhóm chỉ được đọc/tra cứu để đối chiếu; chúng chưa được tính là đã giải thích. Không chạy ứng dụng, test, Maven hoặc script kiểm chứng của repo. Kết luận về hành vi dưới đây dựa trên mã nguồn và các phép khẳng định trong test, không phải kết quả thực thi mới.

## Nền tảng cần biết trước khi đọc

| Thuật ngữ | Nghĩa trong nhóm này |
| --- | --- |
| Domain | Lớp mô hình và quy tắc nghiệp vụ: sản phẩm có dữ liệu gì, giá bao nhiêu, mua được hay không. |
| Entity, JPA, Hibernate | Entity là đối tượng được ánh xạ sang bảng. JPA là tập giao diện/annotation mô tả ánh xạ; Hibernate thực hiện việc đọc và ghi dữ liệu. `@Entity` đánh dấu lớp; `@Table` chọn tên bảng. |
| Kế thừa `JOINED` | Thuộc tính chung nằm trong `products`; thuộc tính lớp con nằm trong bảng riêng, dùng cùng định danh để nối. Dịch vụ còn có tầng bảng `service_items`. |
| DTO và form | Đối tượng truyền dữ liệu giữa các tầng. `ProductForm` nhận dữ liệu nhập; `ProductView` chứa dữ liệu trình bày. Chúng không phải bảng sản phẩm. |
| Controller / service / repository | Controller nhận yêu cầu HTTP và chọn trang; service phối hợp nghiệp vụ; repository truy cập dữ liệu. Ba tầng này gọi domain theo các bước cụ thể. |
| Bean, `@Component` | Bean là đối tượng được Spring tạo và quản lý. `ProductFactory` là component nên service có thể nhận nó qua constructor. Các purchase policy ở đây được tạo bằng `new`, không phải bean riêng. |
| `@Transactional`, rollback | Phương thức service chạy trong giao dịch: ghi đồng bộ thành công hoặc hoàn tác khi lỗi. Rollback database không có nghĩa mọi đối tượng Java bên ngoài giao dịch tự khôi phục. |
| `@Version`, khóa lạc quan | Hibernate dùng số phiên bản để phát hiện ghi từ dữ liệu cũ. Kiểm tra version của form trong service/domain là lớp kiểm tra bổ sung, không thay thế annotation. |
| Khóa bi quan | `CommerceLocks` đọc lại entity dưới `PESSIMISTIC_WRITE` trong giao dịch; luồng khác phải đợi khi tranh chấp cùng bản ghi. |
| Proxy, lazy, unproxy | Proxy là đối tượng đại diện Hibernate có thể dùng để tải dữ liệu muộn (`LAZY`). `Hibernate.unproxy` lấy đối tượng thực trước khi policy ép về lớp con. |
| Factory | Nơi tập trung cách tạo đúng lớp sản phẩm; caller dùng kiểu chung `Product`. |
| Strategy / policy | Interface quy định các thao tác; từng triển khai quyết định quy tắc mua. Caller chọn policy rồi gọi đa hình, không tự rẽ nhánh theo mọi loại sản phẩm. |
| State | Pattern giao hành vi cho đối tượng trạng thái. Enum `PetStatus` trong nhóm này chỉ chứa các giá trị; bản thân enum đó không phải triển khai State. |
| Template Method | Khung xử lý cố định ở lớp cha, một bước được lớp con triển khai; thể hiện ở `TypedPurchasePolicy.validate`. |
| `Optional`, generic, enum | `Optional` biểu diễn có/không có kết quả; generic như `<T extends Product>` ràng buộc kiểu; enum giới hạn tập giá trị hợp lệ. |
| Lombok `@Getter` | Sinh phương thức đọc trường khi biên dịch; không tự sinh setter. Phương thức getter đã viết tay được ưu tiên, cần lưu ý `Accessory.getCategory()`. |
| `BigDecimal`, snapshot | `BigDecimal` tính tiền thập phân. Snapshot là bản chụp giá/quyền lợi ở thời điểm giao dịch, tránh thay đổi theo danh mục mới. |
| `Clock` | Nguồn thời gian được truyền vào; listener sản phẩm dùng `LocalDateTime.now(clock)` thay vì gọi đồng hồ hệ thống trực tiếp trong entity. |
| `nvarchar` | Kiểu chuỗi Unicode trên SQL Server. Dự án bật thuộc tính Hibernate hỗ trợ chuỗi nationalized; vẫn cần đối chiếu schema database thực tế. |
| Idempotent | Gọi lại cùng thao tác cho cùng kết quả nghiệp vụ; service ẩn/hiện có xử lý lặp, còn consume/restore của policy không tự bảo đảm điều này. |
| Unit test, integration test, MockMvc | Unit test kiểm tra đối tượng nhỏ; integration test phối hợp nhiều tầng; MockMvc mô phỏng yêu cầu qua Spring MVC. Các test được nhắc ở đây chỉ đã được đọc/tra cứu, chưa chạy. |

## Bản đồ lớp của nhóm

| Loại | Chuỗi kế thừa | Công thức `calculatePrice()` | Policy |
| --- | --- | --- | --- |
| `PET` | `Product → Pet` | `basePrice` | `PetPurchasePolicy` |
| `ACCESSORY` | `Product → Accessory` | `basePrice` | `AccessoryPurchasePolicy` |
| `GROOMING` | `Product → ServiceItem → GroomingService` | `basePrice.add(petSizeSurcharge)` | `AppointmentPurchasePolicy` |
| `VET` | `Product → ServiceItem → VetService` | `basePrice` | `AppointmentPurchasePolicy` |
| `MONTHLY` | `Product → ServiceItem → MonthlyCarePackage` | `basePrice` | `PackagePurchasePolicy` |

Tên trường Java và tên bảng ghi đúng theo source. Với trường không ghi `@Column(name=...)`, tài liệu ghi rõ tên thuộc tính và việc tên cột do quy ước ánh xạ quyết định, không giả định đã kiểm tra schema thật. Getter Lombok có kiểu trả về đúng kiểu trường tương ứng. Các phép tính tiền minh họa dùng giá trị thập phân trong test; định dạng giao diện thuộc `MoneyFormatter` qua DTO/template, không chuyển vào domain.

Ở mỗi mục **Phụ thuộc**, các caller được nêu là nơi đã tìm thấy lời gọi hoặc ánh xạ cụ thể. Phụ lục cuối nhóm liệt kê đầy đủ kết quả tìm tên lớp trong Java để có thể tra ngược; có phân biệt tham chiếu trong truy vấn, comment và lời gọi thực.

### src/main/java/com/petcare/domain/Product.java

- **Loại và tầng**: Entity trừu tượng thuộc domain, lớp gốc của toàn bộ cây sản phẩm. `@Inheritance(strategy=InheritanceType.JOINED)` ánh xạ phần chung vào bảng `products`.

- **Mục đích**: Gom dữ liệu và hợp đồng hành vi chung để các tầng trên xử lý `Product` mà vẫn nhận giá, chi tiết và loại đúng của từng lớp con.

- **Tính năng và trách nhiệm**: Quản lý định danh, phiên bản, khóa seed, thông tin danh mục, ẩn/hiện, thời điểm tạo; chuyển dữ liệu sang/nhận từ `ProductForm`; cung cấp điểm mở rộng cho giá, phân loại, lý do không được xóa và cấu hình gói chăm sóc.

- **Thành phần chính**:
  - `Long id`: khóa chính `@Id`, sinh bằng `IDENTITY`; `long version`: `@Version`, không null, định nghĩa cột `bigint default 0`.
  - `String seedKey`: dài tối đa 100 theo annotation, `updatable=false`; source không khai báo unique cho trường này. `String name` không null; `description` dài tối đa 2000; `BigDecimal basePrice` không null, precision 19 và scale 2; `imageUrl` là chuỗi. Các trường chung có getter Lombok; `name`, `description`, `basePrice`, `imageUrl` là `protected` để lớp con dùng.
  - `boolean active=true` và `LocalDateTime createdAt` là private. Các trường không có tên cột tường minh dùng quy ước ánh xạ Hibernate.
  - `assignSeedKey(String key)` trả `void`, chỉ gán khi chưa có key và chưa có id; null, trống hoặc dài hơn 100 gây `IllegalArgumentException`.
  - `recordCreatedAt(LocalDateTime time)` chỉ gán nếu `createdAt` đang null; không tự đọc giờ và không kiểm tra đối số null. `hide()`/`show()` chỉ đặt `active` thành false/true.
  - `update(ProductForm f)` chép đúng bốn trường danh mục chung; không sửa id, version, key, active hoặc createdAt. `updateCatalog(ProductForm f)` gọi `update(f)` theo đa hình, cho phép lớp con tách riêng trường nghiệp vụ.
  - `toForm()` tạo form mới gồm version, type, name, description, basePrice, imageUrl. `calculatePrice(): BigDecimal`, `getCategory(): String`, `getType(): ProductType` là abstract; `getDetails()` tạo `LinkedHashMap<String,String>` mới, rỗng và có thể bổ sung.
  - `deletionProblem(): Optional<String>` mặc định rỗng; `subscriptionPackage(): Optional<MonthlyCarePackage>` mặc định rỗng; `configureCoveredServices(Collection<ServiceItem>)` mặc định không làm gì.

- **Luồng hoạt động**: Khi tạo mới, `ProductService.save(null, form)` gọi `ProductFactory.create`, đối tượng con nhận dữ liệu qua `update`, rồi repository lưu. Khi sửa, service khóa và so version trước khi gọi `updateCatalog`. Khi dựng trang, `ProductView` gọi đa hình `calculatePrice`, `getCategory`, `getDetails`. Trước lần persist đầu, `ProductTimestampListener.created` truyền `LocalDateTime.now(clock)` vào `recordCreatedAt`. Ví dụ `ProductFactoryTest.calculatesExactPrice` dùng cùng kiểu tham chiếu Product nhưng Grooming cho kết quả `125.60`, các loại còn lại `100.10`.

- **Phụ thuộc**: Dùng JPA, Lombok, `ProductForm`, `ProductType`, `MonthlyCarePackage`, `ServiceItem`, `ProductTimestampListener`. Caller đã đối chiếu: `domain/factory/ProductFactory.java`, `service/ProductService.java`, `service/ProductDeletionPolicy.java`, `service/CommerceLocks.java`, `dto/ProductView.java`, `event/ProductTimestampListener.java`, `domain/OrderItem.java`, các lớp con và purchase policy. Các đường dẫn này nằm dưới `src/main/java/com/petcare/`; bảng tham chiếu cuối tài liệu ghi đầy đủ đường dẫn nguồn.

- **Quy tắc nghiệp vụ và ràng buộc**: Ẩn/hiện chỉ thay đổi khả năng bán, không đồng nghĩa hết hàng hay đổi trạng thái thú cưng. Khóa seed chỉ gán một lần trước khi lưu. Annotation database quy định độ rộng giá nhưng `update` không tự kiểm tra giá âm, null hoặc độ dài; `ProductForm` và các luồng nghiệp vụ chịu phần kiểm tra tương ứng.

- **Design pattern và kỹ thuật OOP**: Trừu tượng hóa bằng abstract class và ba phương thức abstract; kế thừa dữ liệu chung; đa hình khi service/DTO gọi phương thức được override. Đóng gói ở id/version/active/createdAt, với các thao tác có tên nghiệp vụ thay setter tổng quát. Lớp này là sản phẩm chung của Factory, không tự là Factory hoặc State.

- **Bảo mật, đồng thời, thời gian, dữ liệu**: `@Version` phát hiện ghi đè; khóa `CommerceLocks` và so form version ở service phối hợp với annotation. Domain không tự phân quyền hoặc mở giao dịch. Listener nhận `Clock` nên entity không gọi giờ hệ thống trực tiếp. Chuỗi chịu cấu hình nationalized chung; metadata test không chứng minh database SQL Server đang chạy có schema đúng. Xóa và kiểm tra tham chiếu thuộc service.

- **Test liên quan**: `ProductFactoryTest.createsCorrectSubtype`/`calculatesExactPrice`; `ProductServiceTest.filtersGroupNameAndHiddenProducts`/`sortsByCalculatedPriceAndPaginates`; `ProductLifecycleIntegrationTest.hideShowAndRepeatedActionsPreserveAllCatalogAndStockFields`, `staleEditAndDeletionStillRejectAfterIdempotentHide`; hai ca `staleCatalogFormCannotOverwriteConfirmedInventory` và `freshCatalogFormEditsDetailsButCannotOverwriteInventory` trong `OrderServiceIntegrationTest`. `DomainDependencyTest` kiểm tra phụ thuộc, `UnicodePersistenceTest` kiểm tra metadata chuỗi. Đây là liên hệ từ source, chưa phải báo cáo test xanh.

- **Quan sát**: Domain đang biết `ProductForm`; `DomainDependencyTest` ghi nhận đây là phụ thuộc cũ được phép, không phải kiến trúc hoàn toàn độc lập DTO. Hai hook mặc định cho gói giúp gọi đa hình nhưng có thể âm thầm bỏ qua cấu hình nếu gọi trên sản phẩm không phải gói. `seedKey` không có unique ở mapping này; không suy ra chống seed trùng chỉ từ entity. Lớp chưa có Javadoc riêng giải thích đầy đủ bốn tính chất OOP.

- **Cách giải thích với giảng viên**: “Product là lớp cha trừu tượng giữ phần chung của mọi sản phẩm và ánh xạ vào bảng products. Khi chương trình gọi tính giá trên Product, Java chọn phương thức của lớp con. Trường phiên bản và việc tách sửa danh mục giúp phối hợp với service để tránh ghi đè dữ liệu giao dịch.”

### src/main/java/com/petcare/domain/ProductType.java

- **Loại và tầng**: Enum trong domain, biểu diễn loại sản phẩm dùng chung ở form, Factory và policy.

- **Mục đích**: Đặt tên cố định cho năm loại sản phẩm; gắn nhãn tiếng Việt để form có thể hiển thị.

- **Tính năng và trách nhiệm**: Cung cấp các hằng loại; trả nhãn; làm khóa cho bảng ánh xạ tạo sản phẩm và chọn quy tắc mua.

- **Thành phần chính**: `PET` → “Thú cưng”, `ACCESSORY` → “Phụ kiện”, `GROOMING` → “Tắm tỉa”, `VET` → “Thú y”, `MONTHLY` → “Gói tháng”. Trường `private final String label` được constructor enum nhận một lần. `getLabel(): String` trả nhãn, không đổi dữ liệu. Java tự cung cấp `values()` và `valueOf(String)`; `valueOf` không phải hàm tự viết trong file này.

- **Luồng hoạt động**: `ProductController.types()` đưa `ProductType.values()` vào model; form chọn type; `ProductFactory.create` dùng type tra map; từng entity trả lại loại qua `getType()`. Ví dụ `GROOMING` tạo `GroomingService` nhưng policy của nó là `AppointmentPurchasePolicy`, vì dịch vụ tắm tỉa đi qua đặt lịch.

- **Phụ thuộc**: Chỉ dùng `String` của Java. Caller xác nhận ở `ProductController.java`, `ProductForm.java`, `ProductFactory.java`, `PurchasePolicies.java`, `AppointmentServices.java` và `getType()` của năm lớp con. Bảng tham chiếu liệt kê nguồn seed và test dùng enum; không có repository riêng cho enum.

- **Quy tắc nghiệp vụ và ràng buộc**: Chỉ năm giá trị trên được định nghĩa; type cụ thể khác với nhóm danh mục. `GROOMING`, `VET`, `MONTHLY` cùng trả nhóm `SERVICE` qua entity nhưng vẫn là ba type khác nhau. Không có cột `Product.type` khai báo trong lớp cha; Factory không lưu enum này thành bảng loại.

- **Design pattern và kỹ thuật OOP**: Enum giới hạn miền giá trị; kết hợp map giúp Factory và bộ chọn Strategy tránh switch dài theo loại. Enum tự nó không tạo đối tượng và không cài đặt Strategy.

- **Bảo mật, đồng thời, thời gian, dữ liệu**: Các giá trị và nhãn bất biến; không có đồng hồ, giao dịch hoặc phân quyền. Type gửi từ người dùng vẫn được form/controller kiểm tra; sửa loại hiện có bị `ProductService.save` từ chối.

- **Test liên quan**: `ProductFactoryTest` tham số hóa qua `@EnumSource(ProductType.class)` kiểm tra đúng lớp và giá cho đủ năm loại. `CartPurchaseTest.appointmentsCannotEnterCart` thử riêng `GROOMING`, `VET`. `PackageCoverageValidationTest` dùng type để kiểm tra lựa chọn dịch vụ không hợp lệ.

- **Quan sát**: Thêm hằng enum đòi hỏi cập nhật các map ở Factory, `PurchasePolicies`, `ProductForm` và `ProductController`; file không tự đồng bộ các map này. Kết quả tìm tên enum rất rộng do nhiều test dùng nó để tạo dữ liệu, không có nghĩa mỗi test kiểm tra riêng nhãn enum.

- **Cách giải thích với giảng viên**: “ProductType là bộ mã loại thống nhất, còn nhãn là phần mô tả tiếng Việt. Factory dùng mã này để tạo đúng lớp con; policy cũng dùng nó để chọn quy tắc mua. Ba dịch vụ cùng nhóm SERVICE nhưng khác loại nghiệp vụ.”

### src/main/java/com/petcare/domain/ProductVisibility.java

- **Loại và tầng**: Enum domain phục vụ bộ lọc hiển thị trong danh mục quản lý.

- **Mục đích**: Biểu diễn rõ ba lựa chọn đang bán, đã ẩn và tất cả; chuyển chuỗi bộ lọc thành lựa chọn an toàn mặc định.

- **Tính năng và trách nhiệm**: Mang điều kiện Boolean cho truy vấn; mang nhãn giao diện; phân tích chuỗi mà không ném lỗi với giá trị lạ.

- **Thành phần chính**: `ACTIVE(true, "Đang bán")`, `HIDDEN(false, "Đã ẩn")`, `ALL(null, "Tất cả")`. Trường `private final Boolean active` dùng kiểu wrapper để chứa null; `private final String label` là nhãn. Constructor gán hai trường; `getActive()` và `getLabel()` trả chúng. `parse(String value): ProductVisibility` duyệt `values()`, so `status.name().equals(value)`, trả phần tử khớp hoặc `ACTIVE`.

- **Luồng hoạt động**: `ProductController.manage` nhận `status`, đưa enum vào model; `ProductService.searchManagement` kiểm tra quyền rồi parse cùng chuỗi; `getActive()` được truyền vào `ProductRepository.searchPage`. Trong truy vấn, active null nghĩa không lọc trạng thái. Ví dụ `parse("HIDDEN")` cho false, còn `parse("hidden")`, chuỗi trống hoặc null đều về ACTIVE.

- **Phụ thuộc**: Java enum/String/Boolean; caller chính là `controller/ProductController.java` và `service/ProductService.java`. `repository/ProductRepository.java` nhận kết quả Boolean, không tham chiếu trực tiếp tên enum.

- **Quy tắc nghiệp vụ và ràng buộc**: So tên phân biệt hoa/thường, không trim chuỗi. Giá trị lạ không được hiểu thành ALL. `ALL.active=null` là ký hiệu bỏ lọc, không phải một sản phẩm có active null.

- **Design pattern và kỹ thuật OOP**: Enum gom dữ liệu và phép parse vào một kiểu có nghĩa; đóng gói hai trường final. Không áp dụng State hay Strategy vì enum này không điều khiển chuyển trạng thái sản phẩm.

- **Bảo mật, đồng thời, thời gian, dữ liệu**: Không có giao dịch, khóa hoặc dữ liệu lưu riêng. Mặc định ACTIVE giúp tránh mở rộng truy vấn khi nhập sai; phân quyền quản lý do service/controller-security thực hiện, không phải do enum tự bảo vệ.

- **Test liên quan**: `ProductLifecycleWebTest.defaultsInvalidFilterAndPreservesPaginationFilter` kiểm tra chuỗi rỗng, WRONG, hidden đều trở về ACTIVE và tham số HIDDEN được giữ trong phân trang. `ProductLifecycleIntegrationTest.repositoryFiltersAllThreeStatusesAndPaginatesBeforeMapping` kiểm tra ba lựa chọn và giá trị invalid.

- **Quan sát**: Đây là bộ lọc theo `Product.active`, không thay thế `PetStatus`. Nếu một màn hình gửi chữ thường, kết quả không phải HIDDEN; hành vi đó đã được test mô tả và không được tự sửa trong nhiệm vụ này.

- **Cách giải thích với giảng viên**: “Enum này biến lựa chọn lọc thành true, false hoặc null cho repository. Giá trị null ở ALL có nghĩa lấy cả hai nhóm. Chuỗi không hợp lệ quay về ACTIVE, còn việc ai được xem danh mục quản lý nằm ở tầng service và bảo mật.”

### src/main/java/com/petcare/domain/ServiceItem.java

- **Loại và tầng**: Entity abstract trong domain, kế thừa Product; bảng `service_items` nối với `products`.

- **Mục đích**: Dùng chung thời lượng dịch vụ và phần chuyển đổi dữ liệu cho GroomingService, VetService, MonthlyCarePackage.

- **Tính năng và trách nhiệm**: Nhận/trả thời lượng qua form, bổ sung thời lượng vào chi tiết; để lớp con quyết định giá và loại.

- **Thành phần chính**: `protected Integer durationMinutes` là số phút, có getter Lombok, không có ràng buộc cột riêng. `getDetails(): Map<String,String>` lấy map từ cha rồi thêm “Thời lượng (phút)” bằng `String.valueOf`. `update(ProductForm f): void` gọi `super.update(f)` rồi chép durationMinutes. `toForm(): ProductForm` lấy form mới từ cha rồi đặt durationMinutes. Lớp abstract chưa triển khai calculatePrice/getCategory/getType.

- **Luồng hoạt động**: Factory tạo lớp con. Khi GroomingService.update gọi cha, ServiceItem cập nhật thời lượng sau phần chung của Product. Khi lấy chi tiết, lớp con nhận map đã có thời lượng rồi bổ sung dữ liệu riêng. Đây là chuỗi lời gọi `super`, không phải ba lần tạo sản phẩm.

- **Phụ thuộc**: Product, ProductForm, JPA, Lombok. Caller trực tiếp là ba lớp dịch vụ con; MonthlyCarePackage, OrderItem và SubscriptionBenefits dùng ServiceItem trong tập dịch vụ. AppointmentServices.require trả kiểu này; AppointmentServiceRepository và AppointmentServiceView tham chiếu nó. Đường dẫn đầy đủ nằm trong bảng tham chiếu cuối tài liệu.

- **Quy tắc nghiệp vụ và ràng buộc**: Entity không tự kiểm tra thời lượng null hoặc không dương; ProductForm.isTypeValid kiểm tra thời lượng dương cho các loại dịch vụ. Kế thừa ServiceItem chưa đủ điều kiện đặt lịch: AppointmentServices chỉ nhận GROOMING/VET đang active.

- **Design pattern và kỹ thuật OOP**: Kế thừa nhiều tầng tái sử dụng thời lượng và thao tác form. Abstract class giữ các phương thức giá/loại cho lớp con triển khai, thay vì đặt công thức không phù hợp cho mọi dịch vụ.

- **Bảo mật, đồng thời, thời gian, dữ liệu**: Kế thừa id/version/active. Duration là độ dài dịch vụ nên không cần Clock tại đây. Không tự phân quyền, khóa hoặc mở giao dịch; các việc đó thuộc luồng service.

- **Test liên quan**: ProductFactoryTest kiểm tra ba lớp con; GroomingDetailsViewTest.domainKeepsOriginalRawSurchargeAndViewFormatsOnlyItsCopy đối chiếu khóa thời lượng; PackageCoverageValidationTest kiểm tra gói tháng không được chọn làm dịch vụ áp dụng. DomainDependencyTest kiểm tra import ProductForm.

- **Quan sát**: durationMinutes khác durationMonths của gói tháng. Nếu tạo đối tượng bỏ qua validation, `String.valueOf(null)` có thể tạo chữ “null” trong chi tiết; file không tự thay nó bằng chuỗi rỗng.

- **Cách giải thích với giảng viên**: “ServiceItem là lớp cha trung gian giữ thời lượng dùng chung. Ba loại dịch vụ dùng lại logic nhập/xuất này và tự định nghĩa giá. Được kế thừa ServiceItem không đồng nghĩa được đặt lịch; còn phải qua AppointmentServices.”

### src/main/java/com/petcare/domain/Accessory.java

- **Loại và tầng**: Entity domain kế thừa Product; bảng `accessory_products` nối với `products`.

- **Mục đích**: Biểu diễn phụ kiện bán theo số lượng; tách sửa thông tin danh mục khỏi thay đổi tồn kho.

- **Tính năng và trách nhiệm**: Lưu thương hiệu/tồn kho/nhóm phụ kiện, trả giá cơ bản, xuất chi tiết và form, cập nhật dữ liệu theo hai mức trách nhiệm.

- **Thành phần chính**: `private String brand`, `private Integer stockQuantity`, `private String category`; không có annotation cột riêng. Lombok sinh getter nếu chưa có phương thức trùng. `calculatePrice(): BigDecimal` trả basePrice. `getDetails()` thêm “Thương hiệu”, “Tồn kho”, “Nhóm phụ kiện”. `getCategory(): String` trả ACCESSORY; `getType(): ProductType` trả ACCESSORY. `update(ProductForm f)` gọi updateCatalog rồi gán stockQuantity; `updateCatalog(f)` gọi Product.update và chép brand/category, không chép kho. `toForm()` thêm cả ba trường riêng vào form cha.

- **Luồng hoạt động**: Factory tạo mới bằng update nên lấy kho khởi tạo từ form. Khi sửa qua ProductService.save(id, form), updateCatalog giữ nguyên kho. AccessoryPurchasePolicy lấy form của entity, đổi số lượng rồi gọi update khi xác nhận/hủy đơn. Ví dụ CartPurchaseTest có kho 5, tiêu thụ 5 thành 0, hoàn 5 trở lại 5.

- **Phụ thuộc**: Product, ProductForm, BigDecimal, JPA, Lombok. Caller trực tiếp: ProductFactory và AccessoryPurchasePolicy. ProductService/ProductView gọi qua lớp cha; ProductRepository có truy vấn tham chiếu Accessory. OrderDemoSeeder có tham chiếu kiểu tìm thấy bằng rg; bảng cuối ghi các đường dẫn.

- **Quy tắc nghiệp vụ và ràng buộc**: Giá bằng basePrice, không thêm phụ phí. ProductForm.stockQuantity có NotNull/Min(0), nhưng Accessory.update không tự kiểm tra. Chặn mua vượt kho và chống hoàn kho tràn số nằm trong policy.

- **Design pattern và kỹ thuật OOP**: Kế thừa và ghi đè giá/loại/chi tiết. Hai cách cập nhật bảo vệ trường do nghiệp vụ khác quản lý; quy tắc mua được tách sang Strategy.

- **Bảo mật, đồng thời, thời gian, dữ liệu**: Kế thừa @Version; service khóa Product và so version form. Ngay cả form còn mới cũng không được ghi đè kho qua updateCatalog. Chuỗi dùng cấu hình Unicode chung. Không tự phân quyền hoặc đọc thời gian.

- **Test liên quan**: ProductFactoryTest; CartPurchaseTest.accessoryAggregatesQuantityAndRestoresStock; hai ca staleCatalogFormCannotOverwriteConfirmedInventory và freshCatalogFormEditsDetailsButCannotOverwriteInventory của OrderServiceIntegrationTest; ProductLifecycleIntegrationTest.hideShowAndRepeatedActionsPreserveAllCatalogAndStockFields.

- **Quan sát**: Trường category chứa nhóm phụ kiện do người dùng nhập, nhưng getCategory viết tay trả mã ACCESSORY. Lombok không sinh getter khác cho trường cùng tên; toForm/getDetails đọc trực tiếp trường để giữ dữ liệu này. Không nên mô tả getCategory là hàm trả nhóm phụ kiện tùy ý.

- **Cách giải thích với giảng viên**: “Accessory giữ tồn kho và thương hiệu, còn giá bằng basePrice. Sửa danh mục không chép tồn kho từ form. Kho chỉ thay đổi qua policy trong luồng service có giao dịch và khóa.”

### src/main/java/com/petcare/domain/GroomingService.java

- **Loại và tầng**: Entity domain kế thừa ServiceItem; bảng `groomingservice_products`, cùng `service_items` và `products` tạo chuỗi JOINED.

- **Mục đích**: Mô tả dịch vụ tắm tỉa có phụ phí kích thước nhập sẵn.

- **Tính năng và trách nhiệm**: Cộng phụ phí vào giá; xuất chi tiết phụ phí; nhận/trả phụ phí qua form; nhận diện loại GROOMING và nhóm SERVICE.

- **Thành phần chính**: `private BigDecimal petSizeSurcharge` có getter Lombok; trường không khai báo precision/scale riêng bằng @Column. `calculatePrice()` trả `basePrice.add(petSizeSurcharge)`. `getDetails()` thêm “Phụ phí kích thước” bằng String.valueOf vào map cha. `getCategory()` trả SERVICE; `getType()` trả GROOMING. `update(ProductForm f)` cập nhật phần cha rồi phụ phí; `toForm()` thêm phụ phí vào form cha. Các hàm không tự lưu database.

- **Luồng hoạt động**: Factory tạo đối tượng và gọi update qua chuỗi lớp cha. ProductView.from lấy giá, sao chép map chi tiết rồi dùng MoneyFormatter cho phụ phí. Ví dụ ProductFactoryTest kiểm tra `100.10 + 25.50 = 125.60`; GroomingDetailsViewTest kiểm tra `80000.00 + 950.50 = 80950.50` và phần phụ phí hiển thị “951 VNĐ”.

- **Phụ thuộc**: ServiceItem, ProductForm, BigDecimal, JPA, Lombok. ProductFactory tạo lớp này; AppointmentServices ép kiểu sau unproxy; ProductRepository dùng lớp và petSizeSurcharge trong truy vấn sắp giá. AppointmentServiceRepository truy vấn loại; ProductView gọi qua Product.

- **Quy tắc nghiệp vụ và ràng buộc**: Phụ phí là một số nhập sẵn, file không tự tính theo thú cưng của từng lịch. Form yêu cầu phụ phí không null/âm, tối đa 17 chữ số nguyên và 2 chữ số lẻ; thời lượng dương. AppointmentPurchasePolicy không cho dịch vụ này vào giỏ.

- **Design pattern và kỹ thuật OOP**: Đa hình rõ nhất ở calculatePrice: Grooming cộng phụ phí, Vet trả giá cơ bản. Controller không cần rẽ nhánh để tính giá. Kế thừa tái sử dụng thời lượng và dữ liệu chung.

- **Bảo mật, đồng thời, thời gian, dữ liệu**: Kế thừa version/active. Policy và service kiểm tra khả năng giao dịch; lớp không tự xử lý quyền, khóa, Clock. Domain giữ số/chuỗi thập phân thô, không biết MoneyFormatter.

- **Test liên quan**: ProductFactoryTest.calculatesExactPrice; GroomingDetailsViewTest.domainKeepsOriginalRawSurchargeAndViewFormatsOnlyItsCopy; ProductServiceTest.sortsByCalculatedPriceAndPaginates; CartPurchaseTest.appointmentsCannotEnterCart.

- **Quan sát**: Gọi update bằng form bỏ qua validation có thể khiến basePrice/phụ phí null và calculatePrice ném NullPointerException. Chi tiết phụ phí thô là có chủ đích; DTO mới định dạng trên bản sao, không làm biến đổi dữ liệu domain.

- **Cách giải thích với giảng viên**: “GroomingService ghi đè tính giá thành giá cơ bản cộng phụ phí. Dữ liệu tiền trong domain vẫn là thập phân, việc hiển thị do DTO và MoneyFormatter đảm nhiệm. Dịch vụ này đi qua lịch hẹn.”

### src/main/java/com/petcare/domain/VetService.java

- **Loại và tầng**: Entity domain kế thừa ServiceItem; bảng `vetservice_products` trong cây JOINED.

- **Mục đích**: Biểu diễn dịch vụ thú y với tên bác sĩ phụ trách và giá niêm yết.

- **Tính năng và trách nhiệm**: Lưu tên bác sĩ, trả giá cơ bản, bổ sung bác sĩ vào chi tiết, chuyển đổi form và nhận diện loại dịch vụ.

- **Thành phần chính**: `private String doctorName` có getter Lombok, không có annotation cột riêng. `calculatePrice(): BigDecimal` trả basePrice. `getDetails()` thêm “Bác sĩ phụ trách” vào map đã có thời lượng. `getCategory()` trả SERVICE; `getType()` trả VET. `update(ProductForm f)` gọi cha rồi chép doctorName; `toForm()` thêm doctorName vào form cha.

- **Luồng hoạt động**: Factory chọn VetService; service lưu; DTO gọi đa hình để dựng trang. AppointmentServices.require nhận Vet đang active cho đặt lịch hoặc cấu hình gói. ProductFactoryTest gán bác sĩ “Bác sĩ An”, thời lượng 30 và giá `100.10`; giá Vet vẫn `100.10` dù form chung có phụ phí Grooming.

- **Phụ thuộc**: ServiceItem, ProductForm, BigDecimal, JPA, Lombok. Caller/ánh xạ: ProductFactory, AppointmentServices, ProductRepository, AppointmentServiceRepository; ProductService và ProductView gọi qua Product. Xem bảng tham chiếu để có đường dẫn đầy đủ.

- **Quy tắc nghiệp vụ và ràng buộc**: Không cộng phụ phí tại đây. ProductForm.isTypeValid yêu cầu thời lượng dương và doctorName không null/không trắng; form giới hạn chuỗi 255 ký tự. Entity không lặp lại validation trong update.

- **Design pattern và kỹ thuật OOP**: Kế thừa dùng lại thời lượng, đa hình trả công thức giá riêng. Factory tập trung khởi tạo; policy đặt lịch chịu trách nhiệm chặn giỏ.

- **Bảo mật, đồng thời, thời gian, dữ liệu**: Kế thừa @Version/active; chuỗi theo cấu hình Unicode. doctorName chỉ là String, không có khóa ngoại đến User. Không có Clock, giao dịch hoặc kiểm tra quyền trong lớp này.

- **Test liên quan**: ProductFactoryTest.createsCorrectSubtype/calculatesExactPrice; CartPurchaseTest.appointmentsCannotEnterCart; PackageCoverageValidationTest.configuredPackageCanBeSavedAndCannotHaveAllServicesRemoved dùng một VET làm dịch vụ của gói.

- **Quan sát**: Javadoc nhắc cả phụ phí Grooming và giai đoạn 2; hành vi của Vet hiện tại chỉ trả basePrice. Không suy từ doctorName rằng hệ thống có module hồ sơ bác sĩ hoặc quan hệ tài khoản bác sĩ.

- **Cách giải thích với giảng viên**: “VetService bổ sung tên bác sĩ cho ServiceItem và trả giá niêm yết. Nó dùng lại thời lượng từ lớp cha. Tên bác sĩ ở đây chỉ là mô tả, còn phân công nhân viên nằm trong luồng lịch hẹn.”


### src/main/java/com/petcare/domain/Pet.java

- **Loại và tầng**: Entity domain kế thừa Product, bảng `pet_products`. Đây là thú cưng trong danh mục bán; không phải hồ sơ thú cưng thuộc khách hàng của OwnedPet.

- **Mục đích**: Mô tả một cá thể được bán, giữ hồ sơ phù hợp cho quiz và trạng thái sẵn sàng/giữ chỗ/đã bán.

- **Tính năng và trách nhiệm**: Lưu đặc điểm thú cưng, giá cơ bản, trạng thái bán và PetProfile; chặn xóa theo trạng thái; chuyển đổi form; bảo vệ status khi sửa danh mục.

- **Thành phần chính**:
  - `PetProfile profile`: quan hệ `@OneToOne(mappedBy="pet", cascade=ALL, orphanRemoval=true)`; phía PetProfile giữ khóa ngoại. Getter Lombok trả hồ sơ.
  - `Species species`, `PetStatus status`: lưu enum bằng tên `EnumType.STRING`. `String breed`, `gender`, `size`, `healthNote`; `Integer ageMonths` lưu tuổi theo tháng. Không có annotation cột riêng cho các trường đó.
  - `deletionProblem(): Optional<String>` trả lý do nếu status RESERVED hoặc SOLD, còn lại trả rỗng. Không xóa hay truy vấn database.
  - `updateProfile(PetProfileForm form): void` tạo PetProfile(this, form) nếu chưa có, ngược lại gọi profile.update.
  - `calculatePrice()` trả basePrice; `getDetails()` thêm bảy mục “Loài”, “Giống”, “Tuổi (tháng)”, “Giới tính”, “Kích thước”, “Ghi chú sức khỏe”, “Trạng thái”; loài/trạng thái lấy nhãn enum. `getCategory()` trả PET; `getType()` trả ProductType.PET.
  - `update(ProductForm f)` gọi updateCatalog rồi gán status. `updateCatalog(f)` cập nhật phần chung và đặc điểm, nhưng không gán status; cập nhật profile từ form nếu có, hoặc tạo form hồ sơ mặc định khi đối tượng chưa có profile.
  - `toForm()` thêm tất cả đặc điểm, status và form hồ sơ; nếu profile null thì tạo PetProfileForm mới.

- **Luồng hoạt động**: Factory tạo Pet và gọi update, hồ sơ mặc định có thể được tạo tại đây. ProductService sửa danh mục qua updateCatalog nên không hồi sinh Pet đã bán bằng status gửi lên. Khi OrderService.confirm gọi PetPurchasePolicy.consume, policy lấy form rồi đặt SOLD và gọi update. Khi hủy đơn cần hoàn, policy chuyển SOLD về AVAILABLE. Ví dụ CartPurchaseTest.petHasOneUnitAndMustBeAvailable kiểm tra cả chuỗi này và từ chối RESERVED.

- **Phụ thuộc**: Product, ProductForm, PetProfileForm, PetProfile, Species, PetStatus, JPA/Lombok. Caller trực tiếp: ProductFactory, PetPurchasePolicy, MatchingDemoSeeder; ProductDeletionPolicy gọi deletionProblem qua Product. AbstractScoreStrategy/MatchCriterion đọc hồ sơ; MatchingPetRepository truy vấn Pet. OwnedPet đọc dữ liệu Pet ở luồng chuyển thành hồ sơ khách hàng. Một số kết quả rg trong Cart/Order chỉ là comment nhắc Pet; không coi đó là lời gọi trực tiếp.

- **Quy tắc nghiệp vụ và ràng buộc**: Mỗi Pet là cá thể, nhưng quy tắc số lượng 1 nằm trong PetPurchasePolicy/CartItem/OrderItem, không phải trường stock. RESERVED/SOLD cấm xóa theo domain; còn tham chiếu đơn/giỏ/quiz do ProductDeletionPolicy kiểm tra. Form kiểm tra tuổi không âm, enum không null và độ dài chuỗi; Pet.update không tự lặp lại tất cả ràng buộc.

- **Design pattern và kỹ thuật OOP**: Kế thừa và đa hình với Product; override deletionProblem giúp service hỏi mọi Product cùng một cách. Quan hệ Pet–PetProfile thể hiện đối tượng sở hữu phần hồ sơ. PetStatus ở đây là enum, không phải State pattern của đơn hàng/lịch hẹn.

- **Bảo mật, đồng thời, thời gian, dữ liệu**: Version Product và version PetProfile là hai trường độc lập. Service khóa/so phiên bản để giữ đúng giao dịch; updateCatalog giữ nguyên status kể cả form có status khác. Cascade và orphanRemoval giúp quản lý vòng đời profile. Không gọi Clock; ageMonths là dữ liệu nhập, không phải tuổi tự tăng theo thời gian.

- **Test liên quan**: ProductFactoryTest; CartPurchaseTest.petHasOneUnitAndMustBeAvailable; PetQuantityTest; OrderServiceIntegrationTest kiểm tra form cũ/mới không ghi đè status. ProductLifecycleIntegrationTest có deletesPetWithOwnedProfileWithoutOrphans, reservedAndSoldPetsCannotBeDeleted, hiddenPetNeverAppearsInQuizAndAppearsAfterRestoration; MatchingStrategyTest.profileRejectsInvalidRangeAndStaleVersion.

- **Quan sát**: getDetails gọi trực tiếp species/status.getLabel nên object thiếu enum có thể ném NullPointerException nếu bỏ qua form hợp lệ. Pet khác OwnedPet và PetProfile khác hồ sơ sức khỏe; tên gần nhau không có nghĩa dùng chung bảng. Hàm update công khai vẫn đổi status, nên việc đi đúng luồng service là điều kiện quan trọng.

- **Cách giải thích với giảng viên**: “Pet là một sản phẩm đại diện cho cá thể thú cưng, kèm hồ sơ để ghép đôi. Sửa danh mục chỉ đổi mô tả, không đổi trạng thái bán. Chính sách mua xác nhận mỗi cá thể có số lượng một và điều khiển bán/hoàn trong giao dịch.”

### src/main/java/com/petcare/domain/PetProfile.java

- **Loại và tầng**: Entity domain trong bảng `pet_profiles`; hồ sơ thuộc tính phục vụ ghép đôi cho một Pet.

- **Mục đích**: Giữ các mức đặc tính định lượng và thời gian chăm sóc, đồng thời chặn dữ liệu ngoài miền hoặc form hồ sơ cũ.

- **Tính năng và trách nhiệm**: Liên kết một-một với Pet, cập nhật có validation, kiểm tra version, quản lý khóa seed và xuất PetProfileForm.

- **Thành phần chính**:
  - `Long id`: IDENTITY; `long version`: @Version. Constructor không tham số do Lombok tạo ở mức protected để JPA dùng; @Getter sinh các hàm đọc.
  - `Pet pet`: @OneToOne(fetch=LAZY, optional=false), cột `pet_id` không null và unique. Đây là phía sở hữu khóa ngoại.
  - `String seedKey`: không null, unique, length 80; constructor công khai `PetProfile(Pet pet, PetProfileForm form)` yêu cầu pet khác null, tạo khóa bắt đầu bằng `profile-` ghép UUID, rồi gọi update.
  - Sáu trường int không null: `sizeLevel` (kích thước), `energyLevel` (năng lượng), `sheddingLevel` (rụng lông), `spaceNeed` (không gian), `careCostLevel` (chi phí), `experienceNeeded` (kinh nghiệm); tất cả lấy qua `level(Integer)` và chỉ nhận 1..5.
  - `boolean childFriendly` không null; `double timeNeedHoursPerDay` không null, phải hữu hạn trong đoạn 0.25..24.
  - `update(PetProfileForm f): void` kiểm tra version khi id đã có; chép lần lượt sáu mức và childFriendly, sau đó kiểm tra thời gian. Version không khớp ném ProductVersionConflictException; mức/thời gian sai ném IllegalArgumentException.
  - `assignSeedKey(String key): void` yêu cầu id còn null, key không null/không trắng, tối đa 80; không tự kiểm tra trùng database. `toForm(): PetProfileForm` trả form mới có version và mọi thuộc tính đặc tính.

- **Luồng hoạt động**: Pet.updateProfile tạo/cập nhật hồ sơ. Khi tải form, profile.toForm đưa cả version ra giao diện. Lần lưu tiếp theo, update so version nếu đã persist rồi áp ràng buộc. Thuật toán Matching đọc profile để chấm điểm; ví dụ test profileRejectsInvalidRangeAndStaleVersion lần lượt gửi energyLevel=6, thời gian NaN và version=9 để kiểm tra lỗi.

- **Phụ thuộc**: PetProfileForm, Pet, ProductVersionConflictException, Objects/UUID, JPA/Lombok. Caller trực tiếp: Pet; MatchingDemoSeeder gọi qua getProfile để gán seedKey; MatchCriterion và AbstractScoreStrategy dùng đặc tính. ProductDeletionPolicy nhắc quan hệ này trong comment; không thực hiện truy vấn riêng vào PetProfile. ProductLifecycleIntegrationTest dùng EntityManager để kiểm tra cascade.

- **Quy tắc nghiệp vụ và ràng buộc**: Sáu mức nằm trong 1..5; thời gian 0.25 và 24 đều được chấp nhận, NaN/vô cực/null bị chặn. Mỗi pet_id và seedKey là duy nhất trong mapping. Form profile không có id dùng để thay liên kết Pet; liên kết được gán trong constructor.

- **Design pattern và kỹ thuật OOP**: Đóng gói với getter và update có kiểm tra thay setter công khai; composition với Pet. Không phải MatchingStrategy: hồ sơ cung cấp dữ liệu cho Strategy, không tự chấm điểm.

- **Bảo mật, đồng thời, thời gian, dữ liệu**: @Version hỗ trợ khóa lạc quan; kiểm tra form version từ chối giao diện cũ trước khi thay đổi trường. Lazy relationship cần ngữ cảnh persistence phù hợp khi truy cập. timeNeedHoursPerDay là nhu cầu chăm sóc, không dùng Clock. Chuỗi seedKey theo cấu hình nationalized chung; unique và null constraints có annotation tường minh.

- **Test liên quan**: MatchingStrategyTest.profileRejectsInvalidRangeAndStaleVersion kiểm tra phạm vi và version; ProductLifecycleIntegrationTest.deletesPetWithOwnedProfileWithoutOrphans/rollbackRestoresDeletedPetAndOwnedProfile kiểm tra vòng đời. DomainDependencyTest theo dõi import PetProfileForm.

- **Quan sát**: update có thể đã gán một số trường trước khi gặp lỗi ở trường sau; nếu gọi trên object thuần ngoài giao dịch thì lỗi không tự phục hồi các giá trị trước đó. assignSeedKey có thể gọi nhiều lần trước persist vì không cấm seedKey hiện có; điều này khác Product.assignSeedKey. Không kết luận đây là lỗi vì seeder cần thay khóa UUID mặc định bằng khóa ổn định.

- **Cách giải thích với giảng viên**: “PetProfile chuyển đặc tính thú cưng thành các thang đo để thuật toán ghép đôi sử dụng. Nó kiểm tra dữ liệu và version ngay khi cập nhật. Hồ sơ thuộc về một Pet, có khóa ngoại duy nhất và được quản lý vòng đời cùng Pet.”

### src/main/java/com/petcare/domain/PetStatus.java

- **Loại và tầng**: Enum domain biểu diễn trạng thái bán của cá thể Pet.

- **Mục đích**: Dùng tập giá trị cố định cho trạng thái cá thể và nhãn tiếng Việt tương ứng.

- **Tính năng và trách nhiệm**: Định nghĩa AVAILABLE, RESERVED, SOLD; trả nhãn để getDetails/form sử dụng.

- **Thành phần chính**: `AVAILABLE("Sẵn sàng")`, `RESERVED("Đã giữ chỗ")`, `SOLD("Đã bán")`; trường `private final String label`, constructor enum gán nhãn; `getLabel(): String` chỉ đọc. Các hàm values/valueOf là tiện ích Java cung cấp, không có logic chuyển trạng thái trong file.

- **Luồng hoạt động**: ProductForm mặc định AVAILABLE. Pet.update nhận trạng thái khi tạo hoặc khi policy đổi nghiệp vụ. PetPurchasePolicy.validateQuantity chỉ nhận AVAILABLE, consume đổi SOLD, restore đổi AVAILABLE. ProductController.statuses đưa các giá trị vào model; Pet.getDetails lấy nhãn.

- **Phụ thuộc**: Chỉ String ở bản thân enum. Nơi dùng xác nhận: Pet, PetPurchasePolicy, ProductForm, ProductController, MatchingPetRepository, AbstractScoreStrategy. Các path và test có tham chiếu được liệt kê cuối tài liệu.

- **Quy tắc nghiệp vụ và ràng buộc**: Pet lưu enum dưới dạng tên với @Enumerated(STRING). RESERVED và SOLD không được mua qua policy hiện tại và không được xóa theo Pet.deletionProblem. Trạng thái bán khác cờ active; show không chuyển SOLD về AVAILABLE.

- **Design pattern và kỹ thuật OOP**: Enum thay chuỗi tự do; label final thể hiện dữ liệu bất biến. Không phải State pattern vì enum không chứa hành vi chuyển trạng thái và không ủy quyền sang đối tượng State.

- **Bảo mật, đồng thời, thời gian, dữ liệu**: Enum không tự khóa hay phân quyền. Đổi status an toàn phụ thuộc service, policy và version của Product. Không có thời điểm hay lịch giữ chỗ được cài trong file.

- **Test liên quan**: CartPurchaseTest.petHasOneUnitAndMustBeAvailable kiểm tra AVAILABLE/SOLD/RESERVED; ProductLifecycleIntegrationTest.reservedAndSoldPetsCannotBeDeleted; OrderServiceIntegrationTest có các ca chống bán cùng cá thể và bảo vệ status khi sửa danh mục.

- **Quan sát**: RESERVED có mặt trong enum và các phép kiểm tra, nhưng enum không chứng minh có một quy trình đặt giữ chỗ đầy đủ. Chỉ mô tả các chỗ đọc/gán thực sự được tìm thấy; không tự thêm luồng giữ chỗ vào tài liệu.

- **Cách giải thích với giảng viên**: “PetStatus biểu diễn tình trạng bán của một cá thể, còn active là khả năng hiển thị/bán mới của sản phẩm. Enum chỉ chứa giá trị và nhãn. Quy tắc chuyển sang SOLD hay hoàn về AVAILABLE nằm trong PetPurchasePolicy.”

### src/main/java/com/petcare/domain/Species.java

- **Loại và tầng**: Enum domain dùng chung cho loài thú cưng ở danh mục, hồ sơ và lịch hẹn.

- **Mục đích**: Chuẩn hóa mã loài và nhãn tiếng Việt thay vì nhập chuỗi tùy ý ở mọi nơi.

- **Tính năng và trách nhiệm**: Cung cấp năm mã loài, nhãn đọc được và tập giá trị để tạo lựa chọn form.

- **Thành phần chính**: DOG → “Chó”, CAT → “Mèo”, BIRD → “Chim”, FISH → “Cá”, OTHER → “Khác”. `private final String label` được constructor enum gán; `getLabel()` trả String. Không có trường database, constructor công khai hoặc hàm nghiệp vụ khác.

- **Luồng hoạt động**: ProductController.species cung cấp values cho form; Pet.updateCatalog lấy species từ form rồi Pet.getDetails hiển thị nhãn. OwnedPet và Appointment cũng dùng cùng kiểu. VaccinationScheduleTemplate tra map theo Species, trong source tra cứu có hai khóa DOG/CAT; không suy ra cả năm loài đều có lịch tiêm mẫu.

- **Phụ thuộc**: Java String. Caller/tham chiếu: Pet, OwnedPet, Appointment, ProductForm, OwnedPetForm, OwnedPetView, AppointmentForm, các controller tương ứng, VaccinationScheduleTemplate, OwnedPetRepository và các seeder trong bảng tham chiếu.

- **Quy tắc nghiệp vụ và ràng buộc**: Mã enum khác tên nhãn; Pet lưu mã tên bằng @Enumerated(STRING). ProductForm mặc định OTHER; các luật riêng như lịch vaccine thuộc lớp dùng enum, không được quyết định trong getLabel.

- **Design pattern và kỹ thuật OOP**: Enum giới hạn miền giá trị, đóng gói label final. Không phải Strategy hay Factory; chỉ là dữ liệu phân loại dùng cho các quy tắc khác.

- **Bảo mật, đồng thời, thời gian, dữ liệu**: Không có trạng thái thay đổi, khóa, giao dịch hoặc Clock. Nhãn tiếng Việt là chuỗi trong mã nguồn; cách lưu mã enum do từng entity quy định. Không có phân quyền riêng theo loài trong file này.

- **Test liên quan**: CartPurchaseTest tạo Pet với CAT; ProductLifecycleIntegrationTest dùng CAT cho Pet/lịch hẹn; UnicodePersistenceTest dùng DOG cho OwnedPet. VaccinationScheduleTemplateTest có tham chiếu enum, chi tiết các ca sẽ được giải thích ở nhóm test/tiêm phòng; không tuyên bố đã kiểm tra mọi nhãn enum.

- **Quan sát**: Không có lớp riêng Dog/Cat trong file này; việc có enum loài không có nghĩa đang triển khai kế thừa từng loài. Thêm một enum mới không tự tạo luật tiêm hay dữ liệu seed tương ứng.

- **Cách giải thích với giảng viên**: “Species chuẩn hóa loài dùng chung trong nhiều nghiệp vụ. Nhãn tiếng Việt được giữ cùng mã enum để các form và trang hiển thị nhất quán. Những quy tắc như lịch tiêm phải đọc ở lớp nghiệp vụ sử dụng Species.”


### src/main/java/com/petcare/domain/MonthlyCarePackage.java

- **Loại và tầng**: Entity domain kế thừa ServiceItem, bảng `monthlycarepackage_products`; là sản phẩm gói tháng có thể bán, chưa phải một Subscription đã cấp cho khách.

- **Mục đích**: Mô tả thời hạn, số lượt và tập dịch vụ của gói chăm sóc để luồng đặt đơn có thể chụp quyền lợi.

- **Tính năng và trách nhiệm**: Giữ dữ liệu danh mục của gói, cấu hình dịch vụ áp dụng, tính giá, trả thông tin chi tiết/form và cung cấp đối tượng gói qua hook đa hình.

- **Thành phần chính**:
  - `Integer durationMonths`, `Integer includedUses`, `String includedServices`: số tháng, số lượt và mô tả dịch vụ; không có annotation cột riêng trên ba trường. Getter do Lombok sinh.
  - `Set<ServiceItem> coveredServices = new HashSet<>()`: @ManyToMany qua bảng `monthly_package_services`, cột `package_id` và `service_id`; không khai báo cascade. `getCoveredServices()` trả Collections.unmodifiableSet nên caller không tự thêm/xóa qua getter.
  - `subscriptionPackage(): Optional<MonthlyCarePackage>` trả Optional.of(this), cho caller biết có quyền lợi gói mà không cần instanceof.
  - `configureCoveredServices(Collection<ServiceItem> services): void` từ chối null/rỗng bằng AppointmentException; gọi AppointmentServices.require cho từng phần tử trước khi clear/addAll.
  - `calculatePrice()` trả basePrice; `getDetails()` lấy phần thời lượng từ cha rồi thêm “Số tháng”, “Số lượt”, “Dịch vụ trong gói”. `getCategory()` trả SERVICE; `getType()` trả MONTHLY.
  - `update(ProductForm f)` gọi cha rồi chép durationMonths/includedUses/includedServices, không tự tra ID dịch vụ. `toForm()` đưa các trường đó và danh sách coveredServiceIds lấy từ coveredServices vào form.

- **Luồng hoạt động**: ProductService.save tạo gói bằng Factory rồi configureServices đọc các ID, khóa sản phẩm liên quan, chuyển qua AppointmentServices.require và gọi configureCoveredServices. Khi đặt đơn, OrderItem gọi subscriptionPackage rồi SubscriptionBenefits.capture để chụp quyền lợi. Ví dụ PackageCoverageValidationTest tạo một dịch vụ VET, chọn ID đó cho gói và từ chối lưu lại khi bỏ hết lựa chọn.

- **Phụ thuộc**: ServiceItem, ProductForm, AppointmentException, AppointmentServices, các collection và JPA/Lombok. Caller trực tiếp/qua hook đã đọc: ProductFactory, ProductService.configureServices, PackagePurchasePolicy, OrderItem, SubscriptionBenefits, ProductView. ProductRepository fetchPackageCoverage tải quan hệ; ProductDeletionPolicy đếm các liên kết để bảo vệ xóa.

- **Quy tắc nghiệp vụ và ràng buộc**: Cấu hình mới phải có ít nhất một dịch vụ; mọi phần tử được nhận phải là GROOMING/VET đang active. Không nhận chính MONTHLY làm dịch vụ đặt lịch. includedServices chỉ là mô tả, không thay thế coveredServices. Form yêu cầu số tháng/số lượt/thời lượng dương và mô tả không trắng; entity.update không tự kiểm tra các điều đó. Giá không nhân số tháng khi calculatePrice.

- **Design pattern và kỹ thuật OOP**: Kế thừa phần chung của dịch vụ; đa hình qua subscriptionPackage/configureCoveredServices. Factory tạo gói, PackagePurchasePolicy là Strategy quy tắc mua. State của Subscription thuộc phần gói đã cấp, không nằm trong entity sản phẩm này.

- **Bảo mật, đồng thời, thời gian, dữ liệu**: Version/active kế thừa từ Product; service khóa cả sản phẩm gói và dịch vụ liên quan để tránh tạo tham chiếu khi đang xóa. Getter tập không cho sửa cấu trúc, nhưng phần tử ServiceItem vẫn là entity có thể đổi. File không tự tính ngày hết hạn hoặc dùng Clock. Liên kết bảng không cascade xóa dịch vụ dùng chung.

- **Test liên quan**: ProductFactoryTest; CartPurchaseTest.monthlyPackageCanBePurchasedWithoutPhysicalStock; PackageCoverageValidationTest gồm thiếu/rỗng/sai loại/đã ẩn/ID không tồn tại; ProductLifecycleIntegrationTest.deletesPackageOwnedLinksButKeepsServices, snapshotServicesBlockEvenAfterPackageCoverageChanges, hiddenPackageCannotBeBoughtOrRenewedButGrantedBenefitsRemainUsable.

- **Quan sát**: Factory.create riêng lẻ có thể tạo gói với coveredServices rỗng; ProductService mới hoàn thiện cấu hình, còn policy/snapshot chặn mua nếu thiếu quyền lợi. UnmodifiableSet là lớp bao quanh tập hiện tại, không phải bản chụp sâu. Sửa danh mục gói và quyền lợi đã cấp là hai việc khác nhau; OrderItem/Subscription dùng dữ liệu chụp.

- **Cách giải thích với giảng viên**: “MonthlyCarePackage là mẫu sản phẩm gói tháng, không phải gói đang thuộc về một khách. Tập dịch vụ áp dụng là quan hệ thật, khác dòng mô tả. Khi khách đặt mua, OrderItem chụp quyền lợi để việc sửa danh mục sau đó không làm đổi giao dịch đã chốt.”

### src/main/java/com/petcare/domain/factory/ProductFactory.java

- **Loại và tầng**: Lớp Factory trong package domain.factory; được đăng ký thành bean Spring bằng @Component.

- **Mục đích**: Tập trung cách tạo đúng lớp con Product từ ProductForm, để service không cần biết constructor từng loại.

- **Tính năng và trách nhiệm**: Ánh xạ đủ năm ProductType tới hàm khởi tạo; tạo object, gọi update(form), trả kiểu Product. Không lưu database hoặc cấu hình quan hệ dịch vụ bằng ID.

- **Thành phần chính**: `private final Map<ProductType, Function<ProductForm,Product>> creators = Map.of(...)` là map không cho sửa cấu trúc. Năm lambda lần lượt tạo Pet, Accessory, GroomingService, VetService, MonthlyCarePackage, gọi p.update(f), trả p. `create(ProductForm f): Product` lấy f.getType qua Objects.requireNonNull, tra creators rồi apply(f). Không có phương thức public tự viết khác; constructor mặc định không tham số.

- **Luồng hoạt động**: ProductService.save với id null gọi factory.create; type quyết định lambda; Java gọi đúng update của lớp con, từ đó cập nhật cả phần cha. Service tiếp tục configureServices rồi repository.save. ProductDemoSeeder và ProductLifecycleDemoSeeder cũng dùng Factory. ProductFactoryTest.createsCorrectSubtype kiểm tra kết quả cho đủ năm enum.

- **Phụ thuộc**: Năm entity sản phẩm, Product/ProductType, ProductForm, Map/Objects/Function và annotation Component. Caller trực tiếp tìm được: `src/main/java/com/petcare/service/ProductService.java`, `src/main/java/com/petcare/config/ProductDemoSeeder.java`, `src/main/java/com/petcare/config/ProductLifecycleDemoSeeder.java`; nhiều test tạo Factory trực tiếp mà không mở Spring.

- **Quy tắc nghiệp vụ và ràng buộc**: Form và type phải có giá trị; f null hoặc type null gây NullPointerException. Hiện năm type đều có map; nếu tương lai thêm enum mà quên bổ sung, lời gọi apply trên kết quả null có thể lỗi. Factory không chạy Bean Validation và không tự gán seedKey hoặc lưu bảng; quan hệ dịch vụ của gói do service hoàn tất.

- **Design pattern và kỹ thuật OOP**: Factory dùng bảng hàm khởi tạo, thường có thể giải thích là Simple Factory. Không nên gọi là Abstract Factory gồm nhiều họ sản phẩm, vì source không có hệ factory đó. Kiểu trả về Product thể hiện trừu tượng/đa hình; các lambda thay chuỗi if/switch theo loại.

- **Bảo mật, đồng thời, thời gian, dữ liệu**: Map final không đổi và mỗi lambda tạo object mới, Factory không giữ sản phẩm dùng chung giữa request. Không có kiểm tra vai trò, khóa, transaction hay Clock. @Component quản lý vòng đời Factory, không tự biến object Product tạo ra thành bean Spring.

- **Test liên quan**: ProductFactoryTest.createsCorrectSubtype kiểm tra lớp cụ thể, getType và tên trong toForm; calculatesExactPrice kiểm tra basePrice cho bốn loại, tổng phụ phí cho Grooming. DomainDependencyTest liệt kê import ProductForm của Factory trong ngoại lệ cũ.

- **Quan sát**: File có package riêng và unit test nhưng chưa có Javadoc tiếng Việt giải thích Factory/lý do dùng như AGENTS.md yêu cầu. Đây là ghi nhận tài liệu, không sửa source. create không bảo đảm gói đã đủ dịch vụ áp dụng; phải mô tả đúng ranh giới với ProductService.

- **Cách giải thích với giảng viên**: “Factory nhận form và tra map để tạo một trong năm lớp con, sau đó trả về Product. Service chỉ dùng hợp đồng chung, không cần rẽ nhánh theo từng constructor. Factory tạo object; việc kiểm tra request, cấu hình quan hệ và lưu database do những thành phần khác thực hiện.”

### src/main/java/com/petcare/domain/ProductDeletionException.java

- **Loại và tầng**: Ngoại lệ nghiệp vụ domain, kế thừa RuntimeException.

- **Mục đích**: Truyền lý do không thể xóa vĩnh viễn sản phẩm dưới dạng thông báo tiếng Việt, tránh đưa lỗi khóa ngoại thô lên giao diện.

- **Tính năng và trách nhiệm**: Tạo thông báo có tiền tố/hậu tố thống nhất từ một lý do; cho controller advice nhận diện riêng nhóm lỗi xóa.

- **Thành phần chính**: Lớp ProductDeletionException không có trường tự khai báo. Constructor public `ProductDeletionException(String reason)` gọi super với thông điệp “Sản phẩm đã có dữ liệu liên quan nên chỉ có thể ẩn: ” + reason + “.”. Các hàm như getMessage được kế thừa từ Throwable, không được tự viết lại.

- **Luồng hoạt động**: ProductDeletionPolicy.requireDeletable thấy lý do domain hoặc tham chiếu thì throw exception. ProductService.delete cũng chuyển DataIntegrityViolationException sang ngoại lệ này khi có tham chiếu xuất hiện lúc xóa. GlobalExceptionHandler.deletionRejected đặt flash error và redirect `/staff/products?status=ALL`. Ví dụ test orderItemBlocksDeletion kiểm tra lý do có chữ “đơn hàng”.

- **Phụ thuộc**: Chỉ RuntimeException trong bản thân file. Nơi tạo: `service/ProductDeletionPolicy.java`, `service/ProductService.java`; nơi bắt: `controller/GlobalExceptionHandler.java`; đường dẫn đều dưới src/main/java/com/petcare. ProductLifecycleIntegrationTest có assert liên quan.

- **Quy tắc nghiệp vụ và ràng buộc**: Exception không tự quyết định sản phẩm có được xóa; caller cung cấp lý do. Constructor không kiểm tra null/trắng. Thông báo hướng tới ẩn sản phẩm khi không xóa được, nhưng không tự gọi hide.

- **Design pattern và kỹ thuật OOP**: Kế thừa exception tạo kiểu lỗi có ý nghĩa nghiệp vụ; caller và handler phối hợp bằng kiểu thay vì phân tích chuỗi. Không áp dụng State/Factory/Strategy trong file.

- **Bảo mật, đồng thời, thời gian, dữ liệu**: Là unchecked exception, có thể làm giao dịch Spring rollback theo quy tắc mặc định khi thoát qua service. Không tự rollback hoặc khóa. Lý do do source tạo, không chứa chi tiết SQL thô trong các caller đã đọc; không có dữ liệu thời gian.

- **Test liên quan**: ProductLifecycleIntegrationTest kiểm tra orderItemBlocksDeletion, cartItemBlocksDeletion, reservedAndSoldPetsCannotBeDeleted, lastLineForeignKeyGuardRollsBackOwnedProfileDeletion và các tham chiếu gói/quiz/lịch. Các ca còn xác nhận dữ liệu vẫn được giữ khi xóa bị từ chối.

- **Quan sát**: Tiền tố nói “đã có dữ liệu liên quan” ngay cả khi nguyên nhân là trạng thái RESERVED/SOLD từ Pet.deletionProblem; đây là cách diễn đạt chung, không phải bằng chứng mọi lỗi đều do khóa ngoại. File không đính kèm cause từ exception SQL.

- **Cách giải thích với giảng viên**: “Đây là kiểu lỗi riêng cho thao tác xóa sản phẩm bị nghiệp vụ từ chối. Service ném nó với lý do cụ thể, rồi advice chuyển thành thông báo tiếng Việt và quay lại danh mục. Nó không tự ẩn hay xóa dữ liệu.”

### src/main/java/com/petcare/domain/ProductVersionConflictException.java

- **Loại và tầng**: Ngoại lệ domain kế thừa RuntimeException.

- **Mục đích**: Báo dữ liệu form đã cũ so với phiên bản hiện tại của sản phẩm/hồ sơ, để người dùng tải lại.

- **Tính năng và trách nhiệm**: Cung cấp một kiểu lỗi và một thông báo thống nhất cho các phép so version.

- **Thành phần chính**: Không có trường riêng. Constructor public không tham số gọi super với “Dữ liệu đã được thay đổi, vui lòng tải lại trang”. getMessage và các thuộc tính exception do lớp cha cung cấp.

- **Luồng hoạt động**: ProductService.save/checkVersion hoặc PetProfile.update phát hiện version khác và throw. Trong POST lưu sản phẩm, ProductController.save bắt để thêm lỗi form rồi trả products/form; các đường đi khác tới GlobalExceptionHandler.conflict có thể trả HTTP 409. Ví dụ form cũ trong OrderServiceIntegrationTest bị từ chối sau khi đơn xác nhận đã đổi kho/status.

- **Phụ thuộc**: RuntimeException. Nơi ném đã đối chiếu: `src/main/java/com/petcare/service/ProductService.java`, `src/main/java/com/petcare/domain/PetProfile.java`; nơi xử lý: ProductController.java và GlobalExceptionHandler.java.

- **Quy tắc nghiệp vụ và ràng buộc**: Exception không chứa version cũ/mới, không tự so sánh và không retry. So form version nằm trong caller. Đối với ẩn/hiện lặp, ProductService có nhánh kết thúc trước so version nếu trạng thái đã đúng; sửa/xóa vẫn kiểm tra riêng.

- **Design pattern và kỹ thuật OOP**: Kế thừa exception để biểu đạt xung đột nghiệp vụ. Không thay thế cơ chế @Version của ORM; đây là lỗi chủ động do code ứng dụng tạo.

- **Bảo mật, đồng thời, thời gian, dữ liệu**: Thông báo không tiết lộ dữ liệu entity hoặc phiên bản nội bộ. Giao dịch bao ngoài chịu rollback khi ngoại lệ đi qua proxy. Không có Clock hoặc khóa trong exception. Handler toàn cục còn nhận các exception optimistic lock của Spring/JPA cùng nhóm.

- **Test liên quan**: MatchingStrategyTest.profileRejectsInvalidRangeAndStaleVersion; OrderServiceIntegrationTest.staleCatalogFormCannotOverwriteConfirmedInventory và freshCatalogFormEditsDetailsButCannotOverwriteInventory; ProductLifecycleIntegrationTest.staleVersionsRejectBothHideAndShow, staleEditAndDeletionStillRejectAfterIdempotentHide.

- **Quan sát**: Không phải mọi nơi gặp lỗi đều trả HTTP 409: ProductController.save tự bắt và trả lại form có lỗi. Cần phân biệt hành vi exception với hành vi endpoint cụ thể, tránh khẳng định chung một status code.

- **Cách giải thích với giảng viên**: “Ngoại lệ này báo một phép sửa dựa trên phiên bản cũ. Nơi so sánh version quyết định ném lỗi; controller chọn trả form hay trang xung đột. Nó bổ sung thông báo nghiệp vụ cho cơ chế chống ghi đè của JPA.”

### src/main/java/com/petcare/domain/package-info.java

- **Loại và tầng**: Tài liệu ở cấp package Java, thuộc domain.

- **Mục đích**: Đặt lời mô tả ngắn cho package com.petcare.domain.

- **Tính năng và trách nhiệm**: Chứa Javadoc “Mô hình và quy tắc nghiệp vụ.” và khai báo package. Không có mã thực thi.

- **Thành phần chính**: Không áp dụng class/interface/enum/record, trường và phương thức: file chỉ có Javadoc cấp package và dòng `package com.petcare.domain;`.

- **Luồng hoạt động**: Công cụ Java/Javadoc có thể dùng lời mô tả khi tạo tài liệu package. Không có controller/service gọi hàm trong file vì file không định nghĩa hàm.

- **Phụ thuộc**: Không có import hoặc bean/bảng. Các file như Product.java, Pet.java và Accessory.java khai báo cùng package nhưng không gọi package-info. Đây là quan hệ tổ chức mã, không phải phụ thuộc runtime.

- **Quy tắc nghiệp vụ và ràng buộc**: Không áp dụng: câu Javadoc mô tả vai trò, không thực thi bất kỳ quy tắc nào.

- **Design pattern và kỹ thuật OOP**: Hỗ trợ tổ chức package; không tự hiện thực một design pattern hoặc một tính chất OOP bằng hành vi.

- **Bảo mật, đồng thời, thời gian, dữ liệu**: Không áp dụng vì không đọc/ghi dữ liệu, không có request, transaction hoặc thời gian.

- **Test liên quan**: Không có test hành vi riêng vì file không có hành vi. DomainDependencyTest quét tất cả file .java trong domain nên bao gồm file này trong kiểm tra văn bản; không nên gọi đó là test một chức năng nghiệp vụ của package-info.

- **Quan sát**: File rất ngắn nhưng vẫn được tính riêng trong INDEX. Không thể suy rằng mọi class con đều thuần domain chỉ từ câu mô tả; cần xem import và trách nhiệm từng file.

- **Cách giải thích với giảng viên**: “package-info dùng để viết tài liệu cho cả package. Nó mô tả domain là nơi chứa mô hình và quy tắc nghiệp vụ, nhưng không chạy khi ứng dụng xử lý yêu cầu.”


### src/main/java/com/petcare/domain/purchase/ProductPurchasePolicy.java

- **Loại và tầng**: Interface domain.purchase, hợp đồng chung cho các chính sách mua sản phẩm.

- **Mục đích**: Cho giỏ hàng và đơn hàng xử lý số lượng/tiêu thụ/hoàn trả thông qua đa hình, thay vì rẽ nhánh theo mọi loại Product.

- **Tính năng và trách nhiệm**: Định nghĩa kiểm tra mua, trừ/hoàn dữ liệu nghiệp vụ, chính sách số lượng và nhận diện cá thể; cung cấp hành vi mặc định phù hợp loại có số lượng thông thường.

- **Thành phần chính**: Không có trường. `default boolean isIndividual()` trả false. `default int cartQuantity(IntSupplier requestedQuantity)` gọi getAsInt và trả kết quả; IntSupplier là hàm không tham số trả int, nên có thể trì hoãn đọc form. `default void checkCartAddition(boolean alreadyInCart)` và `default void requireQuantityChange()` mặc định không làm gì. Ba hàm abstract `validate(Product product,int quantity)`, `consume(Product product,int quantity)`, `restore(Product product,int quantity)` đều trả void; triển khai quyết định lỗi và tác dụng phụ.

- **Luồng hoạt động**: CartService/Cart lấy policy từ PurchasePolicies rồi gọi cartQuantity/checkCartAddition/validate. Khi xác nhận đơn, OrderService gọi validate cho toàn bộ dòng trước khi consume; hủy đơn có yêu cầu hoàn mới gọi restore. Ví dụ PetPolicy override cartQuantity để trả 1 mà không gọi supplier; Accessory dùng mặc định đọc lượng yêu cầu.

- **Phụ thuộc**: Product và java.util.function.IntSupplier. TypedPurchasePolicy và AppointmentPurchasePolicy triển khai interface; PurchasePolicies giữ map kiểu interface. Cart, CartItem, OrderItem, CartService, OrderService, ProductView, PurchaseAvailability gọi đối tượng trả về bằng var nên tìm riêng tên interface không thấy hết caller; đã đối chiếu thêm các tham chiếu PurchasePolicies.

- **Quy tắc nghiệp vụ và ràng buộc**: Interface không mặc định kiểm tra số lượng dương, trạng thái active hay tồn kho. Các ràng buộc ở TypedPurchasePolicy và triển khai cụ thể. checkCartAddition rỗng cho phép loại thường cộng dồn; Pet override để chặn thêm cùng cá thể.

- **Design pattern và kỹ thuật OOP**: Strategy với interface là hợp đồng, các class policy là chiến lược cụ thể; trừu tượng che khác biệt từng loại. Default methods cho phép chỉ override những điểm khác biệt cần thiết.

- **Bảo mật, đồng thời, thời gian, dữ liệu**: Không annotation transaction/quyền, không Clock. consume/restore có thể đổi entity; caller phải bao bằng giao dịch và khóa. Interface không hứa idempotent, nên không được tự gọi consume/restore nhiều lần với kỳ vọng an toàn.

- **Test liên quan**: CartPurchaseTest kiểm tra Pet, Accessory, dịch vụ lịch và gói qua registry; PetQuantityTest.petPolicyNeverReadsRequestQuantity kiểm tra trì hoãn đọc supplier; mixedCartKeepsAccessoryAndPackageAggregationUpdatesAndTotals kiểm tra dùng nhiều policy trong cùng giỏ.

- **Quan sát**: Tên phương thức là hợp đồng nghiệp vụ, nhưng trạng thái trả về không có vì đều dùng void hoặc exception. Một policy có thể từ chối cả validate/consume/restore như AppointmentPurchasePolicy; interface không bắt mọi loại đều phải mua được qua giỏ.

- **Cách giải thích với giảng viên**: “Interface này giúp giỏ và đơn chỉ biết các thao tác mua chung. Các loại quyết định số lượng hợp lệ và cách thay đổi dữ liệu qua những triển khai khác nhau. Đây là Strategy và đa hình, không phải switch theo loại ở mọi service.”

### src/main/java/com/petcare/domain/purchase/TypedPurchasePolicy.java

- **Loại và tầng**: Abstract class domain.purchase, lớp nền có generic `T extends Product` cho các policy nhận một loại entity cụ thể.

- **Mục đích**: Tập trung kiểm tra số lượng dương/active và xử lý proxy trước khi giao quy tắc riêng cho lớp con.

- **Tính năng và trách nhiệm**: Giữ kiểu đích, chuyển Product proxy thành entity đúng kiểu, thực hiện chuỗi validation chung cố định, yêu cầu lớp con cung cấp kiểm tra riêng.

- **Thành phần chính**: `private final Class<T> type` là đối tượng mô tả kiểu. Constructor protected `TypedPurchasePolicy(Class<T> type)` giữ kiểu. `protected T entity(Product product)` gọi `Hibernate.unproxy(product)` rồi `type.cast(...)`. `public final void validate(Product product,int quantity)` lần lượt từ chối quantity<=0, từ chối !product.isActive, rồi gọi validateQuantity(entity(product), quantity). `protected abstract void validateQuantity(T product,int quantity)` là bước riêng. consume/restore chưa được cài ở lớp abstract.

- **Luồng hoạt động**: Registry trả AccessoryPurchasePolicy; gọi validate đi vào phương thức final của cha, kiểm tra lượng/active, lấy Accessory thực rồi dispatch tới validateQuantity của con. Pet và Monthly cũng đi cùng khung này. Ví dụ CartPurchaseTest.hiddenProductAndNonPositiveQuantityAreRejected thử phụ kiện với lượng -1 và sản phẩm đã hide.

- **Phụ thuộc**: Product, ProductPurchasePolicy, Hibernate, PurchaseException. Ba lớp con gọi constructor với Accessory.class, Pet.class, MonthlyCarePackage.class; consume của chúng gọi validate, consume/restore có thể gọi entity. Những caller khác đi qua registry/interface.

- **Quy tắc nghiệp vụ và ràng buộc**: Quantity phải lớn hơn 0 ở validate; sản phẩm ẩn không được nhận lượt mua mới. Thứ tự kiểm tra có ý nghĩa: lỗi lượng xảy ra trước kiểm tra active. Không nhận một Product null hoặc sai kiểu một cách thân thiện; có thể xuất hiện NullPointerException/ClassCastException nếu caller vi phạm hợp đồng.

- **Design pattern và kỹ thuật OOP**: Kết hợp Strategy với Template Method: validate final khóa khung xử lý, validateQuantity abstract là bước mở rộng. Generic ràng buộc kiểu để lớp con viết quy tắc trên đúng entity. entity giải quyết lớp proxy thay vì ép kiểu tùy tiện.

- **Bảo mật, đồng thời, thời gian, dữ liệu**: Kiểm tra active là điều kiện bán, không phải kiểm tra vai trò. Unproxy có thể cần dữ liệu persistence/lazy còn truy cập được. Không tự khóa hay mở transaction; @Version của Product và CommerceLocks ở service là lớp bảo vệ đồng thời.

- **Test liên quan**: CartPurchaseTest.hiddenProductAndNonPositiveQuantityAreRejected, petHasOneUnitAndMustBeAvailable, accessoryAggregatesQuantityAndRestoresStock; PetQuantityTest.orderItemRejectsInvalidPetQuantityEvenWhenCreatedDirectly. Các test dùng policy qua các lớp con; không có file TypedPurchasePolicyTest trong danh mục hiện tại.

- **Quan sát**: validate không phải bước bắt buộc ở restore: hoàn kho cho sản phẩm đã ẩn vẫn cần được phép trong luồng hủy. Không nên sửa lời giải thích thành “mọi thao tác policy đều chặn active=false”. Lớp phụ thuộc trực tiếp Hibernate nên domain ở đây có biết kỹ thuật persistence.

- **Cách giải thích với giảng viên**: “Lớp cha giữ khung kiểm tra chung và gọi một bước riêng của lớp con. final ngăn lớp con bỏ qua kiểm tra lượng và trạng thái bán trong validate. Generic cùng unproxy giúp quy tắc làm việc đúng với entity con khi Hibernate trả proxy.”

### src/main/java/com/petcare/domain/purchase/PurchasePolicies.java

- **Loại và tầng**: Lớp tiện ích final ở domain.purchase, bộ chọn policy.

- **Mục đích**: Có một nơi ánh xạ loại sản phẩm sang quy tắc mua để các caller dùng thống nhất.

- **Tính năng và trách nhiệm**: Tạo sẵn năm mục ánh xạ policy; trả policy theo getType của Product.

- **Thành phần chính**: Constructor private cấm tạo instance từ ngoài. `private static final Map<ProductType,ProductPurchasePolicy> POLICIES` dùng Map.of: PET → new PetPurchasePolicy; ACCESSORY → new AccessoryPurchasePolicy; GROOMING và VET mỗi mục tạo new AppointmentPurchasePolicy; MONTHLY → new PackagePurchasePolicy. `public static ProductPurchasePolicy forProduct(Product product)` trả POLICIES.get(product.getType()).

- **Luồng hoạt động**: Cart/CartItem/OrderItem gọi forProduct khi cần quyết định số lượng hoặc validate. OrderService gọi lại khi xác nhận/hoàn. DTO PurchaseAvailability và ProductView dùng cùng policy để giải thích khả năng mua trên trang. Ví dụ GROOMING và VET đều chọn lớp chặn giỏ, MONTHLY chọn lớp không quản kho vật lý.

- **Phụ thuộc**: Product, ProductType, ProductPurchasePolicy và bốn triển khai cụ thể, Map. Caller tìm bằng rg: `domain/Cart.java`, `domain/CartItem.java`, `domain/OrderItem.java`, `service/CartService.java`, `service/OrderService.java`, `dto/CartView.java`, `dto/OrderView.java`, `dto/ProductView.java`, `dto/PurchaseAvailability.java`, `config/OrderDemoSeeder.java`; đường dẫn đều dưới src/main/java/com/petcare.

- **Quy tắc nghiệp vụ và ràng buộc**: Registry không tự validate khi trả policy. Product null gây lỗi trước tra map; hiện mọi ProductType có mapping, nhưng không có fallback nếu sau này bổ sung type mà quên map. Các instance policy dùng chung không mang kho/sản phẩm riêng trong trường.

- **Design pattern và kỹ thuật OOP**: Bộ chọn Strategy theo map, còn hành vi thuộc các lớp policy. Có thể hiểu là registry các Strategy; không cần gọi nó là ProductFactory vì nó trả policy đã tạo sẵn, không tạo Product.

- **Bảo mật, đồng thời, thời gian, dữ liệu**: Map không cho sửa cấu trúc; các policy hiện tại không giữ trạng thái giao dịch. Registry không cung cấp transaction, khóa hoặc phân quyền. Nó dùng static, không cần Spring bean hay Clock.

- **Test liên quan**: CartPurchaseTest sử dụng registry trực tiếp để consume/restore Pet, Accessory và gói, đồng thời gián tiếp kiểm tra hai loại dịch vụ bị chặn. PetQuantityTest dùng Cart/OrderItem để kiểm tra hành vi chọn policy cho giỏ hỗn hợp.

- **Quan sát**: Hai mục GROOMING/VET có cùng lớp nhưng là hai object được new riêng trong map. Thêm type mới cần cập nhật map này và Factory; không có khám phá policy tự động bằng Spring trong source.

- **Cách giải thích với giảng viên**: “PurchasePolicies chọn Strategy từ mã loại của sản phẩm. Các nơi cần mua hàng dùng chung registry, nên quy tắc không bị lặp trong controller và service. Nó trả policy, còn ProductFactory tạo sản phẩm.”

### src/main/java/com/petcare/domain/purchase/PetPurchasePolicy.java

- **Loại và tầng**: Concrete Strategy final ở domain.purchase, kế thừa TypedPurchasePolicy<Pet>.

- **Mục đích**: Bảo vệ bất biến một thú cưng là một cá thể; phân biệt chuẩn hóa giỏ với kiểm tra nghiêm ngặt dòng đơn mới.

- **Tính năng và trách nhiệm**: Luôn dùng số lượng 1 khi đọc/thêm giỏ, không đọc lượng request, chặn thêm trùng/sửa số lượng, chỉ cho mua Pet AVAILABLE, đổi SOLD khi tiêu thụ và AVAILABLE khi hoàn.

- **Thành phần chính**: Constructor public không tham số truyền Pet.class cho cha. `isIndividual()` trả true. `cartQuantity(IntSupplier requestedQuantity)` trả 1 mà không gọi supplier. `checkCartAddition(boolean alreadyInCart)` throw PurchaseException nếu true. `requireQuantityChange()` luôn throw. `protected validateQuantity(Pet pet,int quantity)` yêu cầu quantity==1 và status AVAILABLE. `consume(Product product,int quantity)` gọi validate, unproxy/ép Pet, lấy toForm, đặt SOLD, gọi update. `restore(Product product,int quantity)` yêu cầu quantity==1 và status SOLD, rồi dùng form đặt AVAILABLE và update; không gọi validate active.

- **Luồng hoạt động**: CartService.addItem chuyển supplier vào policy; lượng không hợp lệ về định dạng cũng có thể bị bỏ qua mà không đọc khi là Pet. Cart.add kiểm tra trùng trước khi tạo CartItem. OrderItem constructor gọi validate để chặn dòng đơn mới có quantity khác 1. OrderService.confirm tiêu thụ sau khi khóa; cancel chỉ hoàn khi trạng thái đơn cho phép. Ví dụ PetQuantityTest.petPolicyNeverReadsRequestQuantity truyền supplier sẽ ném AssertionError nếu bị gọi, nhưng policy vẫn trả 1.

- **Phụ thuộc**: TypedPurchasePolicy, Pet, PetStatus, Product, PurchaseException, IntSupplier; cập nhật qua ProductForm lấy từ Pet.toForm. PurchasePolicies tạo policy. Cart/CartItem/OrderItem/CartService/OrderService dùng qua registry; PetQuantityTest tạo policy trực tiếp.

- **Quy tắc nghiệp vụ và ràng buộc**: Giỏ nhận yêu cầu 0, âm hoặc cực lớn vẫn biểu diễn đúng một cá thể. Cùng Pet đã có trong giỏ bị từ chối, không cộng số lượng. Dòng đơn mới không được tự sửa quantity sai; validate chặn. consume chỉ nhận AVAILABLE, restore chỉ nhận SOLD và đúng một cá thể. RESERVED không được tiêu thụ/hoàn qua những nhánh này.

- **Design pattern và kỹ thuật OOP**: Strategy cụ thể override default của interface và bước validateQuantity của Template Method. Quy tắc cá thể nằm trong một lớp, tránh kiểm tra instanceof/switch ở giỏ. IntSupplier thể hiện trì hoãn tính toán: Pet bỏ qua tác vụ đọc số lượng.

- **Bảo mật, đồng thời, thời gian, dữ liệu**: Policy không tự khóa; hai khách có thể đặt đơn chờ cùng Pet, nhưng OrderService.confirm dùng khóa và trạng thái để chỉ một xác nhận thành công. @Version chống ghi cũ. Việc CartItem.getQuantity chuẩn hóa giỏ cũ là khi đọc, không tự sửa số đã lưu; OrderItem giữ snapshot lịch sử riêng. Không Clock/phân quyền trong policy.

- **Test liên quan**: CartPurchaseTest.petHasOneUnitAndMustBeAvailable; toàn bộ các nhóm ca PetQuantityTest về đầu vào cực trị, supplier không bị đọc, chặn cập nhật, dòng đơn sai và giỏ cũ. OrderServiceIntegrationTest có concurrentAddsToSameCartCreateOnePetLine, twoCustomersAddAndCheckoutConcurrentlyButOnlyOnePetPurchaseCanBeConfirmed, concurrentConfirmationsCannotSellOnePetTwice; các tên được tra từ source, chưa chạy.

- **Quan sát**: consume không chuyển qua RESERVED mà trực tiếp AVAILABLE → SOLD. Khả năng lặp an toàn thuộc State/service của Order: policy gọi consume lần hai sẽ thất bại do SOLD, restore lần hai thất bại do AVAILABLE. Không gọi đây là API tự idempotent.

- **Cách giải thích với giảng viên**: “Pet không phải hàng đếm tồn kho mà là cá thể. Policy bỏ qua lượng form khi tạo/đọc giỏ, nhưng dòng đơn mới phải đúng một cá thể. Khi xác nhận có khóa, nó đổi AVAILABLE sang SOLD; hoàn hợp lệ thì chuyển lại AVAILABLE.”


### src/main/java/com/petcare/domain/purchase/AccessoryPurchasePolicy.java

- **Loại và tầng**: Concrete Strategy final thuộc domain.purchase, kế thừa TypedPurchasePolicy<Accessory>.

- **Mục đích**: Kiểm tra tồn kho phụ kiện, trừ lượng tiêu thụ và hoàn lại kho hợp lệ.

- **Tính năng và trách nhiệm**: Từ chối thiếu kho/kho không xác định; tiêu thụ sau validation; hoàn kho với kiểm tra lượng dương và chống tràn int; giữ dữ liệu danh mục khi điều chỉnh kho.

- **Thành phần chính**: Constructor public truyền Accessory.class. `protected void validateQuantity(Accessory product,int quantity)` throw PurchaseException khi stockQuantity null hoặc quantity lớn hơn tồn. `public void consume(Product product,int quantity)` gọi validate chung, lấy entity Accessory, toForm, đặt stockQuantity bằng tồn trừ quantity rồi update. `public void restore(Product product,int quantity)` lấy entity, kiểm tra quantity<=0, kho null hoặc `(long) stockQuantity + quantity > Integer.MAX_VALUE`; nếu hợp lệ, đặt tồn cộng quantity vào form rồi update. Không có trường riêng.

- **Luồng hoạt động**: Cart dùng validate để kiểm tra tổng lượng trong giỏ nhưng chưa trừ kho. OrderService.confirm khóa sản phẩm, kiểm tra mọi dòng rồi consume. Khi đơn được hủy ở trạng thái cần hoàn, service gọi restore. CartPurchaseTest.accessoryAggregatesQuantityAndRestoresStock thêm 2 rồi 3 vào kho 5, từ chối thêm 1 nữa, trừ 5 thành 0 và hoàn lại 5.

- **Phụ thuộc**: TypedPurchasePolicy, Accessory, Product, PurchaseException và form do Accessory.toForm tạo. PurchasePolicies khởi tạo policy; Cart, OrderItem và OrderService gọi qua interface/registry. Các nguồn và test tham chiếu nằm trong bảng cuối.

- **Quy tắc nghiệp vụ và ràng buộc**: validate của cha đã chặn quantity<=0 và sản phẩm ẩn; bước con chỉ kiểm tra đủ tồn. restore cố ý không gọi validate, nên không cần sản phẩm đang active. Phép cộng dùng long trước khi so Integer.MAX_VALUE để tránh tràn khi kiểm tra; lượng tồn cuối vẫn lưu Integer.

- **Design pattern và kỹ thuật OOP**: Strategy cho phụ kiện, kế thừa khung Template Method. Policy dùng hàm domain/toForm để cập nhật thay vì viết SQL trực tiếp, và không cần nhánh theo loại tại OrderService.

- **Bảo mật, đồng thời, thời gian, dữ liệu**: Không có transaction hoặc khóa nội bộ; OrderService và CommerceLocks cung cấp tính nguyên tử/khóa khi trừ hoặc hoàn nhiều dòng. @Version của Product phát hiện ghi đè. Không có Clock hoặc kiểm tra vai trò trong policy.

- **Test liên quan**: CartPurchaseTest.accessoryAggregatesQuantityAndRestoresStock và hiddenProductAndNonPositiveQuantityAreRejected; OrderServiceIntegrationTest.checkoutSnapshotsPriceAndConfirmationDeductsInventory, insufficientStockRollsBackWholeConfirmation, cancellationRestoresExactlyOnceAndPendingCancellationDoesNotRestore. Ca failedSecondRestorationRollsBackFirstRestorationAndOrderState có đặt kho Integer.MAX_VALUE để kiểm tra thất bại hoàn kho và rollback.

- **Quan sát**: restore không tự biết đã hoàn cho đơn nào; gọi lặp trực tiếp có thể cộng kho nhiều lần. Trạng thái đơn mới ngăn hoàn lặp. Đoạn restore cũng không tự từ chối một giá trị tồn âm có sẵn trong dữ liệu; nó giả định tồn đã hợp lệ từ trước, ngoài các điều kiện được kiểm tra rõ trong code.

- **Cách giải thích với giảng viên**: “Policy phụ kiện kiểm tra đủ kho, trừ khi xác nhận và cộng lại khi hủy hợp lệ. Nó chống tràn số khi hoàn. Tính nguyên tử của cả đơn và chống hoàn lặp do giao dịch, khóa và State của đơn phối hợp.”

### src/main/java/com/petcare/domain/purchase/AppointmentPurchasePolicy.java

- **Loại và tầng**: Concrete Strategy final trong domain.purchase, triển khai trực tiếp ProductPurchasePolicy.

- **Mục đích**: Chặn dịch vụ phải đặt lịch khỏi luồng giỏ hàng/đơn mua sản phẩm.

- **Tính năng và trách nhiệm**: Từ chối cả validate, consume và restore bằng cùng một thông báo; hướng người dùng sang nghiệp vụ lịch hẹn.

- **Thành phần chính**: Không có trường hoặc constructor tự viết. `private PurchaseException rejected()` tạo lỗi “Dịch vụ này cần đặt lịch hẹn, không thể thêm vào giỏ.”. `public void validate(Product product,int quantity)`, consume và restore cùng tham số đều throw rejected; không đọc hoặc đổi product/quantity. Các default về số lượng vẫn kế thừa từ interface.

- **Luồng hoạt động**: PurchasePolicies chọn lớp này cho GROOMING/VET. Cart.add gọi validate và nhận lỗi, vì vậy không tạo dòng giỏ hợp lệ. PurchaseAvailability.problem bắt PurchaseException để trả lời giải thích khả năng mua cho giao diện. Dịch vụ được đặt qua luồng Appointment riêng, không đi tiếp consume.

- **Phụ thuộc**: ProductPurchasePolicy, Product, PurchaseException. PurchasePolicies tạo hai instance cho hai loại dịch vụ. CartPurchaseTest kiểm tra qua Cart; ProductView/PurchaseAvailability dùng gián tiếp để trình bày khả năng mua.

- **Quy tắc nghiệp vụ và ràng buộc**: Từ chối không phụ thuộc số lượng hoặc cờ active ở chính ba phương thức này. GROOMING và VET có cùng quy tắc giỏ; MONTHLY dùng policy khác dù cùng kế thừa ServiceItem.

- **Design pattern và kỹ thuật OOP**: Strategy thể hiện hành vi từ chối hợp lệ của một loại. Triển khai trực tiếp interface thay vì TypedPurchasePolicy vì không cần ép kiểu hoặc kiểm tra tồn trước khi từ chối.

- **Bảo mật, đồng thời, thời gian, dữ liệu**: Không đọc/ghi entity hoặc database, không Clock/khóa/giao dịch. Đây là chặn theo nghiệp vụ, không phải phân quyền. Exception thoát ra khỏi giao dịch ngoài có thể khiến rollback theo cơ chế service.

- **Test liên quan**: CartPurchaseTest.appointmentsCannotEnterCart là test tham số hóa với GROOMING/VET, khẳng định PurchaseException có nội dung nhắc lịch hẹn. Không có file test riêng mang tên AppointmentPurchasePolicyTest trong danh mục.

- **Quan sát**: Policy này không đặt lịch, không tìm giờ trống và không tự redirect. Nó chỉ báo không thể dùng giỏ; việc giao diện hiển thị liên kết đặt lịch được giải thích ở nhóm controller/template sau.

- **Cách giải thích với giảng viên**: “Một Strategy có thể từ chối một thao tác không phù hợp. Tắm tỉa và thú y phải chọn lịch nên policy không cho đưa vào giỏ. Phần thực sự tạo lịch thuộc AppointmentService và domain lịch hẹn.”

### src/main/java/com/petcare/domain/purchase/PackagePurchasePolicy.java

- **Loại và tầng**: Concrete Strategy final ở domain.purchase, kế thừa TypedPurchasePolicy<MonthlyCarePackage>.

- **Mục đích**: Cho phép mua gói tháng theo số lượng mà không quản lý tồn kho vật lý, đồng thời kiểm tra dịch vụ áp dụng và phép nhân số lượt.

- **Tính năng và trách nhiệm**: Kiểm tra coverage; chặn tràn tổng lượt khi includedUses dương; validate khi consume; không có thao tác hoàn kho cho gói.

- **Thành phần chính**: Constructor public truyền MonthlyCarePackage.class. `protected void validateQuantity(MonthlyCarePackage product,int quantity)` gọi PackageCoverage.requireValid(getCoveredServices), trả sớm nếu includedUses null hoặc <=0; nếu dương thì Math.multiplyExact(includedUses,quantity), đổi ArithmeticException thành PurchaseException “Số lượt của gói vượt giới hạn cho phép.”. `public void consume(Product product,int quantity)` chỉ gọi validate; `public void restore(Product product,int quantity)` có thân rỗng. Không có trường riêng.

- **Luồng hoạt động**: Cart.add lấy policy, cha kiểm tra lượng dương/active, con kiểm tra coverage và khả năng nhân. Khi tạo OrderItem, SubscriptionBenefits.capture còn kiểm tra tính hợp lệ của quyền lợi được chụp. OrderService.confirm gọi consume nhưng không trừ số hàng. CartPurchaseTest.monthlyPackageCanBePurchasedWithoutPhysicalStock mua 2 gói và gọi consume/restore mà không cần stockQuantity.

- **Phụ thuộc**: TypedPurchasePolicy, MonthlyCarePackage, Product, PackageCoverage, PurchaseException, Math. PurchasePolicies khởi tạo; Cart/OrderItem/OrderService gọi gián tiếp. SubscriptionBenefits là tầng kiểm tra bổ sung đã đọc để phân biệt với giới hạn của policy.

- **Quy tắc nghiệp vụ và ràng buộc**: Quantity dương và sản phẩm active do cha thực thi. PackageCoverage.requireValid đòi có ít nhất một dịch vụ mà AppointmentServices.supports nhận, không đòi mọi dịch vụ hiện có đều còn active. Ví dụ includedUses=4 và quantity=2 được thử nhân 8; nếu tích vượt int thì từ chối. Không có quy tắc durationMonths trong policy. Trả sớm với includedUses null/không dương không đồng nghĩa quyền lợi đó hợp lệ để tạo đơn: SubscriptionBenefits sẽ chặn.

- **Design pattern và kỹ thuật OOP**: Strategy khác biệt với hàng vật lý: consume không giảm stock, restore không cộng stock. Kế thừa khung validate của TypedPurchasePolicy giúp vẫn áp dụng điều kiện chung.

- **Bảo mật, đồng thời, thời gian, dữ liệu**: Policy không cấp Subscription, không tính ngày hết hạn, không dùng Clock. Giao dịch/khóa và bản chụp quyền lợi thuộc OrderService/OrderItem/SubscriptionBenefits. Không có trường trạng thái dùng chung trong policy.

- **Test liên quan**: CartPurchaseTest.monthlyPackageCanBePurchasedWithoutPhysicalStock; PetQuantityTest.mixedCartKeepsAccessoryAndPackageAggregationUpdatesAndTotals; PackageCoverageValidationTest kiểm tra cấu hình dịch vụ đầu vào; ProductLifecycleIntegrationTest.hiddenPackageCannotBeBoughtOrRenewedButGrantedBenefitsRemainUsable kiểm tra gói ẩn không nhận mua/gia hạn mới. Chưa xác nhận được một test riêng nhắm đúng nhánh Math.multiplyExact của policy trong các đoạn test đã tra.

- **Quan sát**: [CẦN XÁC MINH] Ý định của nhánh bỏ qua kiểm tra lượt khi includedUses null/<=0 chưa được giải thích trong file; CartPurchaseTest tạo gói từ form mặc định includedUses=0 và cho vào giỏ, trong khi snapshot quyền lợi khi đặt đơn đòi số lượt dương. Hành vi từng lớp đã rõ; điều cần xác minh là yêu cầu muốn chặn sớm ở giỏ hay chủ ý chặn lúc tạo đơn. restore rỗng không hủy quyền lợi đã cấp; trách nhiệm đó không thuộc policy.

- **Cách giải thích với giảng viên**: “Gói tháng mua theo số lượng nhưng không có kho vật lý để trừ hay hoàn. Policy kiểm tra khả năng bán và tránh tràn tổng lượt; OrderItem còn phải chụp quyền lợi hợp lệ. Việc cấp và sử dụng Subscription là nghiệp vụ ở tầng sau, không nằm trong consume.”

### src/main/java/com/petcare/domain/purchase/PurchaseException.java

- **Loại và tầng**: Ngoại lệ nghiệp vụ ở domain.purchase, kế thừa IllegalArgumentException.

- **Mục đích**: Mang thông điệp từ chối nghiệp vụ mua hàng và các điều kiện đầu vào liên quan qua các tầng.

- **Tính năng và trách nhiệm**: Cho caller ném lỗi có kiểu chung; giữ nguyên thông báo được truyền vào để DTO/handler quyết định cách phản hồi.

- **Thành phần chính**: Không có trường riêng. Constructor public `PurchaseException(String message)` gọi super(message). IllegalArgumentException kế thừa RuntimeException nên đây là unchecked exception; không cần khai báo throws để Java cho phép sử dụng.

- **Luồng hoạt động**: Policy có thể ném lỗi thiếu kho; Cart/Order có thể ném lỗi giỏ hoặc số tiền. PurchaseAvailability.problem bắt và trả getMessage để dựng thông tin khả năng mua. CommerceExceptionHandler.business bắt PurchaseException, đặt flash error rồi chọn redirect theo đường dẫn giỏ/đơn. Trong luồng service transaction, lỗi có thể làm toàn bộ thay đổi rollback.

- **Phụ thuộc**: IllegalArgumentException của Java. Các nguồn dùng tìm bằng rg gồm Cart, Order, OrderItem, PhoneNumber, Subscription, các policy, PackageCoverage/SubscriptionBenefits; CommerceLocks, OrderService, ProductService, SubscriptionService; PurchaseAvailability và các handler/controller. Đây không chỉ là exception được dùng duy nhất ở package purchase; danh sách đầy đủ nằm trong bảng tham chiếu.

- **Quy tắc nghiệp vụ và ràng buộc**: Không mã hóa quy tắc riêng hoặc tự kiểm tra đối số message. Caller chịu trách nhiệm lý do chính xác. Không có mã lỗi hoặc trường productId/quantity trong exception.

- **Design pattern và kỹ thuật OOP**: Kế thừa exception biểu đạt lỗi nghiệp vụ dùng chung. Các policy cùng ném một kiểu để caller xử lý đa hình, không cần bắt từng loại chính sách.

- **Bảo mật, đồng thời, thời gian, dữ liệu**: Không tự khóa/rollback hoặc đọc Clock. Khi dùng trong service @Transactional, cơ chế Spring quyết định rollback. Trong những caller đã đọc, thông báo là nội dung nghiệp vụ tiếng Việt, không phải SQL thô; không được hiểu rằng constructor tự lọc bí mật trong mọi chuỗi bất kỳ.

- **Test liên quan**: CartPurchaseTest khẳng định nhiều trường hợp từ chối; PetQuantityTest kiểm tra thông điệp cá thể; OrderServiceIntegrationTest kiểm tra lỗi và rollback khi thiếu kho/hoàn kho; ProductLifecycleIntegrationTest kiểm tra sản phẩm ẩn; PackageCoverageValidationTest kiểm tra tầng cấu hình dùng AppointmentException riêng, cần phân biệt hai loại lỗi.

- **Quan sát**: Vì kế thừa IllegalArgumentException, nơi bắt lớp cha cũng có thể nhận PurchaseException. Phản hồi HTTP/redirect do từng handler quyết định; bản thân exception không chứa status code. Không nên kết luận mọi PurchaseException đều trả cùng một trang.

- **Cách giải thích với giảng viên**: “PurchaseException giúp các quy tắc mua báo lỗi thống nhất bằng một kiểu nghiệp vụ. DTO có thể chuyển nó thành lời giải thích, handler có thể chuyển thành flash message. Nó không tự sửa dữ liệu hoặc quyết định giao dịch, mà giao phần đó cho service và Spring.”


## Phụ lục tra ngược phụ thuộc và test

Đã dùng `rg -l --glob '*.java'` với ranh giới từ cho từng tên lớp/enum trong `src/main/java` và `src/test/java`; sau đó đối chiếu các caller quan trọng đã nêu ở từng mục. Bảng này là toàn bộ file có tên ký hiệu được tìm thấy trong phạm vi Java, bỏ chính file khai báo. Nó có thể chứa import, khai báo kiểu, JPQL, comment hoặc tên trong chuỗi kiểm tra kiến trúc; **không đồng nhất mọi kết quả với lời gọi phương thức**. Caller dùng `var`, getter, interface hoặc map có thể không chứa tên lớp con; các đường đi gián tiếp đã giải thích ở từng file. Tên test trong bảng là dấu vết tham chiếu, không tự chứng minh toàn bộ hành vi được bao phủ.

| Ký hiệu | File ứng dụng chứa tham chiếu | File test chứa tham chiếu |
| --- | --- | --- |
| `Accessory` | `src/main/java/com/petcare/config/OrderDemoSeeder.java`<br>`src/main/java/com/petcare/domain/factory/ProductFactory.java`<br>`src/main/java/com/petcare/domain/purchase/AccessoryPurchasePolicy.java`<br>`src/main/java/com/petcare/repository/ProductRepository.java` | `src/test/java/com/petcare/CartPurchaseTest.java`<br>`src/test/java/com/petcare/CommerceWebTest.java`<br>`src/test/java/com/petcare/DomainDependencyTest.java`<br>`src/test/java/com/petcare/OrderServiceIntegrationTest.java`<br>`src/test/java/com/petcare/ProductFactoryTest.java`<br>`src/test/java/com/petcare/ProductLifecycleIntegrationTest.java` |
| `GroomingService` | `src/main/java/com/petcare/domain/appointment/AppointmentServices.java`<br>`src/main/java/com/petcare/domain/factory/ProductFactory.java`<br>`src/main/java/com/petcare/repository/AppointmentServiceRepository.java`<br>`src/main/java/com/petcare/repository/ProductRepository.java` | `src/test/java/com/petcare/DomainDependencyTest.java`<br>`src/test/java/com/petcare/MoneyWebTest.java`<br>`src/test/java/com/petcare/ProductFactoryTest.java` |
| `MonthlyCarePackage` | `src/main/java/com/petcare/domain/OrderItem.java`<br>`src/main/java/com/petcare/domain/Product.java`<br>`src/main/java/com/petcare/domain/Subscription.java`<br>`src/main/java/com/petcare/domain/factory/ProductFactory.java`<br>`src/main/java/com/petcare/domain/purchase/PackagePurchasePolicy.java`<br>`src/main/java/com/petcare/domain/subscription/SubscriptionBenefits.java`<br>`src/main/java/com/petcare/repository/ProductRepository.java`<br>`src/main/java/com/petcare/service/ProductDeletionPolicy.java` | `src/test/java/com/petcare/DomainDependencyTest.java`<br>`src/test/java/com/petcare/MoneyWebTest.java`<br>`src/test/java/com/petcare/ProductFactoryTest.java`<br>`src/test/java/com/petcare/ProductLifecycleIntegrationTest.java`<br>`src/test/java/com/petcare/SubscriptionIntegrationTest.java`<br>`src/test/java/com/petcare/SubscriptionStateTest.java` |
| `Pet` | `src/main/java/com/petcare/config/MatchingDemoSeeder.java`<br>`src/main/java/com/petcare/controller/CartController.java`<br>`src/main/java/com/petcare/domain/Cart.java`<br>`src/main/java/com/petcare/domain/CartItem.java`<br>`src/main/java/com/petcare/domain/Order.java`<br>`src/main/java/com/petcare/domain/OrderItem.java`<br>`src/main/java/com/petcare/domain/OwnedPet.java`<br>`src/main/java/com/petcare/domain/PetProfile.java`<br>`src/main/java/com/petcare/domain/factory/ProductFactory.java`<br>`src/main/java/com/petcare/domain/purchase/PetPurchasePolicy.java`<br>`src/main/java/com/petcare/dto/MatchResult.java`<br>`src/main/java/com/petcare/dto/QuantityForm.java`<br>`src/main/java/com/petcare/repository/MatchingPetRepository.java`<br>`src/main/java/com/petcare/repository/ProductRepository.java`<br>`src/main/java/com/petcare/service/CartService.java`<br>`src/main/java/com/petcare/service/ProductDeletionPolicy.java`<br>`src/main/java/com/petcare/service/matching/AbstractScoreStrategy.java`<br>`src/main/java/com/petcare/service/matching/MatchingStrategy.java` | `src/test/java/com/petcare/CartPurchaseTest.java`<br>`src/test/java/com/petcare/CommerceWebTest.java`<br>`src/test/java/com/petcare/DomainDependencyTest.java`<br>`src/test/java/com/petcare/MatchingDemoTest.java`<br>`src/test/java/com/petcare/MatchingStrategyTest.java`<br>`src/test/java/com/petcare/MatchingWebTest.java`<br>`src/test/java/com/petcare/OrderServiceIntegrationTest.java`<br>`src/test/java/com/petcare/PetHealthDomainTest.java`<br>`src/test/java/com/petcare/ProductFactoryTest.java`<br>`src/test/java/com/petcare/ProductLifecycleIntegrationTest.java`<br>`src/test/java/com/petcare/domain/PetQuantityTest.java` |
| `PetProfile` | `src/main/java/com/petcare/domain/Pet.java`<br>`src/main/java/com/petcare/service/ProductDeletionPolicy.java`<br>`src/main/java/com/petcare/service/matching/MatchCriterion.java` | `src/test/java/com/petcare/DomainDependencyTest.java`<br>`src/test/java/com/petcare/ProductLifecycleIntegrationTest.java` |
| `PetStatus` | `src/main/java/com/petcare/controller/ProductController.java`<br>`src/main/java/com/petcare/domain/Pet.java`<br>`src/main/java/com/petcare/domain/purchase/PetPurchasePolicy.java`<br>`src/main/java/com/petcare/dto/ProductForm.java`<br>`src/main/java/com/petcare/repository/MatchingPetRepository.java`<br>`src/main/java/com/petcare/service/matching/AbstractScoreStrategy.java` | `src/test/java/com/petcare/CartPurchaseTest.java`<br>`src/test/java/com/petcare/CommerceWebTest.java`<br>`src/test/java/com/petcare/MatchingDemoTest.java`<br>`src/test/java/com/petcare/MatchingStrategyTest.java`<br>`src/test/java/com/petcare/MatchingWebTest.java`<br>`src/test/java/com/petcare/OrderServiceIntegrationTest.java`<br>`src/test/java/com/petcare/ProductFlowTest.java`<br>`src/test/java/com/petcare/ProductLifecycleIntegrationTest.java` |
| `Product` | `src/main/java/com/petcare/config/SubscriptionDemoSeeder.java`<br>`src/main/java/com/petcare/domain/Accessory.java`<br>`src/main/java/com/petcare/domain/Cart.java`<br>`src/main/java/com/petcare/domain/CartItem.java`<br>`src/main/java/com/petcare/domain/OrderItem.java`<br>`src/main/java/com/petcare/domain/Pet.java`<br>`src/main/java/com/petcare/domain/ServiceItem.java`<br>`src/main/java/com/petcare/domain/appointment/AppointmentServices.java`<br>`src/main/java/com/petcare/domain/factory/ProductFactory.java`<br>`src/main/java/com/petcare/domain/purchase/AccessoryPurchasePolicy.java`<br>`src/main/java/com/petcare/domain/purchase/AppointmentPurchasePolicy.java`<br>`src/main/java/com/petcare/domain/purchase/PackagePurchasePolicy.java`<br>`src/main/java/com/petcare/domain/purchase/PetPurchasePolicy.java`<br>`src/main/java/com/petcare/domain/purchase/ProductPurchasePolicy.java`<br>`src/main/java/com/petcare/domain/purchase/PurchasePolicies.java`<br>`src/main/java/com/petcare/domain/purchase/TypedPurchasePolicy.java`<br>`src/main/java/com/petcare/dto/ProductView.java`<br>`src/main/java/com/petcare/dto/PurchaseAvailability.java`<br>`src/main/java/com/petcare/event/ProductTimestampListener.java`<br>`src/main/java/com/petcare/repository/ProductRepository.java`<br>`src/main/java/com/petcare/service/AppointmentService.java`<br>`src/main/java/com/petcare/service/CartService.java`<br>`src/main/java/com/petcare/service/CommerceLocks.java`<br>`src/main/java/com/petcare/service/ProductDeletionPolicy.java`<br>`src/main/java/com/petcare/service/ProductService.java`<br>`src/main/java/com/petcare/service/SubscriptionService.java` | `src/test/java/com/petcare/CartPurchaseTest.java`<br>`src/test/java/com/petcare/DashboardIntegrationTest.java`<br>`src/test/java/com/petcare/DomainDependencyTest.java`<br>`src/test/java/com/petcare/MoneyWebTest.java`<br>`src/test/java/com/petcare/OrderSummaryRepositoryTest.java`<br>`src/test/java/com/petcare/ProductDemoTest.java`<br>`src/test/java/com/petcare/ProductFlowTest.java`<br>`src/test/java/com/petcare/ProductLifecycleIntegrationTest.java`<br>`src/test/java/com/petcare/ProductLifecycleWebTest.java`<br>`src/test/java/com/petcare/ProductServiceTest.java`<br>`src/test/java/com/petcare/SubscriptionIntegrationTest.java`<br>`src/test/java/com/petcare/domain/PetQuantityTest.java` |
| `ProductDeletionException` | `src/main/java/com/petcare/controller/GlobalExceptionHandler.java`<br>`src/main/java/com/petcare/service/ProductDeletionPolicy.java`<br>`src/main/java/com/petcare/service/ProductService.java` | `src/test/java/com/petcare/ProductLifecycleIntegrationTest.java` |
| `ProductType` | `src/main/java/com/petcare/config/ProductDemoSeeder.java`<br>`src/main/java/com/petcare/config/ProductLifecycleDemoSeeder.java`<br>`src/main/java/com/petcare/controller/ProductController.java`<br>`src/main/java/com/petcare/domain/Accessory.java`<br>`src/main/java/com/petcare/domain/GroomingService.java`<br>`src/main/java/com/petcare/domain/MonthlyCarePackage.java`<br>`src/main/java/com/petcare/domain/Pet.java`<br>`src/main/java/com/petcare/domain/Product.java`<br>`src/main/java/com/petcare/domain/VetService.java`<br>`src/main/java/com/petcare/domain/appointment/AppointmentServices.java`<br>`src/main/java/com/petcare/domain/factory/ProductFactory.java`<br>`src/main/java/com/petcare/domain/purchase/PurchasePolicies.java`<br>`src/main/java/com/petcare/dto/ProductForm.java` | `src/test/java/com/petcare/AccountWebTest.java`<br>`src/test/java/com/petcare/AppointmentStateTest.java`<br>`src/test/java/com/petcare/AppointmentWebTest.java`<br>`src/test/java/com/petcare/CartPurchaseTest.java`<br>`src/test/java/com/petcare/CheckoutPhoneTest.java`<br>`src/test/java/com/petcare/CommerceWebTest.java`<br>`src/test/java/com/petcare/DashboardIntegrationTest.java`<br>`src/test/java/com/petcare/GroomingDetailsViewTest.java`<br>`src/test/java/com/petcare/LoyaltyIntegrationTest.java`<br>`src/test/java/com/petcare/LoyaltyReviewIntegrationTest.java`<br>`src/test/java/com/petcare/MenuNavigationTest.java`<br>`src/test/java/com/petcare/MoneyWebTest.java`<br>`src/test/java/com/petcare/OrderPhoneSchemaTest.java`<br>`src/test/java/com/petcare/OrderServiceIntegrationTest.java`<br>`src/test/java/com/petcare/OrderStateTest.java`<br>`src/test/java/com/petcare/OrderSummaryRepositoryTest.java`<br>`src/test/java/com/petcare/PackageCoverageValidationTest.java`<br>`src/test/java/com/petcare/PetHealthDomainTest.java`<br>`src/test/java/com/petcare/ProductDemoTest.java`<br>`src/test/java/com/petcare/ProductFactoryTest.java`<br>`src/test/java/com/petcare/ProductFlowTest.java`<br>`src/test/java/com/petcare/ProductLifecycleIntegrationTest.java`<br>`src/test/java/com/petcare/ProductLifecycleWebTest.java`<br>`src/test/java/com/petcare/ProductNavigationTest.java`<br>`src/test/java/com/petcare/ProductServiceTest.java`<br>`src/test/java/com/petcare/SubscriptionIntegrationTest.java`<br>`src/test/java/com/petcare/SubscriptionStateTest.java`<br>`src/test/java/com/petcare/domain/PetQuantityTest.java` |
| `ProductVersionConflictException` | `src/main/java/com/petcare/controller/GlobalExceptionHandler.java`<br>`src/main/java/com/petcare/controller/ProductController.java`<br>`src/main/java/com/petcare/domain/PetProfile.java`<br>`src/main/java/com/petcare/service/ProductService.java` | `src/test/java/com/petcare/MatchingStrategyTest.java`<br>`src/test/java/com/petcare/MatchingWebTest.java`<br>`src/test/java/com/petcare/OrderServiceIntegrationTest.java`<br>`src/test/java/com/petcare/ProductLifecycleIntegrationTest.java` |
| `ProductVisibility` | `src/main/java/com/petcare/controller/ProductController.java`<br>`src/main/java/com/petcare/service/ProductService.java` | `src/test/java/com/petcare/ProductLifecycleWebTest.java` |
| `ServiceItem` | `src/main/java/com/petcare/domain/Appointment.java`<br>`src/main/java/com/petcare/domain/GroomingService.java`<br>`src/main/java/com/petcare/domain/MonthlyCarePackage.java`<br>`src/main/java/com/petcare/domain/OrderItem.java`<br>`src/main/java/com/petcare/domain/Product.java`<br>`src/main/java/com/petcare/domain/Subscription.java`<br>`src/main/java/com/petcare/domain/VetService.java`<br>`src/main/java/com/petcare/domain/appointment/AppointmentServices.java`<br>`src/main/java/com/petcare/domain/subscription/PackageCoverage.java`<br>`src/main/java/com/petcare/domain/subscription/SubscriptionBenefits.java`<br>`src/main/java/com/petcare/dto/AppointmentServiceView.java`<br>`src/main/java/com/petcare/repository/AppointmentServiceRepository.java`<br>`src/main/java/com/petcare/service/AppointmentService.java`<br>`src/main/java/com/petcare/service/SubscriptionService.java` | `src/test/java/com/petcare/AppointmentStateTest.java`<br>`src/test/java/com/petcare/CartPurchaseTest.java`<br>`src/test/java/com/petcare/CommerceWebTest.java`<br>`src/test/java/com/petcare/DashboardIntegrationTest.java`<br>`src/test/java/com/petcare/DomainDependencyTest.java`<br>`src/test/java/com/petcare/MoneyWebTest.java`<br>`src/test/java/com/petcare/ProductLifecycleIntegrationTest.java`<br>`src/test/java/com/petcare/SubscriptionIntegrationTest.java`<br>`src/test/java/com/petcare/SubscriptionStateTest.java`<br>`src/test/java/com/petcare/domain/PetQuantityTest.java` |
| `Species` | `src/main/java/com/petcare/config/AppointmentDemoSeeder.java`<br>`src/main/java/com/petcare/config/MatchingDemoSeeder.java`<br>`src/main/java/com/petcare/config/PetHealthDemoSeeder.java`<br>`src/main/java/com/petcare/config/ProductLifecycleDemoSeeder.java`<br>`src/main/java/com/petcare/controller/AppointmentController.java`<br>`src/main/java/com/petcare/controller/OwnedPetController.java`<br>`src/main/java/com/petcare/controller/ProductController.java`<br>`src/main/java/com/petcare/domain/Appointment.java`<br>`src/main/java/com/petcare/domain/OwnedPet.java`<br>`src/main/java/com/petcare/domain/Pet.java`<br>`src/main/java/com/petcare/domain/vaccination/VaccinationScheduleTemplate.java`<br>`src/main/java/com/petcare/dto/AppointmentForm.java`<br>`src/main/java/com/petcare/dto/OwnedPetForm.java`<br>`src/main/java/com/petcare/dto/OwnedPetView.java`<br>`src/main/java/com/petcare/dto/ProductForm.java`<br>`src/main/java/com/petcare/repository/OwnedPetRepository.java` | `src/test/java/com/petcare/AppointmentStateTest.java`<br>`src/test/java/com/petcare/AppointmentWebTest.java`<br>`src/test/java/com/petcare/CartPurchaseTest.java`<br>`src/test/java/com/petcare/DashboardIntegrationTest.java`<br>`src/test/java/com/petcare/LoyaltyIntegrationTest.java`<br>`src/test/java/com/petcare/LoyaltyReviewIntegrationTest.java`<br>`src/test/java/com/petcare/MatchingDemoTest.java`<br>`src/test/java/com/petcare/OrderServiceIntegrationTest.java`<br>`src/test/java/com/petcare/PetHealthDomainTest.java`<br>`src/test/java/com/petcare/PetHealthPersistenceTest.java`<br>`src/test/java/com/petcare/PetHealthWebTest.java`<br>`src/test/java/com/petcare/ProductFlowTest.java`<br>`src/test/java/com/petcare/ProductLifecycleIntegrationTest.java`<br>`src/test/java/com/petcare/SubscriptionIntegrationTest.java`<br>`src/test/java/com/petcare/UnicodePersistenceTest.java`<br>`src/test/java/com/petcare/VaccinationScheduleTemplateTest.java`<br>`src/test/java/com/petcare/VaccinationStateTest.java`<br>`src/test/java/com/petcare/domain/PetQuantityTest.java` |
| `VetService` | `src/main/java/com/petcare/domain/appointment/AppointmentServices.java`<br>`src/main/java/com/petcare/domain/factory/ProductFactory.java`<br>`src/main/java/com/petcare/repository/AppointmentServiceRepository.java`<br>`src/main/java/com/petcare/repository/ProductRepository.java` | `src/test/java/com/petcare/DomainDependencyTest.java`<br>`src/test/java/com/petcare/ProductFactoryTest.java` |
| `ProductFactory` | `src/main/java/com/petcare/config/ProductDemoSeeder.java`<br>`src/main/java/com/petcare/config/ProductLifecycleDemoSeeder.java`<br>`src/main/java/com/petcare/service/ProductService.java` | `src/test/java/com/petcare/AccountWebTest.java`<br>`src/test/java/com/petcare/AppointmentStateTest.java`<br>`src/test/java/com/petcare/AppointmentWebTest.java`<br>`src/test/java/com/petcare/CartPurchaseTest.java`<br>`src/test/java/com/petcare/CheckoutPhoneTest.java`<br>`src/test/java/com/petcare/CommerceWebTest.java`<br>`src/test/java/com/petcare/DashboardIntegrationTest.java`<br>`src/test/java/com/petcare/DomainDependencyTest.java`<br>`src/test/java/com/petcare/GroomingDetailsViewTest.java`<br>`src/test/java/com/petcare/LoyaltyIntegrationTest.java`<br>`src/test/java/com/petcare/LoyaltyReviewIntegrationTest.java`<br>`src/test/java/com/petcare/MenuNavigationTest.java`<br>`src/test/java/com/petcare/MoneyWebTest.java`<br>`src/test/java/com/petcare/OrderPhoneSchemaTest.java`<br>`src/test/java/com/petcare/OrderServiceIntegrationTest.java`<br>`src/test/java/com/petcare/OrderStateTest.java`<br>`src/test/java/com/petcare/OrderSummaryRepositoryTest.java`<br>`src/test/java/com/petcare/PackageCoverageValidationTest.java`<br>`src/test/java/com/petcare/PetHealthDomainTest.java`<br>`src/test/java/com/petcare/ProductFactoryTest.java`<br>`src/test/java/com/petcare/ProductFlowTest.java`<br>`src/test/java/com/petcare/ProductLifecycleIntegrationTest.java`<br>`src/test/java/com/petcare/ProductLifecycleWebTest.java`<br>`src/test/java/com/petcare/ProductNavigationTest.java`<br>`src/test/java/com/petcare/ProductServiceTest.java`<br>`src/test/java/com/petcare/SubscriptionIntegrationTest.java`<br>`src/test/java/com/petcare/SubscriptionStateTest.java`<br>`src/test/java/com/petcare/domain/PetQuantityTest.java` |
| `AccessoryPurchasePolicy` | `src/main/java/com/petcare/domain/purchase/PurchasePolicies.java` | Không tìm thấy tên ký hiệu trực tiếp; xem các đường đi gián tiếp trong mục của file. |
| `AppointmentPurchasePolicy` | `src/main/java/com/petcare/domain/purchase/PurchasePolicies.java` | Không tìm thấy tên ký hiệu trực tiếp; xem các đường đi gián tiếp trong mục của file. |
| `PackagePurchasePolicy` | `src/main/java/com/petcare/domain/purchase/PurchasePolicies.java` | Không tìm thấy tên ký hiệu trực tiếp; xem các đường đi gián tiếp trong mục của file. |
| `PetPurchasePolicy` | `src/main/java/com/petcare/domain/purchase/PurchasePolicies.java` | `src/test/java/com/petcare/domain/PetQuantityTest.java` |
| `ProductPurchasePolicy` | `src/main/java/com/petcare/domain/purchase/AppointmentPurchasePolicy.java`<br>`src/main/java/com/petcare/domain/purchase/PurchasePolicies.java`<br>`src/main/java/com/petcare/domain/purchase/TypedPurchasePolicy.java` | Không tìm thấy tên ký hiệu trực tiếp; xem các đường đi gián tiếp trong mục của file. |
| `PurchaseException` | `src/main/java/com/petcare/controller/AppointmentExceptionHandler.java`<br>`src/main/java/com/petcare/controller/CartController.java`<br>`src/main/java/com/petcare/controller/CommerceExceptionHandler.java`<br>`src/main/java/com/petcare/controller/PetHealthExceptionHandler.java`<br>`src/main/java/com/petcare/controller/SubscriptionController.java`<br>`src/main/java/com/petcare/domain/Cart.java`<br>`src/main/java/com/petcare/domain/Order.java`<br>`src/main/java/com/petcare/domain/OrderItem.java`<br>`src/main/java/com/petcare/domain/PhoneNumber.java`<br>`src/main/java/com/petcare/domain/Subscription.java`<br>`src/main/java/com/petcare/domain/purchase/AccessoryPurchasePolicy.java`<br>`src/main/java/com/petcare/domain/purchase/AppointmentPurchasePolicy.java`<br>`src/main/java/com/petcare/domain/purchase/PackagePurchasePolicy.java`<br>`src/main/java/com/petcare/domain/purchase/PetPurchasePolicy.java`<br>`src/main/java/com/petcare/domain/purchase/TypedPurchasePolicy.java`<br>`src/main/java/com/petcare/domain/subscription/PackageCoverage.java`<br>`src/main/java/com/petcare/domain/subscription/SubscriptionBenefits.java`<br>`src/main/java/com/petcare/dto/PurchaseAvailability.java`<br>`src/main/java/com/petcare/service/CommerceLocks.java`<br>`src/main/java/com/petcare/service/OrderService.java`<br>`src/main/java/com/petcare/service/ProductService.java`<br>`src/main/java/com/petcare/service/SubscriptionService.java` | `src/test/java/com/petcare/CartPurchaseTest.java`<br>`src/test/java/com/petcare/CheckoutPhoneTest.java`<br>`src/test/java/com/petcare/OrderServiceIntegrationTest.java`<br>`src/test/java/com/petcare/ProductLifecycleIntegrationTest.java`<br>`src/test/java/com/petcare/SubscriptionIntegrationTest.java`<br>`src/test/java/com/petcare/domain/PetQuantityTest.java` |
| `PurchasePolicies` | `src/main/java/com/petcare/config/OrderDemoSeeder.java`<br>`src/main/java/com/petcare/domain/Cart.java`<br>`src/main/java/com/petcare/domain/CartItem.java`<br>`src/main/java/com/petcare/domain/OrderItem.java`<br>`src/main/java/com/petcare/dto/CartView.java`<br>`src/main/java/com/petcare/dto/OrderView.java`<br>`src/main/java/com/petcare/dto/ProductView.java`<br>`src/main/java/com/petcare/dto/PurchaseAvailability.java`<br>`src/main/java/com/petcare/service/CartService.java`<br>`src/main/java/com/petcare/service/OrderService.java` | `src/test/java/com/petcare/CartPurchaseTest.java` |
| `TypedPurchasePolicy` | `src/main/java/com/petcare/domain/purchase/AccessoryPurchasePolicy.java`<br>`src/main/java/com/petcare/domain/purchase/PackagePurchasePolicy.java`<br>`src/main/java/com/petcare/domain/purchase/PetPurchasePolicy.java` | Không tìm thấy tên ký hiệu trực tiếp; xem các đường đi gián tiếp trong mục của file. |

## Quan sát chung và điểm tiếp tục

- **Đáng chú ý — ranh giới bảo vệ dữ liệu**: `Accessory.updateCatalog` giữ stockQuantity và `Pet.updateCatalog` giữ status. Caller phải dùng đúng service/transaction; gọi `update` trực tiếp vẫn có thể đổi các trường nghiệp vụ. Policy không tự bảo đảm khóa hoặc chống gọi lặp.
- **Đáng chú ý — giới hạn validation của gói**: `[CẦN XÁC MINH]` nhánh includedUses null/<=0 ở PackagePurchasePolicy cho qua bước kiểm tra số lượt trong giỏ; SubscriptionBenefits chặn quyền lợi không hợp lệ khi chụp đơn. Cần đối chiếu yêu cầu nghiệp vụ về thời điểm báo lỗi, không suy thành lỗi mua gói đã được chứng minh.
- **Cần kiểm chứng môi trường**: `[CẦN XÁC MINH]` kiểu cột chuỗi trên SQL Server thực tế. `application.properties` bật `spring.jpa.properties.hibernate.use_nationalized_character_data`; `UnicodePersistenceTest.sqlServerStringColumnsUseNationalizedTypesAndKeepLengths` kiểm tra metadata SQLServerDialect, không kết nối SQL Server thật. Việc đọc test không xác nhận schema đã tồn tại hoặc dữ liệu seed trên database thực tế còn nguyên dấu.
- **Thiết kế/khả năng bảo trì**: ProductFactory có package riêng và test, nhưng chưa có Javadoc giải thích pattern như quy ước. Domain có các phụ thuộc DTO cũ được DomainDependencyTest liệt kê rõ; TypedPurchasePolicy còn biết Hibernate. Không gọi kiến trúc này là domain hoàn toàn độc lập framework.
- **Điểm dễ nhầm khi thuyết trình**: getCategory của Accessory trả ACCESSORY, khác trường category; PetStatus là enum chứ không phải State; MonthlyCarePackage là sản phẩm mẫu, Subscription mới là quyền lợi đã cấp; PetProfile phục vụ quiz, không phải hồ sơ khám/tiêm.
- **Giới hạn kiểm tra**: không chạy test, ứng dụng, build hoặc generator; không khẳng định test xanh. Tài liệu mới không chứa mật khẩu/giá trị môi trường thật. Chưa viết tài liệu tổng hợp và COVERAGE cuối vì toàn bộ repo chưa được giải thích.
- **Điểm tiếp tục**: 24/457 file đã giải thích, còn 433. Nhóm tiếp theo trong thứ tự domain là `01-domain-02-gio-hang-don-hang.md` với 15 file (Cart, CartItem, Order, OrderItem và package domain/order); các checkbox tương ứng còn để trống. Những file đã đọc để tham chiếu nhưng chưa có đủ 12 mục vẫn chưa được tick.

## Kiểm chứng SQL Server thủ công khi người dùng cần

Các bước này chỉ là hướng dẫn trên database dev/demo do người dùng quản lý; chưa được thực hiện trong lượt viết tài liệu. Không suy ra kết quả kiểm tra SQL Server thật từ test metadata hoặc từ việc bật một thuộc tính Hibernate.

1. Chuẩn bị DB_URL, DB_USERNAME, DB_PASSWORD trong môi trường của máy chạy; không chép giá trị vào tài liệu hoặc mã nguồn.
2. Lệnh chạy profile demo được đọc từ README.md:

```powershell
mvn spring-boot:run '-Dspring-boot.run.profiles=demo'
```

3. Trong công cụ SQL Server của bạn, kiểm tra kiểu cột chuỗi ở các bảng của nhóm bằng truy vấn chỉ đọc dưới đây:

```sql
SELECT TABLE_SCHEMA, TABLE_NAME, COLUMN_NAME, DATA_TYPE, CHARACTER_MAXIMUM_LENGTH
FROM INFORMATION_SCHEMA.COLUMNS
WHERE TABLE_NAME IN ('products', 'pet_products', 'pet_profiles',
  'accessory_products', 'service_items', 'groomingservice_products',
  'vetservice_products', 'monthlycarepackage_products')
  AND DATA_TYPE IN ('varchar', 'char', 'text', 'nvarchar', 'nchar', 'ntext')
ORDER BY TABLE_SCHEMA, TABLE_NAME, ORDINAL_POSITION;
```

4. Đối chiếu các cột chuỗi với yêu cầu nvarchar; đọc lại tên/mô tả tiếng Việt đã lưu và so với giá trị nhập/seed để phát hiện mất dấu. Nếu schema hiện có khác mapping, ghi nhận kết quả, không tự sửa hay chuyển kiểu trong nhiệm vụ tài liệu này.

Việc xác nhận tính đúng của schema/seed trên SQL Server vẫn để trạng thái [CẦN XÁC MINH]. Các kiểm tra transaction/concurrency trong test được mô tả từ source, chưa chạy trên H2 hay SQL Server ở lượt này.



