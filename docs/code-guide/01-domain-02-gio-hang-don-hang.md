# 01 — Domain: giỏ hàng và trạng thái đơn hàng

Nhóm này giải thích 15 file: Cart, CartItem, Order, OrderItem và 11 file trong domain/order. Đọc tiếp sau [nhóm sản phẩm và policy](01-domain-01-san-pham-factory-purchase.md); tiến độ toàn bộ nằm ở [INDEX.md](INDEX.md). Các file service, DTO, repository, event, controller và test được tra cứu để xác nhận luồng gọi, chưa được tick như đã có phần giải thích riêng.

Tài liệu dựa trên việc đọc toàn bộ 15 file nguồn và đối chiếu caller/test. Không chạy ứng dụng, Maven, test, seed hoặc công cụ tạo tài liệu của repo. Những ca test được nêu là nội dung kiểm tra có trong mã nguồn, không phải kết quả chạy mới.

## Thuật ngữ dùng trong nhóm

| Thuật ngữ | Giải thích trong ngữ cảnh mã nguồn |
| --- | --- |
| Entity / JPA / Hibernate | Entity là đối tượng ánh xạ tới bảng; annotation JPA mô tả quan hệ/cột, Hibernate thực hiện lưu và tải. `@Entity` không tự biến mọi lời gọi Java thành giao dịch. |
| Repository, service, controller, DTO | Repository truy cập dữ liệu; service điều phối nghiệp vụ; controller nhận request và chọn trang; DTO mang dữ liệu ra/vào các tầng. |
| Bean, dependency injection | Bean là đối tượng Spring quản lý; dependency injection là đưa các đối tượng cộng tác vào constructor/trường. Các State của đơn được Factory tạo bằng new, không phải bean Spring riêng. |
| Aggregate và composition | Đối tượng chủ quản tập con qua các thao tác có kiểm soát; Cart quản lý CartItem, Order quản lý OrderItem. Không đồng nghĩa toàn bộ graph đều là bản sao bất biến. |
| LAZY, proxy, persistence context | LAZY cho phép tải quan hệ muộn; proxy có thể đại diện entity chưa tải; persistence context là tập entity Hibernate đang quản lý. Đọc quan hệ cần ngữ cảnh phù hợp. |
| Cascade, orphanRemoval, unique | Cascade truyền thao tác persistence tới con; orphanRemoval xóa dòng con bị bỏ khỏi quan hệ; unique là ràng buộc không trùng ở database. |
| `@Transactional`, rollback, flush | Giao dịch gom các thay đổi; rollback hoàn tác ghi database khi lỗi; flush đồng bộ thay đổi xuống database nhưng chưa đồng nghĩa commit. |
| `@Version`, khóa lạc quan/bi quan | Version giúp phát hiện bản ghi cũ; khóa bi quan PESSIMISTIC_WRITE yêu cầu các giao dịch tranh chấp đợi nhau. Service dùng CommerceLocks, không chỉ dựa vào annotation trên entity. |
| State và Context | State chứa hành vi theo từng trạng thái; Context ở đây là Order, giữ mã trạng thái rồi gọi đối tượng State tương ứng. |
| Enum trạng thái / hành động | OrderStatus là mã được lưu; OrderAction là thao tác người dùng có thể yêu cầu. Enum và lớp State không phải cùng một thứ. |
| Strategy | Các purchase policy là quy tắc mua thay thế được theo loại Product; Cart và OrderItem gọi chúng thay vì tự phân nhánh theo từng loại. |
| Snapshot, bất biến, idempotent | Snapshot là dữ liệu chốt tại một thời điểm; bất biến là điều kiện phải giữ đúng; idempotent là gọi lặp không nhân đôi tác dụng. State từ chối lần gọi sai/lặp, không mặc nhiên trả thành công cho request lặp. |
| Observer / event | Service phát sự kiện hoàn thành đơn, listener nhận để cộng điểm/cấp gói. Order.complete tự nó không phát event. |
| Clock | Nguồn thời gian được inject. OrderTimestampListener dùng Clock rồi truyền thời điểm vào entity, giúp thay được thời gian trong test. |
| MockMvc, unit/integration test | MockMvc mô phỏng request qua Spring MVC; unit test kiểm tra đối tượng nhỏ; integration test phối hợp nhiều tầng và database test. |
| BigDecimal, precision, scale | Kiểu số thập phân dùng cho tiền; precision là tổng chữ số, scale là số chữ số phần lẻ. Chuẩn hóa số để lưu không phải định dạng tiền hiển thị. |

## Bản đồ trạng thái đã đối chiếu với code

| Mã lưu | Lớp State | Nhãn | Thao tác hợp lệ → đích | `Order.cancel()` báo hoàn kho |
| --- | --- | --- | --- | --- |
| PENDING | PendingState | Chờ xác nhận | CONFIRM → CONFIRMED; CANCEL → CANCELLED | false |
| CONFIRMED | ConfirmedState | Đã xác nhận | SHIP → SHIPPING; CANCEL → CANCELLED | true |
| SHIPPING | ShippingState | Đang giao | COMPLETE → COMPLETED | Không thể hủy: ném lỗi |
| COMPLETED | CompletedState | Hoàn thành | Không có | Không thể hủy: ném lỗi |
| CANCELLED | CancelledState | Đã hủy | Không có | Không thể hủy lại: ném lỗi |

```mermaid
stateDiagram-v2
    [*] --> PENDING
    PENDING --> CONFIRMED: confirm
    PENDING --> CANCELLED: cancel
    CONFIRMED --> SHIPPING: ship
    CONFIRMED --> CANCELLED: cancel
    SHIPPING --> COMPLETED: complete
    COMPLETED --> [*]
    CANCELLED --> [*]
```

`OrderStateTest.verifiesEveryTransitionAndRejectsInvalidActions` tạo 5 × 4 = 20 cặp trạng thái/thao tác: 5 cặp hợp lệ, 15 cặp phải lỗi và không đổi trạng thái. Hai cạnh tới [*] trong sơ đồ chỉ biểu thị trạng thái kết thúc, không phải phương thức hoặc giá trị enum bổ sung.

Mọi tên bảng/cột tường minh dưới đây lấy từ annotation. Nếu source không ghi tên cột, tài liệu phân biệt tên thuộc tính Java với tên cột do quy ước ánh xạ tạo ra. Getter Lombok sinh cho trường có kiểu trả về tương ứng; getter viết tay được giải thích riêng. Những số thập phân trong ví dụ là dữ liệu tính toán từ test; giao diện vẫn dùng MoneyFormatter.

### src/main/java/com/petcare/domain/Cart.java

- **Loại và tầng**: Entity domain ánh xạ bảng `carts`, đối tượng quản lý tập CartItem của một khách hàng.

- **Mục đích**: Giữ các sản phẩm khách đang chọn và bảo vệ quy tắc thêm, cộng dồn, sửa, bỏ dòng trước khi đặt đơn.

- **Tính năng và trách nhiệm**: Kiểm tra chủ giỏ có vai trò CUSTOMER; chọn purchase policy theo sản phẩm; chuẩn hóa lượng Pet, chặn thêm trùng cá thể, kiểm tra tổng lượng và tràn int; quản lý vòng đời dòng giỏ. Cart không chốt giá hoặc trừ kho.

- **Thành phần chính**:
  - `Long id`: khóa chính IDENTITY; `long version`: @Version; `User customer`: ManyToOne LAZY, optional=false, khóa ngoại `customer_id` không null. Bảng carts có unique(customer_id), nghĩa là tối đa một giỏ được lưu cho mỗi khách.
  - `List<CartItem> items = new ArrayList<>()`: OneToMany mappedBy=cart, cascade ALL, orphanRemoval=true. Constructor không tham số protected do Lombok tạo cho JPA; getter Lombok cho id/version/customer. `getItems()` trả Collections.unmodifiableList(items), không cho caller tự sửa cấu trúc danh sách.
  - `public Cart(User customer)` từ chối null hoặc role khác CUSTOMER bằng PurchaseException; gán chủ giỏ nếu hợp lệ.
  - `add(Product product,int requestedQuantity): void`: lấy policy, gọi cartQuantity, chặn lượng <=0, tìm dòng cùng product.id, kiểm tra thêm trùng, dùng Math.addExact cộng lượng nếu đã có, validate tổng, rồi đổi lượng dòng cũ hoặc tạo CartItem. Tràn int đổi thành PurchaseException với thông báo “Số lượng quá lớn.”.
  - `setQuantity(Long productId,int quantity): void`: tìm dòng hoặc báo “Sản phẩm không có trong giỏ.”, gọi requireQuantityChange và validate rồi changeQuantity. `remove(Long productId): void` bỏ mọi dòng khớp id; không thấy thì không làm gì. `clear(): void` xóa toàn bộ phần tử trong danh sách.

- **Luồng hoạt động**: CartService.cart kiểm tra đúng chủ và khóa User trước khi tải/tạo Cart. addItem khóa Product rồi gọi Cart.add; thêm phụ kiện 2 rồi 3 tạo một dòng 5, thêm Pet lần hai bị chặn. CommerceService.cart dựng CartView từ getItems. Khi checkout, OrderService gọi Order.fromCart để chốt dữ liệu, lưu Order rồi clear giỏ trong cùng giao dịch; nếu lỗi thì service không kết thúc thành công.

- **Phụ thuộc**: User/Role, CartItem, Product, PurchasePolicies/PurchaseException, JPA, Lombok và collection Java. Caller thực tế: `src/main/java/com/petcare/service/CartService.java`, `domain/Order.java`, `dto/CartView.java`, `service/OrderService.java` gọi clear, `service/SubscriptionService.java` và `config/OrderDemoSeeder.java` tạo giỏ tạm; các đường dẫn rút gọn đều lấy gốc `src/main/java/com/petcare/`. `repository/CartRepository.java` ánh xạ lưu/tìm giỏ. Phụ lục có đường dẫn đầy đủ.

- **Quy tắc nghiệp vụ và ràng buộc**: Một giỏ đã lưu cho mỗi customer_id; CartItem còn có unique(cart_id,product_id). Loại hàng quyết định lượng: Pet dùng 1, phụ kiện cộng dồn nhưng không vượt kho, dịch vụ đặt lịch không vào giỏ. Cart kiểm tra tổng lượng trước khi thay đổi dòng. Không có giới hạn số dòng tự khai báo; không chốt giá trong entity.

- **Design pattern và kỹ thuật OOP**: Đóng gói danh sách và thao tác trên aggregate; composition với CartItem. Strategy nằm ở PurchasePolicies: Cart hỏi policy thay vì switch theo loại. Constructor có kiểm tra giúp giữ bất biến về vai trò chủ giỏ trong đường tạo mới thông thường.

- **Bảo mật, đồng thời, thời gian, dữ liệu**: Cart chỉ kiểm tra role của User truyền vào, không kiểm tra người đang đăng nhập; CommerceAccess ở service chịu việc đó. @Version của Cart và unique constraints không thay thế khóa User/Product khi nhiều request cùng sửa; CartItem không có @Version riêng. Cascade/orphanRemoval có tác dụng khi entity được quản lý và flush trong giao dịch. Không có Clock hoặc trường thời gian trong Cart.

