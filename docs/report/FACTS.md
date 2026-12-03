# FACTS - nguồn sự thật cho báo cáo PetCare Hub

Bổ sung ngày **03/12/2026**: `/account` cho mọi vai trò đã đăng nhập tự sửa họ tên/điện thoại/địa chỉ; `/staff/customers` và `/staff/customers/{id}` là danh bạ CUSTOMER chỉ đọc cho STAFF/ADMIN. Hồ sơ chỉ lưu ở User, hạng/điểm lấy live, checkout gợi ý và đơn giữ bản sao. Thêm bốn cột nvarchar nullable và phiên bản hồ sơ riêng, không thêm `@Version` User. Không sửa seeder cũ; bộ bổ sung hồ sơ demo không ghi đè dữ liệu đã sửa/xóa. Phạm vi và kiểm chứng: [ACCOUNT.md](../ACCOUNT.md). Thống kê lịch sử phía dưới giữ theo mốc đã ghi.

Bổ sung ngày **02/12/2026**: Pet là cá thể duy nhất, bỏ chọn/sửa số lượng trong luồng mua; nhãn **1 cá thể** dùng ở giỏ/checkout/chi tiết đơn khách và STAFF. Tham số quantity khi thêm Pet bị bỏ qua, thêm trùng/sửa bị từ chối ở domain/service; giỏ cũ đọc thành 1, đơn cũ giữ dữ liệu và tiền. Phụ kiện/gói, State và khóa xác nhận đơn giữ nguyên. Danh sách rà soát, file/test thay đổi và kiểm chứng SQL Server nằm tại [PET-QUANTITY.md](../PET-QUANTITY.md); các bảng thống kê lịch sử bên dưới vẫn theo mốc đối chiếu đã ghi.

Ngày đối chiếu: **25/11/2026 (Asia/Saigon)**. Commit nguồn: `104c824ba5d0ddb23ca82931427ac084041175e9`. Phạm vi: mã ứng dụng và test trong `src/`, `pom.xml`, `AGENTS.md`, tài liệu trong `docs/`. Thông tin bìa: [INFO.md](INFO.md).

Đây là đầu mối dữ kiện kỹ thuật duy nhất để viết các chương báo cáo Word 30–50 trang. Khi tài liệu cũ khác code, dùng hành vi code/test hiện tại và ghi rõ khác biệt. Các bảng entity mô tả **mapping JPA**, không tuyên bố đã khảo sát database SQL Server đang triển khai. Những nội dung `[CẦN XÁC MINH]` không được chuyển thành kết luận đã kiểm chứng trong báo cáo.

Chế độ an toàn: chỉ tạo file trong `docs/report/`. Không sửa `src/`, POM gốc hay cấu hình ứng dụng. Bản sao `verification-pom.xml` chỉ đổi đường dẫn nguồn/resource/output và working directory của Surefire để chạy test trong phạm vi cho phép; dependency/plugin giữ từ POM gốc. Các file JSON/script là bằng chứng có thể tái lập, không phải một bộ quy tắc nghiệp vụ thứ hai. Kiểm tra hash được lưu tại [scope-check.json](scope-check.json).

## 1. Cấu trúc package và số lượng thật

Nguồn lệnh: `rg --files src/main/java src/test/java -g '*.java'`; `python docs/report/prepare_evidence.py`; bộ tổng hợp [assemble_evidence.py](assemble_evidence.py). Danh sách từng file, package và khai báo kiểu nằm trong [source-inventory.json](source-inventory.json). Các file `package-info.java` được tính vào số file nhưng không phải class. Cột class/interface/enum/record đếm khai báo Java viết trong source, **bao gồm kiểu lồng**, không tính anonymous class hoặc class sinh bởi Lombok. Dòng “kiểu chính trùng tên file” giúp không nhầm số class với số file hay số bytecode JaCoCo.

Package gốc `com.petcare`; các lớp controller nhận request/trả view, service điều phối nghiệp vụ và transaction, domain chứa entity và hành vi, repository truy vấn, dto truyền dữ liệu, config cấu hình/seed, event xử lý sự kiện, scheduler chạy tác vụ định kỳ. Nguồn: [AGENTS.md](../../AGENTS.md), [PetcareHubApplication.java](../../src/main/java/com/petcare/PetcareHubApplication.java) và bảng đếm dưới đây.

<!-- BEGIN PACKAGES -->

### Mã ứng dụng

| Package (liên kết thư mục) | File .java | class | interface | enum | record |
| --- | ---: | ---: | ---: | ---: | ---: |
| [com.petcare](../../src/main/java/com/petcare) | 1 | 1 | 0 | 0 | 0 |
| [com.petcare.config](../../src/main/java/com/petcare/config) | 20 | 21 | 0 | 0 | 2 |
| [com.petcare.controller](../../src/main/java/com/petcare/controller) | 20 | 19 | 0 | 0 | 0 |
| [com.petcare.domain](../../src/main/java/com/petcare/domain) | 30 | 25 | 0 | 4 | 0 |
| [com.petcare.domain.appointment](../../src/main/java/com/petcare/domain/appointment) | 11 | 8 | 1 | 2 | 0 |
| [com.petcare.domain.discount](../../src/main/java/com/petcare/domain/discount) | 7 | 6 | 1 | 0 | 0 |
| [com.petcare.domain.factory](../../src/main/java/com/petcare/domain/factory) | 1 | 1 | 0 | 0 | 0 |
| [com.petcare.domain.loyalty](../../src/main/java/com/petcare/domain/loyalty) | 3 | 1 | 0 | 2 | 0 |
| [com.petcare.domain.order](../../src/main/java/com/petcare/domain/order) | 11 | 8 | 1 | 2 | 0 |
| [com.petcare.domain.purchase](../../src/main/java/com/petcare/domain/purchase) | 8 | 7 | 1 | 0 | 0 |
| [com.petcare.domain.subscription](../../src/main/java/com/petcare/domain/subscription) | 9 | 6 | 1 | 1 | 1 |
| [com.petcare.domain.vaccination](../../src/main/java/com/petcare/domain/vaccination) | 10 | 8 | 1 | 1 | 0 |
| [com.petcare.dto](../../src/main/java/com/petcare/dto) | 35 | 10 | 0 | 1 | 32 |
| [com.petcare.event](../../src/main/java/com/petcare/event) | 10 | 7 | 0 | 0 | 2 |
| [com.petcare.repository](../../src/main/java/com/petcare/repository) | 16 | 0 | 17 | 0 | 0 |
| [com.petcare.scheduler](../../src/main/java/com/petcare/scheduler) | 3 | 2 | 0 | 0 | 0 |
| [com.petcare.service](../../src/main/java/com/petcare/service) | 21 | 20 | 0 | 0 | 1 |
| [com.petcare.service.matching](../../src/main/java/com/petcare/service/matching) | 5 | 3 | 1 | 1 | 0 |
| **Tổng main** | **221** | **153** | **24** | **14** | **38** |

Kiểu chính trùng tên file (không cộng kiểu lồng): class = 151, interface = 22, enum = 14, record = 26.

### Mã kiểm thử

| Package (liên kết thư mục) | File .java | class | interface | enum | record |
| --- | ---: | ---: | ---: | ---: | ---: |
| [com.petcare](../../src/test/java/com/petcare) | 41 | 56 | 0 | 0 | 2 |
| [com.petcare.config](../../src/test/java/com/petcare/config) | 1 | 2 | 0 | 0 | 0 |
| [com.petcare.dto](../../src/test/java/com/petcare/dto) | 1 | 1 | 0 | 0 | 0 |
| **Tổng test** | **43** | **59** | **0** | **0** | **2** |

Kiểu chính trùng tên file (không cộng kiểu lồng): class = 43, interface = 0, enum = 0, record = 0.


<!-- END PACKAGES -->

## 2. Entity, trường, ràng buộc và quan hệ

**22 entity JPA**; `QuizAnswers` và `QuizMatchSnapshot` là `@Embeddable`, không cộng vào số entity. Tên bảng lấy từ `@Table`; tên trường dưới đây là tên Java, không tự đổi thành tên cột SQL. `@Column` mặc định không đồng nghĩa đã có CHECK cho mọi điều kiện nghiệp vụ. Java primitive không thay thế khai báo NOT NULL của schema. Các kiểu tiền chính dùng `BigDecimal`, nhiều cột chốt `precision=19, scale=2`; riêng `GroomingService.petSizeSurcharge` không khai báo precision/scale riêng. Xem [erd.md](../erd.md) để tham khảo sơ đồ; bảng trích hiện tại dưới đây là căn cứ viết báo cáo.

### 2.1. Kế thừa và quan hệ đầy đủ

- [Product.java](../../src/main/java/com/petcare/domain/Product.java): entity trừu tượng, `@Inheritance(strategy=InheritanceType.JOINED)`. Cây kế thừa: `Product → Pet, Accessory, ServiceItem`; `ServiceItem → GroomingService, VetService, MonthlyCarePackage`. Mỗi entity con có bảng riêng, ID kế thừa làm PK/FK nối cha; không dùng SINGLE_TABLE. Các lớp con kế thừa toàn bộ trường Product; ba lớp dịch vụ cụ thể còn kế thừa `durationMinutes` từ ServiceItem.
- [Pet.java](../../src/main/java/com/petcare/domain/Pet.java) ↔ [PetProfile.java](../../src/main/java/com/petcare/domain/PetProfile.java): 1–0..1, phía `PetProfile.pet_id` giữ FK bắt buộc và UNIQUE; phía Pet `mappedBy="pet"`, cascade ALL, orphanRemoval.
- [Cart.java](../../src/main/java/com/petcare/domain/Cart.java) → User khai báo `@ManyToOne`, nhưng UNIQUE `carts.customer_id` khiến cardinality dữ liệu là User 1–0..1 Cart. Không được viết annotation này là `@OneToOne`. Cart 1–n CartItem, cascade ALL/orphanRemoval; CartItem n–1 Product; UNIQUE `(cart_id, product_id)` tại [CartItem.java](../../src/main/java/com/petcare/domain/CartItem.java).
- [Order.java](../../src/main/java/com/petcare/domain/Order.java) n–1 User; Order 1–n OrderItem với cascade ALL/orphanRemoval; Order n–0..1 Subscription qua `renewalSubscription`. [OrderItem.java](../../src/main/java/com/petcare/domain/OrderItem.java) n–1 Product, n–0..1 MonthlyCarePackage qua snapshotPackage, n–n ServiceItem qua `order_item_snapshot_services(order_item_id, service_id)`.
- [Appointment.java](../../src/main/java/com/petcare/domain/Appointment.java) n–1 User theo hai vai trò customer và staff, n–1 ServiceItem, n–0..1 Subscription. `petName/petSpecies` là giá trị, **không phải FK OwnedPet**.
- [OwnedPet.java](../../src/main/java/com/petcare/domain/OwnedPet.java) n–1 User (owner); [HealthRecord.java](../../src/main/java/com/petcare/domain/HealthRecord.java) và [VaccinationRecord.java](../../src/main/java/com/petcare/domain/VaccinationRecord.java) đều n–1 OwnedPet. OwnedPet độc lập với Pet trong danh mục; không có FK tự động từ OwnedPet sang Pet hoặc Order. `fromCompletedOrder` là hành vi tạo có kiểm tra, không tạo quan hệ JPA mới.
- [LoyaltyAccount.java](../../src/main/java/com/petcare/domain/LoyaltyAccount.java) 1–1 User, FK `customer_id` NOT NULL UNIQUE; thực tế một User có thể chưa mở thẻ. [PointTransaction.java](../../src/main/java/com/petcare/domain/PointTransaction.java) n–1 LoyaltyAccount, n–0..1 Order và n–0..1 Appointment. `sourceKey` NOT NULL UNIQUE để chống ghi sổ lặp; CHECK tài khoản `current_points >= 0 and total_points >= 0`.
- [MonthlyCarePackage.java](../../src/main/java/com/petcare/domain/MonthlyCarePackage.java) n–n ServiceItem qua `monthly_package_services(package_id, service_id)`.
- [Subscription.java](../../src/main/java/com/petcare/domain/Subscription.java) n–1 User, n–0..1 OwnedPet, n–1 MonthlyCarePackage, n–n ServiceItem qua `subscription_services(subscription_id, service_id)`. UNIQUE `source_key`; CHECK `remaining_uses >= 0 and remaining_uses <= total_uses`.
- [SubscriptionGrant.java](../../src/main/java/com/petcare/domain/SubscriptionGrant.java) 1–1 Order với `@MapsId`, PK/FK `order_id`, n–1 Subscription; một Order có 0..1 biên nhận, biên nhận trỏ gói đầu tiên của lô. Không dùng IDENTITY cho ID của biên nhận.
- [QuizResult.java](../../src/main/java/com/petcare/domain/QuizResult.java) n–1 User, nhúng QuizAnswers; `@ElementCollection List<QuizMatchSnapshot>` lưu bảng `quiz_matches`, FK `quiz_id`, thứ tự `rank_index`. `QuizMatchSnapshot.petId` là Long chụp lại, **không phải quan hệ/FK tới Pet**.

Các bảng collection/join bổ sung: `quiz_matches`, `monthly_package_services`, `subscription_services`, `order_item_snapshot_services`. Vì vậy 22 entity không đồng nghĩa chỉ có 22 bảng vật lý; mapping biểu diễn 22 bảng entity và 4 bảng collection/join. **[CẦN XÁC MINH]** số bảng, tên cột/constraint/index và kiểu SQL thật sau Hibernate update trên DB hiện hữu.

Index khai báo: Appointment có `(staff_id,start_time,end_time)` và `customer_id`; OwnedPet có `owner_id`; HealthRecord có `(owned_pet_id,record_date)`; VaccinationRecord có `state_name` và `owned_pet_id`. Các `seedKey` ở Product/Order/Appointment/OwnedPet không có UNIQUE khai báo; không được viết rằng mọi khóa seed đều được DB bảo vệ UNIQUE. PetProfile.seedKey và các sourceKey nêu trên có UNIQUE. Nguồn: các entity tương ứng.

Chuỗi: [application.properties](../../src/main/resources/application.properties) bật `hibernate.use_nationalized_character_data=true`; [UnicodePersistenceTest.java](../../src/test/java/com/petcare/UnicodePersistenceTest.java) kiểm tra round-trip tiếng Việt và metadata SQLServerDialect. Điều này không chứng minh schema cũ đã chuyển hết sang nvarchar; xem bước SQL Server mục 10. Không ghi giá trị mật khẩu thật; field `User.password` chỉ mô tả kiểu/độ dài lưu hash BCrypt.

### 2.2. Danh mục trường trích từ source hiện tại

Mỗi bảng liệt kê trường khai báo trực tiếp; trường kế thừa được đọc ở bảng cha. `optional=false`, `nullable=false`, `unique=true`, `length`, `precision/scale`, `updatable=false`, cascade và JoinColumn giữ nguyên annotation để không biến validation Java thành ràng buộc database.

<!-- BEGIN ENTITIES -->

#### Accessory → `accessory_products`

Nguồn: [src/main/java/com/petcare/domain/Accessory.java](../../src/main/java/com/petcare/domain/Accessory.java).

| Trường Java | Kiểu Java | Mapping/ràng buộc khai báo trực tiếp |
| --- | --- | --- |
| `brand` | `String` | Không khai báo annotation trên trường; không tự suy ra NOT NULL/UNIQUE. |
| `stockQuantity` | `Integer` | Không khai báo annotation trên trường; không tự suy ra NOT NULL/UNIQUE. |
| `category` | `String` | Không khai báo annotation trên trường; không tự suy ra NOT NULL/UNIQUE. |

#### Appointment → `appointments`

Nguồn: [src/main/java/com/petcare/domain/Appointment.java](../../src/main/java/com/petcare/domain/Appointment.java).

| Trường Java | Kiểu Java | Mapping/ràng buộc khai báo trực tiếp |
| --- | --- | --- |
| `seedKey` | `String` | `@Column(length = 100, updatable = false)` |
| `id` | `Long` | `@Id @GeneratedValue(strategy = GenerationType.IDENTITY)` |
| `version` | `long` | `@Version` |
| `customer` | `User` | `@ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "customer_id")` |
| `petName` | `String` | `@Column(nullable = false, length = 100)` |
| `petSpecies` | `Species` | `@Enumerated(EnumType.STRING) @Column(nullable = false, length = 20)` |
| `service` | `ServiceItem` | `@ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "service_id")` |
| `staff` | `User` | `@ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "staff_id")` |
| `startTime` | `LocalDateTime` | `@Column(nullable = false)` |
| `endTime` | `LocalDateTime` | `@Column(nullable = false)` |
| `note` | `String` | `@Column(length = 1000)` |
| `price` | `BigDecimal` | `@Column(nullable = false, precision = 19, scale = 2)` |
| `subscription` | `Subscription` | `@ManyToOne(fetch = FetchType.LAZY)` |
| `subscriptionUseRefunded` | `boolean` | `@Column(nullable = false, columnDefinition = "bit default 0")` |
| `discountAmount` | `BigDecimal` | `@Column(precision = 19, scale = 2)` |
| `finalAmount` | `BigDecimal` | `@Column(precision = 19, scale = 2)` |
| `stateName` | `AppointmentStatus` | `@Enumerated(EnumType.STRING) @Column(nullable = false, length = 20)` |

#### Cart → `carts`

Nguồn: [src/main/java/com/petcare/domain/Cart.java](../../src/main/java/com/petcare/domain/Cart.java).

| Trường Java | Kiểu Java | Mapping/ràng buộc khai báo trực tiếp |
| --- | --- | --- |
| `id` | `Long` | `@Id @GeneratedValue(strategy = GenerationType.IDENTITY)` |
| `version` | `long` | `@Version` |
| `customer` | `User` | `@ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "customer_id", nullable = false)` |
| `items` | `List<CartItem>` | `@OneToMany(mappedBy = "cart", cascade = CascadeType.ALL, orphanRemoval = true)` |

#### CartItem → `cart_items`

Nguồn: [src/main/java/com/petcare/domain/CartItem.java](../../src/main/java/com/petcare/domain/CartItem.java).

| Trường Java | Kiểu Java | Mapping/ràng buộc khai báo trực tiếp |
| --- | --- | --- |
| `id` | `Long` | `@Id @GeneratedValue(strategy = GenerationType.IDENTITY)` |
| `cart` | `Cart` | `@ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "cart_id", nullable = false)` |
| `product` | `Product` | `@ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "product_id", nullable = false)` |
| `quantity` | `int` | `@Column(nullable = false)` |

#### GroomingService → `groomingservice_products`

Nguồn: [src/main/java/com/petcare/domain/GroomingService.java](../../src/main/java/com/petcare/domain/GroomingService.java).

| Trường Java | Kiểu Java | Mapping/ràng buộc khai báo trực tiếp |
| --- | --- | --- |
| `petSizeSurcharge` | `BigDecimal` | Không khai báo annotation trên trường; không tự suy ra NOT NULL/UNIQUE. |

#### HealthRecord → `health_records`

Nguồn: [src/main/java/com/petcare/domain/HealthRecord.java](../../src/main/java/com/petcare/domain/HealthRecord.java).

| Trường Java | Kiểu Java | Mapping/ràng buộc khai báo trực tiếp |
| --- | --- | --- |
| `id` | `Long` | `@Id @GeneratedValue(strategy = GenerationType.IDENTITY)` |
| `ownedPet` | `OwnedPet` | `@ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "owned_pet_id", nullable = false)` |
| `date` | `LocalDate` | `@Column(name = "record_date", nullable = false)` |
| `type` | `String` | `@Column(nullable = false, length = 100)` |
| `description` | `String` | `@Column(nullable = false, length = 2000)` |
| `weight` | `BigDecimal` | `@Column(precision = 7, scale = 2)` |
| `vetName` | `String` | `@Column(length = 100)` |

#### LoyaltyAccount → `loyalty_accounts`

Nguồn: [src/main/java/com/petcare/domain/LoyaltyAccount.java](../../src/main/java/com/petcare/domain/LoyaltyAccount.java).

