# 01 — Domain: thân thiết và giảm giá

Nhóm 12 file tiếp theo sau [hồ sơ thú cưng](01-domain-04-thu-cung-tiem-phong.md). Tiến độ ở [INDEX.md](INDEX.md). Đã đọc toàn bộ từng file trong nhóm và tìm caller/test; không chạy ứng dụng, Maven, test hoặc seed. Các test được mô tả là bằng chứng trong source, không phải kết quả chạy mới.

## Thuật ngữ và quy tắc chung

Entity là đối tượng ánh xạ bảng bằng JPA; Hibernate thực hiện lưu/tải. Quan hệ LAZY có thể tải muộn trong ngữ cảnh persistence. Repository truy cập dữ liệu, service điều phối nghiệp vụ, controller nhận request và chọn trang, DTO mang dữ liệu giữa các tầng. Bean là đối tượng Spring quản lý; dependency injection truyền các đối tượng cộng tác vào constructor.

Strategy đóng gói cách tính giảm theo hạng; Factory chọn Strategy từ enum. Đa hình cho phép caller gọi cùng interface mà nhận hành vi của implementation. @Transactional gom thay đổi trong giao dịch; commit xác nhận, rollback hoàn tác ghi database, flush chưa đồng nghĩa commit. @Version phát hiện bản ghi cũ; khóa bi quan PESSIMISTIC_WRITE phối hợp các thao tác tranh chấp. Observer ở lớp event nối hoàn tất đơn/lịch với cộng điểm. Idempotent nghĩa là gọi lặp không nhân đôi tác dụng; sourceKey nhận diện nguồn ghi điểm.

Snapshot là số tiền chốt khi đặt, không tự tính lại khi hạng thay đổi. Clock là nguồn thời gian inject, thay được trong test. BigDecimal là số thập phân chính xác; scale là số chữ số phần lẻ, HALF_UP là cách làm tròn phần nửa lên. Chuẩn hóa số không thay định dạng hiển thị qua MoneyFormatter. CSRF token bảo vệ request thay đổi dữ liệu; MockMvc mô phỏng request qua Spring MVC.

| Mã hạng | Nhãn cấu hình | Ngưỡng totalPoints hiện có | Tỷ lệ giảm hiện có |
| --- | --- | --- | --- |
| BRONZE | Đồng | 0 | 0% |
| SILVER | Bạc | 500 | 3% |
| GOLD | Vàng | 2000 | 5% |
| PLATINUM | Kim cương | 5000 | 10% |

Giá trị được đối chiếu ở LoyaltyProperties và nhóm thuộc tính petcare.loyalty.tiers trong application.properties; các Strategy không hard-code tỷ lệ. Tổng điểm tích lũy quyết định hạng, số dư currentPoints dùng để đổi voucher. 100 điểm đổi một voucher, chỉ giữ tối đa một voucher chưa dùng. Giá trị giảm voucher tối đa 10000.00 do LoyaltyPricingService áp dụng sau giảm theo hạng, không phải trong Strategy.

Các đường dẫn rút gọn bên dưới lấy gốc src/main/java/com/petcare/; tên test lấy gốc src/test/java/com/petcare/. Những file ngoài 12 file chỉ được đối chiếu, chưa tick như đã giải thích xong. Getter Lombok trả kiểu tương ứng của trường; không sinh setter. Tên cột chỉ được coi là tường minh khi annotation ghi tên.

### src/main/java/com/petcare/domain/LoyaltyAccount.java

- **Loại và tầng**: Entity domain ánh xạ loyalty_accounts, giữ thẻ điểm của một CUSTOMER.

- **Mục đích**: Quản lý số dư, điểm tích lũy, hạng lưu và quyền dùng một voucher. Bảo vệ các phép cộng/trừ/đổi điểm.

- **Tính năng và trách nhiệm**: Tạo thẻ đúng vai trò; cộng điểm có chống tràn; tính/đồng bộ hạng; điều chỉnh số dư; đổi 100 điểm; tiêu thụ voucher.

- **Thành phần chính**: Long id sinh IDENTITY; long version có @Version; User customer là OneToOne LAZY, optional=false, customer_id không null và unique. long totalPoints/currentPoints không null, ban đầu 0; MembershipTier tier=BRONZE lưu STRING length=20 không null; boolean voucherAvailable không null, ban đầu false. @Check yêu cầu current_points và total_points không âm. Constructor JPA protected; public LoyaltyAccount(User) từ chối null/khác CUSTOMER bằng LoyaltyException. credit(long,LoyaltyProperties): void từ chối âm, tính cả hai tổng bằng Math.addExact trước khi gán, đổi lỗi tràn thành LoyaltyException rồi synchronizeTier. currentTier(properties): MembershipTier tính qua properties.tierFor(totalPoints), không ghi; synchronizeTier(properties): void gán tier. adjust(long,properties): void số không âm đi qua credit, số âm chỉ giảm currentPoints nếu đủ, nếu không ném LoyaltyException. redeem(): void đòi chưa có voucher và số dư≥100, trừ 100 rồi bật cờ. consumeVoucher(): void đòi cờ true rồi tắt; không tự thêm lịch sử. Getter đọc tất cả trường, boolean dùng isVoucherAvailable.

- **Luồng hoạt động**: LoyaltyAccounts khóa User, tìm/tạo thẻ, khóa thẻ đã có rồi đồng bộ hạng. LoyaltyService cộng điểm nguồn hoàn tất, điều chỉnh hoặc redeem dưới giao dịch; service tạo PointTransaction tương ứng. LoyaltyPricingService.snapshot khóa thẻ và consumeVoucher khi có giảm voucher thực tế. Ví dụ credit 500 rồi redeem cho currentPoints=400, totalPoints=500 và hạng Bạc theo cấu hình mặc định.