- **Test liên quan**: CartPurchaseTest.petHasOneUnitAndMustBeAvailable, accessoryAggregatesQuantityAndRestoresStock, appointmentsCannotEnterCart, hiddenProductAndNonPositiveQuantityAreRejected; PetQuantityTest kiểm tra thêm/sửa Pet và giỏ hỗn hợp. OrderServiceIntegrationTest.concurrentAddsToSameCartCreateOnePetLine, concurrentCheckoutCannotCreateTwoOrdersFromOneCart, failedCheckoutPreservesCartAndDoesNotInsertOrder đối chiếu khóa và rollback ở service.

- **Quan sát**: Các phép tìm dòng gọi equals trên product.id đã có; giỏ thương mại giả định sản phẩm tham chiếu đã được lưu. Một sản phẩm chưa có id vẫn có thể được thêm vào giỏ trống trong test, nhưng không nên suy ra mọi thao tác với id null đều an toàn. getItems là view không cho sửa cấu trúc, không phải bản sao sâu; clear trên giỏ tạm thuần Java cũng không tự ghi database.

- **Cách giải thích với giảng viên**: “Cart quản lý lựa chọn hiện tại của một khách và gọi policy để xử lý khác biệt giữa Pet, phụ kiện và gói. Giá chưa được chốt ở giỏ; khi checkout mới tạo OrderItem. Giao dịch và khóa ở service phối hợp với ràng buộc database để tránh sửa trùng.”

### src/main/java/com/petcare/domain/CartItem.java

- **Loại và tầng**: Entity domain ánh xạ `cart_items`, dòng con thuộc Cart.

- **Mục đích**: Liên kết giỏ với một sản phẩm và số lượng hiện tại; giữ cách đọc lượng Pet an toàn kể cả dữ liệu giỏ cũ sai lượng.

- **Tính năng và trách nhiệm**: Lưu quan hệ cart/product và quantity; chuẩn hóa lượng lúc tạo/đọc qua policy; ngăn đổi lượng Pet; tham gia unique và vòng đời do Cart quản lý.

- **Thành phần chính**: `Long id` sinh IDENTITY; `Cart cart` và `Product product` đều ManyToOne LAZY, optional=false, lần lượt cột `cart_id`, `product_id` không null. Bảng có unique trên cặp hai cột. `int quantity` không null nhưng không có annotation kiểm tra dương. Constructor JPA không tham số protected; constructor nghiệp vụ `CartItem(Cart,Product,int)` có quyền package, gán quan hệ và lưu policy.cartQuantity. Getter Lombok cho id/cart/product. `public int getQuantity()` gọi policy.cartQuantity với lambda đọc trường, không gán lại trường. `void changeQuantity(int quantity)` có quyền package, gọi requireQuantityChange trước khi gán; không gọi validate tồn kho.

- **Luồng hoạt động**: Cart.add validate trước rồi new CartItem hoặc gọi changeQuantity. Với Pet, constructor/getter luôn trả lượng 1 qua policy. JPA ánh xạ theo field vì annotation đặt ở trường, nên đọc getter không ghi sửa quantity lịch sử. CartView và Order.fromCart gọi getter; OrderItem mới nhận lượng đã chuẩn hóa và kiểm tra nghiêm ngặt lần nữa. Ví dụ test legacyCartReadsAndChecksOutOnePetWithoutRewritingStoredQuantity giữ trường cũ 999999 nhưng view và dòng đơn mới dùng 1.

- **Phụ thuộc**: Cart, Product, PurchasePolicies, JPA/Lombok. Cart.java tạo và đổi dòng trực tiếp; Order.java, dto/CartView.java và service/OrderService.java đọc qua cart.getItems; service/ProductDeletionPolicy.java có JPQL đếm CartItem khi chặn xóa Product. Các path rút gọn lấy gốc src/main/java/com/petcare.

- **Quy tắc nghiệp vụ và ràng buộc**: Unique(cart_id,product_id) chống trùng dòng cùng sản phẩm trong giỏ ở database. Policy Pet không cho đổi lượng dù request là 1. Đối với phụ kiện/gói, changeQuantity tự nó chưa kiểm tra >0/đủ tồn; caller Cart.setQuantity phải validate trước. Constructor cũng không tự kiểm tra đầy đủ quyền sở hữu/active/tồn.

- **Design pattern và kỹ thuật OOP**: Composition với Cart, đóng gói bằng constructor/phương thức sửa cấp package, getter có hành vi qua Strategy. Hành vi Pet được ủy quyền qua policy chứ không dùng nhánh instanceof trong file.

- **Bảo mật, đồng thời, thời gian, dữ liệu**: Không @Version riêng, không phân quyền/Clock/transaction. Luồng CartService khóa User và Product; không được coi getter hoặc unique constraint là toàn bộ cơ chế đồng thời. Chuẩn hóa khi đọc giữ nguyên dữ liệu cũ, tránh thay đổi ngầm trong request xem giỏ.

- **Test liên quan**: PetQuantityTest.addAlwaysCreatesOneIndividualAndDuplicateNeverChangesIt, quantityChangeIsRejectedAtBothCartAndItem, legacyCartReadsAndChecksOutOnePetWithoutRewritingStoredQuantity; CartPurchaseTest.accessoryAggregatesQuantityAndRestoresStock. CommerceWebTest.legacyPetCartNormalizesOnReadAndCheckoutWithoutDataRewrite kiểm tra cả trang giỏ/checkout và số lưu bằng SQL.

- **Quan sát**: Javadoc nêu rõ giả định dữ liệu cũ chỉ sai quantity, còn mỗi dòng vẫn trỏ tới một cá thể Pet; getter không sửa mọi loại lỗi lịch sử. Quantity của OrderItem lịch sử được xử lý khác CartItem, không được áp cơ chế chuẩn hóa giỏ sang lịch sử đơn.

- **Cách giải thích với giảng viên**: “CartItem là dòng liên kết sản phẩm với giỏ. Getter dùng policy để Pet luôn được đọc là một cá thể mà không ghi lại dữ liệu giỏ cũ. Việc sửa dòng phải qua Cart để có đủ kiểm tra số lượng và tồn kho.”

### src/main/java/com/petcare/domain/Order.java

- **Loại và tầng**: Entity domain trong bảng `orders`, đối tượng chủ của các dòng OrderItem và là Context của State pattern.

- **Mục đích**: Tạo bản chốt giao dịch từ giỏ, giữ thông tin giao hàng/giá/giảm giá, liên kết đơn gia hạn nếu có, và chuyển trạng thái qua hợp đồng OrderState.

- **Tính năng và trách nhiệm**: Kiểm tra đầu vào tạo đơn, tạo dòng hàng, cộng tổng và chốt giảm giá; bảo vệ dữ liệu trước/sau persist; ghi thời điểm tạo được truyền vào; ủy quyền xác nhận/giao/hoàn tất/hủy và trả tín hiệu có cần hoàn kho.

- **Thành phần chính**:
  - `Long id`: IDENTITY; `long version`: @Version. `String seedKey`: length=100, updatable=false, không có unique tường minh. `assignSeedKey(String key): void` từ chối khi đã có key/id, key null/trắng/dài hơn 100 bằng IllegalArgumentException.
  - `User customer`: ManyToOne LAZY, optional=false, cột `customer_id` không null. `Subscription renewalSubscription`: ManyToOne LAZY, tùy chọn, không ghi tên cột tường minh. `List<OrderItem> items`: OneToMany mappedBy=order, cascade ALL, orphanRemoval=true, khởi tạo ArrayList.
  - `BigDecimal totalAmount`, `discountAmount`, `finalAmount`: mỗi cột không null, precision=19, scale=2. `LocalDateTime createdAt`: không null, updatable=false. `String shippingAddress`: không null, length=1000.
  - `String recipientPhone`: @Nationalized, cột `recipient_phone`, length=PhoneNumber.MAX_LENGTH (20), updatable=false, cho null để đọc đơn cũ. `OrderStatus stateName=PENDING`: EnumType.STRING, không null, length=20; annotation không ghi tên cột, test tích hợp đối chiếu cột vật lý state_name.
  - Constructor không tham số protected do Lombok sinh; @Getter sinh getter đọc các trường, không sinh setter. `getItems()` viết tay trả danh sách không cho sửa cấu trúc.
  - `static Order fromCart(Cart cart,String shippingAddress,String recipientPhone)`: chuẩn hóa/kiểm tra điện thoại trước, từ chối giỏ rỗng, hơn một dòng gói tháng hoặc địa chỉ thiếu/trắng/dài hơn 1000 sau strip. Tạo OrderItem cho mỗi dòng giỏ, tính totalAmount qua OrderItem.money, đặt discountAmount=`0.00` và finalAmount=totalAmount-discountAmount; trả Order chưa tự lưu.
  - `recordCreatedAt(LocalDateTime time): void` chỉ gán khi createdAt còn null. `renewSubscription(Subscription subscription): void` chỉ nhận khi order.id còn null, cùng customer.id, có đúng một dòng và product.id của dòng khớp carePackage.id; sai ném PurchaseException. Hợp lệ thì gán renewalSubscription.
  - `snapshotDiscount(BigDecimal discount): void` chỉ nhận trước khi có id, discount không null/âm và không vượt totalAmount; chuẩn hóa bằng OrderItem.money rồi tính finalAmount. Sai ném PurchaseException.
  - `getState(): OrderState` có @Transient, tra OrderStateFactory từ stateName. `confirm()`, `ship()`, `complete()` trả void và gán mã trả về từ State. `cancel(): boolean` giữ State cũ, gọi cancel trên nó, gán CANCELLED nếu hợp lệ rồi trả previous.restoresStockOnCancel().

- **Luồng hoạt động**:
  1. OrderService.placeOrderFromCart kiểm tra chủ, khóa User/Product, tải giỏ và gọi fromCart. fromCart lấy CartItem.getQuantity nên Pet của giỏ cũ được chuẩn hóa trước khi tạo dòng đơn.
  2. Service chốt giảm giá, lưu Order, clear giỏ; listener OrderTimestampListener nhận @PrePersist và gọi recordCreatedAt(LocalDateTime.now(clock)). Entity không tự clear giỏ hoặc gọi repository.
  3. Khi xác nhận, OrderService khóa Order rồi gọi order.confirm; State đổi PENDING → CONFIRMED. Service tiếp tục khóa sản phẩm, validate toàn bộ dòng rồi consume. Lỗi sau đổi State phải rollback trong giao dịch.
  4. Khi hủy, cancel trả false từ PENDING, true từ CONFIRMED; OrderService dựa vào đó để hoàn kho và giải phóng yêu cầu gia hạn. SHIPPING/COMPLETED/CANCELLED ném lỗi, không có chuyển tiếp.
  5. Khi hoàn tất, order.complete chỉ đổi State; OrderService.complete mới phát OrderCompletedEvent. Ví dụ checkoutSnapshotsPriceAndConfirmationDeductsInventory đặt 2 phụ kiện và 1 Pet cùng đơn giá `100.25`, tổng `300.75`; đổi giá danh mục thành `999` không đổi đơn giá đã chốt.

- **Phụ thuộc**: Cart/OrderItem/User/Subscription/PhoneNumber, các kiểu trong domain.order, PurchaseException, JPA/Lombok/BigDecimal/LocalDateTime và OrderTimestampListener. Caller/đối tượng sử dụng đã xác nhận: OrderService, CommerceService, CommerceAccess, SubscriptionService, OrderDemoSeeder, OrderTimestampListener, OrderView, OrderRepository. OrderState và các State nhận Order làm Context; các truy vấn ProductDeletionPolicy cũng tham chiếu OrderItem/Order. Phụ lục phân biệt entity này với annotation Spring cũng tên Order.