| Trường Java | Kiểu Java | Mapping/ràng buộc khai báo trực tiếp |
| --- | --- | --- |
| `id` | `Long` | `@Id @GeneratedValue(strategy = GenerationType.IDENTITY)` |
| `version` | `long` | `@Version` |
| `customer` | `User` | `@OneToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "customer_id", nullable = false, unique = true)` |
| `totalPoints` | `long` | `@Column(nullable = false)` |
| `currentPoints` | `long` | `@Column(nullable = false)` |
| `tier` | `MembershipTier` | `@Enumerated(EnumType.STRING) @Column(nullable = false, length = 20)` |
| `voucherAvailable` | `boolean` | `@Column(nullable = false)` |

#### MonthlyCarePackage → `monthlycarepackage_products`

Nguồn: [src/main/java/com/petcare/domain/MonthlyCarePackage.java](../../src/main/java/com/petcare/domain/MonthlyCarePackage.java).

| Trường Java | Kiểu Java | Mapping/ràng buộc khai báo trực tiếp |
| --- | --- | --- |
| `durationMonths` | `Integer` | Không khai báo annotation trên trường; không tự suy ra NOT NULL/UNIQUE. |
| `includedUses` | `Integer` | Không khai báo annotation trên trường; không tự suy ra NOT NULL/UNIQUE. |
| `includedServices` | `String` | Không khai báo annotation trên trường; không tự suy ra NOT NULL/UNIQUE. |
| `coveredServices` | `java.util.Set<ServiceItem>` | `@ManyToMany @JoinTable(name = "monthly_package_services", joinColumns = @JoinColumn(name = "package_id"), inverseJoinColumns = @JoinColumn(name = "service_id"))` |

#### Order → `orders`

Nguồn: [src/main/java/com/petcare/domain/Order.java](../../src/main/java/com/petcare/domain/Order.java).

| Trường Java | Kiểu Java | Mapping/ràng buộc khai báo trực tiếp |
| --- | --- | --- |
| `id` | `Long` | `@Id @GeneratedValue(strategy = GenerationType.IDENTITY)` |
| `version` | `long` | `@Version` |
| `seedKey` | `String` | `@Column(length = 100, updatable = false)` |
| `customer` | `User` | `@ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "customer_id", nullable = false)` |
| `renewalSubscription` | `Subscription` | `@ManyToOne(fetch = FetchType.LAZY)` |
| `items` | `List<OrderItem>` | `@OneToMany(mappedBy = "order", cascade = CascadeType.ALL, orphanRemoval = true)` |
| `totalAmount` | `BigDecimal` | `@Column(nullable = false, precision = 19, scale = 2)` |
| `discountAmount` | `BigDecimal` | `@Column(nullable = false, precision = 19, scale = 2)` |
| `finalAmount` | `BigDecimal` | `@Column(nullable = false, precision = 19, scale = 2)` |
| `createdAt` | `LocalDateTime` | `@Column(nullable = false, updatable = false)` |
| `shippingAddress` | `String` | `@Column(nullable = false, length = 1000)` |
| `recipientPhone` | `String` | `@Nationalized @Column(name = "recipient_phone", length = PhoneNumber.MAX_LENGTH, updatable = false)`; `MAX_LENGTH=20`, nullable để giữ đơn cũ |
| `stateName` | `OrderStatus` | `@Enumerated(EnumType.STRING) @Column(nullable = false, length = 20)` |

#### OrderItem → `order_items`

Nguồn: [src/main/java/com/petcare/domain/OrderItem.java](../../src/main/java/com/petcare/domain/OrderItem.java).

| Trường Java | Kiểu Java | Mapping/ràng buộc khai báo trực tiếp |
| --- | --- | --- |
| `id` | `Long` | `@Id @GeneratedValue(strategy = GenerationType.IDENTITY)` |
| `order` | `Order` | `@ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "order_id", nullable = false)` |
| `product` | `Product` | `@ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "product_id", nullable = false)` |
| `quantity` | `int` | `@Column(nullable = false)` |
| `unitPrice` | `BigDecimal` | `@Column(nullable = false, precision = 19, scale = 2, updatable = false)` |
| `snapshotPackage` | `MonthlyCarePackage` | `@ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "snapshot_package_id", updatable = false)` |
| `snapshotIncludedUses` | `Integer` | `@Column(name = "snapshot_included_uses", updatable = false)` |
| `snapshotDurationMonths` | `Integer` | `@Column(name = "snapshot_duration_months", updatable = false)` |
| `snapshotServices` | `Set<ServiceItem>` | `@ManyToMany @JoinTable(name = "order_item_snapshot_services", joinColumns = @JoinColumn(name = "order_item_id"), inverseJoinColumns = @JoinColumn(name = "service_id"))` |

#### OwnedPet → `owned_pets`

Nguồn: [src/main/java/com/petcare/domain/OwnedPet.java](../../src/main/java/com/petcare/domain/OwnedPet.java).

| Trường Java | Kiểu Java | Mapping/ràng buộc khai báo trực tiếp |
| --- | --- | --- |
| `id` | `Long` | `@Id @GeneratedValue(strategy = GenerationType.IDENTITY)` |
| `version` | `long` | `@Version @Column(nullable = false, columnDefinition = "bigint default 0")` |
| `owner` | `User` | `@ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "owner_id", nullable = false)` |
| `name` | `String` | `@Column(nullable = false, length = 100)` |
| `species` | `Species` | `@Enumerated(EnumType.STRING) @Column(nullable = false, length = 20)` |
| `breed` | `String` | `@Column(length = 100)` |
| `birthDate` | `LocalDate` | `@Column(nullable = false)` |
| `gender` | `String` | `@Column(length = 30)` |
| `note` | `String` | `@Column(length = 2000)` |
| `seedKey` | `String` | `@Column(name = "seed_key", length = 80)` |

#### Pet → `pet_products`

Nguồn: [src/main/java/com/petcare/domain/Pet.java](../../src/main/java/com/petcare/domain/Pet.java).

| Trường Java | Kiểu Java | Mapping/ràng buộc khai báo trực tiếp |
| --- | --- | --- |
| `profile` | `PetProfile` | `@OneToOne(mappedBy = "pet", cascade = CascadeType.ALL, orphanRemoval = true)` |
| `species` | `Species` | `@Enumerated(EnumType.STRING)` |
| `breed` | `String` | Không khai báo annotation trên trường; không tự suy ra NOT NULL/UNIQUE. |
| `ageMonths` | `Integer` | Không khai báo annotation trên trường; không tự suy ra NOT NULL/UNIQUE. |
| `gender` | `String` | Không khai báo annotation trên trường; không tự suy ra NOT NULL/UNIQUE. |
| `size` | `String` | Không khai báo annotation trên trường; không tự suy ra NOT NULL/UNIQUE. |
| `healthNote` | `String` | Không khai báo annotation trên trường; không tự suy ra NOT NULL/UNIQUE. |
| `status` | `PetStatus` | `@Enumerated(EnumType.STRING)` |

#### PetProfile → `pet_profiles`

Nguồn: [src/main/java/com/petcare/domain/PetProfile.java](../../src/main/java/com/petcare/domain/PetProfile.java).

| Trường Java | Kiểu Java | Mapping/ràng buộc khai báo trực tiếp |
| --- | --- | --- |
| `id` | `Long` | `@Id @GeneratedValue(strategy = GenerationType.IDENTITY)` |
| `version` | `long` | `@Version` |
| `pet` | `Pet` | `@OneToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "pet_id", nullable = false, unique = true)` |
| `seedKey` | `String` | `@Column(nullable = false, unique = true, length = 80)` |
| `sizeLevel` | `int` | `@Column(nullable = false)` |
| `energyLevel` | `int` | `@Column(nullable = false)` |
| `childFriendly` | `boolean` | `@Column(nullable = false)` |
| `sheddingLevel` | `int` | `@Column(nullable = false)` |
| `spaceNeed` | `int` | `@Column(nullable = false)` |
| `careCostLevel` | `int` | `@Column(nullable = false)` |
| `experienceNeeded` | `int` | `@Column(nullable = false)` |
| `timeNeedHoursPerDay` | `double` | `@Column(nullable = false)` |

#### PointTransaction → `point_transactions`

Nguồn: [src/main/java/com/petcare/domain/PointTransaction.java](../../src/main/java/com/petcare/domain/PointTransaction.java).

| Trường Java | Kiểu Java | Mapping/ràng buộc khai báo trực tiếp |
| --- | --- | --- |
| `id` | `Long` | `@Id @GeneratedValue(strategy = GenerationType.IDENTITY)` |
| `account` | `LoyaltyAccount` | `@ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "account_id", nullable = false)` |
| `type` | `PointTransactionType` | `@Enumerated(EnumType.STRING) @Column(nullable = false, length = 20)` |
| `points` | `long` | `@Column(nullable = false)` |
| `description` | `String` | `@Column(nullable = false, length = 1200)` |
| `relatedOrder` | `Order` | `@ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "related_order_id")` |
| `relatedAppointment` | `Appointment` | `@ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "related_appointment_id")` |
| `createdAt` | `LocalDateTime` | `@Column(nullable = false, updatable = false)` |
| `sourceKey` | `String` | `@Column(nullable = false, unique = true, updatable = false, length = 100)` |

#### Product → `products`

Nguồn: [src/main/java/com/petcare/domain/Product.java](../../src/main/java/com/petcare/domain/Product.java).

| Trường Java | Kiểu Java | Mapping/ràng buộc khai báo trực tiếp |
| --- | --- | --- |
| `id` | `Long` | `@Id @GeneratedValue(strategy=GenerationType.IDENTITY)` |
| `version` | `long` | `@Version @Column(nullable=false,columnDefinition="bigint default 0")` |
| `seedKey` | `String` | `@Column(length = 100, updatable = false)` |
| `name` | `String` | `@Column(nullable=false)` |
| `description` | `String` | `@Column(length=2000)` |
| `basePrice` | `BigDecimal` | `@Column(nullable=false,precision=19,scale=2)` |
| `imageUrl` | `String` | Không khai báo annotation trên trường; không tự suy ra NOT NULL/UNIQUE. |
| `active` | `boolean` | Không khai báo annotation trên trường; không tự suy ra NOT NULL/UNIQUE. |
| `createdAt` | `LocalDateTime` | Không khai báo annotation trên trường; không tự suy ra NOT NULL/UNIQUE. |

#### QuizResult → `quiz_results`

Nguồn: [src/main/java/com/petcare/domain/QuizResult.java](../../src/main/java/com/petcare/domain/QuizResult.java).

| Trường Java | Kiểu Java | Mapping/ràng buộc khai báo trực tiếp |
| --- | --- | --- |
| `id` | `Long` | `@Id @GeneratedValue(strategy = GenerationType.IDENTITY)` |
| `owner` | `User` | `@ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(nullable = false)` |
| `answers` | `QuizAnswers` | `@Embedded` |
| `strategyKey` | `String` | `@Column(nullable = false, length = 30)` |
| `strategyLabel` | `String` | `@Column(nullable = false, length = 100)` |
| `createdAt` | `LocalDateTime` | `@Column(nullable = false)` |
| `matches` | `List<QuizMatchSnapshot>` | `@ElementCollection @CollectionTable(name = "quiz_matches", joinColumns = @JoinColumn(name = "quiz_id")) @OrderColumn(name = "rank_index")` |

#### ServiceItem → `service_items`

Nguồn: [src/main/java/com/petcare/domain/ServiceItem.java](../../src/main/java/com/petcare/domain/ServiceItem.java).

| Trường Java | Kiểu Java | Mapping/ràng buộc khai báo trực tiếp |
| --- | --- | --- |
| `durationMinutes` | `Integer` | Không khai báo annotation trên trường; không tự suy ra NOT NULL/UNIQUE. |

#### Subscription → `subscriptions`

Nguồn: [src/main/java/com/petcare/domain/Subscription.java](../../src/main/java/com/petcare/domain/Subscription.java).

| Trường Java | Kiểu Java | Mapping/ràng buộc khai báo trực tiếp |
| --- | --- | --- |
| `id` | `Long` | `@Id @GeneratedValue(strategy = GenerationType.IDENTITY)` |
| `version` | `long` | `@Version` |
| `customer` | `User` | `@ManyToOne(fetch = FetchType.LAZY, optional = false)` |
| `ownedPet` | `OwnedPet` | `@ManyToOne(fetch = FetchType.LAZY)` |
| `carePackage` | `MonthlyCarePackage` | `@ManyToOne(fetch = FetchType.LAZY, optional = false)` |
| `startDate` | `LocalDate` | `@Column(nullable = false)` |
| `endDate` | `LocalDate` | `@Column(nullable = false)` |
| `remainingUses` | `int` | `@Column(nullable = false)` |
| `totalUses` | `int` | `@Column(nullable = false)` |
| `renewalPending` | `boolean` | `@Column(nullable = false, columnDefinition = "bit default 0")` |
| `stateName` | `SubscriptionStatus` | `@Enumerated(EnumType.STRING) @Column(nullable = false, length = 20)` |
| `sourceKey` | `String` | `@Column(name = "source_key", nullable = false, length = 100, updatable = false)` |
| `coveredServices` | `Set<ServiceItem>` | `@ManyToMany @JoinTable(name = "subscription_services", joinColumns = @JoinColumn(name = "subscription_id"), inverseJoinColumns = @JoinColumn(name = "service_id"))` |

#### SubscriptionGrant → `subscription_grants`

Nguồn: [src/main/java/com/petcare/domain/SubscriptionGrant.java](../../src/main/java/com/petcare/domain/SubscriptionGrant.java).

| Trường Java | Kiểu Java | Mapping/ràng buộc khai báo trực tiếp |
| --- | --- | --- |
| `id` | `Long` | `@Id` |
| `order` | `Order` | `@MapsId @OneToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "order_id")` |
| `subscription` | `Subscription` | `@ManyToOne(fetch = FetchType.LAZY, optional = false)` |

#### User → `users`

Nguồn: [src/main/java/com/petcare/domain/User.java](../../src/main/java/com/petcare/domain/User.java).

| Trường Java | Kiểu Java | Mapping/ràng buộc khai báo trực tiếp |
| --- | --- | --- |
| `id` | `Long` | `@Id @GeneratedValue(strategy = GenerationType.IDENTITY)` |
| `fullName` | `String` | `@Column(nullable = false, length = 100)` |
| `email` | `String` | `@Column(nullable = false, unique = true, length = 254)` |
| `password` | `String` | `@Column(nullable = false, length = 60)` |
| `phone` | `String` | `@Column(length = 20)` |
| `role` | `Role` | `@Enumerated(EnumType.STRING) @Column(nullable = false, length = 20)` |
| `createdAt` | `LocalDateTime` | `@Column(nullable = false, updatable = false)` |

#### VaccinationRecord → `vaccination_records`

Nguồn: [src/main/java/com/petcare/domain/VaccinationRecord.java](../../src/main/java/com/petcare/domain/VaccinationRecord.java).

| Trường Java | Kiểu Java | Mapping/ràng buộc khai báo trực tiếp |
| --- | --- | --- |
| `id` | `Long` | `@Id @GeneratedValue(strategy = GenerationType.IDENTITY)` |
| `version` | `long` | `@Version` |
| `ownedPet` | `OwnedPet` | `@ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "owned_pet_id", nullable = false)` |
| `vaccineName` | `String` | `@Column(nullable = false, length = 100)` |
| `scheduledDate` | `LocalDate` | `@Column(nullable = false)` |
| `administeredDate` | `LocalDate` | Không khai báo annotation trên trường; không tự suy ra NOT NULL/UNIQUE. |
| `annualDoseYear` | `Integer` | `@Column(updatable = false)` |
| `note` | `String` | `@Column(length = 2000)` |
| `stateName` | `VaccinationStatus` | `@Enumerated(EnumType.STRING) @Column(nullable = false, length = 20)` |

#### VetService → `vetservice_products`

Nguồn: [src/main/java/com/petcare/domain/VetService.java](../../src/main/java/com/petcare/domain/VetService.java).

| Trường Java | Kiểu Java | Mapping/ràng buộc khai báo trực tiếp |
| --- | --- | --- |
| `doctorName` | `String` | Không khai báo annotation trên trường; không tự suy ra NOT NULL/UNIQUE. |

#### Giá trị nhúng QuizMatchSnapshot (không phải entity)

Nguồn: [src/main/java/com/petcare/domain/QuizMatchSnapshot.java](../../src/main/java/com/petcare/domain/QuizMatchSnapshot.java).

| Trường | Kiểu | Annotation |
| --- | --- | --- |
| `petId` | `Long` | `` |
| `petName` | `String` | `@Column(length = 255, nullable = false)` |
| `scorePercent` | `double` | `` |
| `reasons` | `String` | `@Column(length = 2000, nullable = false)` |
| `explanation` | `String` | `@Column(length = 3000, nullable = false)` |

#### Giá trị nhúng QuizAnswers (không phải entity)

Nguồn: [src/main/java/com/petcare/dto/QuizAnswers.java](../../src/main/java/com/petcare/dto/QuizAnswers.java).

| Trường | Kiểu | Annotation |
| --- | --- | --- |
| `homeSize` | `HomeSize` | `@NotNull(message = "Vui lòng chọn diện tích nhà.") @Enumerated(EnumType.STRING) @Column(length = 20)` |
| `hasChildren` | `Boolean` | `@NotNull(message = "Vui lòng cho biết nhà có trẻ em hay không.")` |
| `activityLevel` | `Integer` | `@NotNull(message = "Vui lòng nhập mức vận động.") @Min(value = 1, message = "Mức lựa chọn phải từ 1 đến 5.") @Max(value = 5, message = "Mức lựa chọn phải từ 1 đến 5.")` |
| `freeHoursPerDay` | `Double` | `@NotNull(message = "Vui lòng nhập thời gian rảnh.") @DecimalMin(value = "0", message = "Thời gian phải từ 0 đến 24 giờ.") @DecimalMax(value = "24", message = "Thời gian không quá 24 giờ.")` |
| `budgetLevel` | `Integer` | `@NotNull(message = "Vui lòng nhập ngân sách.") @Min(value = 1, message = "Mức lựa chọn phải từ 1 đến 5.") @Max(value = 5, message = "Mức lựa chọn phải từ 1 đến 5.")` |
| `furAllergy` | `Boolean` | `@NotNull(message = "Vui lòng cho biết tình trạng dị ứng lông.")` |
| `experienceLevel` | `Integer` | `@NotNull(message = "Vui lòng nhập kinh nghiệm nuôi.") @Min(value = 1, message = "Mức lựa chọn phải từ 1 đến 5.") @Max(value = 5, message = "Mức lựa chọn phải từ 1 đến 5.")` |


<!-- END ENTITIES -->

### 2.3. Ràng buộc nghiệp vụ bổ sung, không đồng nhất với DDL