- **Phụ thuộc**: User/Role, MembershipTier/LoyaltyException, LoyaltyProperties, JPA/Lombok/Hibernate Check. Caller: service/LoyaltyAccounts.java, LoyaltyService.java, LoyaltyPricingService.java; config/LoyaltyDemoSeeder.java; repository/LoyaltyAccountRepository.java; domain/PointTransaction.java liên kết thẻ. LoyaltyService còn tạo thẻ tạm khi ADMIN xem khách chưa có thẻ.

- **Quy tắc nghiệp vụ và ràng buộc**: Điểm tích lũy không giảm bởi redeem/adjust âm; chỉ số dư giảm. credit(0) được phép và đồng bộ hạng; service điều chỉnh quản trị riêng chặn 0. Mỗi khách tối đa một thẻ ở DB. Entity không chứa công thức mỗi 10000 tiền được một điểm hoặc giá trị tiền của voucher.

- **Design pattern và kỹ thuật OOP**: Đóng gói trường và phương thức nghiệp vụ. Không phải State pattern: hạng tính từ điểm/cấu hình; Strategy giảm giá dùng hạng đó ở lớp khác.

- **Bảo mật, đồng thời, thời gian, dữ liệu**: Role trên User truyền vào không thay quyền người đăng nhập. @Version và unique phối hợp khóa User/thẻ trong service; gọi trực tiếp entity không tự transaction. Không Clock trong thẻ. @Check bảo vệ không âm, không bảo đảm đồng bộ tổng với toàn bộ sổ điểm nếu bỏ qua service.

- **Test liên quan**: LoyaltyDomainTest.exactThresholds, redeemAndNegativeAdjustmentNeverLowerLifetimePointsOrTier, redeemExactBalanceAndRoundDiscount; LoyaltyIntegrationTest.concurrentRedeemCannotOverspend, redeemIsAtomicVoucherIsConsumedOnceAndTierIsRetained. LoyaltyReviewIntegrationTest.changedThresholdImmediatelyAffectsQuotesCardsAndFilteringButNotExistingPrices kiểm tra tính hạng từ cấu hình mới.

- **Quan sát**: Cột tier có thể cũ khi cấu hình ngưỡng đổi; currentTier đọc đúng theo cấu hình, synchronizeTier mới ghi lại. Giảm hạng do đổi cấu hình là trường hợp khác với trừ số dư không giảm tổng. credit gán điểm trước synchronizeTier; cấu hình null/hỏng có thể gây lỗi sau gán nếu gọi thuần Java. [CẦN XÁC MINH] Chưa thấy test riêng cho mọi nhánh tràn long/cấu hình sai khi gọi entity trực tiếp.

- **Cách giải thích với giảng viên**: “Thẻ tách điểm tích lũy để xếp hạng khỏi điểm còn dùng được. Đổi voucher hoặc trừ điểm không xóa thành tích tích lũy. Service giữ khóa và ghi lịch sử cùng giao dịch với thay đổi thẻ.”

### src/main/java/com/petcare/domain/PointTransaction.java

- **Loại và tầng**: Entity domain trong point_transactions, một dòng lịch sử thay đổi điểm.

- **Mục đích**: Lưu lý do, lượng điểm có dấu, thời điểm và nguồn phát sinh để hiển thị và chống cộng trùng.

- **Tính năng và trách nhiệm**: Giữ liên kết thẻ, tùy chọn đơn/lịch hẹn; lưu loại giao dịch và sourceKey duy nhất. Không tự thay đổi số dư.

- **Thành phần chính**: Long id IDENTITY; LoyaltyAccount account ManyToOne LAZY optional=false, account_id không null. PointTransactionType type lưu STRING length=20 không null; long points không null; String description không null length=1200. Order relatedOrder và Appointment relatedAppointment ManyToOne LAZY tùy chọn, cột related_order_id/related_appointment_id. LocalDateTime createdAt không null, updatable=false; String sourceKey không null, unique, updatable=false, length=100. Constructor JPA protected, @Getter. Constructor public nhận đủ account,type,points,description,order,appointment,createdAt,sourceKey và gán trực tiếp, không validation tự viết; không @Version.

- **Luồng hoạt động**: LoyaltyService.earn khóa thẻ, kiểm tra sourceKey, credit rồi tạo EARN. redeem/adjust tạo lịch sử với UUID trong key. Seeder dùng DEMO:LOYALTY:code ổn định. Repository đọc lịch sử theo createdAt giảm dần rồi id giảm dần; LoyaltyService đưa nhãn và liên kết sang DTO.

- **Phụ thuộc**: LoyaltyAccount, PointTransactionType, Order, Appointment, LocalDateTime, JPA/Lombok. Caller tạo: service/LoyaltyService.java, config/LoyaltyDemoSeeder.java. repository/PointTransactionRepository.java lưu/tìm; LoyaltyService.view đọc lịch sử.

- **Quy tắc nghiệp vụ và ràng buộc**: EARN có thể có 0 điểm; REDEEM do service ghi -100; ADJUST dương hoặc âm. Entity không ép dấu theo type và không bắt buộc đúng một quan hệ order/appointment. Unique sourceKey là ràng buộc chống trùng ở DB; kiểm tra trước bằng service không thay ràng buộc này.

- **Design pattern và kỹ thuật OOP**: Đóng gói dòng lịch sử với getter, quan hệ tới thẻ và nguồn nghiệp vụ. Đây là sổ lịch sử, không phải event; event hoàn tất ở tầng khác kích hoạt tạo dòng.

- **Bảo mật, đồng thời, thời gian, dữ liệu**: createdAt do caller dùng LocalDateTime.now(clock), entity không tự lấy giờ. updatable=false điều khiển ORM, không đồng nghĩa database bất biến với mọi lệnh SQL. Ghi dòng và điểm trong cùng giao dịch; Unicode phụ thuộc cấu hình Hibernate và schema thật.