- **Quy tắc nghiệp vụ và ràng buộc**: Đơn mới cần điện thoại hợp lệ và địa chỉ đã strip; PhoneNumber cho phép 8..20 chữ số ASCII trong định dạng cho phép nhưng tổng chuỗi chuẩn hóa cũng tối đa 20 ký tự. Một đơn mới tối đa một dòng sản phẩm gói tháng, không phải tối đa một đơn vị của gói: quantity của cùng gói có thể lớn hơn 1. Tổng/giảm giá phải hợp lệ với decimal(19,2), giảm giá trong đoạn 0..totalAmount. Đơn mới khởi đầu PENDING; chỉ có năm cạnh chuyển hợp lệ trong bảng đầu tài liệu. Không có phép chuyển ngược hoặc sửa giá sau persist qua API công khai của lớp.

- **Design pattern và kỹ thuật OOP**: Order là Context của State: giữ mã enum để lưu, dùng State object để thực thi hành vi. fromCart là hàm tạo tĩnh có tên và quy tắc; không cần gọi constructor trống ở controller. Composition với OrderItem, đóng gói dữ liệu không có setter và danh sách không cho sửa ngoài. Việc phát event/Observer nằm ở service, không phải trong complete của entity.

- **Bảo mật, đồng thời, thời gian, dữ liệu**: Entity không biết người đăng nhập; CommerceAccess và service kiểm tra chủ/STAFF/ADMIN. @Version và khóa Order/Product bảo vệ ghi đồng thời, transaction giữ nhất quán State với kho/giỏ/quyền lợi. createdAt được listener cấp từ Clock; seed có thể gán trước để mô phỏng lịch sử. recipient_phone nullable hỗ trợ đơn cũ nhưng fromCart vẫn bắt buộc số cho đơn mới; nó là bản chụp, không thay đổi theo User.phone. @Nationalized và cấu hình chung hướng tới nvarchar, chưa kiểm chứng schema SQL Server thật.

- **Test liên quan**: OrderStateTest kiểm tra toàn bộ 20 cặp; CartPurchaseTest.orderSnapshotsPriceAndRejectsEmptyCartOrAddress; CheckoutPhoneTest và OrderPhoneSchemaTest cho điện thoại mới/cũ. OrderServiceIntegrationTest kiểm tra chốt giá, trừ/hoàn kho, xác nhận/hủy lặp, thiếu kho rollback, quyền truy cập, hai khách cùng mua Pet, hai checkout cùng giỏ. SubscriptionIntegrationTest.multipleUnitsReceiveSeparateSubscriptionsAndDistinctPackagesAreRejected kiểm tra nhiều đơn vị/một loại gói; renewalStoresNormalizedProfileSnapshot đối chiếu đơn gia hạn.

- **Quan sát**: Gọi trực tiếp order.confirm/complete không thực hiện kho, sự kiện hoặc phân quyền: test/seeder có thể dùng, nhưng luồng người dùng cần service. snapshotDiscount/renewSubscription dùng id để phân biệt đã lưu, không có cờ “đã chốt một lần” trước persist; caller có thể gọi lại khi id còn null. seedKey không có unique tường minh nên riêng trường này không chứng minh seed idempotent. totalAmount là giá chốt, nhưng tên sản phẩm và thông tin khách trong OrderView vẫn đọc từ entity liên quan hiện tại, không phải mọi thông tin đều là snapshot.

- **Cách giải thích với giảng viên**: “Order chốt các dòng hàng và tiền tại lúc checkout, giữ mã trạng thái để lưu và ủy quyền hành vi cho State. Entity quyết định có được chuyển hay không, còn OrderService ghép việc chuyển với khóa, tồn kho và sự kiện trong một giao dịch. Vì thế State đúng là cần thiết nhưng chưa đủ để hoàn tất một nghiệp vụ đặt hàng an toàn.”

### src/main/java/com/petcare/domain/OrderItem.java

- **Loại và tầng**: Entity domain ánh xạ `order_items`, dòng hàng do Order quản lý.

- **Mục đích**: Chốt số lượng/đơn giá và quyền lợi gói khi đặt đơn, giữ lịch sử mua không tự chạy theo giá và cấu hình gói mới.

- **Tính năng và trách nhiệm**: Validate giao dịch mới bằng policy, chụp đơn giá và quyền lợi gói, tính thành tiền, kiểm tra giới hạn tiền lưu trữ, đọc quyền lợi snapshot hoặc fallback cho đơn cũ chưa có snapshot.

- **Thành phần chính**:
  - `Long id`: IDENTITY. `Order order` và `Product product`: ManyToOne LAZY, optional=false, cột `order_id` và `product_id` không null. `int quantity`: không null. `BigDecimal unitPrice`: không null, precision=19, scale=2, updatable=false.
  - `MonthlyCarePackage snapshotPackage`: ManyToOne LAZY, cột `snapshot_package_id`, updatable=false, nullable. `Integer snapshotIncludedUses` và `snapshotDurationMonths`: cột `snapshot_included_uses`, `snapshot_duration_months`, updatable=false, nullable để giữ dòng cũ.
  - `Set<ServiceItem> snapshotServices = new HashSet<>()`: ManyToMany qua `order_item_snapshot_services`, khóa nối `order_item_id` và `service_id`, không khai báo cascade. `getSnapshotServices()` trả unmodifiableSet.
  - Constructor JPA không tham số protected; constructor nghiệp vụ `OrderItem(Order order,Product product,int quantity)` có quyền package. Constructor gọi policy.validate trước khi gán quan hệ/lượng, chuẩn hóa unitPrice từ calculatePrice; nếu product.subscriptionPackage có giá trị, capture SubscriptionBenefits và chép gói/số lượt/số tháng/tập dịch vụ.
  - Getter Lombok đọc các trường, không có setter. `subscriptionBenefits(): Optional<SubscriptionBenefits>` dùng snapshot nếu snapshotPackage khác null; nếu null thì lấy quyền lợi hiện tại qua product.subscriptionPackage().map(SubscriptionBenefits::capture). Không phải gói thì Optional rỗng.
  - `static BigDecimal money(BigDecimal value)` có quyền package: từ chối null/âm; setScale(2,UNNECESSARY); precision>19 bị từ chối; ArithmeticException do cần làm tròn đổi thành PurchaseException. Hàm này không tạo chuỗi VNĐ.
  - `getLineTotal(): BigDecimal` nhân unitPrice với quantity; policy.isIndividual=true thì trả tích thẳng, các loại còn lại qua money(total). Không gán lại quantity/unitPrice/tổng của Order.

- **Luồng hoạt động**: Order.fromCart tạo từng OrderItem sau khi CartItem đã cho lượng dùng để checkout. Với Pet mới, constructor vẫn kiểm tra quantity phải đúng 1. Ví dụ CartPurchaseTest chốt `100.25 × 2 = 200.50`; đổi giá Product thành `999` không đổi unitPrice. Với gói, SubscriptionService.grantOrder gọi item.subscriptionBenefits khi hoàn tất: bản chụp số lượt/tháng/tập dịch vụ được ưu tiên. Đơn cũ có snapshotPackage null mới dùng cấu hình hiện tại.

- **Phụ thuộc**: Order, Product, MonthlyCarePackage, ServiceItem, PurchasePolicies/PurchaseException, SubscriptionBenefits, BigDecimal/RoundingMode, JPA/Lombok và collection. Caller trực tiếp: Order.fromCart/money/getItems; SubscriptionService.grantOrder đọc quyền lợi, OrderView.from đọc đơn giá/lượng/thành tiền, OrderService đọc dòng để validate/consume/restore. OrderRepository truy vấn OrderItem cho thống kê; ProductDeletionPolicy kiểm tra các tham chiếu sản phẩm và snapshot. Xem phụ lục đường dẫn.

- **Quy tắc nghiệp vụ và ràng buộc**: Đơn giá và thành tiền thông thường không âm, không vượt precision 19 sau khi đưa về scale 2, không được cần làm tròn khi giảm scale. Số có nhiều chữ số 0 tận cùng phần lẻ không nhất thiết bị từ chối: điều kiện là UNNECESSARY không cần làm tròn. Constructor không chuẩn hóa lượng Pet sai thành 1 mà từ chối. Với dòng Pet lịch sử, getLineTotal cố ý không áp lại money/validation tạo mới nên có thể giữ tích từ lượng cũ bất thường. Có snapshotPackage nhưng tập snapshotServices rỗng thì vẫn dùng snapshot và có thể lỗi ở SubscriptionBenefits; không tự fallback để che dữ liệu thiếu.

- **Design pattern và kỹ thuật OOP**: Composition trong Order; Strategy kiểm tra mua theo loại; hook đa hình subscriptionPackage tránh phân nhánh type trong dòng đơn. Snapshot tách quyền lợi/giá chốt khỏi danh mục đang chỉnh. Đóng gói qua API không setter và tập không cho sửa cấu trúc.

- **Bảo mật, đồng thời, thời gian, dữ liệu**: Không @Version riêng hoặc transaction trong OrderItem; luồng ghi phụ thuộc giao dịch và khóa của OrderService. updatable=false giới hạn SQL update do ORM tạo, không phải quyền cấm mọi câu SQL trực tiếp. Quan hệ snapshotServices chụp các tham chiếu, không nhân bản toàn bộ ServiceItem; cờ active và nội dung entity dịch vụ có thể đổi. Không Clock ở dòng hàng; không định dạng tiền giao diện tại đây.

- **Test liên quan**: CartPurchaseTest.orderSnapshotsPriceAndRejectsEmptyCartOrAddress; PetQuantityTest.orderItemRejectsInvalidPetQuantityEvenWhenCreatedDirectly và legacyCartReadsAndChecksOutOnePetWithoutRewritingStoredQuantity; CommerceWebTest.completedLegacyPetOrderRendersWithoutRewritingSnapshotOrTotals. SubscriptionIntegrationTest.purchaseSnapshotsPackageUsesMonthsAndServicesBeforeCatalogChanges, emptyServiceSnapshotDoesNotFallBackToLaterCatalogConfiguration, legacyMissingSnapshotFallsBackToCurrentBenefits kiểm tra ba đường snapshot/fallback.

- **Quan sát**: Snapshot không bao gồm tên sản phẩm hoặc một bản sao sâu của dịch vụ. Dòng gói cũ thiếu toàn bộ snapshot dùng quyền lợi hiện tại là hành vi có test, không phải khẳng định mọi đơn cũ giữ quyền lợi lịch sử chính xác. Nếu snapshotPackage có nhưng số lượt/số tháng null, chuyển Integer sang int khi tạo SubscriptionBenefits có thể ném NullPointerException; cần phân biệt dữ liệu snapshot đầy đủ với dữ liệu chỉ có một phần, chưa có bằng chứng database hiện tại chứa trường hợp đó.