| Đối tượng | Quy tắc trong Java | Nguồn |
| --- | --- | --- |
| PetProfile | Các mức 1–5; giờ cần chăm sóc hữu hạn trong [0,25;24]; cập nhật hồ sơ đã lưu phải khớp version | [PetProfile.java](../../src/main/java/com/petcare/domain/PetProfile.java) |
| Product | Form kiểm tra loại và các trường tương ứng; sửa không đổi ProductType; tồn kho/trạng thái Pet do đơn quản lý | [ProductForm.java](../../src/main/java/com/petcare/dto/ProductForm.java), [ProductService.java](../../src/main/java/com/petcare/service/ProductService.java), Pet/Accessory |
| Cart/Order | Phụ kiện/gói có số lượng dương, không tràn int; Pet active/AVAILABLE luôn 1, bỏ qua quantity khi thêm, từ chối thêm trùng và sửa số lượng. Đọc giỏ Pet cũ chuẩn hóa 1; OrderItem mới kiểm tra bất biến, đơn lịch sử giữ nguyên dữ liệu/tiền. Accessory không vượt tồn; dịch vụ tắm tỉa/thú y đặt qua lịch; một loại gói mỗi đơn mới; địa chỉ không trắng, tối đa 1000 ký tự; số người nhận bắt buộc ở đơn mới, cùng quy tắc đăng ký qua PhoneNumber, chuẩn hóa rồi lưu bản sao | [Cart.java](../../src/main/java/com/petcare/domain/Cart.java), [Order.java](../../src/main/java/com/petcare/domain/Order.java), [purchase](../../src/main/java/com/petcare/domain/purchase), [PET-QUANTITY.md](../PET-QUANTITY.md) |
| OwnedPet/HealthRecord | Chủ phải CUSTOMER, ngày sinh không tương lai; sửa mô tả không đổi chủ/loài/ngày sinh. Ngày bản ghi không trước sinh, service không cho tương lai; cân nặng nếu có >0, tối đa 99999,99 kg, tối đa 2 số lẻ | [OwnedPet.java](../../src/main/java/com/petcare/domain/OwnedPet.java), [HealthRecord.java](../../src/main/java/com/petcare/domain/HealthRecord.java), [PetHealthService.java](../../src/main/java/com/petcare/service/PetHealthService.java) |
| Subscription | Khách CUSTOMER; ownedPet nếu có phải đúng chủ; quantity, số tháng, số lượt dương; sourceKey không trắng và ≤100; tập dịch vụ có ít nhất một dịch vụ đặt lịch đang hiển thị | [Subscription.java](../../src/main/java/com/petcare/domain/Subscription.java), [SubscriptionBenefits.java](../../src/main/java/com/petcare/domain/subscription/SubscriptionBenefits.java), [PackageCoverage.java](../../src/main/java/com/petcare/domain/subscription/PackageCoverage.java) |

## 3. Pattern thực sự có và bảng State

Nguồn đối chiếu: [patterns.md](../patterns.md), [oop-checklist.md](../oop-checklist.md), [uml-class-diagram.md](../uml-class-diagram.md). Các test dẫn ở đây là test hiện hữu; số ca thực chạy xem mục 9. Tên file trùng nhau như CompletedState phải đọc trong đúng package.

### 3.1. Danh mục pattern và bằng chứng

| Pattern | Lớp/file thực tế | Vấn đề giải quyết | Test chứng minh |
| --- | --- | --- | --- |
| State Order | [Order](../../src/main/java/com/petcare/domain/Order.java); [OrderState](../../src/main/java/com/petcare/domain/order/OrderState.java), AbstractOrderState, PendingState, ConfirmedState, ShippingState, CompletedState, CancelledState trong [domain/order](../../src/main/java/com/petcare/domain/order) | Vòng đời đơn, mở đúng hành động và quyết định hoàn kho khi hủy | [OrderStateTest](../../src/test/java/com/petcare/OrderStateTest.java)#verifiesEveryTransitionAndRejectsInvalidActions; [OrderServiceIntegrationTest](../../src/test/java/com/petcare/OrderServiceIntegrationTest.java) |
| State Appointment | [Appointment](../../src/main/java/com/petcare/domain/Appointment.java); AppointmentState, AbstractAppointmentState, BookedState, InProgressState, DoneState, CancelledState trong [domain/appointment](../../src/main/java/com/petcare/domain/appointment) | Không hoàn tất trước khi bắt đầu, không mở lại lịch kết thúc | [AppointmentStateTest](../../src/test/java/com/petcare/AppointmentStateTest.java)#testsWholeTransitionTable |
| State VaccinationRecord | [VaccinationRecord](../../src/main/java/com/petcare/domain/VaccinationRecord.java); VaccinationState, AbstractVaccinationState, ActiveVaccinationState, ScheduledState, DueSoonState, OverdueState, CompletedState trong [domain/vaccination](../../src/main/java/com/petcare/domain/vaccination) | Phân loại ngày đến hạn, không sửa mũi đã hoàn tất | [VaccinationStateTest](../../src/test/java/com/petcare/VaccinationStateTest.java)#scheduledChecksExactDateBoundaries, completionAndCapabilitiesCoverEveryState, reschedulingClassifiesNewDateFromEveryState |
| State Subscription | [Subscription](../../src/main/java/com/petcare/domain/Subscription.java); SubscriptionState, AbstractSubscriptionState, ActiveState, ExpiredState, CancelledState trong [domain/subscription](../../src/main/java/com/petcare/domain/subscription) | Quản lý dùng lượt, hết hạn, hủy, gia hạn | [SubscriptionStateTest](../../src/test/java/com/petcare/SubscriptionStateTest.java)#transitionTable, inclusiveExpiryAndLastUseAndRefund |
| Strategy Matching | MatchingStrategy, AbstractScoreStrategy, WeightedScoreStrategy, BudgetFirstStrategy trong [service/matching](../../src/main/java/com/petcare/service/matching); [MatchingService](../../src/main/java/com/petcare/service/MatchingService.java) chọn bean theo key | Hoán đổi bộ trọng số mà giữ lọc cứng và quy trình xếp hạng | [MatchingStrategyTest](../../src/test/java/com/petcare/MatchingStrategyTest.java)#strategiesReverseRankingForSameAnswers |
| Strategy Discount | DiscountStrategy, AbstractTierDiscount, BronzeDiscount, SilverDiscount, GoldDiscount, PlatinumDiscount, DiscountStrategyFactory trong [domain/discount](../../src/main/java/com/petcare/domain/discount); [LoyaltyPricingService](../../src/main/java/com/petcare/service/LoyaltyPricingService.java) | Giảm giá theo hạng với một quy tắc làm tròn chung | [LoyaltyDomainTest](../../src/test/java/com/petcare/LoyaltyDomainTest.java)#strategyUsesTierRate |
| Simple Factory Product | [ProductFactory](../../src/main/java/com/petcare/domain/factory/ProductFactory.java): Map ProductType → Function ProductForm→Product, tạo Pet/Accessory/GroomingService/VetService/MonthlyCarePackage | Tập trung tạo đúng subtype; controller không new từng loại | [ProductFactoryTest](../../src/test/java/com/petcare/ProductFactoryTest.java)#createsCorrectSubtype, calculatesExactPrice |
| Observer điểm/gói | [OrderCompletedEvent](../../src/main/java/com/petcare/event/OrderCompletedEvent.java), [AppointmentCompletedEvent](../../src/main/java/com/petcare/event/AppointmentCompletedEvent.java), [LoyaltyEventListener](../../src/main/java/com/petcare/event/LoyaltyEventListener.java), [SubscriptionEventListener](../../src/main/java/com/petcare/event/SubscriptionEventListener.java) | Tách hoàn tất đơn/lịch khỏi tích điểm/cấp gói, giữ nguyên tử | [LoyaltyIntegrationTest](../../src/test/java/com/petcare/LoyaltyIntegrationTest.java)#rollbackCompletionAlsoRollsBackPointsAndLedger; [SubscriptionIntegrationTest](../../src/test/java/com/petcare/SubscriptionIntegrationTest.java)#rollbackCompletionRollsBackGrantAndPoints |
| Observer tiêm | VaccinationRecord kế thừa AbstractAggregateRoot, [VaccinationStatusChangedEvent](../../src/main/java/com/petcare/event/VaccinationStatusChangedEvent.java), [VaccinationStatusChangedListener](../../src/main/java/com/petcare/event/VaccinationStatusChangedListener.java) | Chỉ ghi log chuyển sắp đến hạn/quá hạn sau commit | [PetHealthPersistenceTest](../../src/test/java/com/petcare/PetHealthPersistenceTest.java)#rollbackDoesNotLogUncommittedStatus |
| Template Method mua | [TypedPurchasePolicy](../../src/main/java/com/petcare/domain/purchase/TypedPurchasePolicy.java).validate() final gọi validateQuantity(); lớp con Pet/Accessory/Appointment/PackagePurchasePolicy | Bắt buộc kiểm tra chung trước kiểm tra riêng từng loại | [CartPurchaseTest](../../src/test/java/com/petcare/CartPurchaseTest.java)#hiddenProductAndNonPositiveQuantityAreRejected |
| Template Method chấm điểm | [AbstractScoreStrategy](../../src/main/java/com/petcare/service/matching/AbstractScoreStrategy.java).match()/score() gọi hook weight() của hai strategy | Tái dùng lọc/chấm/sắp xếp, chỉ thay trọng số; match() không final nên chưa khóa khung bằng ngôn ngữ | [MatchingStrategyTest](../../src/test/java/com/petcare/MatchingStrategyTest.java)#scoreBreakdownAddsUpAndTiesUseId |
| Adapter/chính sách mua có thể thay thế | [ProductPurchasePolicy](../../src/main/java/com/petcare/domain/purchase/ProductPurchasePolicy.java), TypedPurchasePolicy và các lớp con trong [purchase](../../src/main/java/com/petcare/domain/purchase); PurchasePolicies là registry | Chuẩn hóa validate/consume/restore, unproxy Hibernate và thao tác entity theo kiểu | [CartPurchaseTest](../../src/test/java/com/petcare/CartPurchaseTest.java)#accessoryAggregatesQuantityAndRestoresStock |
| Repository (pattern truy cập dữ liệu, không GoF) | 15 interface repository chính trong [repository](../../src/main/java/com/petcare/repository), ví dụ OrderRepository/ProductRepository kế thừa JpaRepository | Tách truy vấn khỏi controller/service, projection và kiểm thử persistence | [OrderSummaryRepositoryTest](../../src/test/java/com/petcare/OrderSummaryRepositoryTest.java)#summaryContainsSnapshotMoneyLineCountAndStateActionsWithoutLoadingEntities |

Các registry đi kèm: `OrderStateFactory`, `AppointmentStateFactory`, `VaccinationStateFactory`, `SubscriptionStates`, `DiscountStrategyFactory`, `PurchasePolicies`. Đây là ánh xạ khóa → hành vi; không gọi tất cả là GoF Factory Method. **Không tìm thấy Builder hoặc Decorator nghiệp vụ** trong source hiện tại; không suy ra từ constructor/static create/record/Lombok. Voucher là phép tính thêm trong LoyaltyPricingService, không bọc DiscountStrategy. `VaccinationScheduleTemplate` là lớp final sinh lịch từ dữ liệu, không phải Template Method chỉ vì có chữ Template. `MutableClock` kế thừa Clock, không đủ cơ sở gán là Decorator. Nguồn: các file nêu trên và [patterns.md](../patterns.md).

Để viết chương OOP, bằng chứng trực tiếp là: **đóng gói** qua Cart.getItems() trả unmodifiableList và LoyaltyAccount chỉ đổi điểm qua hành vi; **kế thừa** qua Product/ServiceItem và các lớp con; **đa hình** qua Product.calculatePrice(), Order.getState().confirm() và MatchingStrategy.match(); **trừu tượng** qua abstract Product, interface MatchingStrategy/DiscountStrategy. File và test tương ứng nằm trong bảng trên, đối chiếu [oop-checklist.md](../oop-checklist.md). Không lấy setter DTO làm bằng chứng bảo vệ bất biến nghiệp vụ.

### 3.2. State Order - toàn bộ hành động

`Lỗi` = `InvalidStateTransitionException`, giữ trạng thái cũ khi transaction rollback. Nguồn: [OrderState.java](../../src/main/java/com/petcare/domain/order/OrderState.java), toàn bộ concrete State trong [domain/order](../../src/main/java/com/petcare/domain/order), [OrderService.java](../../src/main/java/com/petcare/service/OrderService.java).

| Hiện tại | confirm | ship | complete | cancel |
| --- | --- | --- | --- | --- |
| PENDING | CONFIRMED | Lỗi | Lỗi | CANCELLED, không hoàn kho |
| CONFIRMED | Lỗi | SHIPPING | Lỗi | CANCELLED, hoàn kho |
| SHIPPING | Lỗi | Lỗi | COMPLETED | Lỗi |
| COMPLETED | Lỗi | Lỗi | Lỗi | Lỗi |
| CANCELLED | Lỗi | Lỗi | Lỗi | Lỗi |

Đơn mới PENDING. Checkout chỉ kiểm tra và chụp giá, chưa giữ/trừ kho. Confirm khóa đơn/sản phẩm, kiểm tra toàn bộ dòng rồi mới tiêu thụ: Pet → SOLD, phụ kiện trừ tồn. Complete phát event tích điểm/cấp gói cùng transaction. Staff/Admin confirm/ship/complete; chủ đơn hoặc Staff/Admin có thể cancel theo State. Sửa form catalog không được ghi đè tồn kho/trạng thái. Test: OrderStateTest, OrderServiceIntegrationTest, SubscriptionIntegrationTest.

### 3.3. State Appointment - toàn bộ hành động

Nguồn: [AppointmentState.java](../../src/main/java/com/petcare/domain/appointment/AppointmentState.java), [Appointment.java](../../src/main/java/com/petcare/domain/Appointment.java), [AppointmentService.java](../../src/main/java/com/petcare/service/AppointmentService.java).

| Hiện tại | book | start | finish | cancel |
| --- | --- | --- | --- | --- |
| Chưa khởi tạo | BOOKED (trong create) | Không có đối tượng hợp lệ để gọi | Không có đối tượng hợp lệ để gọi | Không có đối tượng hợp lệ để gọi |
| BOOKED | Lỗi | IN_PROGRESS | Lỗi | CANCELLED |
| IN_PROGRESS | Lỗi | Lỗi | DONE | Lỗi |
| DONE | Lỗi | Lỗi | Lỗi | Lỗi |
| CANCELLED | Lỗi | Lỗi | Lỗi | Lỗi |

Mỗi ô Lỗi ở trạng thái đã khởi tạo ném InvalidStateTransitionException. `book` không cho đặt lại đối tượng cũ. State không tự kiểm tra giờ làm việc hay mốc hủy 2 giờ; service/policy bổ sung ở mục 6. Không có kiểm tra “đã tới giờ hẹn” trong start() hoặc “đã hết thời lượng” trong finish(); không mô tả thêm điều kiện này. Finish phát AppointmentCompletedEvent; cancel hoàn lượt gói nếu lịch có dùng gói. Test: AppointmentStateTest, AppointmentPolicyTest, AppointmentWebTest.

### 3.4. State VaccinationRecord - toàn bộ hành động

Đặt `d = DAYS.between(today, scheduledDate)`, ngưỡng `k=dueSoonDays` mặc định 7. Nguồn: [domain/vaccination](../../src/main/java/com/petcare/domain/vaccination), [VaccinationRecord.java](../../src/main/java/com/petcare/domain/VaccinationRecord.java), [VaccinationService.java](../../src/main/java/com/petcare/service/VaccinationService.java).

| Hiện tại | checkTime(today) | complete(date,today) | reschedule(newDate,today,k) |
| --- | --- | --- | --- |
| SCHEDULED | d>k → SCHEDULED; 0≤d≤k → DUE_SOON; d<0 → OVERDUE | COMPLETED nếu ngày hợp lệ | Phân loại lại ngày mới như SCHEDULED, ra SCHEDULED/DUE_SOON/OVERDUE |
| DUE_SOON | today>scheduledDate → OVERDUE; còn lại giữ DUE_SOON | COMPLETED nếu ngày hợp lệ | Phân loại lại ngày mới, ra SCHEDULED/DUE_SOON/OVERDUE |
| OVERDUE | Giữ OVERDUE | COMPLETED nếu ngày hợp lệ | Phân loại lại ngày mới, ra SCHEDULED/DUE_SOON/OVERDUE |
| COMPLETED | Giữ COMPLETED | Lỗi chuyển trạng thái | Lỗi chuyển trạng thái |

Ngày hoàn tất không null, không trước ngày sinh và không sau today; sai ngày là IllegalArgumentException. Domain reschedule cấm null/trước sinh; service còn cấm trước today và yêu cầu version khớp, nên qua web không dời thành OVERDUE tại thời điểm thao tác. State.reschedule trả SCHEDULED trung gian; entity phân loại ngay theo ngày mới và chỉ phát event cho trạng thái cuối. DUE_SOON/OVERDUE không tự lùi khi clock lùi; chỉ chủ động reschedule mới phân loại lại. Bằng chứng: VaccinationStateTest; PetHealthWebTest; PetHealthPersistenceTest. Scheduler lúc **01:00 Asia/Ho_Chi_Minh**, save các bản ghi đổi State để phát domain event. Listener `@TransactionalEventListener` ghi log sau commit, không gửi email/SMS.

Lịch mẫu sinh cho DOG/CAT, mốc 6/8/12 tuần và nhắc năm từ mốc 12 tuần; `annual-booster-years=3`. Loài ngoài registry không tự sinh lịch. Mũi nhắc hoàn tất có thể sinh năm kế tiếp, giữ chu kỳ gốc dù tiêm trễ/dời lịch; service khóa OwnedPet và kiểm tra mũi kế tiếp đã tồn tại. Nguồn: [VaccinationScheduleTemplate.java](../../src/main/java/com/petcare/domain/vaccination/VaccinationScheduleTemplate.java), [VaccinationProperties.java](../../src/main/java/com/petcare/config/VaccinationProperties.java), [VaccinationScheduleTemplateTest.java](../../src/test/java/com/petcare/VaccinationScheduleTemplateTest.java).

Chi tiết đăng ký muộn: [VaccinationScheduleTemplate.java](../../src/main/java/com/petcare/domain/vaccination/VaccinationScheduleTemplate.java) bỏ mũi cơ bản đã qua, chỉ giữ mũi nhắc năm gần nhất đã tới hạn (nếu có) và số mũi tương lai theo cấu hình (mặc định 3); không tự coi mũi cũ là đã tiêm.

### 3.5. State Subscription - toàn bộ hành động và điều kiện

Đặt `t=today`, `r=remainingUses`, `e=endDate`. `usable(t)` yêu cầu ACTIVE, r>0, startDate≤t≤e. `due(t)` là t>e hoặc r=0. `canRenew(t)` là EXPIRED hoặc ACTIVE và t≥e−7 ngày. Cần ghi đúng biểu thức `>= endDate.minusDays(7)`; không đổi thành số ngày bao hàm khác. Nguồn: [Subscription.java](../../src/main/java/com/petcare/domain/Subscription.java), [domain/subscription](../../src/main/java/com/petcare/domain/subscription).

| Hiện tại | useOnce(t) | expire(t) | cancel() | renew(t,quantity,benefits) |
| --- | --- | --- | --- | --- |
| ACTIVE | usable và r>1 → ACTIVE; usable và r=1 → EXPIRED; còn lại lỗi | due → EXPIRED; chưa due → lỗi | CANCELLED nếu không renewalPending; đang chờ → lỗi | ACTIVE nếu canRenew hoặc đã renewalPending, đồng thời quantity/quyền lợi hợp lệ; còn lại lỗi |
| EXPIRED | Lỗi | Lỗi | CANCELLED nếu không renewalPending; đang chờ → lỗi | ACTIVE nếu quantity/quyền lợi hợp lệ |
| CANCELLED | Lỗi | Lỗi | Lỗi | Lỗi |

Hành động bổ sung ở entity (không nằm trong interface State):

| Hành động | Điều kiện | Hiệu ứng/trạng thái sau | Không hợp lệ |
| --- | --- | --- | --- |
| create/createFromBenefits | Khách, ngày, quyền lợi, quantity, khóa nguồn hợp lệ | ACTIVE, ngày và lượt theo mục 5 | PurchaseException hoặc lỗi kiểm tra quyền lợi |
| requestRenewal(t) | !renewalPending và canRenew(t) | Giữ State, renewalPending=true | Gói CANCELLED/chưa đến hạn/đã có đơn chờ → lỗi |
| releaseRenewal() | Không kiểm tra State trong domain | Giữ State, renewalPending=false | Service chỉ dùng khi giải phóng đơn gia hạn |
| restoreUse(t), ACTIVE | r<totalUses | r+1, giữ ACTIVE | r≥totalUses → lỗi |
| restoreUse(t), EXPIRED | r<totalUses | r+1; t≤e → ACTIVE; t>e giữ EXPIRED | r≥totalUses → lỗi |
| restoreUse(t), CANCELLED | r<totalUses | r+1 nhưng giữ CANCELLED | r≥totalUses → lỗi |