- **Test liên quan**: LoyaltyIntegrationTest.completionEarnsOncePromotesAndKeepsSnapshot kiểm tra key/thời gian/số dòng; rollbackCompletionAlsoRollsBackPointsAndLedger kiểm tra rollback. LoyaltyReviewIntegrationTest.concurrentAppointmentReplayCreditsOnce và orderAndAppointmentCompleteConcurrentlyWithoutLostPoints kiểm tra nguồn duy nhất và điểm không mất.

- **Quan sát**: Constructor chấp nhận cả dữ liệu thiếu/sai cho tới lúc flush hoặc caller kiểm tra; nullable=false không tự kiểm tra lúc new. Key UUID cho điều chỉnh/đổi điểm không làm mọi request HTTP lặp trở thành idempotent. [CẦN XÁC MINH] Các ràng buộc thực tế cần đối chiếu SQL Server đã triển khai.

- **Cách giải thích với giảng viên**: “PointTransaction giải thích vì sao số điểm thay đổi và liên kết nguồn phát sinh. Key duy nhất phối hợp khóa thẻ để một nguồn hoàn tất không cộng hai lần. Entity ghi lịch sử, service mới điều phối thay đổi số dư.”

### src/main/java/com/petcare/domain/discount/AbstractTierDiscount.java

- **Loại và tầng**: Lớp abstract domain triển khai DiscountStrategy, dùng chung phép tính cho bốn hạng.

- **Mục đích**: Tập trung công thức và làm tròn, để lớp cụ thể chỉ chọn hạng.

- **Tính năng và trách nhiệm**: Đọc tỷ lệ từ cấu hình hiện tại, chặn amount null/âm, tính số tiền sau giảm.

- **Thành phần chính**: private final LoyaltyProperties properties và MembershipTier tier; constructor protected gán hai tham chiếu, không kiểm tra null. public discountRate(): BigDecimal trả properties.tier(tier).getRate(). public apply(BigDecimal amount): BigDecimal từ chối null/âm bằng IllegalArgumentException; tính discount=amount*rate làm tròn scale 2 HALF_UP, trừ khỏi amount rồi làm tròn kết quả scale 2 HALF_UP. Không field DB, không sửa amount.

- **Luồng hoạt động**: Factory tạo lớp hạng, pricing gọi apply. Ví dụ Bạc với 100.50: khoản giảm 3.015 làm tròn 3.02, số còn lại 97.48; apply trả tiền còn lại, không trả khoản được giảm.

- **Phụ thuộc**: LoyaltyProperties, MembershipTier, BigDecimal/RoundingMode và DiscountStrategy. Bốn subclass trực tiếp: domain/discount/BronzeDiscount.java, SilverDiscount.java, GoldDiscount.java, PlatinumDiscount.java.

- **Quy tắc nghiệp vụ và ràng buộc**: amount≥0; tỷ lệ hợp lệ 0..1 được LoyaltyProperties.validate bảo vệ bên ngoài, không tái kiểm tra trong apply. Ngưỡng điểm không được xử lý tại lớp này.

- **Design pattern và kỹ thuật OOP**: Kế thừa dùng chung công thức, đa hình qua Strategy; subclass chọn tham số hạng. Nhánh kiểm tra số âm không phải phân nhánh theo loại đối tượng.

- **Bảo mật, đồng thời, thời gian, dữ liệu**: Không quyền/khóa/Clock/transaction. Tham chiếu final không làm nội dung cấu hình bất biến; tỷ lệ được đọc mỗi lần. Làm tròn BigDecimal không phải định dạng tiền trên giao diện.

- **Test liên quan**: LoyaltyDomainTest.strategyUsesTierRate kiểm tra bốn hạng/0/âm; redeemExactBalanceAndRoundDiscount kiểm tra 97.48; thresholdsAndRatesAreConfigurable thay tỷ lệ Bạc thành 7%.

- **Quan sát**: File chưa có Javadoc tiếng Việt giải thích Strategy/lý do dùng theo AGENTS.md. Nếu tự tạo với cấu hình null hoặc sửa cấu hình sai sau validate, phương thức không có hàng rào đầy đủ.

- **Cách giải thích với giảng viên**: “Lớp nền tính khoản giảm theo tỷ lệ rồi trả tiền sau giảm. Bốn lớp con dùng lại công thức nhưng chọn hạng khác nhau. Test phần lẻ giúp giữ quy tắc làm tròn nhất quán.”

### src/main/java/com/petcare/domain/discount/BronzeDiscount.java

- **Loại và tầng**: Concrete Strategy domain kế thừa AbstractTierDiscount cho hạng BRONZE.

- **Mục đích**: Chọn cấu hình hạng Đồng cho phép tính giảm giá chung.

- **Tính năng và trách nhiệm**: Liên kết hạng BRONZE khi tạo, kế thừa cách đọc tỷ lệ và tính số tiền sau giảm.

- **Thành phần chính**: Không field hoặc method nghiệp vụ tự viết ngoài public BronzeDiscount(LoyaltyProperties properties), gọi super(properties,MembershipTier.BRONZE). Kế thừa discountRate(): BigDecimal và apply(BigDecimal): BigDecimal; apply từ chối null/âm bằng IllegalArgumentException và làm tròn HALF_UP tới 2 chữ số. Không có mapping DB hoặc annotation bean riêng.

- **Luồng hoạt động**: DiscountStrategyFactory tạo instance, forTier(BRONZE) trả qua interface; LoyaltyPricingService gọi apply. Với cấu hình hiện có, amount=100000 giảm 0%, trả 100000.00. Pricing mới kết hợp voucher nếu là đơn.