- **Cách giải thích với giảng viên**: “OrderItem lưu đơn giá và quyền lợi tại lúc đặt mua để danh mục thay đổi không tự đổi giao dịch. Dòng mới được kiểm tra nghiêm ngặt, còn đọc đơn Pet cũ không sửa lại dữ liệu lịch sử. Fallback sang quyền lợi hiện tại chỉ áp dụng khi chưa có snapshotPackage, không áp dụng cho snapshot đã có nhưng thiếu dịch vụ.”


### src/main/java/com/petcare/domain/order/OrderStatus.java

- **Loại và tầng**: Enum trong domain.order, mã trạng thái dùng để lưu và truy vấn Order.

- **Mục đích**: Giới hạn đơn hàng vào năm trạng thái có tên thống nhất, thay vì lưu chuỗi tùy ý trong nghiệp vụ.

- **Tính năng và trách nhiệm**: Định nghĩa tập trạng thái; làm khóa cho OrderStateFactory, bộ lọc repository/controller và dữ liệu trình bày.

- **Thành phần chính**: Năm hằng theo thứ tự khai báo: PENDING, CONFIRMED, SHIPPING, COMPLETED, CANCELLED. Không có trường, constructor hoặc phương thức tự viết. Java cung cấp values(), valueOf(String), name() và các hành vi enum; file không định nghĩa nhãn tiếng Việt.

- **Luồng hoạt động**: Order khởi tạo stateName=PENDING và lưu tên enum bằng @Enumerated(STRING). getState tra Factory theo mã; State trả mã kế tiếp để Order gán lại. StaffOrderController lấy values làm bộ lọc, repository nhận OrderStatus để truy vấn. Ví dụ OrderServiceIntegrationTest đối chiếu giá trị cột state_name bằng chuỗi CONFIRMED sau xác nhận.

- **Phụ thuộc**: Bản thân enum chỉ dùng Java. Nơi dùng thực tế gồm Order, OrderState/AbstractOrderState/các State chuyển tiếp, OrderStateFactory; OrderStatusView/OrderSummaryView, OrderRepository, StaffOrderController, CommerceService, SubscriptionService và các service đọc trạng thái trong bảng tham chiếu. Không có repository riêng cho enum.

- **Quy tắc nghiệp vụ và ràng buộc**: Mã enum không tự xác định cạnh chuyển tiếp; phải xem lớp State. String lưu tên mã, không phải nhãn tiếng Việt. Trong Order, cột có length=20 và không null; các mã hiện tại nằm trong giới hạn đó.

- **Design pattern và kỹ thuật OOP**: Enum là dữ liệu trạng thái được lưu của Context; State pattern thực sự nằm ở interface và các lớp State. Tách enum khỏi State object cho phép lưu mã đơn giản rồi dựng hành vi tương ứng khi đọc.

- **Bảo mật, đồng thời, thời gian, dữ liệu**: Enum bất biến, không kiểm tra quyền/khóa/Clock. Đổi tên mã đã lưu hoặc thêm enum đòi đối chiếu Factory, DTO và dữ liệu; source không có cơ chế tự di chuyển dữ liệu khi đổi tên.

- **Test liên quan**: OrderStateTest duyệt toàn bộ values để kiểm tra 20 cặp; OrderServiceIntegrationTest kiểm tra persistence của mã; OrderSummaryRepositoryTest.filtersOwnerAndStatusInDatabase kiểm tra lọc mã trong database test; OrderPhoneSchemaTest đọc và hủy đơn cũ PENDING.

- **Quan sát**: Nhãn và màu không nằm trong enum: nhãn ở lớp State, màu ở OrderStatusView. Không nên nói enum này chứa nút thao tác hoặc tự chạy chuyển trạng thái.

- **Cách giải thích với giảng viên**: “OrderStatus là mã được lưu của đơn. Khi cần hành vi, Order dùng mã này tìm OrderState. Việc tách mã dữ liệu khỏi đối tượng hành vi làm rõ vai trò enum và State pattern.”

### src/main/java/com/petcare/domain/order/OrderAction.java

- **Loại và tầng**: Enum domain.order mô tả thao tác trên đơn, có thông tin dùng cho trình bày.

- **Mục đích**: Thống nhất đoạn URL và nhãn nút của bốn thao tác, để DTO/template dựng nút từ hành vi mà State cho phép.

- **Tính năng và trách nhiệm**: Mang mã hành động, đoạn path và nhãn; hỗ trợ tập allowed actions của mỗi State và kiểm tra có thể hủy trong DTO.

- **Thành phần chính**: CONFIRM có path `confirm`, label “Xác nhận”; SHIP → `ship`, “Giao hàng”; COMPLETE → `complete`, “Hoàn tất”; CANCEL → `cancel`, “Hủy đơn”. Hai trường `private final String path`, `private final String label`; @RequiredArgsConstructor sinh constructor gán trường của enum, @Getter sinh `getPath(): String` và `getLabel(): String`. Không có execute hoặc hàm gọi service.

- **Luồng hoạt động**: PendingState trả CONFIRM/CANCEL; OrderView.from và OrderSummaryView.getActions sắp enum rồi đưa ra template. `src/main/resources/templates/commerce/order-fragments.html` lặp order.actions, lấy action.path cho `/staff/orders/{id}/{action}` và action.label cho nút. StaffOrderController khai báo các POST cụ thể tương ứng; không gọi reflection để chạy phương thức theo enum.

- **Phụ thuộc**: Lombok và String; các State, OrderState, OrderView, OrderSummaryView sử dụng. Template order-fragments.html đọc getter qua biểu thức Thymeleaf. OrderStateTest và OrderSummaryRepositoryTest tham chiếu trực tiếp enum.

- **Quy tắc nghiệp vụ và ràng buộc**: Enum chỉ mô tả thao tác, không nói thao tác đang được phép cho mọi đơn hoặc mọi vai trò. Thứ tự tự nhiên của enum là thứ tự khai báo, nên `.sorted()` trong DTO cho CONFIRM trước CANCEL, SHIP trước CANCEL; Set.of của State không tự bảo đảm thứ tự.

- **Design pattern và kỹ thuật OOP**: Đóng gói dữ liệu path/label trong enum bất biến. Phối hợp với State để cung cấp hành động cho giao diện; không phải Command pattern đầy đủ vì enum không chứa hành vi execute.

- **Bảo mật, đồng thời, thời gian, dữ liệu**: Không có quyền, transaction, Clock hoặc dữ liệu persist. Nút hiển thị theo State và biến staff không thay thế phân quyền/service. Gửi thủ công một POST không hợp lệ vẫn phải qua OrderService và State kiểm tra lại.

- **Test liên quan**: OrderStateTest so getAllowedActions với hành vi thực của đủ 20 cặp; OrderSummaryRepositoryTest.summaryContainsSnapshotMoneyLineCountAndStateActionsWithoutLoadingEntities kiểm tra thứ tự CONFIRM/CANCEL, SHIP/CANCEL, tập rỗng và isCancellable.

- **Quan sát**: Nhãn của hành động COMPLETE là “Hoàn tất”, nhãn trạng thái COMPLETED là “Hoàn thành”; hai chuỗi khác nhau có thật trong code. Tên enum hành động không phải giá trị được lưu vào stateName.

- **Cách giải thích với giảng viên**: “OrderAction mô tả một thao tác và nút tương ứng. State quyết định tập thao tác, DTO sắp xếp, template tạo form POST. Enum không tự thực thi hoặc cấp quyền cho hành động.”

### src/main/java/com/petcare/domain/order/OrderState.java

- **Loại và tầng**: Interface domain.order, hợp đồng State của đơn hàng.

- **Mục đích**: Cho Order gọi chung các thao tác mà hành vi phụ thuộc trạng thái hiện tại, không phải switch theo stateName trong entity.

- **Tính năng và trách nhiệm**: Khai báo các phép chuyển, mã/nhãn trạng thái, tập hành động cho giao diện và dấu hiệu hoàn kho khi hủy.

- **Thành phần chính**: Không có trường. Bốn hàm `confirm(Order order)`, `ship(Order order)`, `complete(Order order)`, `cancel(Order order)` trả OrderStatus; triển khai có thể ném InvalidStateTransitionException. `getName(): String`, `getLabel(): String` cung cấp mã/nhãn. Default `getAllowedActions(): Set<OrderAction>` trả Set.of() rỗng; default `restoresStockOnCancel(): boolean` trả false.

- **Luồng hoạt động**: Order.getState dùng Factory lấy implementation. Order.confirm gọi state.confirm(this), nhận enum rồi gán; Order.cancel còn hỏi State cũ có hoàn kho hay không. OrderView đọc getAllowedActions; OrderStatusView đọc getLabel từ Factory. Ví dụ PendingState.confirm trả CONFIRMED, còn PendingState.ship kế thừa cách từ chối ở AbstractOrderState.

- **Phụ thuộc**: Order, OrderStatus, OrderAction và Set. AbstractOrderState implements interface; OrderStateFactory giữ Map<OrderStatus,OrderState>; Order dùng kiểu này và các DTO gọi hành vi qua Factory/getState. Caller đầy đủ nằm ở phụ lục.

- **Quy tắc nghiệp vụ và ràng buộc**: Hai default là lựa chọn bảo thủ: không có nút nào và không báo hoàn kho. Phải override để mở hành động/hoàn kho. getAllowedActions chỉ mô tả UI; mỗi hàm chuyển vẫn phải chặn thao tác sai, không tin vào việc nút đã bị ẩn.

- **Design pattern và kỹ thuật OOP**: Interface là State abstraction, Order là Context, các lớp cụ thể là Concrete State. Đa hình chọn hành vi thông qua đối tượng State; enum chỉ là khóa để dựng implementation.

- **Bảo mật, đồng thời, thời gian, dữ liệu**: Interface không mở transaction hoặc kiểm tra người dùng/Clock. State nhận Order nhưng các triển khai hiện tại không đọc dữ liệu của tham số này; service/Context chịu phần điều phối và dữ liệu. Trả enum không tự lưu database hoặc hoàn kho.

- **Test liên quan**: OrderStateTest.verifiesEveryTransitionAndRejectsInvalidActions đối chiếu hành động quảng bá và kết quả thực tế cho mọi State. OrderServiceIntegrationTest.cancellationRestoresExactlyOnceAndPendingCancellationDoesNotRestore đối chiếu ý nghĩa boolean ở luồng service.

- **Quan sát**: Javadoc hiện có chỉ giải thích getAllowedActions, chưa có Javadoc cấp interface nêu đầy đủ State/lý do dùng như quy ước dự án. Phương thức nhận Order hiện chưa dùng trong State cụ thể; không tự suy ra chúng có thêm điều kiện thanh toán, thời gian hoặc chủ sở hữu.

- **Cách giải thích với giảng viên**: “OrderState là hợp đồng hành vi theo trạng thái, còn Order dùng hợp đồng đó để chuyển mã lưu. Tập allowed actions giúp giao diện hiển thị nhưng không thay thế kiểm tra nghiệp vụ. Cờ hoàn kho là thông tin cho service, không phải câu lệnh cập nhật kho.”

### src/main/java/com/petcare/domain/order/AbstractOrderState.java

- **Loại và tầng**: Lớp abstract domain.order, triển khai chung phần từ chối cho OrderState.

- **Mục đích**: Mặc định cấm mọi chuyển trạng thái; lớp con chỉ cần mở lại các phép hợp lệ bằng override.