Service chỉ hoàn khi lịch CANCELLED, có subscription và chưa đánh dấu hoàn; không có route khách gọi restoreUse trực tiếp. Giữ CANCELLED khi hoàn lượt không có nghĩa lời gọi bị từ chối. Test: SubscriptionStateTest#transitionTable, inclusiveExpiryAndLastUseAndRefund, refundNeverRevivesCancelledOrTimeExpiredPackage, renewalBoundaryPreservesUnusedRightsAndUsesCalendarMonths; SubscriptionIntegrationTest.

## 4. Thuật toán ghép đôi: công thức và đối chiếu tài liệu

Nguồn chính: [AbstractScoreStrategy.java](../../src/main/java/com/petcare/service/matching/AbstractScoreStrategy.java), [MatchCriterion.java](../../src/main/java/com/petcare/service/matching/MatchCriterion.java), [WeightedScoreStrategy.java](../../src/main/java/com/petcare/service/matching/WeightedScoreStrategy.java), [BudgetFirstStrategy.java](../../src/main/java/com/petcare/service/matching/BudgetFirstStrategy.java), [MatchingProperties.java](../../src/main/java/com/petcare/config/MatchingProperties.java), [HomeSize.java](../../src/main/java/com/petcare/dto/HomeSize.java), [application.properties](../../src/main/resources/application.properties).

Ứng viên phải active=true, status=AVAILABLE, có PetProfile; repository JOIN FETCH profile và lọc active/AVAILABLE, strategy kiểm tra lại. Đồng thời phải đạt: có trẻ em ⇒ childFriendly; dị ứng ⇒ sheddingLevel≤2; nhà SMALL ⇒ spaceNeed≤2. Các điều kiện kết hợp AND, **không nới lọc** khi ít kết quả. Nguồn: [MatchingPetRepository.java](../../src/main/java/com/petcare/repository/MatchingPetRepository.java), AbstractScoreStrategy.eligible().

```text
H(SMALL, MEDIUM, LARGE) = (2, 3, 5)
capacity(a,n) = 1 - max(0,n-a)/4
normalizedWeight_i = weight_i / Σ weight_i
points_i = (normalizedWeight_i * 100) * fit_i
scorePercent = Σ points_i
```

| Tiêu chí | fit chính xác | weighted | budget-first |
| --- | --- | ---: | ---: |
| SIZE | capacity(H, sizeLevel) | 10 | 10 |
| SPACE | capacity(H, spaceNeed) | 15 | 15 |
| ACTIVITY | 1 − abs(activityLevel−energyLevel)/4 | 20 | 20 |
| TIME | min(1, freeHoursPerDay/timeNeedHoursPerDay) | 20 | 20 |
| BUDGET | capacity(budgetLevel, careCostLevel) | 20 | 60 |
| EXPERIENCE | capacity(experienceLevel, experienceNeeded) | 10 | 10 |
| SHEDDING | Dị ứng: 1−(sheddingLevel−1)/4; không dị ứng: 1 | 5 | 5 |
| Tổng trọng số thô | Chuẩn hóa riêng từng strategy | 100 | 140 |

Mặc định key `weighted`; key khác là `budget-first`, nhân riêng trọng số BUDGET với hệ số 3. Ngân sách là mức khả năng chi chăm sóc 1–5, không phải giá mua Pet. Thừa khả năng không bị phạt trong capacity; vận động đo chênh lệch hai chiều. Input giờ rảnh [0,24], hồ sơ timeNeed [0,25;24] nên không chia cho 0 với dữ liệu được xác thực. Trọng số phải hữu hạn và >0, multiplier hữu hạn >1, tổng mỗi strategy hữu hạn >0. Nguồn: MatchingProperties, [QuizAnswers.java](../../src/main/java/com/petcare/dto/QuizAnswers.java), PetProfile.

Chia trọng số trước khi nhân 100. Điểm >100 nhưng ≤100+7×ULP(100) được đưa về 100; điểm không hữu hạn/ngoài miền thực bị [MatchResult.java](../../src/main/java/com/petcare/dto/MatchResult.java) từ chối. Xếp điểm **thô** giảm dần, sau đó ID tăng dần (null cuối), cuối cùng tên Pet tăng dần; [MatchingService.java](../../src/main/java/com/petcare/service/MatchingService.java) limit(3). UI định dạng không đổi thứ hạng; điểm hiển thị HALF_UP 2 số lẻ. Công thức lưu trong bản chụp vẫn có hiệu chỉnh làm tròn khi cần; [MatchComponent.java](../../src/main/java/com/petcare/dto/MatchComponent.java) và MatchResult vẫn chịu trách nhiệm tạo giải thích. Lịch sử lưu snapshot; khách dùng session, tài khoản đăng nhập lưu DB theo chủ, truy cập chi tiết người khác trả 404.

Từ 03/12/2026, template chung [matching/results.html](../../src/main/resources/templates/matching/results.html) của `/quiz/results` (kể cả **Kết quả quiz gần nhất**) và `/quiz/history/{id}` không hiển thị thẻ đáp án/cách tính điểm, tiêu đề “Vì sao được điểm này?” và mục công thức/điểm thành phần. Thứ tự, phần trăm, thanh tiến độ, danh sách lý do, liên kết và nhãn **Không còn bán** giữ nguyên. Công thức vẫn nằm trong [matching-algorithm.md](../matching-algorithm.md) và `MatchingStrategyTest`, chỉ không còn hiển thị cho người dùng. `QuizReport.strategyLabel()`, `createdAt()`, `answers()` và `QuizReport.Entry.explanation()` không còn được template dùng trực tiếp; vẫn giữ nguyên các trường/phương thức này và dữ liệu lưu. Bảng lịch sử tiếp tục dùng `QuizSummary.strategyLabel/createdAt`, không thay đổi.

Đối chiếu [docs/matching-algorithm.md](../matching-algorithm.md): **khớp** công thức, trọng số, hệ số ngân sách, lọc cứng, top 3, validation và nguyên tắc snapshot. Tài liệu mô tả hòa điểm theo ID nhưng **chưa nói thêm tie-break cuối bằng tên và null ID xếp cuối** như code. Đây là chi tiết bổ sung, không làm thay đổi thứ hạng giữa các Pet persist có ID khác nhau. Các số test 333/356 trong tài liệu là lịch sử, không phải tổng hiện tại. Test chính: MatchingStrategyTest (đảo thứ hạng, lọc, biên, scale trọng số, miền điểm), MatchingServiceTest (Clock), MatchingWebTest (lịch sử, quyền, CSRF, làm tròn).

## 5. Khách hàng thân thiết và gói chăm sóc

### 5.1. Điểm, hạng và voucher

Nguồn: [LoyaltyService.java](../../src/main/java/com/petcare/service/LoyaltyService.java), [LoyaltyAccount.java](../../src/main/java/com/petcare/domain/LoyaltyAccount.java), [LoyaltyProperties.java](../../src/main/java/com/petcare/config/LoyaltyProperties.java), [LoyaltyPricingService.java](../../src/main/java/com/petcare/service/LoyaltyPricingService.java), [AbstractTierDiscount.java](../../src/main/java/com/petcare/domain/discount/AbstractTierDiscount.java), [application.properties](../../src/main/resources/application.properties).

- Chỉ khi Order COMPLETED hoặc Appointment DONE mới tích: `points = finalAmount.divideToIntegralValue(10000).longValueExact()`, tức **mỗi 10.000 VNĐ thực trả được 1 điểm**, bỏ phần lẻ. Dùng finalAmount sau giảm, không dùng tổng trước giảm; lịch gói 0 VNĐ có số điểm cộng bằng 0. Không tích ở checkout/confirm.
- `totalPoints` dùng xếp hạng; `currentPoints` là số dư có thể tiêu. Credit cộng cả hai có chống tràn long. Tiêu/điều chỉnh âm chỉ giảm currentPoints, không hạ totalPoints. Cấu hình ngưỡng hiện hành được tính ngay khi đọc, không cần cập nhật hàng loạt cột tier; giá đơn/lịch đã chốt không đổi theo hạng mới.
- Giảm theo hạng: `discount = HALF_UP(amount*rate,2)`, số sau giảm `HALF_UP(amount-discount,2)`. Sau đó, với đơn hàng có voucher: trừ `min(afterTier,10000)`. Không âm số tiền phải trả.
- **100 điểm → một voucher 10.000 VNĐ** cho đơn kế tiếp, chỉ giữ một voucher chưa dùng; thiếu 100 hoặc còn voucher thì từ chối. Voucher không áp dụng lịch hẹn. Khi chốt đơn, tự tiêu voucher nếu khoản giảm >0; không có bước người dùng nhập mã. Code hiện tại không hoàn lại voucher khi hủy đơn; không mô tả voucher có hạn sử dụng vì entity chỉ lưu boolean voucherAvailable.
- ADMIN điều chỉnh điểm khác 0, lý do sau strip dài 1–800 ký tự; âm không vượt số dư. Có ledger PointTransaction, sourceKey cho EARN là `EARN:ORDER:id`/`EARN:APPOINTMENT:id`; khóa tài khoản và UNIQUE chống lặp. REDEEM/ADJUST dùng UUID trong sourceKey. Observer đồng bộ MANDATORY giữ nguyên tử khi rollback.

| Mã hạng | Nhãn cấu hình | totalPoints mặc định | Giảm |
| --- | --- | --- | ---: |
| BRONZE | Đồng | 0–499 | 0% |
| SILVER | Bạc | 500–1999 | 3% |
| GOLD | Vàng | 2000–4999 | 5% |
| PLATINUM | **Kim cương** | ≥5000 | 10% |

Giữ tên nhãn **Kim cương** theo code dù mã enum là PLATINUM; không tự đổi thành “Bạch kim”. Test: [LoyaltyDomainTest](../../src/test/java/com/petcare/LoyaltyDomainTest.java), [LoyaltyIntegrationTest](../../src/test/java/com/petcare/LoyaltyIntegrationTest.java), [LoyaltyReviewIntegrationTest](../../src/test/java/com/petcare/LoyaltyReviewIntegrationTest.java).

### 5.2. Quyền lợi gói và dùng/hoàn lượt

Nguồn: [SubscriptionService.java](../../src/main/java/com/petcare/service/SubscriptionService.java), [Subscription.java](../../src/main/java/com/petcare/domain/Subscription.java), [OrderItem.java](../../src/main/java/com/petcare/domain/OrderItem.java), [Appointment.java](../../src/main/java/com/petcare/domain/Appointment.java), [SubscriptionEventListener.java](../../src/main/java/com/petcare/event/SubscriptionEventListener.java), [STAGE8.md](../STAGE8.md).

1. Mua mới/gia hạn chụp **ID gói, số lượt, số tháng, tập dịch vụ** ngay khi tạo OrderItem, cùng unitPrice. Không đọc quyền lợi danh mục mới lúc cấp nếu snapshot đã tồn tại. Snapshot thiếu hoàn toàn ở dữ liệu cũ dùng cấu hình hiện hành; snapshot tồn tại nhưng rỗng/không còn dịch vụ hợp lệ bị từ chối, không tự vá bằng danh mục mới. Snapshot dịch vụ giữ tham chiếu ID, không đóng băng tên/giá/trạng thái mọi ServiceItem.
2. Chỉ cấp khi hoàn tất đơn. Listener cấp gói có `@Order(-10)`, chạy trước listener điểm, cùng transaction. Mỗi **đơn vị** mua mới là một Subscription, dù dòng hàng quantity>1. Đơn mới chỉ một loại gói; các đơn cũ nhiều loại vẫn được cấp đủ các dòng. Khóa source `ORDER:id:ITEM:itemId`, thêm `:UNIT:n` nếu quantity>1. Biên nhận SubscriptionGrant ghi sau toàn lô, PK order_id.
3. startDate là ngày hoàn tất đơn; `endDate=start.plusMonths(durationMonths).minusDays(1)`, bao gồm cả ngày cuối. Lượt tổng = includedUses×quantity ở domain; service cấp từng suất với quantity=1. Hết lượt cuối chuyển EXPIRED ngay; quá ngày cuối cũng hết hiệu lực. Scheduler mặc định **01:10 Asia/Ho_Chi_Minh**, mỗi gói một transaction ngắn; nguồn [SubscriptionScheduler.java](../../src/main/java/com/petcare/scheduler/SubscriptionScheduler.java).
4. Khi book lịch, khóa khách và từng gói; chỉ chọn gói chung `ownedPet==null`, ACTIVE còn lượt, còn hạn **cả hôm nay và ngày hẹn**, chứa đúng service ID. Ưu tiên endDate sớm nhất rồi ID nhỏ nhất. Preview chỉ đọc; POST kiểm tra lại dưới khóa. Hết lượt sau preview có thể khiến POST tính phí thường, không trừ âm.
5. Trừ **một lượt ngay lúc đặt lịch**, cùng giao dịch save Appointment; lịch ghi subscription và `price=discountAmount=finalAmount=0`. Không có gói thì tính giá/giảm hạng thường, không dùng voucher lịch hẹn. Lịch lưu tên/loài nên gói riêng theo ownedPet không được tự áp dụng theo tên trùng.
6. Hủy lịch hợp lệ: service khóa lịch, chỉ hoàn một lượt khi chưa có cờ `subscriptionUseRefunded`; đánh dấu cờ trong cùng transaction. Rollback lịch rollback lượt. EXPIRED vì hết lượt có thể trở lại ACTIVE nếu chưa quá ngày; gói đã hủy hoặc quá ngày không hồi sinh. Không hoàn vượt totalUses.
7. Gia hạn được đề nghị khi EXPIRED hoặc t≥endDate−7 ngày; chỉ một yêu cầu đang chờ. Tạo đơn riêng, không xóa giỏ; `renewalPending` chốt điều kiện, không cộng quyền lợi cho tới khi nhân viên hoàn tất. Hủy đơn giải phóng cờ; gói có đơn gia hạn chờ không được hủy. CANCELLED phải mua mới.
8. Nếu chưa quá ngày hết hạn: cộng lượt mới vào lượt còn, nối tháng từ endDate+1. Nếu đã quá ngày: bắt đầu lại today, bỏ lượt cũ còn dư; totalUses vẫn tăng thêm lượt mới theo code. Tập dịch vụ bị thay toàn bộ bằng snapshot mới và áp dụng cả cho lượt còn cũ. Gia hạn hiện tại mua quantity=1.
9. Tương thích cũ: có biên nhận hoặc sourceKey `ORDER:id` được hiểu toàn lô đã cấp nguyên tử; không tự chia lại gói cũ hoặc xử lý dữ liệu bị sửa tay dở dang.

Test: [SubscriptionIntegrationTest.java](../../src/test/java/com/petcare/SubscriptionIntegrationTest.java) - purchaseSnapshotsPackageUsesMonthsAndServicesBeforeCatalogChanges, legacyMissingSnapshotFallsBackToCurrentBenefits, concurrentLastUseNeverNegativeAndDoubleCancellationRefundsOnce, bookingAndCancellationRollbackTogetherWithUses, postRechecksPackageAfterPreviewAndDoesNotUseTheSameLastUseTwice; [PackageCoverageValidationTest.java](../../src/test/java/com/petcare/PackageCoverageValidationTest.java).

## 6. Đặt lịch dịch vụ: giờ, hủy và chống trùng

Nguồn: [AppointmentHours.java](../../src/main/java/com/petcare/config/AppointmentHours.java), [AppointmentPolicy.java](../../src/main/java/com/petcare/service/AppointmentPolicy.java), [AppointmentService.java](../../src/main/java/com/petcare/service/AppointmentService.java), [AppointmentRepository.java](../../src/main/java/com/petcare/repository/AppointmentRepository.java), [AppointmentServices.java](../../src/main/java/com/petcare/domain/appointment/AppointmentServices.java), [application.properties](../../src/main/resources/application.properties).

| Quy tắc | Hành vi chính xác |
| --- | --- |
| Giờ mở cửa | 08:00–18:00, thứ Hai–thứ Bảy, không Chủ nhật; cấu hình qua petcare.appointments.* |
| Múi giờ/clock | AppointmentPolicy dùng Clock inject, quy về Asia/Ho_Chi_Minh |
| Thời lượng | >0 và không vượt toàn cửa sổ làm việc (mặc định 600 phút); end=start+duration; phải cùng ngày, start≥open, end≤close |
| Quá khứ | start<now bị từ chối; start==now được policy chấp nhận |
| Sinh slot | UI sinh bước 30 phút mặc định, slotMinutes hợp lệ 1–600; POST kiểm tra cửa sổ/trùng nhưng **không bắt buộc start chia hết bước 30 phút** |
| Dịch vụ | Chỉ Product đang active có type GROOMING hoặc VET; gói tháng mua qua giỏ, không book như một dịch vụ |
| Nhân viên | Người nhận lịch phải role STAFF; mọi STAFF được nhận cả hai loại; ADMIN quản lý lịch nhưng không được chọn làm nhân viên thực hiện |
| Chống trùng | Cùng staff, bất kỳ lịch nào khác CANCELLED, `existing.start < new.end AND existing.end > new.start`; khoảng [start,end), nối đuôi được phép; DONE cũng không bị loại khỏi truy vấn trùng |
| Phạm vi chống trùng | Theo staff, không có điều kiện tránh trùng riêng cho customer/pet hoặc tài nguyên phòng |
| Hủy CUSTOMER | Chính chủ, State BOOKED, start≥now+2 giờ; đúng 2 giờ được hủy, 1:59:59 không được |
| Hủy STAFF/ADMIN | STAFF chỉ lịch được giao, ADMIN mọi lịch; BOOKED mới hủy; không áp dụng mốc 2 giờ |
| Bắt đầu/hoàn tất | Theo State và quyền được giao; không thêm ràng buộc phải tới startTime/endTime trong code hiện tại |
| Lưu giá | Chụp giá/thời lượng lúc book, không tính lại khi sửa danh mục; giảm hạng/gói như mục 5 |

Thao tác book nằm trong transaction; khóa User khách → User nhân viên → Product dịch vụ, rồi kiểm tra lại countOverlaps trước save. Khóa **hàng nhân viên chung** khiến hai transaction cùng nhân viên tuần tự qua bước kiểm tra/save, thay vì chỉ khóa những lịch đã tồn tại. Thao tác sửa State khóa khách → nhân viên → lịch; @Version bổ sung phát hiện ghi đè. Không có constraint SQL “không giao khoảng thời gian” riêng. Test: [AppointmentPolicyTest](../../src/test/java/com/petcare/AppointmentPolicyTest.java) kiểm tra đúng 2 giờ, rìa mở/đóng và khoảng nối đuôi; [AppointmentWebTest](../../src/test/java/com/petcare/AppointmentWebTest.java)#concurrentBookingAllowsOnlyOneCustomerForTheSameStaffAndTime, cancellationCutoffAndOwnershipAreEnforcedAtPostBoundary, overlapBoundarySameStaffDifferentStaffAndCancellationReleaseSlot.

## 7. Đồng thời, giao dịch và nhất quán