- **Phụ thuộc**: LoyaltyProperties, MembershipTier, AbstractTierDiscount. Caller trực tiếp src/main/java/com/petcare/domain/discount/DiscountStrategyFactory.java; LoyaltyPricingService dùng gián tiếp qua interface. Test LoyaltyDomainTest chọn bằng Factory.

- **Quy tắc nghiệp vụ và ràng buộc**: Tỷ lệ 0% hiện ở LoyaltyProperties/application.properties, không hard-code trong class. Chỉ nhận cấu hình/hạng cố định; không kiểm tra tổng điểm hoặc vai trò khách.

- **Design pattern và kỹ thuật OOP**: Strategy thể hiện bằng lớp cụ thể; kế thừa dùng chung công thức, đa hình cho pricing gọi cùng apply. Class không final nhưng hiện không có subclass được tìm trong nhóm.

- **Bảo mật, đồng thời, thời gian, dữ liệu**: Không Clock, khóa, transaction hoặc dữ liệu tài khoản. Tính toán không tự persist; lớp cha đọc cấu hình mỗi lần. Giới hạn cấu hình phải được validate bên ngoài.

- **Test liên quan**: LoyaltyDomainTest.strategyUsesTierRate có dòng BRONZE, kiểm tra tỷ lệ, tiền còn lại, số 0 và đầu vào âm. Không có file test riêng cho class được tìm trong danh sách test.

- **Quan sát**: BRONZE còn là hạng pricing dùng khi khách chưa có thẻ; lớp này không tự mở thẻ. Class chưa có Javadoc tiếng Việt giải thích vai trò Strategy theo quy ước; chỉ ghi nhận, không sửa.

- **Cách giải thích với giảng viên**: “BronzeDiscount chọn quy tắc của hạng Đồng thông qua cấu hình. Công thức chung nằm ở lớp cha, nên không lặp phép tính trong từng class. Quyền hưởng hạng và voucher được service xác định trước hoặc sau bước này.”

### src/main/java/com/petcare/domain/discount/DiscountStrategy.java

- **Loại và tầng**: Interface domain, hợp đồng Strategy giảm theo hạng.

- **Mục đích**: Cho pricing sử dụng cách giảm mà không phụ thuộc lớp hạng cụ thể.

- **Tính năng và trách nhiệm**: Định nghĩa tỷ lệ và số tiền sau áp dụng; không tự chọn hạng.

- **Thành phần chính**: BigDecimal discountRate() và BigDecimal apply(BigDecimal amount), đều public abstract; không field/default method/constructor. Ý nghĩa trả về của apply được implementation hiện tại xác định là tiền còn lại; interface không khai báo checked exception.

- **Luồng hoạt động**: LoyaltyPricingService lấy Strategy từ Factory và gọi apply; sau đó tính khoản giảm bằng amount-afterTier và áp voucher riêng. Caller không tự switch bốn hạng.

- **Phụ thuộc**: BigDecimal; domain/discount/AbstractTierDiscount.java implements trực tiếp; DiscountStrategyFactory.java giữ map kiểu interface; service/LoyaltyPricingService.java dùng kết quả Factory.

- **Quy tắc nghiệp vụ và ràng buộc**: Interface không tự giới hạn amount/rate; implementation chặn null/âm và đọc cấu hình. Hợp đồng không có phương thức đổi điểm hoặc tiêu thụ voucher.

- **Design pattern và kỹ thuật OOP**: Trừu tượng qua interface và đa hình qua implementation. Đây là điểm dùng Strategy của bài tập OOP.

- **Bảo mật, đồng thời, thời gian, dữ liệu**: Không quyền, Clock, transaction hoặc DB. Không thay MoneyFormatter; BigDecimal trả ra vẫn là dữ liệu tính toán.

- **Test liên quan**: LoyaltyDomainTest.strategyUsesTierRate kiểm tra cùng hợp đồng ở cả bốn implementation qua Factory.

- **Quan sát**: Chưa có Javadoc mô tả rõ apply trả tiền sau giảm; cần đọc implementation để tránh hiểu nhầm là khoản giảm. Ghi nhận khoảng cách với quy ước Javadoc, không sửa source.

- **Cách giải thích với giảng viên**: “Interface là hợp đồng để đổi cách giảm theo hạng mà pricing giữ nguyên cách gọi. apply trả tiền còn lại theo implementation hiện tại. Các thao tác điểm/voucher nằm ở những lớp khác.”

### src/main/java/com/petcare/domain/discount/DiscountStrategyFactory.java

- **Loại và tầng**: Class domain có @Component, Factory do Spring quản lý.

- **Mục đích**: Tập trung ánh xạ MembershipTier tới Strategy tương ứng.

- **Tính năng và trách nhiệm**: Tạo bốn Strategy với cùng cấu hình và tra cứu theo enum.

- **Thành phần chính**: private final Map<MembershipTier,DiscountStrategy> strategies. Constructor public nhận LoyaltyProperties, Map.of ánh xạ BRONZE/SILVER/GOLD/PLATINUM tới new BronzeDiscount/SilverDiscount/GoldDiscount/PlatinumDiscount. forTier(MembershipTier tier): DiscountStrategy trả strategies.get(tier), không validate/fallback tự viết.

- **Luồng hoạt động**: Spring inject cấu hình để tạo Factory; LoyaltyPricingService tính currentTier trước rồi forTier/apply. Trong một Factory, các lần tra cùng hạng dùng lại instance đã tạo.

- **Phụ thuộc**: LoyaltyProperties, MembershipTier, bốn Strategy và Map. Caller sản xuất trực tiếp src/main/java/com/petcare/service/LoyaltyPricingService.java; LoyaltyDomainTest tự new Factory.

- **Quy tắc nghiệp vụ và ràng buộc**: Bốn enum hiện có đều được map. Không tự xác định hạng từ điểm và không mặc định BRONZE cho đầu vào null; không nên gọi với null.