- **Tính năng và trách nhiệm**: Tạo thông báo lỗi thống nhất chứa hành động và nhãn trạng thái; cung cấp bốn phương thức chuyển mặc định đều ném lỗi.

- **Thành phần chính**: Không có trường. `private InvalidStateTransitionException invalid(String action)` ghép “Không thể ” + action + “ đơn hàng ở trạng thái ” + getLabel() + “.”. Bốn public method confirm/ship/complete/cancel nhận Order, khai báo trả OrderStatus, lần lượt throw invalid với “xác nhận”, “giao”, “hoàn thành”, “hủy”. getName/getLabel chưa triển khai nên lớp abstract; allowedActions/restoresStockOnCancel kế thừa default interface.

- **Luồng hoạt động**: Chẳng hạn Order đang PENDING và được gọi ship: Factory trả PendingState, lớp đó không override ship nên chạy phương thức của AbstractOrderState. getLabel được dispatch về PendingState, tạo lỗi có “Chờ xác nhận”; phép gán stateName ở Order không thực hiện vì phía phải đã ném exception.

- **Phụ thuộc**: Order, OrderState, OrderStatus, InvalidStateTransitionException. Năm lớp PendingState, ConfirmedState, ShippingState, CompletedState, CancelledState đều extends lớp này. Không có bean hoặc bảng riêng.

- **Quy tắc nghiệp vụ và ràng buộc**: Mọi chuyển không được lớp con mở rõ đều bị từ chối. Không dùng getAllowedActions để quyết định có chạy hay không; hành vi được bảo vệ trực tiếp ở các phương thức.

- **Design pattern và kỹ thuật OOP**: Lớp nền tái sử dụng trong State pattern; kế thừa và đa hình làm thông báo đúng nhãn của State con. Chính sách mặc định từ chối giảm nguy cơ quên chặn một thao tác khi tạo State mới.

- **Bảo mật, đồng thời, thời gian, dữ liệu**: Không sửa Order, không gọi repository, Clock hoặc kiểm tra vai trò. Exception unchecked đi qua service @Transactional có thể làm rollback theo quy tắc của Spring; bản thân abstract class không tự rollback.

- **Test liên quan**: OrderStateTest kiểm tra 15 cặp không hợp lệ đều ném InvalidStateTransitionException, thông báo chứa “Không thể” và nhãn State, stateName không thay đổi. OrderServiceIntegrationTest kiểm tra xác nhận/hủy/hoàn tất lặp bị từ chối.

- **Quan sát**: invalid là private nên lớp con dùng các phương thức mặc định, không gọi helper đó trực tiếp. Không có Javadoc cấp lớp giải thích State trong file. Những exception cùng tên ở nghiệp vụ khác sử dụng cùng kiểu InvalidStateTransitionException nhưng có helper/nhãn riêng.

- **Cách giải thích với giảng viên**: “AbstractOrderState đặt nguyên tắc mặc định mọi chuyển đều bị cấm. Một State chỉ override những thao tác hợp lệ nên code ngắn mà không mở nhầm đường đi. Thông báo dùng getLabel đa hình để nói đúng trạng thái hiện tại.”


### src/main/java/com/petcare/domain/order/PendingState.java

- **Loại và tầng**: Concrete State final trong domain.order, kế thừa AbstractOrderState.

- **Mục đích**: Mô tả đơn mới đang chờ xác nhận, cho phép xác nhận hoặc hủy trước khi tiêu thụ kho.

- **Tính năng và trách nhiệm**: Cung cấp mã/nhãn trạng thái, tập nút được phép và hai kết quả chuyển tiếp; các thao tác khác giữ mặc định bị cấm.

- **Thành phần chính**: Không có trường hay constructor tự viết. `getAllowedActions(): Set<OrderAction>` trả Set.of(CONFIRM,CANCEL); `getName(): String` trả PENDING; `getLabel(): String` trả “Chờ xác nhận”. `confirm(Order order): OrderStatus` trả CONFIRMED; `cancel(Order order): OrderStatus` trả CANCELLED. ship/complete kế thừa phương thức ném lỗi; restoresStockOnCancel kế thừa false.

- **Luồng hoạt động**: Order mới có stateName=PENDING; OrderStateFactory.from trả instance PendingState. Order.confirm lấy CONFIRMED để gán; hoặc Order.cancel lấy CANCELLED và trả false cho service. Trong OrderServiceIntegrationTest.cancellationRestoresExactlyOnceAndPendingCancellationDoesNotRestore, hủy đơn chờ mua 2 phụ kiện vẫn giữ tồn 5.

- **Phụ thuộc**: AbstractOrderState, Order, OrderStatus, OrderAction, Set. Caller trực tiếp tạo instance là `src/main/java/com/petcare/domain/order/OrderStateFactory.java`; Order gọi đa hình. OrderView/OrderSummaryView/OrderStatusView đọc hành động và nhãn gián tiếp.

- **Quy tắc nghiệp vụ và ràng buộc**: Chỉ CONFIRM/CANCEL hợp lệ. Không thể giao hoặc hoàn tất từ PENDING. Hủy báo không cần hoàn kho; PendingState không tự đọc kho hoặc đảm bảo kho còn đủ để xác nhận, việc đó nằm ở OrderService/policy.

- **Design pattern và kỹ thuật OOP**: State cụ thể ghi đè hành vi được phép; phần bị cấm tái sử dụng từ lớp cha. final ngăn kế thừa tiếp lớp cụ thể này; Context vẫn làm việc qua OrderState.

- **Bảo mật, đồng thời, thời gian, dữ liệu**: Không trạng thái dữ liệu nội bộ, không transaction/Clock/quyền. Cùng instance có thể dùng cho nhiều đơn vì phương thức chỉ trả mã/tập bất biến. OrderService kiểm tra STAFF/ADMIN cho confirm và đúng chủ hoặc nhân viên cho cancel.

- **Test liên quan**: OrderStateTest kiểm tra bốn thao tác từ PENDING: confirm/cancel đúng đích, ship/complete lỗi. OrderServiceIntegrationTest kiểm tra checkout chưa trừ kho, hủy PENDING không hoàn, xác nhận thiếu kho rollback về PENDING. OrderSummaryRepositoryTest kiểm tra nhãn và hai hành động của đơn chờ.

- **Quan sát**: Tham số Order hiện không được đọc trong hai phép chuyển; gọi State riêng không tự thay đổi Order. Cũng không có cơ chế giữ kho lúc PENDING, nên hai đơn chờ có thể cùng tham chiếu một Pet cho tới khi service xác nhận dưới khóa.

- **Cách giải thích với giảng viên**: “PendingState mở hai đường là xác nhận hoặc hủy. Nó chỉ trả trạng thái kế tiếp, không trừ kho. Khi hủy đơn chờ, cờ hoàn kho là false vì giao dịch chưa tiêu thụ hàng.”

### src/main/java/com/petcare/domain/order/ConfirmedState.java

- **Loại và tầng**: Concrete State final domain.order, kế thừa AbstractOrderState.

- **Mục đích**: Biểu diễn đơn đã xác nhận, cho phép chuyển giao hàng hoặc hủy có yêu cầu hoàn kho.

- **Tính năng và trách nhiệm**: Cung cấp mã/nhãn/hành động, trả SHIPPING khi giao, CANCELLED khi hủy và đánh dấu cần hoàn kho.

- **Thành phần chính**: Không có trường hoặc constructor tự viết. `getAllowedActions()` trả Set.of(SHIP,CANCEL); `getName()` trả CONFIRMED; `getLabel()` trả “Đã xác nhận”. `ship(Order order)` trả OrderStatus.SHIPPING; `cancel(Order order)` trả CANCELLED. `restoresStockOnCancel(): boolean` override trả true. confirm/complete kế thừa từ chối.

- **Luồng hoạt động**: Sau PendingState.confirm, Order.getState tra Factory được ConfirmedState. Order.cancel giữ tham chiếu State cũ, lấy CANCELLED rồi hỏi restoresStockOnCancel=true; OrderService sau đó khóa sản phẩm và gọi restore từng dòng. Nếu gửi ship, Order chuyển SHIPPING; không trừ kho thêm vì phần tiêu thụ đã nằm ở service confirm.

- **Phụ thuộc**: AbstractOrderState, Order, OrderStatus, OrderAction, Set. OrderStateFactory khởi tạo; Order dùng qua interface. OrderServiceIntegrationTest tham chiếu ConfirmedState.class để kiểm tra instance trả về sau khi đọc đơn đã xác nhận.

- **Quy tắc nghiệp vụ và ràng buộc**: Không cho xác nhận lần nữa hoặc hoàn tất trực tiếp từ CONFIRMED. Đây là State duy nhất override restoresStockOnCancel thành true trong nhóm. Cờ true biểu diễn quy tắc hoàn kho, không tự tính lượng hoặc kiểm tra lịch sử kho.

- **Design pattern và kỹ thuật OOP**: Đa hình không chỉ quyết định trạng thái đích mà còn quyết định tác dụng nghiệp vụ bổ sung thông qua restoresStockOnCancel. Order không phải if theo mã trước khi trả boolean; service vẫn phụ thuộc kết quả.

- **Bảo mật, đồng thời, thời gian, dữ liệu**: Không mở giao dịch/khóa/Clock hoặc xét chủ sở hữu. OrderService.cancel phải ghép đổi trạng thái, giải phóng gia hạn và hoàn kho trong cùng transaction. Nếu hoàn một dòng lỗi, rollback cần trả cả State và các dòng đã hoàn về trạng thái cũ.

- **Test liên quan**: OrderStateTest kiểm tra SHIP/CANCEL hợp lệ và CONFIRM/COMPLETE bị chặn. OrderServiceIntegrationTest.checkoutSnapshotsPriceAndConfirmationDeductsInventory xác nhận instance ConfirmedState; cancellationRestoresExactlyOnceAndPendingCancellationDoesNotRestore kiểm tra hoàn một lần; failedSecondRestorationRollsBackFirstRestorationAndOrderState kiểm tra rollback cả State/kho/version.

- **Quan sát**: Nếu chỉ gọi order.confirm trực tiếp ngoài service, mã có thể là CONFIRMED dù chưa consume; State không kiểm chứng kho đã trừ. Sự tương ứng “CONFIRMED nghĩa là đã trừ kho” là bất biến của luồng service, không do lớp này tự đảm bảo.

- **Cách giải thích với giảng viên**: “ConfirmedState cho giao hoặc hủy, và hủy phải báo cần hoàn kho. Order lấy cờ từ State cũ, service mới thực hiện hoàn. Giao dịch giữ cho trạng thái đơn và kho cùng thành công hoặc cùng rollback.”

### src/main/java/com/petcare/domain/order/ShippingState.java

- **Loại và tầng**: Concrete State final trong domain.order, kế thừa AbstractOrderState.

- **Mục đích**: Biểu diễn đơn đang giao, chỉ cho phép hoàn thành.

- **Tính năng và trách nhiệm**: Cung cấp mã/nhãn, quảng bá duy nhất hành động COMPLETE, trả COMPLETED khi complete.

- **Thành phần chính**: Không có trường hoặc constructor tự viết. `getAllowedActions()` trả Set.of(OrderAction.COMPLETE); `getName()` trả SHIPPING; `getLabel()` trả “Đang giao”; `complete(Order order): OrderStatus` trả COMPLETED. confirm/ship/cancel kế thừa phương thức từ chối; restoresStockOnCancel vẫn là default false nhưng cancel không thể thành công.