| Cơ chế | Nơi dùng và ý nghĩa | Bằng chứng |
| --- | --- | --- |
| @Transactional | OrderService, CartService, ProductService, LoyaltyService, SubscriptionService; các method ghi của AppointmentService, MatchingService, PetHealthService, OwnedPetService, VaccinationService; VaccinationScheduler, DemoDataRunner. Nhiều service đọc dùng readOnly=true và override ở method ghi | Các file trong [service](../../src/main/java/com/petcare/service), [scheduler](../../src/main/java/com/petcare/scheduler), [DemoDataRunner.java](../../src/main/java/com/petcare/config/DemoDataRunner.java) |
| @Version | **9 khai báo**: Product, PetProfile, Cart, Order, Appointment, OwnedPet, VaccinationRecord, LoyaltyAccount, Subscription. Các subtype Product kế thừa version; không tự cộng thêm khai báo | Các entity ở mục 2; [source-inventory.json](source-inventory.json) |
| Khóa DB dùng chung | CommerceLocks.lock: flush thay đổi trước đó → find → refresh với PESSIMISTIC_WRITE, đọc mới nhất dưới khóa. products() khử trùng và khóa ID tăng dần. Đây là khóa hàng DB, không phải synchronized toàn ứng dụng | [CommerceLocks.java](../../src/main/java/com/petcare/service/CommerceLocks.java) |
| Tồn kho/Pet | Checkout khóa khách + sản phẩm; confirm khóa đơn + các sản phẩm, kiểm tra toàn đơn trước tiêu thụ; cancel CONFIRMED hoàn kho trong cùng transaction. Không giữ hàng ở PENDING | [OrderService.java](../../src/main/java/com/petcare/service/OrderService.java), [purchase](../../src/main/java/com/petcare/domain/purchase), OrderServiceIntegrationTest |
| Form catalog | ProductService so version dưới khóa; ProductType bất biến sau tạo; updateCatalog của Pet/Accessory không ghi status/stockQuantity. PetProfile kiểm tra version riêng | [ProductService.java](../../src/main/java/com/petcare/service/ProductService.java), [Pet.java](../../src/main/java/com/petcare/domain/Pet.java), [Accessory.java](../../src/main/java/com/petcare/domain/Accessory.java), [PetProfile.java](../../src/main/java/com/petcare/domain/PetProfile.java) |
| Lịch hẹn | Khóa hàng nhân viên làm điểm tuần tự trước countOverlaps; State/cờ hoàn gói cùng transaction | AppointmentService, AppointmentRepository, AppointmentWebTest |
| Sức khỏe | Sửa hồ sơ khóa OwnedPet và kiểm tra version; reschedule/complete tiêm khóa OwnedPet rồi VaccinationRecord; sinh mũi nhắc kế tiếp kiểm tra tồn tại dưới khóa cùng chủ thể | [PetHealthService.java](../../src/main/java/com/petcare/service/PetHealthService.java), [VaccinationService.java](../../src/main/java/com/petcare/service/VaccinationService.java), PetHealthPersistenceTest |
| Điểm | Khóa User trước mở/tìm thẻ, khóa LoyaltyAccount; sourceKey UNIQUE chống tích trùng; redeem không âm điểm; read danh sách không ghi đồng bộ hạng | [LoyaltyAccounts.java](../../src/main/java/com/petcare/service/LoyaltyAccounts.java), LoyaltyService, LoyaltyReviewIntegrationTest |
| Gói | Khóa đơn trước cấp, khóa khách/gói; sourceKey UNIQUE và biên nhận order_id chống phát lại; cờ hoàn lượt ở Appointment chống hoàn hai lần | SubscriptionService, Subscription/SubscriptionGrant, SubscriptionIntegrationTest |
| Event nguyên tử | LoyaltyEventListener và SubscriptionEventListener dùng @EventListener, propagation MANDATORY, đồng bộ trong transaction nguồn. Listener tiêm dùng @TransactionalEventListener sau commit | [event](../../src/main/java/com/petcare/event) |
| Clock demo | MutableClock dùng khóa đồng bộ trong RAM; DemoDateService điều phối tiến ngày và rollback khi scheduler lỗi, NOT_SUPPORTED ở biên điều phối. Đây không phải khóa phân tán DB | [MutableClock.java](../../src/main/java/com/petcare/config/MutableClock.java), [DemoDateService.java](../../src/main/java/com/petcare/service/DemoDateService.java), [PetHealthDemoTest.java](../../src/test/java/com/petcare/PetHealthDemoTest.java) |

Không suy rộng thành “không thể deadlock trong mọi tải” hoặc “đã chứng minh trên SQL Server”: test cạnh tranh hiện tại chạy H2. **[CẦN XÁC MINH]** khóa, timeout, cạnh tranh và schema thực trên SQL Server; chưa có phép đo tải.

## 8. Route và phân quyền theo vai trò

Các route bổ sung ngày 03/12/2026 (tách khỏi bảng thống kê lịch sử):

| HTTP | Đường dẫn | Chức năng | Vai trò được phép |
| --- | --- | --- | --- |
| GET | `/account` | Hồ sơ của chính phiên đăng nhập, không nhận ID | CUSTOMER, STAFF, ADMIN |
| POST | `/account` | Sửa họ tên, điện thoại, địa chỉ của chính mình; CSRF + phiên bản hồ sơ | CUSTOMER, STAFF, ADMIN |
| GET | `/staff/customers` | CUSTOMER: tìm tên/email/số điện thoại, phân trang, DTO tóm tắt | STAFF, ADMIN |
| GET | `/staff/customers/{id}` | Hồ sơ CUSTOMER hiện tại chỉ đọc; thiếu/khác vai trò trả 404 | STAFF, ADMIN |

Khách chưa đăng nhập vào cả bốn route chuyển `/login`; người đã đăng nhập sai quyền nhận 403. Không có route STAFF/ADMIN sửa khách. SecurityConfig chỉ thêm matcher `/account`, `/account/**`; các matcher cũ giữ nguyên. Menu/trang chủ/tổng quan và liên kết hồ sơ từ đơn đã cập nhật; chi tiết đơn ghi rõ **Thông tin giao hàng của đơn này**.

Nguồn chính: [SecurityConfig.java](../../src/main/java/com/petcare/config/SecurityConfig.java), [ProductSecurityConfig.java](../../src/main/java/com/petcare/config/ProductSecurityConfig.java), từng controller trong bảng, [CommerceAccess.java](../../src/main/java/com/petcare/service/CommerceAccess.java). Không có role hierarchy tự cho ADMIN quyền CUSTOMER. STAFF/ADMIN cùng truy cập `/staff/**`; `/admin/**` chỉ ADMIN. Lịch sử quiz mọi tài khoản đăng nhập nhưng chỉ dữ liệu chính chủ. STAFF chỉ xử lý lịch được giao, ADMIN được tất cả; quản lý sức khỏe/đơn hàng dùng quyền STAFF hoặc ADMIN, không giới hạn theo staff được giao như Appointment.

Các POST có CSRF; form đăng nhập dùng email làm username, BCrypt; thiếu token không được coi là thao tác hợp lệ dù role đúng. GET `/products/**` đi qua chain @Order(1), công khai; non-GET dưới `/products/**` bị deny. SecurityConfig cuối chuỗi cho GET còn lại đi qua để MVC trả 404 nếu không tồn tại, không có nghĩa mọi URL là chức năng thực. ERROR/FORWARD được permit để render lỗi. POST ngoài các nhóm cho phép bị deny.

<!-- BEGIN ROUTES -->

Đếm thực tế **73 mapping controller** bằng annotation; chi tiết máy đọc: [routes.json](routes.json).

| HTTP | Đường dẫn | Chức năng | Vai trò được phép | Controller |
| --- | --- | --- | --- | --- |
| GET | `/appointments/services` | Chọn dịch vụ | Khách, CUSTOMER, STAFF, ADMIN | [AppointmentController.services](../../src/main/java/com/petcare/controller/AppointmentController.java) |
| GET | `/appointments/slots` | Xem khung giờ | CUSTOMER; dữ liệu riêng | [AppointmentController.slots](../../src/main/java/com/petcare/controller/AppointmentController.java) |
| GET | `/appointments/confirm` | Form xác nhận và dự tính quyền lợi | CUSTOMER; dữ liệu riêng | [AppointmentController.confirm](../../src/main/java/com/petcare/controller/AppointmentController.java) |
| POST | `/appointments` | Đặt lịch | CUSTOMER; dữ liệu riêng | [AppointmentController.book](../../src/main/java/com/petcare/controller/AppointmentController.java) |
| GET | `/appointments` | Lịch hẹn của tôi | CUSTOMER; dữ liệu riêng | [AppointmentController.mine](../../src/main/java/com/petcare/controller/AppointmentController.java) |
| GET | `/appointments/{id}` | Chi tiết lịch | CUSTOMER; dữ liệu riêng | [AppointmentController.detail](../../src/main/java/com/petcare/controller/AppointmentController.java) |
| POST | `/appointments/{id}/cancel` | Hủy lịch theo mốc 2 giờ | CUSTOMER; dữ liệu riêng | [AppointmentController.cancel](../../src/main/java/com/petcare/controller/AppointmentController.java) |
| GET | `/login` | Đăng nhập | Khách, CUSTOMER, STAFF, ADMIN | [AuthController.login](../../src/main/java/com/petcare/controller/AuthController.java) |
| GET | `/register` | Đăng ký | Khách, CUSTOMER, STAFF, ADMIN | [AuthController.register](../../src/main/java/com/petcare/controller/AuthController.java) |
| POST | `/register` | Đăng ký | Khách, CUSTOMER, STAFF, ADMIN | [AuthController.register](../../src/main/java/com/petcare/controller/AuthController.java) |
| GET | `/cart` | Xem giỏ | CUSTOMER; dữ liệu riêng | [CartController.cart](../../src/main/java/com/petcare/controller/CartController.java) |
| POST | `/cart/items` | Thêm sản phẩm | CUSTOMER; dữ liệu riêng | [CartController.add](../../src/main/java/com/petcare/controller/CartController.java) |
| POST | `/cart/items/{id}/quantity` | Đổi số lượng phụ kiện/gói theo ID sản phẩm; Pet bị từ chối | CUSTOMER; dữ liệu riêng | [CartController.quantity](../../src/main/java/com/petcare/controller/CartController.java) |
| POST | `/cart/items/{id}/remove` | Xóa sản phẩm khỏi giỏ | CUSTOMER; dữ liệu riêng | [CartController.remove](../../src/main/java/com/petcare/controller/CartController.java) |
| GET | `/checkout` | Form đặt hàng | CUSTOMER; dữ liệu riêng | [CartController.checkout](../../src/main/java/com/petcare/controller/CartController.java) |
| POST | `/checkout` | Chốt đơn từ giỏ | CUSTOMER; dữ liệu riêng | [CartController.place](../../src/main/java/com/petcare/controller/CartController.java) |
| GET | `/admin/demo/health` | Trang giả lập ngày sức khỏe; chỉ profile demo | ADMIN | [DemoDateController.page](../../src/main/java/com/petcare/controller/DemoDateController.java) |
| POST | `/admin/demo/health` | Tiến ngày sức khỏe; chỉ profile demo | ADMIN | [DemoDateController.simulate](../../src/main/java/com/petcare/controller/DemoDateController.java) |
| GET | `/membership` | Thẻ thành viên riêng | CUSTOMER; dữ liệu riêng | [LoyaltyController.mine](../../src/main/java/com/petcare/controller/LoyaltyController.java) |
| POST | `/membership/redeem` | Đổi 100 điểm | CUSTOMER; dữ liệu riêng | [LoyaltyController.redeem](../../src/main/java/com/petcare/controller/LoyaltyController.java) |
| GET | `/admin/members` | Danh sách/lọc hạng | ADMIN | [LoyaltyController.members](../../src/main/java/com/petcare/controller/LoyaltyController.java) |
| GET | `/admin/members/{id}` | Thẻ của khách chọn | ADMIN | [LoyaltyController.member](../../src/main/java/com/petcare/controller/LoyaltyController.java) |
| POST | `/admin/members/{id}/adjust` | Điều chỉnh điểm có lý do | ADMIN | [LoyaltyController.adjust](../../src/main/java/com/petcare/controller/LoyaltyController.java) |
| GET | `/quiz` | Form quiz | Khách, CUSTOMER, STAFF, ADMIN | [MatchingController.form](../../src/main/java/com/petcare/controller/MatchingController.java) |
| POST | `/quiz` | Chấm điểm quiz | Khách, CUSTOMER, STAFF, ADMIN | [MatchingController.submit](../../src/main/java/com/petcare/controller/MatchingController.java) |
| GET | `/quiz/results` | Kết quả gần nhất trong phiên | Khách, CUSTOMER, STAFF, ADMIN | [MatchingController.results](../../src/main/java/com/petcare/controller/MatchingController.java) |
| GET | `/quiz/history` | Lịch sử quiz riêng | CUSTOMER, STAFF, ADMIN; lịch sử riêng | [MatchingController.history](../../src/main/java/com/petcare/controller/MatchingController.java) |
| GET | `/quiz/history/{id}` | Bản chụp kết quả riêng | CUSTOMER, STAFF, ADMIN; lịch sử riêng | [MatchingController.detail](../../src/main/java/com/petcare/controller/MatchingController.java) |
| GET | `/orders` | Lịch sử đơn riêng | CUSTOMER; dữ liệu riêng | [OrderController.history](../../src/main/java/com/petcare/controller/OrderController.java) |
| GET | `/orders/{id}` | Chi tiết đơn riêng | CUSTOMER; dữ liệu riêng | [OrderController.detail](../../src/main/java/com/petcare/controller/OrderController.java) |
| POST | `/orders/{id}/cancel` | Hủy đơn riêng theo State | CUSTOMER; dữ liệu riêng | [OrderController.cancel](../../src/main/java/com/petcare/controller/OrderController.java) |
| GET | `/my-pets` | Thú cưng sở hữu | CUSTOMER; dữ liệu riêng | [OwnedPetController.list](../../src/main/java/com/petcare/controller/OwnedPetController.java) |
| GET | `/my-pets/new` | Form thêm thú | CUSTOMER; dữ liệu riêng | [OwnedPetController.create](../../src/main/java/com/petcare/controller/OwnedPetController.java) |
| POST | `/my-pets` | Lưu thú và sinh lịch tiêm | CUSTOMER; dữ liệu riêng | [OwnedPetController.save](../../src/main/java/com/petcare/controller/OwnedPetController.java) |
| GET | `/my-pets/{id}` | Hồ sơ sức khỏe riêng | CUSTOMER; dữ liệu riêng | [OwnedPetController.detail](../../src/main/java/com/petcare/controller/OwnedPetController.java) |
| GET | `/my-pets/{id}/edit` | Form sửa mô tả | CUSTOMER; dữ liệu riêng | [OwnedPetController.edit](../../src/main/java/com/petcare/controller/OwnedPetController.java) |
| POST | `/my-pets/{id}/edit` | Lưu mô tả có version | CUSTOMER; dữ liệu riêng | [OwnedPetController.update](../../src/main/java/com/petcare/controller/OwnedPetController.java) |
| POST | `/my-pets/vaccinations/{id}/reschedule` | Dời lịch tiêm riêng | CUSTOMER; dữ liệu riêng | [OwnedPetController.reschedule](../../src/main/java/com/petcare/controller/OwnedPetController.java) |
| GET | `/` | Trang chủ | Khách, CUSTOMER, STAFF, ADMIN | [PageController.home](../../src/main/java/com/petcare/controller/PageController.java) |
| GET | `/admin` | Dashboard quản trị | ADMIN | [PageController.admin](../../src/main/java/com/petcare/controller/PageController.java) |
| GET | `/admin/dashboard` | Chuyển hướng /admin | ADMIN | [PageController.oldAdmin](../../src/main/java/com/petcare/controller/PageController.java) |
| GET | `/staff/dashboard` | Chuyển hướng /staff | STAFF, ADMIN | [PageController.oldStaff](../../src/main/java/com/petcare/controller/PageController.java) |
| GET | `/staff` | Bàn làm việc nhân viên | STAFF, ADMIN | [PageController.staff](../../src/main/java/com/petcare/controller/PageController.java) |
| GET | `/403` | Phản hồi HTTP 403 | Khách, CUSTOMER, STAFF, ADMIN | [PageController.forbidden](../../src/main/java/com/petcare/controller/PageController.java) |
| GET | `/products` | Danh mục công khai | Khách, CUSTOMER, STAFF, ADMIN | [ProductController.catalog](../../src/main/java/com/petcare/controller/ProductController.java) |
| GET | `/products/{id}` | Chi tiết sản phẩm đang hiển thị | Khách, CUSTOMER, STAFF, ADMIN | [ProductController.detail](../../src/main/java/com/petcare/controller/ProductController.java) |
| GET | `/staff/products` | Danh mục quản lý | STAFF, ADMIN | [ProductController.manage](../../src/main/java/com/petcare/controller/ProductController.java) |
| GET | `/staff/products/new` | Form tạo theo ProductType | STAFF, ADMIN | [ProductController.create](../../src/main/java/com/petcare/controller/ProductController.java) |
| GET | `/staff/products/{id}/edit` | Form sửa kèm version | STAFF, ADMIN | [ProductController.edit](../../src/main/java/com/petcare/controller/ProductController.java) |
| POST | `/staff/products/save` | Tạo/sửa sản phẩm | STAFF, ADMIN | [ProductController.save](../../src/main/java/com/petcare/controller/ProductController.java) |
| POST | `/staff/products/{id}/hide` | Ẩn sản phẩm | STAFF, ADMIN | [ProductController.hide](../../src/main/java/com/petcare/controller/ProductController.java) |
| POST | `/staff/products/{id}/show` | Hiển thị lại, kiểm tra version | STAFF, ADMIN | [ProductController.show](../../src/main/java/com/petcare/controller/ProductController.java) |
| GET | `/staff/products/{id}` | Chi tiết quản lý, gồm sản phẩm ẩn | STAFF, ADMIN | [ProductController.managementDetail](../../src/main/java/com/petcare/controller/ProductController.java) |
| GET | `/admin/products/{id}/delete` | Trang xác nhận, chưa xóa | ADMIN | [ProductController.confirmDelete](../../src/main/java/com/petcare/controller/ProductController.java) |
| POST | `/admin/products/{id}/delete` | Xóa có điều kiện, version và CSRF | ADMIN | [ProductController.delete](../../src/main/java/com/petcare/controller/ProductController.java) |
| POST | `/cart/remove-hidden` | Xác nhận gỡ các dòng vẫn không còn bán | CUSTOMER | [CartController.removeHidden](../../src/main/java/com/petcare/controller/CartController.java) |
| GET | `/staff/appointments` | Lịch làm việc theo ngày | STAFF, ADMIN | [StaffAppointmentController.schedule](../../src/main/java/com/petcare/controller/StaffAppointmentController.java) |
| GET | `/staff/appointments/{id}` | Chi tiết lịch được quản lý | STAFF, ADMIN | [StaffAppointmentController.detail](../../src/main/java/com/petcare/controller/StaffAppointmentController.java) |
| POST | `/staff/appointments/{id}/start` | Bắt đầu lịch | STAFF, ADMIN | [StaffAppointmentController.start](../../src/main/java/com/petcare/controller/StaffAppointmentController.java) |
| POST | `/staff/appointments/{id}/finish` | Hoàn tất lịch | STAFF, ADMIN | [StaffAppointmentController.finish](../../src/main/java/com/petcare/controller/StaffAppointmentController.java) |
| POST | `/staff/appointments/{id}/cancel` | Hủy lịch BOOKED | STAFF, ADMIN | [StaffAppointmentController.cancel](../../src/main/java/com/petcare/controller/StaffAppointmentController.java) |
| GET | `/staff/orders` | Lọc đơn theo trạng thái | STAFF, ADMIN | [StaffOrderController.list](../../src/main/java/com/petcare/controller/StaffOrderController.java) |
| GET | `/staff/orders/{id}` | Chi tiết đơn quản lý | STAFF, ADMIN | [StaffOrderController.detail](../../src/main/java/com/petcare/controller/StaffOrderController.java) |
| POST | `/staff/orders/{id}/confirm` | Xác nhận và trừ kho | STAFF, ADMIN | [StaffOrderController.confirm](../../src/main/java/com/petcare/controller/StaffOrderController.java) |
| POST | `/staff/orders/{id}/ship` | Chuyển đang giao | STAFF, ADMIN | [StaffOrderController.ship](../../src/main/java/com/petcare/controller/StaffOrderController.java) |
| POST | `/staff/orders/{id}/complete` | Hoàn tất, phát event | STAFF, ADMIN | [StaffOrderController.complete](../../src/main/java/com/petcare/controller/StaffOrderController.java) |
| POST | `/staff/orders/{id}/cancel` | Hủy và hoàn kho nếu đã xác nhận | STAFF, ADMIN | [StaffOrderController.cancel](../../src/main/java/com/petcare/controller/StaffOrderController.java) |
| GET | `/staff/health` | Cảnh báo lịch tiêm | STAFF, ADMIN | [StaffPetHealthController.alerts](../../src/main/java/com/petcare/controller/StaffPetHealthController.java) |
| GET | `/staff/health/pets` | Danh sách hồ sơ thú | STAFF, ADMIN | [StaffPetHealthController.pets](../../src/main/java/com/petcare/controller/StaffPetHealthController.java) |
| GET | `/staff/health/pets/{id}` | Hồ sơ sức khỏe | STAFF, ADMIN | [StaffPetHealthController.detail](../../src/main/java/com/petcare/controller/StaffPetHealthController.java) |
| GET | `/staff/health/pets/{id}/records/new` | Form thêm bản ghi sức khỏe | STAFF, ADMIN | [StaffPetHealthController.form](../../src/main/java/com/petcare/controller/StaffPetHealthController.java) |
| POST | `/staff/health/pets/{id}/records` | Thêm bản ghi sức khỏe | STAFF, ADMIN | [StaffPetHealthController.add](../../src/main/java/com/petcare/controller/StaffPetHealthController.java) |
| POST | `/staff/health/vaccinations/{id}/complete` | Xác nhận đã tiêm | STAFF, ADMIN | [StaffPetHealthController.complete](../../src/main/java/com/petcare/controller/StaffPetHealthController.java) |
| POST | `/staff/health/vaccinations/{id}/reschedule` | Dời lịch tiêm | STAFF, ADMIN | [StaffPetHealthController.reschedule](../../src/main/java/com/petcare/controller/StaffPetHealthController.java) |
| GET | `/subscriptions` | Gói của tôi | CUSTOMER; dữ liệu riêng | [SubscriptionController.mine](../../src/main/java/com/petcare/controller/SubscriptionController.java) |
| GET | `/admin/subscriptions` | Gói đang hoạt động | ADMIN | [SubscriptionController.active](../../src/main/java/com/petcare/controller/SubscriptionController.java) |
| POST | `/subscriptions/{id}/cancel` | Hủy gói riêng | CUSTOMER; dữ liệu riêng | [SubscriptionController.cancel](../../src/main/java/com/petcare/controller/SubscriptionController.java) |
| POST | `/subscriptions/{id}/renew` | Tạo đơn gia hạn | CUSTOMER; dữ liệu riêng | [SubscriptionController.renew](../../src/main/java/com/petcare/controller/SubscriptionController.java) |