- **Design pattern và kỹ thuật OOP**: Simple Factory/registry phối hợp Strategy. Bean Factory có thể được inject, trong khi các Strategy được new bên trong, không phải bean riêng.

- **Bảo mật, đồng thời, thời gian, dữ liệu**: Map không sửa cấu trúc được; Strategy không giữ dữ liệu khách nhưng cùng giữ cấu hình mutable. Không khóa/Clock/persist tại Factory.

- **Test liên quan**: LoyaltyDomainTest.strategyUsesTierRate tra cả bốn giá trị và kiểm tra hành vi trả ra. Chưa thấy test riêng cho forTier(null) trong test domain đã đọc.

- **Quan sát**: Thiếu Javadoc tiếng Việt giải thích pattern. Nếu thêm enum cần thêm mapping; Factory không tự phát hiện mapping thiếu qua kiểm tra riêng.

- **Cách giải thích với giảng viên**: “Factory chọn Strategy bằng enum để service không phân nhánh theo hạng. Bốn Strategy dùng cùng nguồn cấu hình. Factory chỉ chọn cách tính, không quyết định khách thuộc hạng nào.”

### src/main/java/com/petcare/domain/discount/GoldDiscount.java

- **Loại và tầng**: Concrete Strategy domain kế thừa AbstractTierDiscount cho hạng GOLD.

- **Mục đích**: Chọn cấu hình hạng Vàng cho phép tính giảm giá chung.

- **Tính năng và trách nhiệm**: Liên kết hạng GOLD khi tạo, kế thừa cách đọc tỷ lệ và tính số tiền sau giảm.

- **Thành phần chính**: Không field hoặc method nghiệp vụ tự viết ngoài public GoldDiscount(LoyaltyProperties properties), gọi super(properties,MembershipTier.GOLD). Kế thừa discountRate(): BigDecimal và apply(BigDecimal): BigDecimal; apply từ chối null/âm bằng IllegalArgumentException và làm tròn HALF_UP tới 2 chữ số. Không có mapping DB hoặc annotation bean riêng.

- **Luồng hoạt động**: DiscountStrategyFactory tạo instance, forTier(GOLD) trả qua interface; LoyaltyPricingService gọi apply. Với cấu hình hiện có, amount=100000 giảm 5%, trả 95000.00. Pricing mới kết hợp voucher nếu là đơn.

- **Phụ thuộc**: LoyaltyProperties, MembershipTier, AbstractTierDiscount. Caller trực tiếp src/main/java/com/petcare/domain/discount/DiscountStrategyFactory.java; LoyaltyPricingService dùng gián tiếp qua interface. Test LoyaltyDomainTest chọn bằng Factory.

- **Quy tắc nghiệp vụ và ràng buộc**: Tỷ lệ 5% hiện ở LoyaltyProperties/application.properties, không hard-code trong class. Chỉ nhận cấu hình/hạng cố định; không kiểm tra tổng điểm hoặc vai trò khách.

- **Design pattern và kỹ thuật OOP**: Strategy thể hiện bằng lớp cụ thể; kế thừa dùng chung công thức, đa hình cho pricing gọi cùng apply. Class không final nhưng hiện không có subclass được tìm trong nhóm.

- **Bảo mật, đồng thời, thời gian, dữ liệu**: Không Clock, khóa, transaction hoặc dữ liệu tài khoản. Tính toán không tự persist; lớp cha đọc cấu hình mỗi lần. Giới hạn cấu hình phải được validate bên ngoài.

- **Test liên quan**: LoyaltyDomainTest.strategyUsesTierRate có dòng GOLD, kiểm tra tỷ lệ, tiền còn lại, số 0 và đầu vào âm. Không có file test riêng cho class được tìm trong danh sách test.

- **Quan sát**: Ngưỡng mặc định 2000 được xác định ở cấu hình; constructor không kiểm tra khách có đủ điểm. Class chưa có Javadoc tiếng Việt giải thích vai trò Strategy theo quy ước; chỉ ghi nhận, không sửa.

- **Cách giải thích với giảng viên**: “GoldDiscount chọn quy tắc của hạng Vàng thông qua cấu hình. Công thức chung nằm ở lớp cha, nên không lặp phép tính trong từng class. Quyền hưởng hạng và voucher được service xác định trước hoặc sau bước này.”

### src/main/java/com/petcare/domain/discount/PlatinumDiscount.java

- **Loại và tầng**: Concrete Strategy domain kế thừa AbstractTierDiscount cho hạng PLATINUM.

- **Mục đích**: Chọn cấu hình hạng Kim cương cho phép tính giảm giá chung.

- **Tính năng và trách nhiệm**: Liên kết hạng PLATINUM khi tạo, kế thừa cách đọc tỷ lệ và tính số tiền sau giảm.

- **Thành phần chính**: Không field hoặc method nghiệp vụ tự viết ngoài public PlatinumDiscount(LoyaltyProperties properties), gọi super(properties,MembershipTier.PLATINUM). Kế thừa discountRate(): BigDecimal và apply(BigDecimal): BigDecimal; apply từ chối null/âm bằng IllegalArgumentException và làm tròn HALF_UP tới 2 chữ số. Không có mapping DB hoặc annotation bean riêng.

- **Luồng hoạt động**: DiscountStrategyFactory tạo instance, forTier(PLATINUM) trả qua interface; LoyaltyPricingService gọi apply. Với cấu hình hiện có, amount=100000 giảm 10%, trả 90000.00. Pricing mới kết hợp voucher nếu là đơn.

- **Phụ thuộc**: LoyaltyProperties, MembershipTier, AbstractTierDiscount. Caller trực tiếp src/main/java/com/petcare/domain/discount/DiscountStrategyFactory.java; LoyaltyPricingService dùng gián tiếp qua interface. Test LoyaltyDomainTest chọn bằng Factory.