- **Luồng hoạt động**: ConfirmedState.ship đưa Order sang SHIPPING. Khi nhân viên gửi POST `/staff/orders/{id}/complete`, StaffOrderController gọi OrderService.complete, service khóa Order, order.complete lấy COMPLETED từ ShippingState, rồi service phát OrderCompletedEvent. Khi khách gọi cancel ở SHIPPING, lớp cha ném lỗi trước khi gán mã mới.

- **Phụ thuộc**: AbstractOrderState, Order, OrderStatus, OrderAction, Set. OrderStateFactory tạo instance; Order gọi đa hình; OrderView/OrderSummaryView đưa action COMPLETE ra template. Controller/service nói trên là caller gián tiếp đã đối chiếu.

- **Quy tắc nghiệp vụ và ràng buộc**: Chỉ COMPLETE hợp lệ; không có hủy khi đang giao, giao lại, xác nhận lại hoặc chuyển ngược. Không có kiểm tra thời gian giao hàng tại State này.

- **Design pattern và kỹ thuật OOP**: Concrete State chỉ override đường đi được phép, tái sử dụng hành vi từ chối. Đây là ví dụ State cùng phương thức complete nhưng kết quả khác Pending/Confirmed vốn từ chối.

- **Bảo mật, đồng thời, thời gian, dữ liệu**: Lớp không phát event, mở transaction hay xét quyền; service kiểm tra STAFF/ADMIN và giữ giao dịch cho complete/listener. Không có Clock/trường thời gian hoặc thông tin vận chuyển trong lớp.

- **Test liên quan**: OrderStateTest kiểm tra COMPLETE hợp lệ và ba hành động còn lại bị chặn. OrderServiceIntegrationTest.shippingAndCompletionPersistAndCannotBeCancelled kiểm tra lưu SHIPPING/COMPLETED, hủy khi SHIPPING lỗi và kho không trừ thêm. SubscriptionIntegrationTest.emptyServiceSnapshotDoesNotFallBackToLaterCatalogConfiguration kiểm tra lỗi cấp gói khiến complete rollback về SHIPPING.

- **Quan sát**: restoresStockOnCancel() kế thừa trả false không phải cho phép hủy mà không hoàn; phương thức cancel vẫn ném lỗi. complete trả enum chưa đồng nghĩa toàn bộ luồng hoàn tất thành công nếu listener ở giao dịch service thất bại.

- **Cách giải thích với giảng viên**: “ShippingState chỉ mở thao tác hoàn tất. Sau khi entity chuyển mã, service phát sự kiện để các nghiệp vụ khác xử lý. Nếu giao dịch chung thất bại thì trạng thái có thể phải rollback về SHIPPING.”

### src/main/java/com/petcare/domain/order/CompletedState.java

- **Loại và tầng**: Concrete State final domain.order, trạng thái kết thúc thành công.

- **Mục đích**: Giữ nhận diện đơn đã hoàn thành và cấm các chuyển tiếp tiếp theo trong mô hình hiện tại.

- **Tính năng và trách nhiệm**: Trả mã COMPLETED và nhãn; dùng toàn bộ hành vi mặc định từ chối của AbstractOrderState.

- **Thành phần chính**: Không có trường hay constructor tự viết. `getName(): String` trả COMPLETED; `getLabel(): String` trả “Hoàn thành”. confirm/ship/complete/cancel đều kế thừa phương thức ném InvalidStateTransitionException; getAllowedActions kế thừa Set.of() rỗng, restoresStockOnCancel kế thừa false.

- **Luồng hoạt động**: ShippingState.complete trả COMPLETED để Order gán. Lần đọc sau Factory trả CompletedState; DTO nhận nhãn và danh sách nút rỗng. Gọi order.complete lần nữa chạy AbstractOrderState.complete, lỗi chứa nhãn “Hoàn thành” và không đổi stateName.

- **Phụ thuộc**: AbstractOrderState và hợp đồng kế thừa OrderState. Caller tạo instance: `src/main/java/com/petcare/domain/order/OrderStateFactory.java`; Order và DTO dùng gián tiếp. CompletedState cùng tên trong domain/vaccination là lớp khác, không phải phụ thuộc của file này.

- **Quy tắc nghiệp vụ và ràng buộc**: Không có thao tác tiếp theo, kể cả hủy hoặc hoàn tất lặp. Không tự sửa kho, hoàn tiền, cộng điểm hoặc cấp gói trong lớp. Những tác dụng hoàn tất đơn được service/event thực hiện lúc chuyển vào COMPLETED.

- **Design pattern và kỹ thuật OOP**: State kết thúc tận dụng lớp cha từ chối mặc định nên chỉ cần khai báo nhận diện. Đa hình vẫn hoạt động với cùng interface dù không có chuyển hợp lệ.

- **Bảo mật, đồng thời, thời gian, dữ liệu**: Không dữ liệu thay đổi, không transaction/khóa/Clock/quyền. Khóa Order và State chặn hoàn tất lại qua service; khả năng chống xử lý event trùng thuộc listener/service riêng, không thuộc CompletedState.

- **Test liên quan**: OrderStateTest thử đủ bốn hành động từ COMPLETED, tất cả phải lỗi và giữ mã. OrderServiceIntegrationTest.shippingAndCompletionPersistAndCannotBeCancelled kiểm tra hoàn tất lần hai lỗi. CommerceWebTest.completedLegacyPetOrderRendersWithoutRewritingSnapshotOrTotals xác nhận đơn hoàn tất lịch sử vẫn đọc được mà không ghi lại tiền/lượng.

- **Quan sát**: Đơn hoàn thành cũ được đọc với dữ liệu snapshot lịch sử; class State không tái kiểm tra dòng hàng mỗi lần xem. Không nhầm tên file này với CompletedState của tiêm phòng khi tìm kiếm trong repo.

- **Cách giải thích với giảng viên**: “CompletedState là trạng thái kết thúc thành công, không mở thao tác nào nữa. Nó dùng lại các phương thức từ chối của lớp cha. Việc cộng điểm hay cấp gói đã thuộc luồng service và sự kiện, không nằm trong class ngắn này.”

### src/main/java/com/petcare/domain/order/CancelledState.java

- **Loại và tầng**: Concrete State final domain.order, trạng thái kết thúc do hủy.

- **Mục đích**: Nhận diện đơn đã hủy và từ chối mọi thao tác tiếp theo, kể cả hủy lại.

- **Tính năng và trách nhiệm**: Trả mã/nhãn, để lớp cha chặn tất cả phép chuyển và interface cung cấp tập nút rỗng.

- **Thành phần chính**: Không có trường/constructor tự viết. `getName(): String` trả CANCELLED; `getLabel(): String` trả “Đã hủy”. confirm/ship/complete/cancel đều kế thừa cách ném InvalidStateTransitionException. getAllowedActions mặc định rỗng; restoresStockOnCancel mặc định false.

- **Luồng hoạt động**: PendingState.cancel hoặc ConfirmedState.cancel trả CANCELLED. Lần hủy đầu, Order.cancel dùng State trước chuyển để quyết định hoàn kho; CancelledState không đưa ra quyết định đó. Lần hủy thứ hai, Factory trả CancelledState, cancel ném lỗi nên service không đi tiếp đến hoàn kho.

- **Phụ thuộc**: AbstractOrderState và interface kế thừa. OrderStateFactory tạo instance; Order/DTO dùng gián tiếp. Các CancelledState trong domain/appointment và domain/subscription là kiểu khác, không phải caller của file này.

- **Quy tắc nghiệp vụ và ràng buộc**: Đã hủy thì không xác nhận, giao, hoàn tất hoặc hủy lại. Cả hủy từ PENDING và CONFIRMED đều cùng mã đích nhưng tác dụng kho khác nhau, được quyết định từ nguồn.

- **Design pattern và kỹ thuật OOP**: State kết thúc dùng mặc định từ chối; lớp con chỉ ghi đè nhận diện. Đa hình giúp chặn hành vi sau hủy mà Order không cần kiểm tra riêng if stateName==CANCELLED trong từng phương thức.

- **Bảo mật, đồng thời, thời gian, dữ liệu**: Không tự hoàn kho hoặc thay đổi giá trị. Trạng thái cùng khóa/giao dịch của OrderService ngăn nhân đôi tác dụng; request lặp bị báo lỗi, không trả thành công idempotent. Không Clock/quyền/transaction ở State.

- **Test liên quan**: OrderStateTest thử bốn hành động từ CANCELLED đều bị từ chối. OrderServiceIntegrationTest.cancellationRestoresExactlyOnceAndPendingCancellationDoesNotRestore xác nhận hủy lặp không cộng kho. OrderSummaryRepositoryTest kiểm tra đơn hủy có actions rỗng và isCancellable=false; OrderPhoneSchemaTest hủy đơn cũ không có điện thoại mà vẫn giữ dữ liệu cũ.

- **Quan sát**: Không thể suy từ CancelledState rằng lần hủy trước có hoàn kho hay không; thông tin đó được lấy từ State nguồn lúc chuyển. Cùng tên class xuất hiện ở nhiều package, nên phải tra theo đường dẫn domain/order.

- **Cách giải thích với giảng viên**: “CancelledState khóa đơn ở kết quả đã hủy và chặn hủy lần nữa. Hoàn kho hay không được quyết định từ trạng thái trước khi hủy. Vì vậy cùng mã CANCELLED có thể đến từ hai luồng có tác dụng kho khác nhau.”


### src/main/java/com/petcare/domain/order/OrderStateFactory.java

- **Loại và tầng**: Lớp tiện ích final trong domain.order, ánh xạ mã trạng thái sang implementation OrderState.

- **Mục đích**: Dựng lại hành vi của Order từ enum đã lưu mà không để Context hoặc DTO tự switch theo từng trạng thái.

- **Tính năng và trách nhiệm**: Tạo sẵn một instance cho mỗi State, giữ map không cho sửa và trả instance phù hợp từ mã.

- **Thành phần chính**: Constructor private ngăn tạo Factory instance. `private static final Map<OrderStatus,OrderState> STATES = Map.of(...)` chứa PENDING→new PendingState, CONFIRMED→new ConfirmedState, SHIPPING→new ShippingState, COMPLETED→new CompletedState, CANCELLED→new CancelledState. `public static OrderState from(OrderStatus status)` dùng Objects.requireNonNull với thông điệp “Trạng thái đơn hàng không được trống.” rồi STATES.get(status).

- **Luồng hoạt động**: Khi Order.getState đọc stateName, Factory trả đúng đối tượng hành vi; OrderStatusView.from dùng cùng Factory lấy label; OrderSummaryView.getActions dùng nó để dựng nút mà không cần tải entity Order. Ví dụ OrderSummaryRepositoryTest dựng DTO của đơn PENDING và nhận CONFIRM/CANCEL cùng nhãn “Chờ xác nhận”.

- **Phụ thuộc**: OrderStatus, OrderState, năm lớp State, Map/Objects. Caller trực tiếp tìm được: `src/main/java/com/petcare/domain/Order.java`, `src/main/java/com/petcare/dto/OrderStatusView.java`, `src/main/java/com/petcare/dto/OrderSummaryView.java`, `src/test/java/com/petcare/OrderStateTest.java`. Không dùng Spring hoặc repository.