<!-- END ROUTES -->

Ngoài controller: `POST /login` do Spring Security xử lý (công khai, có CSRF); `POST /logout` xử lý đăng xuất, form hiện cho người đã đăng nhập và có CSRF; `/error` do Spring Boot xử lý, không phải trang nghiệp vụ chủ động. Không có route cố tình gây HTTP 500 ở production. Trang `/403` phản hồi lỗi; 404/500 dùng template lỗi tương ứng. `/admin/dashboard` và `/staff/dashboard` chỉ redirect về `/admin`, `/staff`.

Đường vào: [templates/fragments/layout.html](../../src/main/resources/templates/fragments/layout.html), [home.html](../../src/main/resources/templates/home.html), các navigation fragment matching/health/loyalty/subscriptions và link/form chi tiết. Test: [MenuNavigationTest.java](../../src/test/java/com/petcare/MenuNavigationTest.java), [StageNineDemoTest.java](../../src/test/java/com/petcare/StageNineDemoTest.java)#allFeatureGetRoutesAreReachableByFollowingLinksForTheirRoles; các *WebTest ở mục 9. [NAVIGATION-AUDIT.md](../NAVIGATION-AUDIT.md) là tài liệu lịch sử: bảng cũ thiếu hai GET `/admin`, `/staff`; dùng số đếm mới ở đây.

## 9. Kiểm thử thực chạy: mvn clean test

Đã chạy ngày **25/11/2026**, hoàn tất **09:46:42 +07:00**, Maven báo **02:14 phút**. Java **21.0.12.1 Microsoft**, Maven **3.9.16**, Spring Boot **3.5.16**. Không lấy báo cáo cũ trong `target/` hoặc `docs/_verification/` làm kết quả lần này.

Lệnh đã chạy tại gốc repo (PowerShell):

```powershell
python docs/report/prepare_evidence.py
mvn -o -B -ntp -f docs/report/verification-pom.xml clean test *> docs/report/maven-test.log
```

`-o` dùng dependency cache có sẵn; `-B -ntp` chỉ đổi cách hiển thị. Đã chạy cả goal **clean** và **test**, dùng nguyên dependency/plugin POM gốc; `-f` là cách đặt build trong docs/report để giữ chế độ an toàn. Không phải chạy nguyên lệnh không tham số tại root (lệnh đó mặc định ghi target). Test dùng cấu hình [application-test.properties](../../src/test/resources/application-test.properties), H2 MODE=MSSQLServer, scheduler test tắt theo cấu hình; không kết nối SQL Server thật. Không thêm hoặc sửa test trong bước tài liệu.

Nguồn số liệu: [maven-test.log](maven-test.log), [build/surefire-reports](build/surefire-reports), [test-results.json](test-results.json). JSON giữ số ca theo lớp và tên từng lần test được Surefire ghi nhận; parameterized test tính **mỗi bộ tham số là một ca**, không đếm số annotation @Test. Tổng lớp là lớp thực có XML, không đồng nhất số file Java test (có lớp hỗ trợ).

<!-- BEGIN TESTS -->

**BUILD SUCCESS - 509 ca, 0 failures, 0 errors, 0 skipped; 43 lớp có báo cáo Surefire.**

| Lớp test (nguồn) | Ca chạy | Thất bại | Lỗi | Bỏ qua |
| --- | ---: | ---: | ---: | ---: |
| [com.petcare.AppointmentDemoTest](../../src/test/java/com/petcare/AppointmentDemoTest.java) | 2 | 0 | 0 | 0 |
| [com.petcare.AppointmentPolicyTest](../../src/test/java/com/petcare/AppointmentPolicyTest.java) | 23 | 0 | 0 | 0 |
| [com.petcare.AppointmentStateTest](../../src/test/java/com/petcare/AppointmentStateTest.java) | 17 | 0 | 0 | 0 |
| [com.petcare.AppointmentWebTest](../../src/test/java/com/petcare/AppointmentWebTest.java) | 14 | 0 | 0 | 0 |
| [com.petcare.CartPurchaseTest](../../src/test/java/com/petcare/CartPurchaseTest.java) | 7 | 0 | 0 | 0 |
| [com.petcare.CommerceWebTest](../../src/test/java/com/petcare/CommerceWebTest.java) | 16 | 0 | 0 | 0 |
| [com.petcare.config.DataSeederTest](../../src/test/java/com/petcare/config/DataSeederTest.java) | 2 | 0 | 0 | 0 |
| [com.petcare.DashboardIntegrationTest](../../src/test/java/com/petcare/DashboardIntegrationTest.java) | 3 | 0 | 0 | 0 |
| [com.petcare.dto.RegistrationRequestTest](../../src/test/java/com/petcare/dto/RegistrationRequestTest.java) | 20 | 0 | 0 | 0 |
| [com.petcare.LoyaltyDomainTest](../../src/test/java/com/petcare/LoyaltyDomainTest.java) | 17 | 0 | 0 | 0 |
| [com.petcare.LoyaltyIntegrationTest](../../src/test/java/com/petcare/LoyaltyIntegrationTest.java) | 13 | 0 | 0 | 0 |
| [com.petcare.LoyaltyReviewIntegrationTest](../../src/test/java/com/petcare/LoyaltyReviewIntegrationTest.java) | 8 | 0 | 0 | 0 |
| [com.petcare.MatchingDemoTest](../../src/test/java/com/petcare/MatchingDemoTest.java) | 2 | 0 | 0 | 0 |
| [com.petcare.MatchingServiceTest](../../src/test/java/com/petcare/MatchingServiceTest.java) | 1 | 0 | 0 | 0 |
| [com.petcare.MatchingStrategyTest](../../src/test/java/com/petcare/MatchingStrategyTest.java) | 30 | 0 | 0 | 0 |
| [com.petcare.MatchingWebTest](../../src/test/java/com/petcare/MatchingWebTest.java) | 15 | 0 | 0 | 0 |
| [com.petcare.MenuNavigationTest](../../src/test/java/com/petcare/MenuNavigationTest.java) | 33 | 0 | 0 | 0 |
| [com.petcare.MutableClockTest](../../src/test/java/com/petcare/MutableClockTest.java) | 3 | 0 | 0 | 0 |
| [com.petcare.OrderServiceIntegrationTest](../../src/test/java/com/petcare/OrderServiceIntegrationTest.java) | 19 | 0 | 0 | 0 |
| [com.petcare.OrderStateTest](../../src/test/java/com/petcare/OrderStateTest.java) | 20 | 0 | 0 | 0 |
| [com.petcare.OrderSummaryRepositoryTest](../../src/test/java/com/petcare/OrderSummaryRepositoryTest.java) | 2 | 0 | 0 | 0 |
| [com.petcare.PackageCoverageValidationTest](../../src/test/java/com/petcare/PackageCoverageValidationTest.java) | 8 | 0 | 0 | 0 |
| [com.petcare.PetHealthDemoTest](../../src/test/java/com/petcare/PetHealthDemoTest.java) | 10 | 0 | 0 | 0 |
| [com.petcare.PetHealthDomainTest](../../src/test/java/com/petcare/PetHealthDomainTest.java) | 5 | 0 | 0 | 0 |
| [com.petcare.PetHealthPersistenceTest](../../src/test/java/com/petcare/PetHealthPersistenceTest.java) | 14 | 0 | 0 | 0 |
| [com.petcare.PetHealthWebTest](../../src/test/java/com/petcare/PetHealthWebTest.java) | 10 | 0 | 0 | 0 |
| [com.petcare.ProductDemoTest](../../src/test/java/com/petcare/ProductDemoTest.java) | 1 | 0 | 0 | 0 |
| [com.petcare.ProductFactoryTest](../../src/test/java/com/petcare/ProductFactoryTest.java) | 10 | 0 | 0 | 0 |
| [com.petcare.ProductFlowTest](../../src/test/java/com/petcare/ProductFlowTest.java) | 35 | 0 | 0 | 0 |
| [com.petcare.ProductImageTest](../../src/test/java/com/petcare/ProductImageTest.java) | 12 | 0 | 0 | 0 |
| [com.petcare.ProductNavigationTest](../../src/test/java/com/petcare/ProductNavigationTest.java) | 6 | 0 | 0 | 0 |
| [com.petcare.ProductServiceTest](../../src/test/java/com/petcare/ProductServiceTest.java) | 2 | 0 | 0 | 0 |
| [com.petcare.StageNineDemoTest](../../src/test/java/com/petcare/StageNineDemoTest.java) | 9 | 0 | 0 | 0 |
| [com.petcare.StageOneTest](../../src/test/java/com/petcare/StageOneTest.java) | 5 | 0 | 0 | 0 |
| [com.petcare.SubscriptionDemoTest](../../src/test/java/com/petcare/SubscriptionDemoTest.java) | 1 | 0 | 0 | 0 |
| [com.petcare.SubscriptionIntegrationTest](../../src/test/java/com/petcare/SubscriptionIntegrationTest.java) | 44 | 0 | 0 | 0 |
| [com.petcare.SubscriptionSchedulingConfigTest](../../src/test/java/com/petcare/SubscriptionSchedulingConfigTest.java) | 1 | 0 | 0 | 0 |
| [com.petcare.SubscriptionStateTest](../../src/test/java/com/petcare/SubscriptionStateTest.java) | 15 | 0 | 0 | 0 |
| [com.petcare.UnicodePersistenceTest](../../src/test/java/com/petcare/UnicodePersistenceTest.java) | 2 | 0 | 0 | 0 |
| [com.petcare.VaccinationSchedulerTest](../../src/test/java/com/petcare/VaccinationSchedulerTest.java) | 2 | 0 | 0 | 0 |
| [com.petcare.VaccinationScheduleTemplateTest](../../src/test/java/com/petcare/VaccinationScheduleTemplateTest.java) | 13 | 0 | 0 | 0 |
| [com.petcare.VaccinationSchedulingConfigTest](../../src/test/java/com/petcare/VaccinationSchedulingConfigTest.java) | 4 | 0 | 0 | 0 |
| [com.petcare.VaccinationStateTest](../../src/test/java/com/petcare/VaccinationStateTest.java) | 33 | 0 | 0 | 0 |
| **Tổng** | **509** | **0** | **0** | **0** |

<!-- END TESTS -->

### Nhóm test tiêu biểu và ca chứng minh

| Nhóm | Ca/lớp tiêu biểu có thật | Phạm vi chứng minh |
| --- | --- | --- |
| State | OrderStateTest#verifiesEveryTransitionAndRejectsInvalidActions; AppointmentStateTest#testsWholeTransitionTable; VaccinationStateTest#completionAndCapabilitiesCoverEveryState; SubscriptionStateTest#transitionTable | Cả thao tác hợp lệ/không hợp lệ; không chỉ đường thành công |
| Biên thời gian/Clock | AppointmentPolicyTest#clockUsesVietnamTimeAndCancellationIncludesExactlyTwoHours; VaccinationSchedulerTest#injectedClockUsesVietnamDateAndSchedulerIsIdempotent; SubscriptionIntegrationTest#schedulerWithFixedClockIncludesBoundaryAndZeroUses; MatchingServiceTest#configuredStrategyAndInjectedClockAreUsedWithoutSavingGuest | Clock cố định, đúng 2 giờ, ngày Việt Nam, đúng/ngay sau ngày hết hạn |
| Biên domain theo ngày tường minh | VaccinationStateTest#scheduledChecksExactDateBoundaries; SubscriptionStateTest#renewalBoundaryPreservesUnusedRightsAndUsesCalendarMonths; VaccinationScheduleTemplateTest | Domain nhận LocalDate truyền vào; không mô tả rằng mọi test State tự inject Clock |
| Đồng thời tồn kho/checkout | OrderServiceIntegrationTest#concurrentConfirmationsCannotSellOnePetTwice; concurrentCheckoutCannotCreateTwoOrdersFromOneCart | Không bán một Pet hai lần/không tạo hai đơn từ một giỏ trên H2 |
| Đồng thời lịch/gói | AppointmentWebTest#concurrentBookingAllowsOnlyOneCustomerForTheSameStaffAndTime; SubscriptionIntegrationTest#concurrentLastUseNeverNegativeAndDoubleCancellationRefundsOnce | Tranh slot, lượt cuối và hoàn một lần |
| Đồng thời điểm/mũi nhắc | LoyaltyIntegrationTest#concurrentRedeemCannotOverspend, concurrentReplayCreditsOnlyOnce; LoyaltyReviewIntegrationTest#orderAndAppointmentCompleteConcurrentlyWithoutLostPoints; PetHealthPersistenceTest#concurrentCompletionCreatesOneSuccessor | Không tiêu quá điểm/cộng lặp/mất điểm/sinh trùng mũi |
| Rollback | LoyaltyIntegrationTest#rollbackCompletionAlsoRollsBackPointsAndLedger; SubscriptionIntegrationTest#rollbackCompletionRollsBackGrantAndPoints, bookingAndCancellationRollbackTogetherWithUses; PetHealthPersistenceTest#failedSuccessorSaveRollsBackCompletionWithoutOuterTransaction | Hoàn tất, điểm, cấp gói/lượt và mũi nhắc không lưu dở dang |
| Phân quyền/CSRF | CommerceWebTest#enforcesRolesCsrfAndInvalidFilter; StageNineDemoTest#customersCannotReadOrChangeAnotherCustomersDataAndCsrfIsRequired; MatchingWebTest; PetHealthWebTest; SubscriptionIntegrationTest#ownerChecksCsrfAndVietnameseRendering | Kiểm tra role, sở hữu ID và token; không chỉ ẩn nút |
| OOP/thuật toán | ProductFactoryTest; CartPurchaseTest; MatchingStrategyTest; LoyaltyDomainTest | Subtype, giá đa hình, chiến lược thay thế, công thức và ngưỡng |
| Unicode/seed/menu | UnicodePersistenceTest; DataSeederTest; SubscriptionDemoTest; PetHealthDemoTest; StageNineDemoTest; MenuNavigationTest | Lưu/đọc dấu, metadata SQLServerDialect, seed lặp, liên kết theo role |

Đường dẫn nguồn đầy đủ cho từng lớp nằm trong bảng số liệu trên. Log có cảnh báo Hibernate thu hẹp proxy (`HHH000179`); BUILD SUCCESS không có nghĩa không có warning hoặc đã kiểm thử hiệu năng. JaCoCo có report tại [build/site/jacoco/index.html](build/site/jacoco/index.html); số class bytecode JaCoCo không dùng thay số class source ở mục 1. Chưa suy ra mức độ an toàn production từ số test xanh.

## 10. Môi trường, cách chạy và tài khoản demo

Nguồn: [pom.xml](../../pom.xml), [application.properties](../../src/main/resources/application.properties), [application-test.properties](../../src/test/resources/application-test.properties), [DataSeeder.java](../../src/main/java/com/petcare/config/DataSeeder.java), [DemoDataRunner.java](../../src/main/java/com/petcare/config/DemoDataRunner.java), [LoyaltyDemoSeeder.java](../../src/main/java/com/petcare/config/LoyaltyDemoSeeder.java), [STAGE9.md](../STAGE9.md).

- Java 21, Maven; Spring Boot **3.5.16 cố định**. Spring MVC, Data JPA/Hibernate, Security, Thymeleaf, Bootstrap CDN, Lombok; JUnit 5/Mockito qua starter test. Không có React/Vue/Angular. POM có JaCoCo 0.8.12; Mockito javaagent cấu hình ở Surefire. Không thêm dependency trong bước báo cáo.
- Dev/demo dùng **SQL Server**, database `petcare_hub` đã được tạo; H2 scope test. URL mặc định `jdbc:sqlserver://localhost:1433;databaseName=petcare_hub;encrypt=true;trustServerCertificate=true`; có thể override DB_URL. DB_USERNAME default `sa`, **DB_PASSWORD mặc định rỗng**. Không có mật khẩu SQL Server được ghi trong báo cáo.
- `ddl-auto=update`, open-in-view=false, UTF-8, nationalized=true. Profile demo kích hoạt runner seed và healthClock giả lập riêng; không có cơ sở gọi demo là H2. Clock nghiệp vụ thường là giờ Việt Nam; healthClock có qualifier riêng để không làm đổi thời gian đơn/lịch/gói khi mô phỏng tiêm.
- DemoDataRunner chỉ seed khi các bảng users/products/orders/appointments/ownedPets/loyaltyAccounts/subscriptions đều rỗng; một bảng đã có dữ liệu thì bỏ qua toàn seed. Tài khoản thường nhận diện email; sản phẩm/hồ sơ/đơn/lịch dùng seedKey; điểm/gói dùng sourceKey. Không khởi tạo theo tên hiển thị. Seed con và runner có test chạy lại; **không khẳng định seed an toàn với nhiều instance cùng khởi tạo DB rỗng**.

Lệnh chạy dành cho người dùng, không ghi secret vào lịch sử lệnh/code:

```powershell
cd D:\petcare-hub
$env:DB_URL = 'jdbc:sqlserver://localhost:1433;databaseName=petcare_hub;encrypt=true;trustServerCertificate=true'
$env:DB_USERNAME = Read-Host 'Tên đăng nhập SQL Server'
$dbCredential = Get-Credential -UserName $env:DB_USERNAME -Message 'Thông tin kết nối SQL Server'
$env:DB_PASSWORD = $dbCredential.GetNetworkCredential().Password
mvn spring-boot:run '-Dspring-boot.run.profiles=demo'
```