- **Quy tắc nghiệp vụ và ràng buộc**: Tỷ lệ 10% hiện ở LoyaltyProperties/application.properties, không hard-code trong class. Chỉ nhận cấu hình/hạng cố định; không kiểm tra tổng điểm hoặc vai trò khách.

- **Design pattern và kỹ thuật OOP**: Strategy thể hiện bằng lớp cụ thể; kế thừa dùng chung công thức, đa hình cho pricing gọi cùng apply. Class không final nhưng hiện không có subclass được tìm trong nhóm.

- **Bảo mật, đồng thời, thời gian, dữ liệu**: Không Clock, khóa, transaction hoặc dữ liệu tài khoản. Tính toán không tự persist; lớp cha đọc cấu hình mỗi lần. Giới hạn cấu hình phải được validate bên ngoài.

- **Test liên quan**: LoyaltyDomainTest.strategyUsesTierRate có dòng PLATINUM, kiểm tra tỷ lệ, tiền còn lại, số 0 và đầu vào âm. Không có file test riêng cho class được tìm trong danh sách test.

- **Quan sát**: Hạng cao nhất hiện có không tự mang trần giảm bằng tiền; voucher giới hạn riêng ở pricing. Class chưa có Javadoc tiếng Việt giải thích vai trò Strategy theo quy ước; chỉ ghi nhận, không sửa.

- **Cách giải thích với giảng viên**: “PlatinumDiscount chọn quy tắc của hạng Kim cương thông qua cấu hình. Công thức chung nằm ở lớp cha, nên không lặp phép tính trong từng class. Quyền hưởng hạng và voucher được service xác định trước hoặc sau bước này.”

### src/main/java/com/petcare/domain/discount/SilverDiscount.java

- **Loại và tầng**: Concrete Strategy domain kế thừa AbstractTierDiscount cho hạng SILVER.

- **Mục đích**: Chọn cấu hình hạng Bạc cho phép tính giảm giá chung.

- **Tính năng và trách nhiệm**: Liên kết hạng SILVER khi tạo, kế thừa cách đọc tỷ lệ và tính số tiền sau giảm.

- **Thành phần chính**: Không field hoặc method nghiệp vụ tự viết ngoài public SilverDiscount(LoyaltyProperties properties), gọi super(properties,MembershipTier.SILVER). Kế thừa discountRate(): BigDecimal và apply(BigDecimal): BigDecimal; apply từ chối null/âm bằng IllegalArgumentException và làm tròn HALF_UP tới 2 chữ số. Không có mapping DB hoặc annotation bean riêng.

- **Luồng hoạt động**: DiscountStrategyFactory tạo instance, forTier(SILVER) trả qua interface; LoyaltyPricingService gọi apply. Với cấu hình hiện có, amount=100000 giảm 3%, trả 97000.00. Pricing mới kết hợp voucher nếu là đơn.

- **Phụ thuộc**: LoyaltyProperties, MembershipTier, AbstractTierDiscount. Caller trực tiếp src/main/java/com/petcare/domain/discount/DiscountStrategyFactory.java; LoyaltyPricingService dùng gián tiếp qua interface. Test LoyaltyDomainTest chọn bằng Factory và còn new SilverDiscount trực tiếp.

- **Quy tắc nghiệp vụ và ràng buộc**: Tỷ lệ 3% hiện ở LoyaltyProperties/application.properties, không hard-code trong class. Chỉ nhận cấu hình/hạng cố định; không kiểm tra tổng điểm hoặc vai trò khách.

- **Design pattern và kỹ thuật OOP**: Strategy thể hiện bằng lớp cụ thể; kế thừa dùng chung công thức, đa hình cho pricing gọi cùng apply. Class không final nhưng hiện không có subclass được tìm trong nhóm.

- **Bảo mật, đồng thời, thời gian, dữ liệu**: Không Clock, khóa, transaction hoặc dữ liệu tài khoản. Tính toán không tự persist; lớp cha đọc cấu hình mỗi lần. Giới hạn cấu hình phải được validate bên ngoài.

- **Test liên quan**: LoyaltyDomainTest.strategyUsesTierRate có dòng SILVER, kiểm tra tỷ lệ, tiền còn lại, số 0 và đầu vào âm. thresholdsAndRatesAreConfigurable và redeemExactBalanceAndRoundDiscount kiểm tra cấu hình thay đổi/làm tròn. Không có file test riêng cho class được tìm trong danh sách test.

- **Quan sát**: Test còn đổi tỷ lệ Bạc thành 7%: apply(100) trả 93; vì vậy 3% không phải hằng của class. Class chưa có Javadoc tiếng Việt giải thích vai trò Strategy theo quy ước; chỉ ghi nhận, không sửa.

- **Cách giải thích với giảng viên**: “SilverDiscount chọn quy tắc của hạng Bạc thông qua cấu hình. Công thức chung nằm ở lớp cha, nên không lặp phép tính trong từng class. Quyền hưởng hạng và voucher được service xác định trước hoặc sau bước này.”

### src/main/java/com/petcare/domain/loyalty/LoyaltyException.java

- **Loại và tầng**: Ngoại lệ domain kế thừa RuntimeException.

- **Mục đích**: Phân loại lỗi nghiệp vụ điểm/voucher và mang thông báo tiếng Việt lên web.

- **Tính năng và trách nhiệm**: Cung cấp constructor message; không tự thay dữ liệu hoặc chọn trang.

- **Thành phần chính**: public LoyaltyException(String message) gọi super(message); không field riêng/mã lỗi/constructor cause. getMessage và hành vi exception kế thừa RuntimeException; unchecked nên caller không bắt buộc khai báo throws.

- **Luồng hoạt động**: LoyaltyAccount hoặc LoyaltyService ném khi điều kiện điểm sai; LoyaltyController bắt cho thao tác đổi/điều chỉnh và đặt flash error. Lỗi transaction thoát khỏi service làm rollback theo cơ chế Spring.