- **Quy tắc nghiệp vụ và ràng buộc**: Status null gây NullPointerException với thông điệp đã định nghĩa. Hiện đủ năm enum đều có mapping; không có fallback mặc định. from chỉ chọn State, không thực hiện chuyển, không kiểm tra vai trò hoặc tạo Order.

- **Design pattern và kỹ thuật OOP**: Factory/registry của các State dùng bảng ánh xạ thay rẽ nhánh. Context chỉ phụ thuộc interface. Các State hiện không mang dữ liệu riêng từng đơn nên có thể được dùng chung; không cần nhân bản State mỗi lần gọi getState.

- **Bảo mật, đồng thời, thời gian, dữ liệu**: Map static final không cho sửa cấu trúc; các implementation hiện tại không lưu Order trong trường. Không có stateName dùng chung giữa khách: mã nằm ở từng Order. Không transaction/khóa/Clock/CSRF trong Factory.

- **Test liên quan**: OrderStateTest.verifiesEveryTransitionAndRejectsInvalidActions tra Factory cho mọi enum, kiểm tra getName khớp enum, label không trắng và toàn bộ hành vi. OrderServiceIntegrationTest.checkoutSnapshotsPriceAndConfirmationDeductsInventory kiểm tra getState sau tải đơn là ConfirmedState. OrderSummaryRepositoryTest kiểm tra DTO dùng Factory không cần tải Order entity.

- **Quan sát**: Tên Factory có thể khiến người đọc nghĩ mỗi lần gọi tạo object mới, nhưng source tạo sẵn map static và trả lại instance. File chưa có Javadoc tiếng Việt giải thích pattern/lý do dùng. Nếu sau này thêm enum, map và test cần được đối chiếu; bản thân from không tự phát hiện implementation mới.

- **Cách giải thích với giảng viên**: “OrderStateFactory nối phần dữ liệu enum với phần hành vi State. Nó dùng một map các State không giữ dữ liệu từng đơn, nên cùng đối tượng hành vi có thể phục vụ nhiều Order. Nhờ đó cả entity và DTO đều lấy nhãn/hành động nhất quán.”

### src/main/java/com/petcare/domain/order/InvalidStateTransitionException.java

- **Loại và tầng**: Ngoại lệ domain trong package order, kế thừa IllegalStateException.

- **Mục đích**: Báo rằng đối tượng đang ở trạng thái không cho phép thao tác yêu cầu, để các tầng xử lý phân biệt lỗi nghiệp vụ với lỗi kỹ thuật.

- **Tính năng và trách nhiệm**: Giữ nguyên thông báo caller truyền vào và cung cấp một kiểu lỗi chung cho các State; không tự quyết định phép chuyển nào sai.

- **Thành phần chính**: Không có trường riêng. Constructor public `InvalidStateTransitionException(String message)` gọi super(message). getMessage/stack trace kế thừa từ Throwable; IllegalStateException là RuntimeException nên không bắt buộc khai báo throws.

- **Luồng hoạt động**: AbstractOrderState.invalid tạo lỗi chứa hành động/nhãn. Khi Order.ship ở PENDING bị lỗi, phép gán mã mới không diễn ra. Qua CommerceExceptionHandler.business, lỗi được đặt vào flash và redirect về `/orders` hoặc `/staff/orders` theo request. Nếu không được handler chuyên biệt nhận, GlobalExceptionHandler.transition có phản hồi HTTP 409 qua error/request.

- **Phụ thuộc**: Chỉ IllegalStateException trong bản thân file. Caller tạo/throw ở AbstractOrderState; qua tìm kiếm còn có `domain/appointment/AbstractAppointmentState.java`, `domain/subscription/AbstractSubscriptionState.java`, `domain/vaccination/AbstractVaccinationState.java` và `domain/Subscription.java`. Nơi xử lý gồm CommerceExceptionHandler, GlobalExceptionHandler, AppointmentExceptionHandler, PetHealthExceptionHandler, SubscriptionController; các path ứng dụng lấy gốc src/main/java/com/petcare.

- **Quy tắc nghiệp vụ và ràng buộc**: Không mã hóa cạnh chuyển, không chứa trạng thái nguồn/đích hay mã HTTP thành trường. Caller chịu trách nhiệm thông báo và thời điểm ném. Exception không tự sửa Context về trạng thái cũ.

- **Design pattern và kỹ thuật OOP**: Kế thừa exception tạo kiểu lỗi có nghĩa, dùng chung cho hành vi State. Đây là thành phần báo lỗi của pattern, không phải một State cụ thể hoặc bộ chọn State.

- **Bảo mật, đồng thời, thời gian, dữ liệu**: Khi thoát qua service @Transactional, RuntimeException có thể làm rollback theo quy tắc Spring. Entity thuần Java không tự có transaction; việc DB rollback không bảo đảm object do caller giữ ngoài persistence context được làm mới. Không có Clock hoặc quyền trong exception; thông báo do caller tạo, constructor không có bộ lọc dữ liệu nhạy cảm.

- **Test liên quan**: OrderStateTest kiểm tra kiểu lỗi và thông điệp của 15 cặp sai, đồng thời mã Order không đổi. OrderServiceIntegrationTest kiểm tra xác nhận/hủy/hoàn tất lặp, hủy khi SHIPPING. Kết quả tìm kiếm còn có AppointmentStateTest, VaccinationStateTest, SubscriptionStateTest vì ba hệ State khác dùng lại kiểu lỗi này; chi tiết các nhóm đó chưa được tính là đã giải thích.

- **Quan sát**: Package là order nhưng exception được nhiều domain khác dùng lại; đây là phụ thuộc chéo có thật, không phải bốn lớp lỗi khác nhau. Cách trả lỗi phụ thuộc handler: không nên mô tả mọi lỗi đều trả 409 hoặc mọi lỗi đều redirect.

- **Cách giải thích với giảng viên**: “Ngoại lệ này biểu đạt thao tác không hợp lệ với trạng thái hiện tại. Các State quyết định lúc ném, service chịu giao dịch và handler chịu phản hồi giao diện. Dù đặt trong package order, kiểu lỗi đang được dùng chung cho lịch hẹn, tiêm phòng và gói.”


## Phụ lục: đường dẫn tra ngược

Đã tìm tên từng kiểu bằng `rg -l --glob '*.java'` trong src/main/java và src/test/java, đồng thời đọc các caller quan trọng. Bảng dưới liệt kê file có tham chiếu tên kiểu (bỏ chính file khai báo); tham chiếu có thể là field, import, constructor, JPQL hoặc comment, không mặc nhiên là lời gọi phương thức. Caller dùng var/getter có thể không chứa tên lớp con; các đường đi gián tiếp đã được mô tả ở từng mục.

Đã loại các kết quả Order là annotation `org.springframework.core.annotation.Order`; CancelledState/CompletedState ở package lịch hẹn/gói/tiêm phòng cũng không được gán nhầm cho State của đơn. Các test dùng Factory để kiểm tra State gián tiếp được nêu ở từng mục dù không nhắc tên lớp cụ thể.