Mở [ứng dụng local](http://localhost:8080). Cổng 8080 là mặc định Spring Boot khi không override; không cam kết cổng runtime của máy khác. Chạy không demo: `mvn spring-boot:run`. Test thông thường trên máy phát triển: `mvn clean test`; trong bước an toàn này dùng lệnh cô lập ở mục 9.

Các thông tin sau là **tài khoản minh họa công khai trong source seed**, không phải tài khoản/mật khẩu SQL Server hoặc dữ liệu truy cập thật:

| Vai trò/dữ liệu mẫu | Email | Mật khẩu demo từ seed | Điểm seed |
| --- | --- | --- | --- |
| ADMIN | admin@petcare.vn | Admin@123 | Không có thẻ CUSTOMER |
| STAFF | staff@petcare.vn | Staff@123 | Không có thẻ CUSTOMER |
| STAFF lịch hẹn 1 | appointment.staff1@petcare.vn | Staff@123 | Không có thẻ CUSTOMER |
| STAFF lịch hẹn 2 | appointment.staff2@petcare.vn | Staff@123 | Không có thẻ CUSTOMER |
| CUSTOMER chính | customer@petcare.vn | Customer@123 | Không khẳng định điểm hiện tại; có gói/hồ sơ demo riêng |
| CUSTOMER Đồng | loyalty.bronze@petcare.vn | Customer@123 | 490 với cấu hình mặc định |
| CUSTOMER Bạc | loyalty.silver@petcare.vn | Customer@123 | 500 |
| CUSTOMER Vàng | loyalty.gold@petcare.vn | Customer@123 | 2000 |
| CUSTOMER Kim cương | loyalty.platinum@petcare.vn | Customer@123 | 5000 |

Mật khẩu được encoder BCrypt trước save. Các điểm là seed ban đầu theo cấu hình, không phải truy vấn DB người dùng. [SubscriptionDemoSeeder.java](../../src/main/java/com/petcare/config/SubscriptionDemoSeeder.java) hiện cấp gói ACTIVE cho khách Bạc và Vàng, ngoài ba gói ACTIVE/EXPIRED/CANCELLED của khách chính. Vì vậy **STAGE8.md bước dùng khách Bạc để tránh gói seed đã cũ**; để chụp trả phí dùng khách Đồng hoặc tài khoản vừa đăng ký và xác nhận không có gói phù hợp. [CẦN XÁC MINH] DB hiện tại có đủ seed, mật khẩu còn như mẫu, điểm/lượt/trạng thái chưa bị thay đổi hay không.

Hai tài khoản STAFF phụ có nguồn tại [AppointmentDemoSeeder.java](../../src/main/java/com/petcare/config/AppointmentDemoSeeder.java), nhận diện bằng email cố định. Tổng cộng 9 tài khoản mẫu từ ba seeder tài khoản/loyalty/lịch hẹn trên DB demo mới với cấu hình mặc định.

### Tự kiểm chứng SQL Server (chưa thực hiện trong lượt này)

1. Chuẩn bị DB demo riêng `petcare_hub`, tài khoản có quyền kết nối/tạo schema theo môi trường; chạy profile demo bằng lệnh trên. Không đưa mật khẩu vào ảnh hoặc báo cáo.
2. Kiểm tra bảng/PK/FK/UNIQUE/CHECK và JOINED theo mục 2; đặc biệt customer_id của carts/loyalty_accounts, pet_profiles.pet_id, sourceKey điểm/gói và subscription_grants.order_id. Đối chiếu schema cũ sau ddl-auto=update; không tự cho rằng annotation đã sửa schema cũ.
3. Kiểm tra chuỗi bằng truy vấn đọc, không đưa giá trị password ra kết quả:

```sql
SELECT TABLE_NAME, COLUMN_NAME, DATA_TYPE, CHARACTER_MAXIMUM_LENGTH
FROM INFORMATION_SCHEMA.COLUMNS
WHERE TABLE_SCHEMA = N'dbo'
  AND DATA_TYPE IN (N'varchar', N'char', N'text', N'nchar', N'ntext');
SELECT full_name FROM users WHERE email = N'admin@petcare.vn';
SELECT name FROM products WHERE seed_key = N'matching-poodle';
SELECT name FROM owned_pets WHERE seed_key = N'health-demo-lucky';
```

Schema tuân thủ yêu cầu nvarchar không được còn các kiểu chuỗi trong truy vấn đầu. Lưu qua form các tên/ghi chú tiếng Việt, tải lại và khởi động lại để xác nhận dấu còn nguyên; không chỉ nhìn DDL.

4. Ghi số lượng/ID và một dữ liệu đã sửa, khởi động demo hai lần; dữ liệu không nhân bản hoặc bị reset. DB có dữ liệu một phần không tự được backfill; không xóa DB đang dùng chỉ để có ảnh.
5. Hai phiên đồng thời confirm cùng Pet/tồn cuối; hai khách book cùng staff/slot; hai lịch tranh lượt gói cuối; hủy cùng lịch hai lần; hoàn tất/phát lại đơn. Kiểm tra không âm kho/lượt/điểm, không ghi lặp ledger/grant, không lưu một phần khi thao tác lỗi. Test H2 không thay thế bước này.
6. Kiểm tra quyền bốn vai trò, sở hữu ID, CSRF, header/trang chủ và mọi link ảnh mục 13; kiểm tra mốc hủy đúng 2 giờ, ngày cuối gói và ngày kế tiếp, scheduler 01:00/01:10. Nếu cần rút cron chỉ dùng biến môi trường trên DB demo như hướng dẫn [STAGE8.md](../STAGE8.md); không sửa cấu hình trong lượt báo cáo này.

## 11. Giao diện hướng A

Nguồn thiết kế: [docs/ui/DESIGN_PROPOSAL.md](../ui/DESIGN_PROPOSAL.md), mục “A - Nhà của những người bạn”. Nguồn triển khai hiện tại: [static/css/petcare.css](../../src/main/resources/static/css/petcare.css), [fragments/layout.html](../../src/main/resources/templates/fragments/layout.html), [home.html](../../src/main/resources/templates/home.html). Nội dung “chưa tích hợp src/” trong đề xuất và “chưa có static” trong [ui/INVENTORY.md](../ui/INVENTORY.md) là **mốc lịch sử**, không phải hiện trạng hiện nay.

| Token/đặc tính | Giá trị trong CSS hiện tại |
| --- | --- |
| Chính / phụ | #285444 / #A3472C |
| Nền / bề mặt | #FAF6EE / #FFFFFF |
| Chữ / chữ phụ | #253C31 / #586258 |
| Nền nhấn / viền | #E8EDD9 / #B8C2AD |
| Thành công / cảnh báo / lỗi | #166534 / #854D0E / #991B1B |
| Thông tin / đang xử lý / trung tính | #1E40AF / #5B21B6 / #374151 |
| Nền badge tương ứng success/warning/danger/info/processing/neutral | #DCFCE7 / #FEF3C7 / #FEE2E2 / #DBEAFE / #EDE9FE / #F3F4F6 |
| Font nội dung | "Segoe UI", Arial, sans-serif |
| Font tiêu đề h1/h2 | "Times New Roman", "Segoe UI", Arial, serif |
| Cỡ nội dung | 1rem/1.65; h1 trang trong clamp(2rem,4vw,2.75rem), hero h1 clamp(2.5rem,5.3vw,4rem) |
| Bo góc | Card 24px, input 12px, button 999px |
| Bóng | 0 12px 32px #253C310D |
| Nhịp cách | 8/16/24/32/48/64px; khung max-width 1200px |
| Hình thức | Nền giấy kem, xanh lá trầm/đất nung; hero hình vòm, SVG minh họa, card trắng/pastel |

Font hệ thống, không cần tải Google Fonts theo thiết kế. Layout thật dùng Bootstrap **5.3.3 qua CDN** và CSS local; bản preview tĩnh docs/ui là bằng chứng thiết kế riêng, không chứng minh ứng dụng thật chạy offline. Menu details/summary hoạt động không cần JavaScript; focus-visible outline xanh, skip link, flash aria-live; màu trạng thái kèm chữ/ký hiệu theo template. **[CẦN XÁC MINH]** rendering thực, phông có trên máy chụp, responsive, keyboard và độ tương phản ở mọi trạng thái trang thật. Không dùng các ảnh preview để nói đã kiểm chứng SQL Server/browser thật.

## 12. Hạn chế đã biết và khác biệt tài liệu

Nguồn nền: [limitations.md](../limitations.md); các giới hạn dưới đây được đối chiếu với code. Không biến đề xuất tương lai thành chức năng đã có.

| Hạn chế cụ thể | Căn cứ hiện tại |
| --- | --- |
| Thanh toán/gia hạn mô phỏng; không gateway, Payment entity, callback hay đối soát/hoàn tiền | OrderService, CartController, SubscriptionService.renew; inventory entity mục 2 |
| Không có dời lịch dịch vụ; chỉ tạo/xem/hủy/start/finish. Lịch tiêm có reschedule riêng | AppointmentController, StaffAppointmentController, AppointmentService, VaccinationService |
| Appointment chưa chọn OwnedPet; chống trùng chỉ theo STAFF, không theo thú/khách/phòng; POST chưa cưỡng chế bước slot và start/finish chưa cưỡng chế giờ | Appointment.java, AppointmentPolicy, AppointmentService; mục 6 |
| Quyền lợi thiếu snapshot lịch sử dùng cấu hình mới, không tái tạo lịch sử; snapshot dịch vụ chỉ giữ tham chiếu | OrderItem.subscriptionBenefits, SubscriptionBenefits |
| Gia hạn thay cả tập dịch vụ cho lượt còn; quá ngày bỏ lượt cũ; không quản lý quyền lợi theo từng lô/chu kỳ riêng | Subscription.renew |
| Dữ liệu biên nhận/khóa ORDER:id cũ được giả định cấp nguyên tử; sửa tay dở dang phải đối soát riêng | SubscriptionService.grantOrder Javadoc |
| Voucher một cờ boolean, không mã/hạn dùng, không thấy luồng hoàn voucher khi hủy đơn | LoyaltyAccount, LoyaltyPricingService, OrderService.cancel |
| Một số danh sách đọc toàn bộ: đơn summaries, lịch cá nhân, lịch sử điểm; danh sách chọn dịch vụ đọc findAll; matching chấm toàn bộ ứng viên | OrderRepository.findSummaries, AppointmentService.mine, LoyaltyService.view, ProductService.bookableServices, AbstractScoreStrategy |
| Không kết luận mọi danh sách đều N+1: catalog, thành viên, sức khỏe, quiz history và subscriptions có phân trang/projection/fetch riêng, có test giới hạn query | ProductService.search, LoyaltyService.members, PetHealthService, MatchingService.history, SubscriptionService.list, StageNineDemoTest |
| Observer nội bộ chạy đồng bộ; tiêm chỉ log sau commit, chưa email/SMS/outbox/hàng đợi bền vững | event/LoyaltyEventListener, SubscriptionEventListener, VaccinationStatusChangedListener |
| Clock demo chỉ dành sức khỏe, trong RAM, chỉ tiến; khởi động lại không rollback dữ liệu lịch tiêm đã lưu | AppointmentClockConfig, MutableClock, DemoDateService |
| Seed chỉ khi các bảng gốc trống, không tự điền DB dở dang; chưa khóa khởi tạo phân tán | DemoDataRunner, StageNineDemoTest#partiallyPopulatedDatabaseIsNotBackfilled; STAGE9.md |
| SQL Server thực, schema cũ/nvarchar và tranh chấp khóa chưa xác nhận trong lượt này; ddl-auto=update không phải migration có phiên bản | application.properties, application-test.properties, UnicodePersistenceTest |
| Lịch vaccine DOG/CAT là mẫu học tập; loài khác không tự sinh. Ghép đôi là chấm điểm quy tắc, không ML/xác suất bảo đảm phù hợp | VaccinationScheduleTemplate, AbstractScoreStrategy |
| Dashboard doanh thu dựa đơn COMPLETED theo **createdAt**, không theo ngày hoàn tất; chưa tính doanh thu lịch hẹn/hoàn tiền. Nhiều truy vấn đọc không tạo snapshot thống kê toàn hệ thống cùng một thời điểm | DashboardService, OrderRepository.monthlyRevenue; STAGE9.md |
| Đơn demo không phát tích điểm lịch sử; điểm thẻ được seed riêng, không dùng làm số kế toán thực | OrderDemoSeeder, LoyaltyDemoSeeder, STAGE9.md |
| CSS hướng A đã tích hợp nhưng Bootstrap CDN/ảnh URL ngoài có thể phụ thuộc mạng; chưa diễn tập toàn bộ trang thật trong lượt này | layout.html, ProductView, petcare.css |
| Chưa load test/đánh giá bảo mật độc lập; không suy ra độ an toàn hoặc coverage 100% từ test xanh | Phạm vi lượt kiểm chứng mục 9; STAGE9.md |

Những khác biệt tài liệu cần giữ khi viết báo cáo:

- `docs/NAVIGATION-AUDIT.md` ghi 71 route và thiếu GET `/admin`, `/staff` trong bảng; bảng code hiện tại ở mục 8 là nguồn số đếm.
- `docs/ui/DESIGN_PROPOSAL.md`, `ui/INVENTORY.md` còn mô tả thời điểm chưa tích hợp CSS; hiện static/css/petcare.css đã tồn tại và layout sử dụng.
- `docs/STAGE8.md` đề nghị khách Bạc chưa có gói seed; hiện SubscriptionDemoSeeder cấp thêm gói Bạc/Vàng.
- `docs/GD7-MANUAL.md` bước đặt lịch bằng khách Vàng để thấy giảm 5% chỉ đúng nếu không có gói phù hợp; seed hiện tại có thể làm lịch giá 0 VNĐ.
- `docs/STAGE2.md` mô tả lọc/sắp/cắt trang catalog trong bộ nhớ; hiện [ProductRepository.searchPage](../../src/main/java/com/petcare/repository/ProductRepository.java) trả Page với lọc nhóm và sắp giá trong JPQL, [ProductService.search](../../src/main/java/com/petcare/service/ProductService.java) yêu cầu 12 sản phẩm/trang.
- `docs/STAGE4.md` còn mô tả kích hoạt seed qua ApplicationReadyEvent và lịch IN_PROGRESS tương lai; hiện AppointmentDemoSeeder được DemoDataRunner gọi, chọn ngày làm việc từ today cho mẫu IN_PROGRESS. `docs/STAGE5B.md` gọi SCHEDULED màu xám là mô tả UI cũ; hệ màu hướng A hiện dùng nhóm thông tin xanh dương.
- `docs/PLAN.md`, tài liệu STAGE và `_verification/README.md` có các số test lịch sử khác nhau; chỉ dùng lần chạy mới mục 9 để ghi kết quả hiện tại.
- Matching thuật toán khớp công thức; tài liệu bỏ chi tiết tie-break cuối bằng tên/null ID như mục 4.
- `docs/limitations.md` nêu vòng đời OSS Spring Boot 3.5.16 dựa nguồn ngoài repo. **[CẦN XÁC MINH]** nếu đưa phát biểu thời hạn hỗ trợ vào báo cáo: POM chỉ chứng minh phiên bản, repo không tự chứng minh vòng đời hỗ trợ hoặc CVE. Lượt này không dùng thông tin ngoài repo để kết luận.

## 13. Danh sách ảnh người dùng tự chụp

Đây là **kế hoạch chụp**, chưa có ảnh thật. Đề nghị lưu `docs/report/images/img-01-...png`, giữ số thứ tự, ghi chú vai trò và dữ liệu demo. Các `{id}` lấy từ link trong UI, không giả định ID cố định; query serviceId/staffId/startTime lấy từ nút slot. Mở ba phiên đăng nhập độc lập; chụp chức năng qua menu/trang chủ, tránh ảnh lộ thông tin SQL Server. Thời điểm seed tương đối theo Clock nên ảnh ngày/trạng thái có thể khác tài liệu cũ.

Nguồn route/quyền: mục 8 và các controller được dẫn; dữ liệu chuẩn bị: [DemoDataRunner.java](../../src/main/java/com/petcare/config/DemoDataRunner.java), các *DemoSeeder trong [config](../../src/main/java/com/petcare/config), [demo-script.md](../demo-script.md), [STAGE8.md](../STAGE8.md). Các thao tác dưới đây là kịch bản dựa chức năng thật, không phải lời khẳng định đã thực hiện.

| Tên ảnh | Trang / vai trò | Đường dẫn | Chuẩn bị dữ liệu/thao tác trước khi chụp |
| --- | --- | --- | --- |
| img-01-trang-chu-khach.png | Trang chủ / khách | `/` | Đăng xuất; chụp hero hướng A và link công khai |
| img-02-dang-ky.png | Đăng ký / khách | `/register` | Hiện form; nếu chụp validation, gửi thiếu trường để thấy thông báo tiếng Việt, không dùng dữ liệu cá nhân thật |
| img-03-dang-nhap.png | Đăng nhập / khách | `/login` | Mở từ menu; không chụp mật khẩu nhập rõ |
| img-04-danh-muc.png | Danh mục / khách | `/products` | DB demo đủ sản phẩm; lọc nhóm/tìm/sắp giá, giữ thanh phân trang |
| img-05-chi-tiet-pet.png | Chi tiết Pet / khách hoặc CUSTOMER | `/products/{id}` | Chọn Pet active từ danh mục, hiển thị thuộc tính và trạng thái; có thể chọn cùng Pet sẽ dùng cho quiz |
| img-06-form-pet-ho-so.png | Sửa Pet / STAFF | `/staff/products/{id}/edit` | Mở Pet có PetProfile; chụp trường hồ sơ mức 1–5, giờ chăm sóc; không sửa tồn/trạng thái để chuẩn bị ảnh |
| img-07-quan-ly-san-pham.png | Quản lý sản phẩm / STAFF | `/staff/products` | Chụp lọc danh mục và nút sửa/ẩn/thêm |
| img-08-gio-hang.png | Giỏ / CUSTOMER | `/cart` | Dùng khách Đồng hoặc khách mới; thêm phụ kiện còn tồn và một loại gói hợp lệ |
| img-09-checkout-giam-gia.png | Checkout / CUSTOMER | `/checkout` | Khách có hạng/voucher: đổi 100 điểm trước nếu cần; thêm hàng đủ giá; chụp tổng/giảm/thực trả trước submit |
| img-10-don-cho-xac-nhan.png | Đơn cá nhân / CUSTOMER | `/orders/{id}` | Submit checkout với số điện thoại người nhận hợp lệ và địa chỉ demo; chụp PENDING và dòng giá chốt |
| img-11-don-da-xac-nhan.png | Xử lý đơn / STAFF | `/staff/orders/{id}` | Mở đúng đơn mới, bấm Xác nhận; chụp CONFIRMED và nút hợp lệ |
| img-12-don-hoan-tat.png | Hoàn tất đơn / STAFF | `/staff/orders/{id}` | Từ CONFIRMED bấm Giao hàng rồi Hoàn tất; chụp COMPLETED; dùng đơn này để kiểm chứng thẻ/gói sau đó |
| img-13-danh-sach-dich-vu.png | Dịch vụ / khách | `/appointments/services` | Có tắm tỉa/thú y active; chụp giá/thời lượng và nút đặt |
| img-14-khung-gio.png | Chọn slot / CUSTOMER | `/appointments/slots?serviceId={id}` | Chọn ngày làm việc tương lai; dùng link UI, có STAFF; tránh lịch seed đang chiếm |
| img-15-xac-nhan-lich-tra-phi.png | Xác nhận / CUSTOMER | `/appointments/confirm?serviceId=…&staffId=…&startTime=…` | Chọn khách Đồng/khách mới không có gói phù hợp, chọn slot từ UI; chụp giá/giảm hạng |
| img-16-xac-nhan-lich-goi.png | Xác nhận dùng gói / CUSTOMER | `/appointments/confirm?serviceId=…&staffId=…&startTime=…` | Khách chính/Bạc/Vàng có ACTIVE còn lượt, đúng service và ngày trong hạn; chụp dự tính 0 VNĐ, mã gói/lượt; GET chưa trừ lượt |
| img-17-lich-da-dat.png | Chi tiết lịch / CUSTOMER | `/appointments/{id}` | Submit lịch dùng gói; chụp BOOKED và mã gói, so số lượt trước/sau ở ảnh 24 |
| img-18-lich-huy-hoan-luot.png | Hủy lịch / CUSTOMER | `/appointments/{id}` | Chọn lịch còn ≥2 giờ, BOOKED; hủy; chụp CANCELLED và đã hoàn lượt. Không dùng lịch đã start |
| img-19-lich-lam-viec.png | Lịch làm việc / STAFF | `/staff/appointments?date=YYYY-MM-DD` | Đặt một lịch giao đúng staff đăng nhập; chụp lịch ngày và link chi tiết |
| img-20-lich-hoan-tat.png | Lịch DONE / STAFF | `/staff/appointments/{id}` | Lịch khác còn BOOKED: Bắt đầu rồi Hoàn tất; chụp State DONE |
| img-21-ho-so-suc-khoe.png | Hồ sơ / CUSTOMER | `/my-pets/{id}` | Khách chính, chọn thú seed hoặc tự thêm ngày sinh hợp lệ; chụp thông tin, bản ghi và timeline |
| img-22-canh-bao-tiem.png | Cảnh báo / STAFF | `/staff/health` | Có mũi DUE_SOON/OVERDUE từ seed/giả lập; lọc trạng thái; hiển thị tiếng Việt |
| img-23-xac-nhan-da-tiem.png | Timeline đã tiêm / STAFF | `/staff/health/pets/{id}` | Chọn mũi chưa hoàn tất, xác nhận ngày ≤ngày sức khỏe và ≥ngày sinh; chụp COMPLETED và mũi nhắc nếu có |
| img-24-goi-cua-toi.png | Gói chăm sóc / CUSTOMER | `/subscriptions` | Khách chính có ba State seed; chụp trước/sau dùng/hoàn lượt bằng hậu tố -truoc/-sau khi cần |
| img-25-form-goi-quyen-loi.png | Cấu hình gói / STAFF | `/staff/products/{id}/edit` | Chọn MONTHLY, chụp số tháng/lượt và checkbox service; không bỏ hết dịch vụ của gói đang dùng cho demo |
| img-26-gia-han.png | Đơn gia hạn / CUSTOMER | `/orders/{id}` | Chọn gói EXPIRED hoặc đến ngưỡng −7 ngày, bấm Gia hạn từ /subscriptions; chụp đơn PENDING trước khi nhân viên hoàn tất |
| img-27-the-thanh-vien.png | Thẻ / CUSTOMER | `/membership` | Dùng khách Đồng 490 điểm để thấy tiến trình hoặc tài khoản vừa hoàn tất đơn để thấy EARN; chụp ledger |
| img-28-doi-diem.png | Voucher / CUSTOMER | `/membership` | Có ≥100 currentPoints và chưa voucher, đổi điểm; chụp số dư giảm và trạng thái voucher |
| img-29-quan-ly-thanh-vien.png | Thành viên / ADMIN | `/admin/members` | Demo đủ bốn hạng; lọc một hạng rồi mở thẻ nếu cần; không dùng khách thật |
| img-30-quiz-form.png | Quiz / khách hoặc CUSTOMER | `/quiz` | Nhà lớn, trẻ em, vận động 4, rảnh 3 giờ, budget 4, không dị ứng, kinh nghiệm 4; chọn strategy rõ ràng |
| img-31-quiz-ket-qua.png | Kết quả / cùng phiên | `/quiz/results` | Gửi form ảnh 30; chụp 0–3 kết quả thực với điểm, thanh tiến độ và lý do; không hiển thị công thức, không ép số kết quả nếu lọc không đủ |
| img-32-quiz-lich-su.png | Lịch sử / tài khoản đã đăng nhập | `/quiz/history/{id}` | Phải gửi quiz khi đã đăng nhập; vào lịch sử chọn bản chụp; có thể chụp thêm /quiz/history |
| img-33-dashboard-admin.png | Dashboard / ADMIN | `/admin` | Seed hoàn chỉnh hoặc đã hoàn tất đơn; chụp 12 tháng, top 5, hạng, lịch/cảnh báo; không gọi số demo là doanh thu thật |
| img-34-goi-dang-hoat-dong.png | Gói active / ADMIN | `/admin/subscriptions` | Có gói còn ngày/còn lượt; chụp danh sách theo quyền ADMIN |
| img-35-gia-lap-ngay.png | Giả lập sức khỏe / ADMIN | `/admin/demo/health` | Chỉ profile demo; chụp ngày hiện tại và form. Nếu thực sự tiến ngày, làm cuối kịch bản vì không lùi được |
| img-36-phan-quyen-403.png | Từ chối quyền / CUSTOMER hoặc STAFF | Thử `/admin` → phản hồi 403 | Đăng nhập role không phải ADMIN; chụp lỗi tiếng Việt có đường về; không xem trực tiếp /403 rồi nói đã thử phân quyền |
| img-37-khong-tim-thay-404.png | 404 / khách | Một URL không tồn tại, ví dụ `/trang-khong-ton-tai-bao-cao` | Chỉ ảnh trang lỗi, không đưa URL này vào danh sách route chức năng |
| img-38-trang-chu-mobile.png | Responsive / khách | `/` | Dùng viewport 390px hoặc kích thước điện thoại thực; chụp menu/hero không tràn ngang; ghi viewport trong chú thích |

Ảnh 11–12, 17–18, 23–24 là ảnh trước/sau phục vụ giải thích State; không làm giả mọi State cùng xuất hiện trên một bản ghi. Không có ảnh 500 bằng URL lỗi production vì code không cung cấp chức năng đó. **[CẦN XÁC MINH]** ảnh thật, trạng thái seed và vai trò tại thời điểm chụp; cập nhật chú thích từ kết quả quan sát của người chụp.

## 14. Tổng hợp [CẦN XÁC MINH]

| Mã | Người dùng cần xác minh | Vì sao chưa kết luận |
| --- | --- | --- |
| X01 | Trường, khoa, môn, giảng viên, họ tên/MSSV, năm học, quy định định dạng | Chỉ có placeholder do người dùng cung cấp trong INFO.md |
| X02 | SQL Server kết nối thật, schema/index/constraint và toàn bộ chuỗi nvarchar | Lượt này chỉ đọc mapping và chạy test H2; không có thông tin đăng nhập DB |
| X03 | Đồng thời/rollback trên SQL Server, giới hạn tải, timeout và hành vi khi nhiều instance | Test H2 không chứng minh hoàn toàn SQL Server; seed chưa khóa khởi tạo phân tán |
| X04 | Tài khoản demo, mật khẩu demo, số dư, gói, ngày và trạng thái thực ở DB đang dùng | Seed không reset/backfill; dữ liệu có thể đã thay đổi; không giả định ID |
| X05 | Ảnh ứng dụng thực, phông/responsive/keyboard, tài nguyên CDN, diễn tập kịch bản | Chưa chạy/chụp browser trong lượt chuẩn bị nguồn sự thật này |
| X06 | Thông tin vòng đời hỗ trợ Spring Boot nếu định đưa vào báo cáo | Repo chỉ chứng minh 3.5.16, phát biểu OSS trong limitations dựa nguồn ngoài; chưa xác minh độc lập ở lượt này |

Các khác biệt code/tài liệu đã xác định ở mục 12 không phải giả thuyết; không cần đợi xác minh mới dùng code hiện tại. Các quyết định nghiệp vụ chưa có trong code (payment thật, dời lịch dịch vụ, hoàn voucher, khóa phòng, gói theo hồ sơ thú) phải được ghi là hạn chế/hướng phát triển, không tự thêm vào chương chức năng.

### Kiểm tra tài liệu và cách tái lập

Chạy `python -X utf8 docs/report/check_report.py` để kiểm tra link cục bộ, tên test được dẫn, đủ mapping controller, tổng ca XML và hash nguồn ban đầu. Kết quả: [report-check.json](report-check.json), [scope-check.json](scope-check.json). `prepare_evidence.py` loại comment và literal/text block trước đếm khai báo kiểu, tránh đếm chữ “record” trong JPQL thành Java record. `assemble_evidence.py` cập nhật các bảng có marker tự động từ nguồn/XML; phần diễn giải phải được đọc lại khi code đổi. Không chạy lại Maven chỉ vì sửa câu chữ tài liệu.

### Danh mục tài liệu hiện có đã dùng để tra cứu/đối chiếu

Ưu tiên các tài liệu giai đoạn cho bối cảnh; dùng source/test hiện tại để quyết định dữ kiện. `_verification/` chỉ tham khảo lịch sử, không thay lần test mới.

<!-- BEGIN DOCS -->

- [docs/_verification/README.md](../../docs/_verification/README.md)
- [docs/demo-script.md](../../docs/demo-script.md)
- [docs/erd.md](../../docs/erd.md)
- [docs/GD7-MANUAL.md](../../docs/GD7-MANUAL.md)
- [docs/limitations.md](../../docs/limitations.md)
- [docs/matching-algorithm.md](../../docs/matching-algorithm.md)
- [docs/NAVIGATION-AUDIT.md](../../docs/NAVIGATION-AUDIT.md)
- [docs/oop-checklist.md](../../docs/oop-checklist.md)
- [docs/patterns.md](../../docs/patterns.md)
- [docs/PLAN.md](../../docs/PLAN.md)
- [docs/STAGE2.md](../../docs/STAGE2.md)
- [docs/STAGE3A.md](../../docs/STAGE3A.md)
- [docs/STAGE3B.md](../../docs/STAGE3B.md)
- [docs/STAGE4.md](../../docs/STAGE4.md)
- [docs/STAGE5B.md](../../docs/STAGE5B.md)
- [docs/STAGE8.md](../../docs/STAGE8.md)
- [docs/STAGE9.md](../../docs/STAGE9.md)
- [docs/state-vaccination.md](../../docs/state-vaccination.md)
- [docs/ui/DESIGN_PROPOSAL.md](../../docs/ui/DESIGN_PROPOSAL.md)
- [docs/ui/INVENTORY.md](../../docs/ui/INVENTORY.md)
- [docs/ui/README.md](../../docs/ui/README.md)
- [docs/ui/VERIFICATION.md](../../docs/ui/VERIFICATION.md)
- [docs/uml-class-diagram.md](../../docs/uml-class-diagram.md)
- [docs/UNICODE-AUDIT.md](../../docs/UNICODE-AUDIT.md)

<!-- END DOCS -->

### Bổ sung ngày 02/12/2026: vòng đời sản phẩm

Nguyên nhân kiểm chứng từ mã trước sửa: controller quản lý gọi search với `staff=true`, repository dùng `(:staff=true or p.active=true)`, nên danh sách quản lý đã bao gồm sản phẩm ẩn. Template thiếu bộ lọc/hiện lại/xóa, luôn có nút Ẩn và dẫn Chi tiết sang URL công khai trả 404 khi ẩn. Mã mới lọc ACTIVE/HIDDEN/ALL ở JPQL, mặc định ACTIVE, 12 dòng/trang; có chi tiết riêng STAFF/ADMIN, badge/nút đúng trạng thái, số đã ẩn trên quản lý. Từ ngày 03/12/2026, vào danh sách sản phẩm đã ẩn qua menu **Quản lý sản phẩm** → bộ lọc **Đã ẩn**; header STAFF/ADMIN không còn mục riêng **Sản phẩm đã ẩn**. URL `/staff/products?status=HIDDEN` và liên kết trong nội dung trang chủ giữ nguyên. Mục **Quản lý sản phẩm** có `aria-current="page"` và `pc-nav-current` ở bộ lọc này, các trang con `/staff/products/` và trang xác nhận xóa `/admin/products/{id}/delete`; các mục menu khác giữ nguyên.

ProductService kiểm tra quyền, version và khóa dùng chung CommerceLocks. Ẩn/hiện là POST CSRF; dưới khóa, cùng trạng thái trả thành công dù version cũ và không ghi/tăng version, chỉ khác trạng thái mới kiểm tra version và trả 409 qua GlobalExceptionHandler nếu cũ. Sửa/xóa vẫn kiểm tra version như trước. Xóa dùng GET xác nhận và POST `/admin/products/{id}/delete`, chỉ ADMIN; kiểm tra và xóa/flush cùng transaction. Chỉ ghi INFO sau commit, định danh đăng nhập + ID + Instant từ Clock. DataIntegrityViolation khi xóa chuyển thành từ chối tiếng Việt và rollback. Khóa ở lưu quiz và cấu hình dịch vụ gói bảo vệ các đường tạo tham chiếu cạnh tranh với xóa.

Sau review: `/quiz/results` lọc bản hiển thị từ session bằng một truy vấn gộp ID của Pet active/AVAILABLE, giữ điểm và thứ tự tương đối, không chấm lại. Lịch sử giữ nguyên bản chụp, dùng trạng thái hiện tại cho nhãn Không còn bán và bỏ liên kết chi tiết. Policy mua hàng chỉ báo Sản phẩm không còn bán; riêng checkout thêm hướng dẫn gỡ giỏ, xác nhận đơn/gia hạn không nhắc giỏ.

ProductDeletionPolicy kiểm tra OrderItem.product, CartItem.product, MonthlyCarePackage.coveredServices (dịch vụ bị tham chiếu), OrderItem.snapshotPackage, OrderItem.snapshotServices, Subscription.carePackage, Subscription.coveredServices, Appointment.service, QuizResult.matches[].petId (scalar không FK), và Pet RESERVED/SOLD qua đa hình. Không có entity giao dịch kho riêng; OrderItem bảo vệ lịch sử tiêu/hoàn kho. PetProfile, bảng kế thừa JOINED và dòng dịch vụ do gói sở hữu được xóa cùng chủ; không xóa dịch vụ của gói. OwnedPet không lưu Product/Pet ID; hồ sơ sức khỏe/tiêm tham chiếu OwnedPet độc lập. Danh sách đầy đủ bảng/cột và quyết định: [product-lifecycle.md](../product-lifecycle.md).

Giỏ hiển thị “không còn bán”, checkout từ chối không tạo đơn/trừ kho; POST xác nhận gỡ chỉ xóa dòng vẫn ẩn sau khi khóa/đọc lại. Giữ chi tiết/lịch sử đơn và đơn giá đã chụp. Dịch vụ ẩn không nhận lịch mới; gói ẩn không mua/gia hạn mới, Subscription đã cấp vẫn dùng dịch vụ còn bán. Không thay cách tính tiền hoặc Order State. Không thêm cột/thư viện; nationalized nvarchar giữ nguyên. Seed trên DB trống tăng từ 27 lên 31 sản phẩm (3 ẩn, 1 thử xóa); Phụ kiện 1 đã có OrderItem là mẫu từ chối.

Kiểm thử mới: ProductLifecycleIntegrationTest và ProductLifecycleWebTest; lý do từng test cũ thay đổi nằm trong [product-lifecycle.md](../product-lifecycle.md). SQL Server thực cần người dùng xác minh nvarchar, dữ liệu có dấu và khóa đồng thời theo tài liệu đó; H2 không thay thế kiểm chứng này.

Kiểm chứng sau khi bỏ mục menu sản phẩm ẩn ngày 03/12/2026: `mvn -B -ntp clean test` trên Java 21.0.12.1 đạt **852 test / 58 lớp, 0 thất bại, 0 lỗi, 0 bỏ qua; BUILD SUCCESS**. Chỉ sửa fragment header, hai lớp test điều hướng và ba tài liệu; giữ nguyên các test nghiệp vụ vòng đời. Chi tiết từng test/lý do trong [NAVIGATION-AUDIT.md](../NAVIGATION-AUDIT.md), cách tự xem trong [demo-script.md](../demo-script.md). MockMvc/H2 đã kiểm tra bộ lọc, URL cũ, quyền và `aria-current`; chưa chạy trình duyệt hoặc SQL Server thật trong lần sửa này.

Kết quả sau sửa review ngày 02/12/2026: `mvn -B -ntp clean test`, Java 21.0.12.1: **693 test / 52 lớp, 0 thất bại, 0 lỗi, 0 bỏ qua; BUILD SUCCESS** (thêm 18 ca so với 675 trước review). `git diff --check` sạch. Lần kiểm tra browser trước đó bị timeout, chưa xác nhận trực quan responsive; vòng sửa này kiểm chứng nội dung/trạng thái/liên kết qua MockMvc, chưa chạy SQL Server thật.

### Bổ sung ngày 01/12/2026: số điện thoại khi đặt hàng

Checkout thêm `recipientPhone` vào form/OrderView và bản sao `orders.recipient_phone` (`nvarchar(20)`, nullable, không cập nhật theo hồ sơ). Quy tắc đăng ký được trích sang [PhoneNumber.java](../../src/main/java/com/petcare/domain/PhoneNumber.java), dùng chung bởi form và domain; đăng ký vẫn cho để trống. Form giữ nguyên đầu vào khi lỗi, đơn chỉ lưu số đã chuẩn hóa. Không đổi State/kho/tiền. Chủ đơn và STAFF/ADMIN thấy số tại chi tiết; danh sách giữ projection tóm tắt; đơn cũ hiển thị “Chưa có” qua `th:text`. Gia hạn dùng số hồ sơ theo lựa chọn người dùng, từ chối thiếu/sai số trước khi tạo đơn. Seed mới có 8 đơn có số và 2 NULL đúng khóa ổn định.

Kiểm thử bổ sung: [CheckoutPhoneTest.java](../../src/test/java/com/petcare/CheckoutPhoneTest.java), [OrderPhoneSchemaTest.java](../../src/test/java/com/petcare/OrderPhoneSchemaTest.java), mở rộng CommerceWebTest, OrderServiceIntegrationTest, SubscriptionIntegrationTest, StageNineDemoTest, UnicodePersistenceTest. Test đăng ký cũ giữ nguyên; các fixture checkout cũ thêm số hợp lệ để giữ đúng mục đích kiểm thử. Lần chạy toàn bộ `mvn -B -ntp clean test` ngày 01/12/2026 bằng Java 21 thành công: **637 test / 50 lớp, 0 thất bại, 0 lỗi, 0 bỏ qua**. [CHECKOUT-PHONE.md](../CHECKOUT-PHONE.md) ghi chi tiết lý do từng test sửa và các bước SQL Server/web cần người dùng kiểm chứng. Các con số thống kê nguồn/test ở phần báo cáo trước là ảnh chụp lịch sử.

### Cập nhật header CUSTOMER — 03/12/2026

Header CUSTOMER từ 1280px có một hàng: logo, Danh mục, Quiz chọn thú cưng, Đặt lịch dịch vụ, Giỏ hàng, Menu, ô tài khoản `/account`, Đăng xuất. Menu chứa đúng chín liên kết theo thứ tự: Kết quả quiz gần nhất, Lịch sử quiz của tôi, Thú cưng của tôi, Thêm thú cưng, Lịch hẹn của tôi, Đặt hàng, Đơn hàng của tôi, Thẻ thành viên, Gói của tôi. Dưới 1280px, cùng một nút Menu thu gọn toàn bộ mục và tài khoản/đăng xuất; không nhân đôi link hoặc summary.

Dùng `details/summary`, CSS `:has`, token hướng A, không JavaScript/thư viện mới. Link hiện tại giữ `aria-current="page"`; summary dùng riêng `pc-customer-menu-current` khi trang thuộc nhóm chín mục. Header STAFF/ADMIN/khách, nội dung trang, các route, điều kiện quyền, CSRF và nghiệp vụ giữ nguyên. Bảng URL và lý do sửa từng test: [NAVIGATION-AUDIT.md](../NAVIGATION-AUDIT.md#gom-menu-customer--03122026). Bước SQL Server/profile demo: [demo-script.md](../demo-script.md#tự-kiểm-tra-header-customer--03122026). Kiểm chứng lần này: `mvn -B -ntp clean test`, Java 21.0.12.1, **869 test / 58 lớp, 0 thất bại, 0 lỗi, 0 bỏ qua; BUILD SUCCESS**, thêm 17 ca điều hướng. Log cục bộ: `logs/customer-header/clean-test.log`; số đếm ở các phần trước là lịch sử.

Kiểm chứng UI cho lần gom menu: Edge 158, profile `test`/H2, JavaScript tắt, 21 tổ hợp vai trò/viewport (CUSTOMER 320–1920px) đạt; desktop một hàng, mobile không tràn ngang, Tab/Enter/Space, active và đăng xuất hoạt động. Có xem ảnh desktop/mobile; các cặp màu chữ/nền menu đạt ít nhất 7,19:1. Kết quả tạm ở `logs/customer-header/`, không phải kiểm chứng SQL Server. Chi tiết trong NAVIGATION-AUDIT.