- **Phụ thuộc**: java.lang.RuntimeException. Nơi ném trực tiếp: domain/LoyaltyAccount.java, service/LoyaltyService.java; nơi bắt web: controller/LoyaltyController.java. Test domain/integration dùng assertThatThrownBy hoặc catch khi tranh chấp.

- **Quy tắc nghiệp vụ và ràng buộc**: Ngưỡng 100/đủ số dư nằm ở nơi ném, không ở exception. Lỗi quyền là AccessDeniedException, lỗi tính Strategy null/âm là IllegalArgumentException, không cùng kiểu này.

- **Design pattern và kỹ thuật OOP**: Kế thừa chuyên biệt hóa ngoại lệ; tách phát hiện lỗi nghiệp vụ khỏi cách trình bày.

- **Bảo mật, đồng thời, thời gian, dữ liệu**: Không tự rollback/khóa/Clock. Rollback cần transaction bao quanh; việc controller bắt sau service khác với nuốt lỗi giữa giao dịch.

- **Test liên quan**: LoyaltyDomainTest.redeemAndNegativeAdjustmentNeverLowerLifetimePointsOrTier kiểm tra đổi lần hai, thiếu điểm, Long.MIN_VALUE; LoyaltyIntegrationTest.concurrentRedeemCannotOverspend xử lý một yêu cầu thua bằng LoyaltyException.

- **Quan sát**: Tên lớp không đại diện mọi lỗi của module; không có cơ chế tự chuyển mọi RuntimeException sang LoyaltyException.

- **Cách giải thích với giảng viên**: “Đây là lỗi nghiệp vụ điểm để controller hiển thị thông báo phù hợp. Quy tắc nằm ở domain/service, còn exception chỉ mang thông tin lỗi. Giao dịch của service mới bảo đảm rollback.”

### src/main/java/com/petcare/domain/loyalty/MembershipTier.java

- **Loại và tầng**: Enum domain chứa bốn mã hạng.

- **Mục đích**: Cung cấp khóa chung cho thẻ, cấu hình, Strategy và bộ lọc.

- **Tính năng và trách nhiệm**: Khai báo BRONZE,SILVER,GOLD,PLATINUM theo thứ tự tăng hạng hiện có.

- **Thành phần chính**: Không field/method tự viết. Java cung cấp values(), valueOf(String), name(), ordinal(); tên phải khớp khi valueOf. Annotation STRING nằm ở LoyaltyAccount.tier, không trên enum.

- **Luồng hoạt động**: LoyaltyProperties duyệt thứ tự để validate ngưỡng và tierFor; tài khoản tính hạng từ totalPoints; Factory chọn Strategy; DTO/controller dùng mã; repository lọc theo khoảng điểm do cấu hình tính.

- **Phụ thuộc**: Không import. Caller: domain/LoyaltyAccount.java; toàn bộ lớp discount chọn/tra hạng; config/LoyaltyProperties.java, LoyaltyDemoSeeder.java, AccountDemoSeeder.java; service/LoyaltyService.java, LoyaltyPricingService.java, DashboardService.java; controller/LoyaltyController.java; dto/LoyaltyView.java, CustomerSummaryView.java.

- **Quy tắc nghiệp vụ và ràng buộc**: Không chứa nhãn/ngưỡng/tỷ lệ; chúng thuộc cấu hình. Thứ tự enum có ý nghĩa vì tierFor/rangeFor và tìm hạng kế dùng thứ tự/ordinal.

- **Design pattern và kỹ thuật OOP**: Enum biểu diễn loại hạng, Strategy biểu diễn phép tính. Không phải State chỉ vì hạng có thể thay đổi.

- **Bảo mật, đồng thời, thời gian, dữ liệu**: Không quyền/Clock/transaction. Lưu STRING không phụ thuộc ordinal trong DB, nhưng thuật toán xếp hạng vẫn phụ thuộc thứ tự enum trong Java.

- **Test liên quan**: LoyaltyDomainTest.exactThresholds kiểm tra biên 499/500,1999/2000,4999/5000; thresholdsAndRatesAreConfigurable kiểm tra thay ngưỡng.

- **Quan sát**: Đổi thứ tự/ thêm enum cần đối chiếu cấu hình và Factory, không chỉ schema. Hạng lưu có thể lệch hạng tính nếu cấu hình đổi.

- **Cách giải thích với giảng viên**: “Enum là mã hạng, còn cấu hình giữ ngưỡng và quyền lợi. Hạng được tính bằng điểm tích lũy chứ không bằng số dư. Thứ tự enum tham gia thuật toán nên không nên đổi tùy ý.”

### src/main/java/com/petcare/domain/loyalty/PointTransactionType.java

- **Loại và tầng**: Enum domain phân loại dòng lịch sử điểm.

- **Mục đích**: Gắn mã giao dịch với nhãn tiếng Việt để hiển thị nhất quán.

- **Tính năng và trách nhiệm**: Khai báo ba loại EARN,REDEEM,ADJUST và getter nhãn.

- **Thành phần chính**: private final String label; constructor enum PointTransactionType(String label) gán nhãn. EARN=Tích điểm, REDEEM=Đổi điểm, ADJUST=Điều chỉnh; public getLabel(): String. Java cung cấp values/valueOf/name; cột STRING nằm trong PointTransaction.

- **Luồng hoạt động**: LoyaltyService tạo EARN khi nguồn hoàn tất, REDEEM khi đổi voucher, ADJUST khi quản trị điều chỉnh. Seeder dùng ADJUST. Khi dựng lịch sử, service gọi type.getLabel.

- **Phụ thuộc**: String/enum Java. Caller: domain/PointTransaction.java, service/LoyaltyService.java, config/LoyaltyDemoSeeder.java. Test integration lọc/kiểm tra type trên ledger.