| Kiểu | File ứng dụng tham chiếu | File test nhắc trực tiếp tên kiểu |
| --- | --- | --- |
| `Cart` | `src/main/java/com/petcare/config/OrderDemoSeeder.java`<br>`src/main/java/com/petcare/domain/CartItem.java`<br>`src/main/java/com/petcare/domain/Order.java`<br>`src/main/java/com/petcare/dto/CartView.java`<br>`src/main/java/com/petcare/repository/CartRepository.java`<br>`src/main/java/com/petcare/service/CartService.java`<br>`src/main/java/com/petcare/service/SubscriptionService.java` | `src/test/java/com/petcare/AccountWebTest.java`<br>`src/test/java/com/petcare/CartPurchaseTest.java`<br>`src/test/java/com/petcare/CheckoutPhoneTest.java`<br>`src/test/java/com/petcare/DashboardIntegrationTest.java`<br>`src/test/java/com/petcare/MoneyWebTest.java`<br>`src/test/java/com/petcare/OrderPhoneSchemaTest.java`<br>`src/test/java/com/petcare/OrderStateTest.java`<br>`src/test/java/com/petcare/OrderSummaryRepositoryTest.java`<br>`src/test/java/com/petcare/PetHealthDomainTest.java`<br>`src/test/java/com/petcare/ProductLifecycleIntegrationTest.java`<br>`src/test/java/com/petcare/ProductLifecycleWebTest.java`<br>`src/test/java/com/petcare/domain/PetQuantityTest.java` |
| `CartItem` | `src/main/java/com/petcare/domain/Cart.java`<br>`src/main/java/com/petcare/service/ProductDeletionPolicy.java` | `src/test/java/com/petcare/domain/PetQuantityTest.java` |
| `Order` | `src/main/java/com/petcare/config/OrderDemoSeeder.java`<br>`src/main/java/com/petcare/domain/OrderItem.java`<br>`src/main/java/com/petcare/domain/OwnedPet.java`<br>`src/main/java/com/petcare/domain/PointTransaction.java`<br>`src/main/java/com/petcare/domain/SubscriptionGrant.java`<br>`src/main/java/com/petcare/domain/order/AbstractOrderState.java`<br>`src/main/java/com/petcare/domain/order/ConfirmedState.java`<br>`src/main/java/com/petcare/domain/order/OrderState.java`<br>`src/main/java/com/petcare/domain/order/PendingState.java`<br>`src/main/java/com/petcare/domain/order/ShippingState.java`<br>`src/main/java/com/petcare/dto/OrderView.java`<br>`src/main/java/com/petcare/event/OrderTimestampListener.java`<br>`src/main/java/com/petcare/repository/OrderRepository.java`<br>`src/main/java/com/petcare/service/CommerceAccess.java`<br>`src/main/java/com/petcare/service/CommerceService.java`<br>`src/main/java/com/petcare/service/LoyaltyService.java`<br>`src/main/java/com/petcare/service/OrderService.java`<br>`src/main/java/com/petcare/service/ProductDeletionPolicy.java`<br>`src/main/java/com/petcare/service/SubscriptionService.java` | `src/test/java/com/petcare/AccountWebTest.java`<br>`src/test/java/com/petcare/CartPurchaseTest.java`<br>`src/test/java/com/petcare/CheckoutPhoneTest.java`<br>`src/test/java/com/petcare/DashboardIntegrationTest.java`<br>`src/test/java/com/petcare/MoneyWebTest.java`<br>`src/test/java/com/petcare/OrderPhoneSchemaTest.java`<br>`src/test/java/com/petcare/OrderStateTest.java`<br>`src/test/java/com/petcare/OrderSummaryRepositoryTest.java`<br>`src/test/java/com/petcare/PetHealthDomainTest.java`<br>`src/test/java/com/petcare/ProductLifecycleIntegrationTest.java`<br>`src/test/java/com/petcare/StageNineDemoTest.java`<br>`src/test/java/com/petcare/UnicodePersistenceTest.java`<br>`src/test/java/com/petcare/domain/PetQuantityTest.java` |
| `OrderItem` | `src/main/java/com/petcare/domain/Order.java`<br>`src/main/java/com/petcare/repository/OrderRepository.java`<br>`src/main/java/com/petcare/service/ProductDeletionPolicy.java` | `src/test/java/com/petcare/ProductLifecycleIntegrationTest.java`<br>`src/test/java/com/petcare/domain/PetQuantityTest.java` |
| `AbstractOrderState` | `src/main/java/com/petcare/domain/order/CancelledState.java`<br>`src/main/java/com/petcare/domain/order/CompletedState.java`<br>`src/main/java/com/petcare/domain/order/ConfirmedState.java`<br>`src/main/java/com/petcare/domain/order/PendingState.java`<br>`src/main/java/com/petcare/domain/order/ShippingState.java` | Không thấy tên kiểu trực tiếp; xem test/đường gọi gián tiếp trong mục của file. |
| `CancelledState` | `src/main/java/com/petcare/domain/order/OrderStateFactory.java` | Không thấy tên kiểu trực tiếp; xem test/đường gọi gián tiếp trong mục của file. |
| `CompletedState` | `src/main/java/com/petcare/domain/order/OrderStateFactory.java` | Không thấy tên kiểu trực tiếp; xem test/đường gọi gián tiếp trong mục của file. |
| `ConfirmedState` | `src/main/java/com/petcare/domain/order/OrderStateFactory.java` | `src/test/java/com/petcare/OrderServiceIntegrationTest.java` |
| `InvalidStateTransitionException` | `src/main/java/com/petcare/controller/AppointmentExceptionHandler.java`<br>`src/main/java/com/petcare/controller/CommerceExceptionHandler.java`<br>`src/main/java/com/petcare/controller/GlobalExceptionHandler.java`<br>`src/main/java/com/petcare/controller/PetHealthExceptionHandler.java`<br>`src/main/java/com/petcare/controller/SubscriptionController.java`<br>`src/main/java/com/petcare/domain/Subscription.java`<br>`src/main/java/com/petcare/domain/appointment/AbstractAppointmentState.java`<br>`src/main/java/com/petcare/domain/order/AbstractOrderState.java`<br>`src/main/java/com/petcare/domain/subscription/AbstractSubscriptionState.java`<br>`src/main/java/com/petcare/domain/vaccination/AbstractVaccinationState.java` | `src/test/java/com/petcare/AppointmentStateTest.java`<br>`src/test/java/com/petcare/LoyaltyIntegrationTest.java`<br>`src/test/java/com/petcare/LoyaltyReviewIntegrationTest.java`<br>`src/test/java/com/petcare/OrderServiceIntegrationTest.java`<br>`src/test/java/com/petcare/OrderStateTest.java`<br>`src/test/java/com/petcare/PetHealthPersistenceTest.java`<br>`src/test/java/com/petcare/StageNineDemoTest.java`<br>`src/test/java/com/petcare/SubscriptionIntegrationTest.java`<br>`src/test/java/com/petcare/SubscriptionStateTest.java`<br>`src/test/java/com/petcare/VaccinationStateTest.java` |
| `OrderAction` | `src/main/java/com/petcare/domain/order/ConfirmedState.java`<br>`src/main/java/com/petcare/domain/order/OrderState.java`<br>`src/main/java/com/petcare/domain/order/PendingState.java`<br>`src/main/java/com/petcare/domain/order/ShippingState.java`<br>`src/main/java/com/petcare/dto/OrderSummaryView.java`<br>`src/main/java/com/petcare/dto/OrderView.java` | `src/test/java/com/petcare/OrderStateTest.java`<br>`src/test/java/com/petcare/OrderSummaryRepositoryTest.java` |
| `OrderState` | `src/main/java/com/petcare/domain/Order.java`<br>`src/main/java/com/petcare/domain/order/AbstractOrderState.java`<br>`src/main/java/com/petcare/domain/order/OrderStateFactory.java` | Không thấy tên kiểu trực tiếp; xem test/đường gọi gián tiếp trong mục của file. |
| `OrderStateFactory` | `src/main/java/com/petcare/domain/Order.java`<br>`src/main/java/com/petcare/dto/OrderStatusView.java`<br>`src/main/java/com/petcare/dto/OrderSummaryView.java` | `src/test/java/com/petcare/OrderStateTest.java` |
| `OrderStatus` | `src/main/java/com/petcare/controller/StaffOrderController.java`<br>`src/main/java/com/petcare/domain/Order.java`<br>`src/main/java/com/petcare/domain/OwnedPet.java`<br>`src/main/java/com/petcare/domain/order/AbstractOrderState.java`<br>`src/main/java/com/petcare/domain/order/ConfirmedState.java`<br>`src/main/java/com/petcare/domain/order/OrderState.java`<br>`src/main/java/com/petcare/domain/order/OrderStateFactory.java`<br>`src/main/java/com/petcare/domain/order/PendingState.java`<br>`src/main/java/com/petcare/domain/order/ShippingState.java`<br>`src/main/java/com/petcare/dto/OrderStatusView.java`<br>`src/main/java/com/petcare/dto/OrderSummaryView.java`<br>`src/main/java/com/petcare/repository/OrderRepository.java`<br>`src/main/java/com/petcare/service/CommerceService.java`<br>`src/main/java/com/petcare/service/DashboardService.java`<br>`src/main/java/com/petcare/service/LoyaltyService.java`<br>`src/main/java/com/petcare/service/SubscriptionService.java` | `src/test/java/com/petcare/CommerceWebTest.java`<br>`src/test/java/com/petcare/LoyaltyIntegrationTest.java`<br>`src/test/java/com/petcare/OrderPhoneSchemaTest.java`<br>`src/test/java/com/petcare/OrderServiceIntegrationTest.java`<br>`src/test/java/com/petcare/OrderStateTest.java`<br>`src/test/java/com/petcare/OrderSummaryRepositoryTest.java`<br>`src/test/java/com/petcare/StageNineDemoTest.java`<br>`src/test/java/com/petcare/SubscriptionIntegrationTest.java` |
| `PendingState` | `src/main/java/com/petcare/domain/order/OrderStateFactory.java` | Không thấy tên kiểu trực tiếp; xem test/đường gọi gián tiếp trong mục của file. |
| `ShippingState` | `src/main/java/com/petcare/domain/order/OrderStateFactory.java` | Không thấy tên kiểu trực tiếp; xem test/đường gọi gián tiếp trong mục của file. |

## Quan sát nổi bật của nhóm

- **Đáng chú ý về nghiệp vụ**: Order.fromCart chốt dữ liệu và giá nhưng không tự clear giỏ, trừ kho hoặc phát event. State chỉ quyết định đường chuyển; OrderService mới bao trọn quyền truy cập, khóa, transaction, kho và event. Đổi mã trực tiếp qua entity không thay thế luồng service.
- **Đáng chú ý về dữ liệu cũ**: CartItem.getQuantity chuẩn hóa Pet thành 1 khi đọc mà không ghi lại field. OrderItem lịch sử giữ quantity và tiền đã lưu. Đơn mới vẫn phải qua validation; việc đọc lịch sử không phải giấy phép tạo dòng sai mới.
- **Đáng chú ý về bản chụp gói**: snapshotPackage khác null thì dùng dữ liệu snapshot và kiểm tra lại quyền lợi; snapshotPackage null mới fallback sang cấu hình hiện tại. Snapshot của tập dịch vụ là tập tham chiếu entity, không phải bản sao sâu. Các số tiền của Order là snapshot nhưng tên sản phẩm trong OrderView vẫn lấy hiện tại.
- **[CẦN XÁC MINH] Dữ liệu snapshot một phần**: Chưa đọc database thật nên chưa biết có hàng snapshotPackage khác null trong khi snapshotIncludedUses/snapshotDurationMonths null hay không. Nếu tồn tại, nhánh OrderItem.subscriptionBenefits có phép unbox Integer sang int trước constructor record và có thể ném NullPointerException. Đây là tình huống suy ra từ code, không phải lỗi đã tái hiện. Các test đã đối chiếu chứng minh đường snapshot đầy đủ, thiếu dịch vụ, và thiếu toàn bộ snapshot.
- **[CẦN XÁC MINH] Môi trường SQL Server**: Chưa kiểm chứng kiểu cột, khóa unique/foreign key, khả năng giữ dấu và khóa giao dịch trên database thực tế. Các ca H2/metadata trong source không phải kết quả chạy SQL Server của lượt này.
- **Thiết kế/tài liệu**: Các file State/Factory của nhóm chưa có Javadoc cấp class/interface giải thích đầy đủ pattern theo AGENTS.md; OrderState có comment riêng về allowed actions. InvalidStateTransitionException nằm trong package order nhưng được các domain khác dùng lại. Không sửa các điểm này.

## Kiểm chứng thủ công trên SQL Server khi người dùng cần

Các bước sau dành cho môi trường dev/demo riêng của người dùng và chưa được thực hiện. Không ghi giá trị thật của DB_URL, DB_USERNAME hoặc DB_PASSWORD vào tài liệu.

1. Thiết lập ba biến môi trường kết nối trên máy chạy; dùng lệnh profile demo đã có trong README.md:

```powershell
mvn spring-boot:run '-Dspring-boot.run.profiles=demo'
```

2. Kiểm tra mapping thực tế của nhóm bằng truy vấn chỉ đọc; recipient_phone cần cho null để hỗ trợ đơn cũ và có độ dài 20 theo mapping:

```sql
SELECT TABLE_SCHEMA, TABLE_NAME, COLUMN_NAME, DATA_TYPE,
       CHARACTER_MAXIMUM_LENGTH, NUMERIC_PRECISION, NUMERIC_SCALE, IS_NULLABLE
FROM INFORMATION_SCHEMA.COLUMNS
WHERE TABLE_NAME IN ('carts', 'cart_items', 'orders', 'order_items',
                     'order_item_snapshot_services')
ORDER BY TABLE_SCHEMA, TABLE_NAME, ORDINAL_POSITION;
```

3. Đối chiếu các cột chuỗi với nvarchar, tiền với precision 19/scale 2; xem ràng buộc unique của carts.customer_id và cặp cart_items(cart_id,product_id), cùng các khóa ngoại. Đọc lại địa chỉ/tên tiếng Việt đã lưu để xác nhận còn nguyên dấu. Nếu khác mapping, chỉ ghi nhận, không tự sửa schema trong nhiệm vụ tài liệu.
4. Nếu tự kiểm tra luồng trên dữ liệu demo, so sánh tồn trước/sau checkout, xác nhận, hủy và hủy lại: checkout chưa trừ kho; xác nhận mới trừ; hủy PENDING không cộng; hủy CONFIRMED hoàn; lần hủy tiếp theo phải bị từ chối. Muốn kiểm chứng tranh chấp cần hai phiên và dữ liệu dev riêng; tài liệu này không tuyên bố đã chạy ca đồng thời trên SQL Server.

## Tiến độ sau nhóm

- Đã giải thích 15/15 file của nhóm, mỗi file đủ 12 mục.
- Tổng tiến độ: 39/457 file; còn 418. Trong domain: đã xong 39/95, còn 56.
- Nhóm tiếp theo theo INDEX là 12 file lịch hẹn trong `01-domain-03-lich-hen.md`; chưa bắt đầu viết nhóm đó.
- Chỉ tạo tài liệu nhóm này và cập nhật INDEX; tài liệu nhóm sản phẩm trước đó được giữ nguyên. Tài liệu tổng quan, các luồng tổng hợp, 40 câu hỏi và COVERAGE cuối vẫn chờ hoàn tất mọi file.