- **Quy tắc nghiệp vụ và ràng buộc**: Không tự ràng buộc dấu điểm: service ghi REDEEM -100, ADJUST có thể hai dấu, EARN có thể 0. Nhãn không dùng làm sourceKey ổn định; service dùng tên enum/nguồn.

- **Design pattern và kỹ thuật OOP**: Đóng gói metadata bất biến trong enum, không phải Strategy hoặc State.

- **Bảo mật, đồng thời, thời gian, dữ liệu**: Không transaction/Clock/quyền hoặc DB riêng. Đổi nhãn chỉ ảnh hưởng hiển thị; đổi tên mã ảnh hưởng giá trị STRING đã lưu.

- **Test liên quan**: LoyaltyIntegrationTest.redeemIsAtomicVoucherIsConsumedOnceAndTierIsRetained kiểm tra nhãn Đổi điểm và -100; LoyaltyReviewIntegrationTest.orderAndAppointmentCompleteConcurrentlyWithoutLostPoints kiểm tra hai dòng EARN.

- **Quan sát**: Không có loại USE_VOUCHER; consumeVoucher không tự tạo một dòng PointTransaction mới trong entity. Không suy ra lịch sử voucher đầy đủ chỉ từ enum này.

- **Cách giải thích với giảng viên**: “Loại giao dịch giải thích vì sao điểm đổi, nhãn dùng cho lịch sử. Dấu và số điểm do service quyết định. Enum không tự cộng hoặc trừ tài khoản.”

## Quan sát và phần cần xác minh

- Hai số điểm có nghĩa khác nhau; trừ số dư không giảm totalPoints. Cột tier lưu có thể cũ khi đổi cấu hình, còn pricing/thẻ/bộ lọc dùng hạng tính từ ngưỡng hiện tại.
- apply trả tiền sau giảm. Test Bạc với 100.50 trả 97.48 do làm tròn khoản giảm trước; voucher do pricing áp dụng riêng, tối đa phần tiền còn lại.
- PointTransaction không tự validate constructor; unique sourceKey và khóa thẻ cùng transaction mới bảo vệ ghi điểm trùng/ghi đè. Key UUID của điều chỉnh không có cùng ý nghĩa chống lặp nguồn như EARN:ORDER:id.
- Các lớp Strategy/interface/Factory chưa có Javadoc tiếng Việt giải thích pattern theo AGENTS.md; chỉ ghi nhận, không sửa code.
- [CẦN XÁC MINH] Biên tràn long và cấu hình không hợp lệ khi gọi domain trực tiếp chưa có test riêng trong các ca đã đọc. Không coi test tích hợp là bao phủ mọi đầu vào.
- [CẦN XÁC MINH] Cần kiểm chứng unique/check/version, khóa đồng thời và nvarchar/Unicode trên SQL Server thật; test H2 không thay bằng chứng này.

## Phụ thuộc và kiểm chứng thủ công

Các nguồn đối chiếu chính: src/main/java/com/petcare/config/LoyaltyProperties.java; src/main/java/com/petcare/service/LoyaltyAccounts.java; src/main/java/com/petcare/service/LoyaltyService.java; src/main/java/com/petcare/service/LoyaltyPricingService.java; src/main/java/com/petcare/repository/LoyaltyAccountRepository.java; src/main/java/com/petcare/repository/PointTransactionRepository.java; src/main/java/com/petcare/config/LoyaltyDemoSeeder.java; src/main/resources/application.properties. Test được đối chiếu: src/test/java/com/petcare/LoyaltyDomainTest.java, src/test/java/com/petcare/LoyaltyIntegrationTest.java, src/test/java/com/petcare/LoyaltyReviewIntegrationTest.java. Các file này ngoài 12 file vẫn chưa tick như đã giải thích xong.

Người dùng có thể dùng database demo riêng, cấu hình DB_URL/DB_USERNAME/DB_PASSWORD theo README rồi chạy lệnh sau; lượt tài liệu này không chạy:

```powershell
mvn spring-boot:run '-Dspring-boot.run.profiles=demo'
```

1. Kiểm tra schema loyalty_accounts/point_transactions: unique customer_id/sourceKey, check không âm, version, kiểu nvarchar; đọc mô tả tiếng Việt sau lưu.
2. Dùng CUSTOMER mở thẻ, ADMIN điều chỉnh tới sát ngưỡng; đối chiếu totalPoints/currentPoints/hạng. Thử đổi 100 điểm rồi đổi tiếp khi voucher chưa dùng, xác nhận bị chặn.
3. Đặt hai đơn sau đổi voucher: chỉ đơn đầu dùng voucher; kiểm tra giảm theo hạng trước voucher và giá không âm. Giá chốt của đơn/lịch cũ không đổi theo hạng mới.
4. Với hai phiên cùng khách, thử đổi voucher đồng thời; với đơn/lịch hoàn tất, kiểm tra mỗi nguồn chỉ có một EARN và số dư đúng. Các ca phát lại sự kiện/rollback có trong test source, chưa thực thi tại đây.
5. Kiểm tra khách không điều chỉnh điểm hoặc xem khu quản trị; đọc lại seed qua nhiều lần khởi động, xác nhận key ổn định không nhân bản lịch sử.

## Điểm dừng của nhóm

Đủ 12/12 file thân thiết và giảm giá. Toàn bộ đạt 77/457, còn 380; domain 77/95, còn 18. Nhóm kế tiếp: 11 file gói chăm sóc trong 01-domain-06-goi-cham-soc.md. 00-TONG-QUAN.md hiện chưa tồn tại; theo kế hoạch INDEX, các tài liệu tổng hợp cuối và COVERAGE.md chỉ hoàn thiện khi tất cả nguồn đã được giải thích.
