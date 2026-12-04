# INDEX — Danh mục giải thích mã nguồn PetCare Hub

Ngày lập danh mục: 04/12/2026. Phạm vi được chốt từ `git ls-files` trên repo `D:\petcare-hub`; trạng thái ban đầu của `git status --short` và `git diff --stat` đều trống. Danh mục gồm toàn bộ file được theo dõi trong `src/`, tài liệu và tài nguyên phụ trợ trong `docs/`, cùng `pom.xml`, `README.md`, `AGENTS.md`, `.gitignore`. Tài liệu mới trong `docs/code-guide/` không tự đưa vào danh mục nguồn để tránh vòng lặp.

Đây là tiến độ đang thực hiện, chưa phải xác nhận độ phủ 100%. Dấu `[x]` chỉ được đặt khi đã đọc toàn bộ file và hoàn tất phần giải thích đủ 12 mục. Đích tài liệu của dòng chưa đánh dấu là kế hoạch; file đích có thể chưa được tạo. Đọc file để tìm phụ thuộc hoặc test không đồng nghĩa đã giải thích xong file đó.

## Thứ tự và điểm dừng

1. Domain: sản phẩm/Factory/chính sách mua → giỏ hàng/đơn hàng → lịch hẹn → hồ sơ/tiêm phòng → thân thiết/giảm giá → gói chăm sóc → tài khoản/quiz. Mỗi phần là một nhóm nội dung để báo tiến độ và tiếp tục ở ranh giới file.
2. Repository, DTO, event → service → scheduler, config/security → controller → template → static/properties → test → build/tài liệu.
3. Sau khi mọi dòng đã xong: hoàn thiện `00-TONG-QUAN.md`, `10-LUONG-NGHIEP-VU.md` (ít nhất 6 sơ đồ trình tự), `11-CAU-HOI-GIANG-VIEN.md` (40 câu) và `COVERAGE.md`.

## Phạm vi và phần bỏ qua

- 359 file trong `src/`: 95 domain; 29 service; 16 repository; 42 DTO; 10 event; 3 scheduler; 23 config; 22 controller; 1 entry point; 53 template; 4 tài nguyên chính; 58 file Java test; 3 tài nguyên test.
- 94 file trong `docs/` hiện có, kể cả script, JSON, SVG và mẫu giao diện; không tự loại bỏ file ngắn hoặc tài nguyên chỉ vì không phải Java.
- 4 file ở gốc repo: `.gitignore`, `AGENTS.md`, `README.md`, `pom.xml`.
- Bỏ qua dữ liệu sinh ra khi build: `target/`, `docs/_verification/build/`, `docs/report/build/`; dữ liệu IDE `.idea/`, mọi `*.iml`; nhật ký `*.log` (gồm `logs/` và log Maven trong các thư mục tài liệu). Các file này không thuộc mã nguồn cần giải thích. Không chạy các script tạo build/báo cáo.
- Không đưa metadata `.git/` vào tài liệu. Không đọc hoặc chép giá trị biến môi trường hay bí mật. Các thuộc tính cấu hình sẽ được giải thích theo ý nghĩa.

## Danh mục theo thư mục

## (gốc repo)

- [ ] .gitignore → 09-build-va-tai-lieu-01.md
- [ ] AGENTS.md → 09-build-va-tai-lieu-01.md
- [ ] README.md → 09-build-va-tai-lieu-01.md
- [ ] pom.xml → 09-build-va-tai-lieu-01.md

## docs

- [ ] docs/ACCOUNT.md → 09-build-va-tai-lieu-01.md
- [ ] docs/CHECKOUT-PHONE.md → 09-build-va-tai-lieu-01.md
- [ ] docs/GD7-MANUAL.md → 09-build-va-tai-lieu-01.md
- [ ] docs/MONEY-DISPLAY.md → 09-build-va-tai-lieu-01.md
- [ ] docs/NAVIGATION-AUDIT.md → 09-build-va-tai-lieu-01.md
- [ ] docs/PET-QUANTITY.md → 09-build-va-tai-lieu-01.md
- [ ] docs/PLAN.md → 09-build-va-tai-lieu-01.md
- [ ] docs/STAGE2.md → 09-build-va-tai-lieu-01.md
- [ ] docs/STAGE3A.md → 09-build-va-tai-lieu-01.md
- [ ] docs/STAGE3B.md → 09-build-va-tai-lieu-01.md
- [ ] docs/STAGE4.md → 09-build-va-tai-lieu-01.md
- [ ] docs/STAGE5B.md → 09-build-va-tai-lieu-01.md
- [ ] docs/STAGE8.md → 09-build-va-tai-lieu-01.md
- [ ] docs/STAGE9.md → 09-build-va-tai-lieu-01.md
- [ ] docs/UNICODE-AUDIT.md → 09-build-va-tai-lieu-01.md
- [ ] docs/demo-script.md → 09-build-va-tai-lieu-01.md
- [ ] docs/erd.md → 09-build-va-tai-lieu-01.md
- [ ] docs/limitations.md → 09-build-va-tai-lieu-01.md
- [ ] docs/matching-algorithm.md → 09-build-va-tai-lieu-01.md
- [ ] docs/oop-checklist.md → 09-build-va-tai-lieu-01.md
- [ ] docs/patterns.md → 09-build-va-tai-lieu-01.md
- [ ] docs/product-lifecycle.md → 09-build-va-tai-lieu-01.md
- [ ] docs/state-vaccination.md → 09-build-va-tai-lieu-01.md
- [ ] docs/uml-class-diagram.md → 09-build-va-tai-lieu-01.md

## docs/_verification

- [ ] docs/_verification/.gitignore → 09-build-va-tai-lieu-02-verification.md
- [ ] docs/_verification/README.md → 09-build-va-tai-lieu-02-verification.md
- [ ] docs/_verification/check_docs.py → 09-build-va-tai-lieu-02-verification.md
- [ ] docs/_verification/erd-1.svg → 09-build-va-tai-lieu-02-verification.md
- [ ] docs/_verification/generate_docs.py → 09-build-va-tai-lieu-02-verification.md
- [ ] docs/_verification/mermaid-results.json → 09-build-va-tai-lieu-02-verification.md
- [ ] docs/_verification/pom.xml → 09-build-va-tai-lieu-02-verification.md
- [ ] docs/_verification/prepare_test_build.py → 09-build-va-tai-lieu-02-verification.md
- [ ] docs/_verification/render_mermaid.cjs → 09-build-va-tai-lieu-02-verification.md
- [ ] docs/_verification/source-results.json → 09-build-va-tai-lieu-02-verification.md
- [ ] docs/_verification/summarize_checks.py → 09-build-va-tai-lieu-02-verification.md
- [ ] docs/_verification/test-results.json → 09-build-va-tai-lieu-02-verification.md
- [ ] docs/_verification/uml-class-diagram-1.svg → 09-build-va-tai-lieu-02-verification.md
- [ ] docs/_verification/uml-class-diagram-2.svg → 09-build-va-tai-lieu-02-verification.md
- [ ] docs/_verification/uml-class-diagram-3.svg → 09-build-va-tai-lieu-02-verification.md
- [ ] docs/_verification/uml-class-diagram-4.svg → 09-build-va-tai-lieu-02-verification.md
- [ ] docs/_verification/uml-class-diagram-5.svg → 09-build-va-tai-lieu-02-verification.md
- [ ] docs/_verification/uml-class-diagram-6.svg → 09-build-va-tai-lieu-02-verification.md
- [ ] docs/_verification/uml-class-diagram-7.svg → 09-build-va-tai-lieu-02-verification.md
- [ ] docs/_verification/uml-class-diagram-8.svg → 09-build-va-tai-lieu-02-verification.md

## docs/report

- [ ] docs/report/.gitignore → 09-build-va-tai-lieu-03-report.md
- [ ] docs/report/FACTS.md → 09-build-va-tai-lieu-03-report.md
- [ ] docs/report/INFO.md → 09-build-va-tai-lieu-03-report.md
- [ ] docs/report/assemble_evidence.py → 09-build-va-tai-lieu-03-report.md
- [ ] docs/report/ch01.md → 09-build-va-tai-lieu-03-report.md
- [ ] docs/report/ch02.md → 09-build-va-tai-lieu-03-report.md
- [ ] docs/report/check_report.py → 09-build-va-tai-lieu-03-report.md
- [ ] docs/report/prepare_evidence.py → 09-build-va-tai-lieu-03-report.md
- [ ] docs/report/report-check.json → 09-build-va-tai-lieu-03-report.md
- [ ] docs/report/routes.json → 09-build-va-tai-lieu-03-report.md
- [ ] docs/report/scope-check.json → 09-build-va-tai-lieu-03-report.md
- [ ] docs/report/source-before.json → 09-build-va-tai-lieu-03-report.md
- [ ] docs/report/source-inventory.json → 09-build-va-tai-lieu-03-report.md
- [ ] docs/report/test-results.json → 09-build-va-tai-lieu-03-report.md
- [ ] docs/report/verification-pom.xml → 09-build-va-tai-lieu-03-report.md

## docs/report/figures

- [ ] docs/report/figures/uc-care.mmd → 09-build-va-tai-lieu-03-report.md
- [ ] docs/report/figures/uc-commerce-quiz.mmd → 09-build-va-tai-lieu-03-report.md
- [ ] docs/report/figures/uc-loyalty-subscription.mmd → 09-build-va-tai-lieu-03-report.md

## docs/ui

- [ ] docs/ui/DESIGN_PROPOSAL.md → 09-build-va-tai-lieu-04-ui.md
- [ ] docs/ui/INVENTORY.md → 09-build-va-tai-lieu-04-ui.md
- [ ] docs/ui/README.md → 09-build-va-tai-lieu-04-ui.md
- [ ] docs/ui/VERIFICATION.md → 09-build-va-tai-lieu-04-ui.md
- [ ] docs/ui/build_previews.py → 09-build-va-tai-lieu-04-ui.md
- [ ] docs/ui/verify_preview.py → 09-build-va-tai-lieu-04-ui.md

## docs/ui/preview

- [ ] docs/ui/preview/index.css → 09-build-va-tai-lieu-04-ui.md
- [ ] docs/ui/preview/index.html → 09-build-va-tai-lieu-04-ui.md
- [ ] docs/ui/preview/preview.js → 09-build-va-tai-lieu-04-ui.md

## docs/ui/preview/assets

- [ ] docs/ui/preview/assets/bowl.svg → 09-build-va-tai-lieu-04-ui.md
- [ ] docs/ui/preview/assets/care.svg → 09-build-va-tai-lieu-04-ui.md
- [ ] docs/ui/preview/assets/friends.svg → 09-build-va-tai-lieu-04-ui.md
- [ ] docs/ui/preview/assets/harness.svg → 09-build-va-tai-lieu-04-ui.md
- [ ] docs/ui/preview/assets/toy.svg → 09-build-va-tai-lieu-04-ui.md

## docs/ui/preview/option-a

- [ ] docs/ui/preview/option-a/catalog.html → 09-build-va-tai-lieu-04-ui.md
- [ ] docs/ui/preview/option-a/dashboard.html → 09-build-va-tai-lieu-04-ui.md
- [ ] docs/ui/preview/option-a/index.html → 09-build-va-tai-lieu-04-ui.md
- [ ] docs/ui/preview/option-a/product.html → 09-build-va-tai-lieu-04-ui.md
- [ ] docs/ui/preview/option-a/styles.css → 09-build-va-tai-lieu-04-ui.md
- [ ] docs/ui/preview/option-a/vaccination.html → 09-build-va-tai-lieu-04-ui.md

## docs/ui/preview/option-b

- [ ] docs/ui/preview/option-b/catalog.html → 09-build-va-tai-lieu-04-ui.md
- [ ] docs/ui/preview/option-b/dashboard.html → 09-build-va-tai-lieu-04-ui.md
- [ ] docs/ui/preview/option-b/index.html → 09-build-va-tai-lieu-04-ui.md
- [ ] docs/ui/preview/option-b/product.html → 09-build-va-tai-lieu-04-ui.md
- [ ] docs/ui/preview/option-b/styles.css → 09-build-va-tai-lieu-04-ui.md
- [ ] docs/ui/preview/option-b/vaccination.html → 09-build-va-tai-lieu-04-ui.md

## docs/ui/preview/option-c

- [ ] docs/ui/preview/option-c/catalog.html → 09-build-va-tai-lieu-04-ui.md
- [ ] docs/ui/preview/option-c/dashboard.html → 09-build-va-tai-lieu-04-ui.md
- [ ] docs/ui/preview/option-c/index.html → 09-build-va-tai-lieu-04-ui.md
- [ ] docs/ui/preview/option-c/product.html → 09-build-va-tai-lieu-04-ui.md
- [ ] docs/ui/preview/option-c/styles.css → 09-build-va-tai-lieu-04-ui.md
- [ ] docs/ui/preview/option-c/vaccination.html → 09-build-va-tai-lieu-04-ui.md

## src/main/java/com/petcare

- [ ] src/main/java/com/petcare/PetcareHubApplication.java → 05-config-security.md

## src/main/java/com/petcare/config

- [ ] src/main/java/com/petcare/config/AccountDemoSeeder.java → 05-config-security.md
- [ ] src/main/java/com/petcare/config/AppointmentClockConfig.java → 05-config-security.md
- [ ] src/main/java/com/petcare/config/AppointmentDemoSeeder.java → 05-config-security.md
- [ ] src/main/java/com/petcare/config/AppointmentHours.java → 05-config-security.md
- [ ] src/main/java/com/petcare/config/DataSeeder.java → 05-config-security.md
- [ ] src/main/java/com/petcare/config/DemoDataRunner.java → 05-config-security.md
- [ ] src/main/java/com/petcare/config/LoyaltyDemoSeeder.java → 05-config-security.md
- [ ] src/main/java/com/petcare/config/LoyaltyProperties.java → 05-config-security.md
- [ ] src/main/java/com/petcare/config/MatchingDemoSeeder.java → 05-config-security.md
- [ ] src/main/java/com/petcare/config/MatchingProperties.java → 05-config-security.md
- [ ] src/main/java/com/petcare/config/MoneyFormatter.java → 05-config-security.md
- [ ] src/main/java/com/petcare/config/MutableClock.java → 05-config-security.md
- [ ] src/main/java/com/petcare/config/OrderDemoSeeder.java → 05-config-security.md
- [ ] src/main/java/com/petcare/config/PetHealthDemoSeeder.java → 05-config-security.md
- [ ] src/main/java/com/petcare/config/ProductDemoSeeder.java → 05-config-security.md
- [ ] src/main/java/com/petcare/config/ProductLifecycleDemoSeeder.java → 05-config-security.md
- [ ] src/main/java/com/petcare/config/ProductSecurityConfig.java → 05-config-security.md
- [ ] src/main/java/com/petcare/config/SecurityConfig.java → 05-config-security.md
- [ ] src/main/java/com/petcare/config/SubscriptionDemoSeeder.java → 05-config-security.md
- [ ] src/main/java/com/petcare/config/SubscriptionSchedulingConfig.java → 05-config-security.md
- [ ] src/main/java/com/petcare/config/VaccinationProperties.java → 05-config-security.md
- [ ] src/main/java/com/petcare/config/VaccinationSchedulingConfig.java → 05-config-security.md
- [ ] src/main/java/com/petcare/config/package-info.java → 05-config-security.md

## src/main/java/com/petcare/controller

- [ ] src/main/java/com/petcare/controller/AccountController.java → 04-controller-01-thuong-mai-tai-khoan.md
- [ ] src/main/java/com/petcare/controller/AppointmentController.java → 04-controller-02-cham-soc.md
- [ ] src/main/java/com/petcare/controller/AppointmentExceptionHandler.java → 05-xu-ly-loi-dieu-huong.md
- [ ] src/main/java/com/petcare/controller/AuthController.java → 04-controller-01-thuong-mai-tai-khoan.md
- [ ] src/main/java/com/petcare/controller/CartController.java → 04-controller-01-thuong-mai-tai-khoan.md
- [ ] src/main/java/com/petcare/controller/CommerceExceptionHandler.java → 05-xu-ly-loi-dieu-huong.md
- [ ] src/main/java/com/petcare/controller/DemoDateController.java → 04-controller-02-cham-soc.md
- [ ] src/main/java/com/petcare/controller/GlobalExceptionHandler.java → 05-xu-ly-loi-dieu-huong.md
- [ ] src/main/java/com/petcare/controller/HealthNavigationAdvice.java → 05-xu-ly-loi-dieu-huong.md
- [ ] src/main/java/com/petcare/controller/LoyaltyController.java → 04-controller-01-thuong-mai-tai-khoan.md
- [ ] src/main/java/com/petcare/controller/MatchingController.java → 04-controller-01-thuong-mai-tai-khoan.md
- [ ] src/main/java/com/petcare/controller/OrderController.java → 04-controller-01-thuong-mai-tai-khoan.md
- [ ] src/main/java/com/petcare/controller/OwnedPetController.java → 04-controller-02-cham-soc.md
- [ ] src/main/java/com/petcare/controller/PageController.java → 04-controller-01-thuong-mai-tai-khoan.md
- [ ] src/main/java/com/petcare/controller/PetHealthExceptionHandler.java → 05-xu-ly-loi-dieu-huong.md
- [ ] src/main/java/com/petcare/controller/ProductController.java → 04-controller-01-thuong-mai-tai-khoan.md
- [ ] src/main/java/com/petcare/controller/StaffAppointmentController.java → 04-controller-02-cham-soc.md
- [ ] src/main/java/com/petcare/controller/StaffCustomerController.java → 04-controller-01-thuong-mai-tai-khoan.md
- [ ] src/main/java/com/petcare/controller/StaffOrderController.java → 04-controller-01-thuong-mai-tai-khoan.md
- [ ] src/main/java/com/petcare/controller/StaffPetHealthController.java → 04-controller-02-cham-soc.md
- [ ] src/main/java/com/petcare/controller/SubscriptionController.java → 04-controller-02-cham-soc.md
- [ ] src/main/java/com/petcare/controller/package-info.java → 04-controller-01-thuong-mai-tai-khoan.md

## src/main/java/com/petcare/domain

- [x] src/main/java/com/petcare/domain/Accessory.java → 01-domain-01-san-pham-factory-purchase.md
- [x] src/main/java/com/petcare/domain/Appointment.java → 01-domain-03-lich-hen.md
- [x] src/main/java/com/petcare/domain/Cart.java → 01-domain-02-gio-hang-don-hang.md
- [x] src/main/java/com/petcare/domain/CartItem.java → 01-domain-02-gio-hang-don-hang.md
- [x] src/main/java/com/petcare/domain/GroomingService.java → 01-domain-01-san-pham-factory-purchase.md
- [x] src/main/java/com/petcare/domain/HealthRecord.java → 01-domain-04-thu-cung-tiem-phong.md
- [x] src/main/java/com/petcare/domain/LoyaltyAccount.java → 01-domain-05-than-thiet-giam-gia.md
- [x] src/main/java/com/petcare/domain/MonthlyCarePackage.java → 01-domain-01-san-pham-factory-purchase.md
- [x] src/main/java/com/petcare/domain/Order.java → 01-domain-02-gio-hang-don-hang.md
- [x] src/main/java/com/petcare/domain/OrderItem.java → 01-domain-02-gio-hang-don-hang.md
- [x] src/main/java/com/petcare/domain/OwnedPet.java → 01-domain-04-thu-cung-tiem-phong.md
- [x] src/main/java/com/petcare/domain/Pet.java → 01-domain-01-san-pham-factory-purchase.md
- [x] src/main/java/com/petcare/domain/PetHealthValidation.java → 01-domain-04-thu-cung-tiem-phong.md
- [x] src/main/java/com/petcare/domain/PetProfile.java → 01-domain-01-san-pham-factory-purchase.md
- [x] src/main/java/com/petcare/domain/PetStatus.java → 01-domain-01-san-pham-factory-purchase.md
- [x] src/main/java/com/petcare/domain/PhoneNumber.java → 01-domain-07-tai-khoan-quiz.md
- [x] src/main/java/com/petcare/domain/PointTransaction.java → 01-domain-05-than-thiet-giam-gia.md
- [x] src/main/java/com/petcare/domain/Product.java → 01-domain-01-san-pham-factory-purchase.md
- [x] src/main/java/com/petcare/domain/ProductDeletionException.java → 01-domain-01-san-pham-factory-purchase.md
- [x] src/main/java/com/petcare/domain/ProductType.java → 01-domain-01-san-pham-factory-purchase.md
- [x] src/main/java/com/petcare/domain/ProductVersionConflictException.java → 01-domain-01-san-pham-factory-purchase.md
- [x] src/main/java/com/petcare/domain/ProductVisibility.java → 01-domain-01-san-pham-factory-purchase.md
- [x] src/main/java/com/petcare/domain/ProfileAddress.java → 01-domain-07-tai-khoan-quiz.md
- [x] src/main/java/com/petcare/domain/ProfileConflictException.java → 01-domain-07-tai-khoan-quiz.md
- [x] src/main/java/com/petcare/domain/QuizMatchSnapshot.java → 01-domain-07-tai-khoan-quiz.md
- [x] src/main/java/com/petcare/domain/QuizResult.java → 01-domain-07-tai-khoan-quiz.md
- [x] src/main/java/com/petcare/domain/Role.java → 01-domain-07-tai-khoan-quiz.md
- [x] src/main/java/com/petcare/domain/ServiceItem.java → 01-domain-01-san-pham-factory-purchase.md
- [x] src/main/java/com/petcare/domain/Species.java → 01-domain-01-san-pham-factory-purchase.md
- [x] src/main/java/com/petcare/domain/Subscription.java → 01-domain-06-goi-cham-soc.md
- [x] src/main/java/com/petcare/domain/SubscriptionGrant.java → 01-domain-06-goi-cham-soc.md
- [x] src/main/java/com/petcare/domain/User.java → 01-domain-07-tai-khoan-quiz.md
- [x] src/main/java/com/petcare/domain/VaccinationRecord.java → 01-domain-04-thu-cung-tiem-phong.md
- [x] src/main/java/com/petcare/domain/VetService.java → 01-domain-01-san-pham-factory-purchase.md
- [x] src/main/java/com/petcare/domain/package-info.java → 01-domain-01-san-pham-factory-purchase.md

## src/main/java/com/petcare/domain/appointment

- [x] src/main/java/com/petcare/domain/appointment/AbstractAppointmentState.java → 01-domain-03-lich-hen.md
- [x] src/main/java/com/petcare/domain/appointment/AppointmentAction.java → 01-domain-03-lich-hen.md
- [x] src/main/java/com/petcare/domain/appointment/AppointmentException.java → 01-domain-03-lich-hen.md
- [x] src/main/java/com/petcare/domain/appointment/AppointmentServices.java → 01-domain-03-lich-hen.md
- [x] src/main/java/com/petcare/domain/appointment/AppointmentState.java → 01-domain-03-lich-hen.md
- [x] src/main/java/com/petcare/domain/appointment/AppointmentStateFactory.java → 01-domain-03-lich-hen.md
- [x] src/main/java/com/petcare/domain/appointment/AppointmentStatus.java → 01-domain-03-lich-hen.md
- [x] src/main/java/com/petcare/domain/appointment/BookedState.java → 01-domain-03-lich-hen.md
- [x] src/main/java/com/petcare/domain/appointment/CancelledState.java → 01-domain-03-lich-hen.md
- [x] src/main/java/com/petcare/domain/appointment/DoneState.java → 01-domain-03-lich-hen.md
- [x] src/main/java/com/petcare/domain/appointment/InProgressState.java → 01-domain-03-lich-hen.md

## src/main/java/com/petcare/domain/discount

- [x] src/main/java/com/petcare/domain/discount/AbstractTierDiscount.java → 01-domain-05-than-thiet-giam-gia.md
- [x] src/main/java/com/petcare/domain/discount/BronzeDiscount.java → 01-domain-05-than-thiet-giam-gia.md
- [x] src/main/java/com/petcare/domain/discount/DiscountStrategy.java → 01-domain-05-than-thiet-giam-gia.md
- [x] src/main/java/com/petcare/domain/discount/DiscountStrategyFactory.java → 01-domain-05-than-thiet-giam-gia.md
- [x] src/main/java/com/petcare/domain/discount/GoldDiscount.java → 01-domain-05-than-thiet-giam-gia.md
- [x] src/main/java/com/petcare/domain/discount/PlatinumDiscount.java → 01-domain-05-than-thiet-giam-gia.md
- [x] src/main/java/com/petcare/domain/discount/SilverDiscount.java → 01-domain-05-than-thiet-giam-gia.md

## src/main/java/com/petcare/domain/factory

- [x] src/main/java/com/petcare/domain/factory/ProductFactory.java → 01-domain-01-san-pham-factory-purchase.md

## src/main/java/com/petcare/domain/loyalty

- [x] src/main/java/com/petcare/domain/loyalty/LoyaltyException.java → 01-domain-05-than-thiet-giam-gia.md
- [x] src/main/java/com/petcare/domain/loyalty/MembershipTier.java → 01-domain-05-than-thiet-giam-gia.md
- [x] src/main/java/com/petcare/domain/loyalty/PointTransactionType.java → 01-domain-05-than-thiet-giam-gia.md

## src/main/java/com/petcare/domain/order

- [x] src/main/java/com/petcare/domain/order/AbstractOrderState.java → 01-domain-02-gio-hang-don-hang.md
- [x] src/main/java/com/petcare/domain/order/CancelledState.java → 01-domain-02-gio-hang-don-hang.md
- [x] src/main/java/com/petcare/domain/order/CompletedState.java → 01-domain-02-gio-hang-don-hang.md
- [x] src/main/java/com/petcare/domain/order/ConfirmedState.java → 01-domain-02-gio-hang-don-hang.md
- [x] src/main/java/com/petcare/domain/order/InvalidStateTransitionException.java → 01-domain-02-gio-hang-don-hang.md
- [x] src/main/java/com/petcare/domain/order/OrderAction.java → 01-domain-02-gio-hang-don-hang.md
- [x] src/main/java/com/petcare/domain/order/OrderState.java → 01-domain-02-gio-hang-don-hang.md
- [x] src/main/java/com/petcare/domain/order/OrderStateFactory.java → 01-domain-02-gio-hang-don-hang.md
- [x] src/main/java/com/petcare/domain/order/OrderStatus.java → 01-domain-02-gio-hang-don-hang.md
- [x] src/main/java/com/petcare/domain/order/PendingState.java → 01-domain-02-gio-hang-don-hang.md
- [x] src/main/java/com/petcare/domain/order/ShippingState.java → 01-domain-02-gio-hang-don-hang.md

## src/main/java/com/petcare/domain/purchase

- [x] src/main/java/com/petcare/domain/purchase/AccessoryPurchasePolicy.java → 01-domain-01-san-pham-factory-purchase.md
- [x] src/main/java/com/petcare/domain/purchase/AppointmentPurchasePolicy.java → 01-domain-01-san-pham-factory-purchase.md
- [x] src/main/java/com/petcare/domain/purchase/PackagePurchasePolicy.java → 01-domain-01-san-pham-factory-purchase.md
- [x] src/main/java/com/petcare/domain/purchase/PetPurchasePolicy.java → 01-domain-01-san-pham-factory-purchase.md
- [x] src/main/java/com/petcare/domain/purchase/ProductPurchasePolicy.java → 01-domain-01-san-pham-factory-purchase.md
- [x] src/main/java/com/petcare/domain/purchase/PurchaseException.java → 01-domain-01-san-pham-factory-purchase.md
- [x] src/main/java/com/petcare/domain/purchase/PurchasePolicies.java → 01-domain-01-san-pham-factory-purchase.md
- [x] src/main/java/com/petcare/domain/purchase/TypedPurchasePolicy.java → 01-domain-01-san-pham-factory-purchase.md

## src/main/java/com/petcare/domain/subscription

- [x] src/main/java/com/petcare/domain/subscription/AbstractSubscriptionState.java → 01-domain-06-goi-cham-soc.md
- [x] src/main/java/com/petcare/domain/subscription/ActiveState.java → 01-domain-06-goi-cham-soc.md
- [x] src/main/java/com/petcare/domain/subscription/CancelledState.java → 01-domain-06-goi-cham-soc.md
- [x] src/main/java/com/petcare/domain/subscription/ExpiredState.java → 01-domain-06-goi-cham-soc.md
- [x] src/main/java/com/petcare/domain/subscription/PackageCoverage.java → 01-domain-06-goi-cham-soc.md
- [x] src/main/java/com/petcare/domain/subscription/SubscriptionBenefits.java → 01-domain-06-goi-cham-soc.md
- [x] src/main/java/com/petcare/domain/subscription/SubscriptionState.java → 01-domain-06-goi-cham-soc.md
- [x] src/main/java/com/petcare/domain/subscription/SubscriptionStates.java → 01-domain-06-goi-cham-soc.md
- [x] src/main/java/com/petcare/domain/subscription/SubscriptionStatus.java → 01-domain-06-goi-cham-soc.md

## src/main/java/com/petcare/domain/vaccination

- [x] src/main/java/com/petcare/domain/vaccination/AbstractVaccinationState.java → 01-domain-04-thu-cung-tiem-phong.md
- [x] src/main/java/com/petcare/domain/vaccination/ActiveVaccinationState.java → 01-domain-04-thu-cung-tiem-phong.md
- [x] src/main/java/com/petcare/domain/vaccination/CompletedState.java → 01-domain-04-thu-cung-tiem-phong.md
- [x] src/main/java/com/petcare/domain/vaccination/DueSoonState.java → 01-domain-04-thu-cung-tiem-phong.md
- [x] src/main/java/com/petcare/domain/vaccination/OverdueState.java → 01-domain-04-thu-cung-tiem-phong.md
- [x] src/main/java/com/petcare/domain/vaccination/ScheduledState.java → 01-domain-04-thu-cung-tiem-phong.md
- [x] src/main/java/com/petcare/domain/vaccination/VaccinationScheduleTemplate.java → 01-domain-04-thu-cung-tiem-phong.md
- [x] src/main/java/com/petcare/domain/vaccination/VaccinationState.java → 01-domain-04-thu-cung-tiem-phong.md
- [x] src/main/java/com/petcare/domain/vaccination/VaccinationStateFactory.java → 01-domain-04-thu-cung-tiem-phong.md
- [x] src/main/java/com/petcare/domain/vaccination/VaccinationStatus.java → 01-domain-04-thu-cung-tiem-phong.md

## src/main/java/com/petcare/dto

- [ ] src/main/java/com/petcare/dto/AccountForm.java → 03-dto.md
- [ ] src/main/java/com/petcare/dto/AccountView.java → 03-dto.md
- [ ] src/main/java/com/petcare/dto/AppointmentConfirmation.java → 03-dto.md
- [ ] src/main/java/com/petcare/dto/AppointmentForm.java → 03-dto.md
- [ ] src/main/java/com/petcare/dto/AppointmentSelection.java → 03-dto.md
- [ ] src/main/java/com/petcare/dto/AppointmentServiceView.java → 03-dto.md
- [ ] src/main/java/com/petcare/dto/AppointmentSlots.java → 03-dto.md
- [ ] src/main/java/com/petcare/dto/AppointmentView.java → 03-dto.md
- [ ] src/main/java/com/petcare/dto/CartView.java → 03-dto.md
- [ ] src/main/java/com/petcare/dto/CheckoutForm.java → 03-dto.md
- [ ] src/main/java/com/petcare/dto/CustomerSummaryView.java → 03-dto.md
- [ ] src/main/java/com/petcare/dto/DashboardView.java → 03-dto.md
- [ ] src/main/java/com/petcare/dto/HealthRecordForm.java → 03-dto.md
- [ ] src/main/java/com/petcare/dto/HealthRecordView.java → 03-dto.md
- [ ] src/main/java/com/petcare/dto/HomeSize.java → 03-dto.md
- [ ] src/main/java/com/petcare/dto/LoyaltyQuote.java → 03-dto.md
- [ ] src/main/java/com/petcare/dto/LoyaltyView.java → 03-dto.md
- [ ] src/main/java/com/petcare/dto/MatchComponent.java → 03-dto.md
- [ ] src/main/java/com/petcare/dto/MatchResult.java → 03-dto.md
- [ ] src/main/java/com/petcare/dto/OrderStatusView.java → 03-dto.md
- [ ] src/main/java/com/petcare/dto/OrderSummaryView.java → 03-dto.md
- [ ] src/main/java/com/petcare/dto/OrderView.java → 03-dto.md
- [ ] src/main/java/com/petcare/dto/OwnedPetForm.java → 03-dto.md
- [ ] src/main/java/com/petcare/dto/OwnedPetView.java → 03-dto.md
- [ ] src/main/java/com/petcare/dto/PetHealthView.java → 03-dto.md
- [ ] src/main/java/com/petcare/dto/PetProfileForm.java → 03-dto.md
- [ ] src/main/java/com/petcare/dto/ProductForm.java → 03-dto.md
- [ ] src/main/java/com/petcare/dto/ProductView.java → 03-dto.md
- [ ] src/main/java/com/petcare/dto/PurchaseAvailability.java → 03-dto.md
- [ ] src/main/java/com/petcare/dto/QuantityForm.java → 03-dto.md
- [ ] src/main/java/com/petcare/dto/QuizAnswers.java → 03-dto.md
- [ ] src/main/java/com/petcare/dto/QuizReport.java → 03-dto.md
- [ ] src/main/java/com/petcare/dto/QuizSummary.java → 03-dto.md
- [ ] src/main/java/com/petcare/dto/RegistrationRequest.java → 03-dto.md
- [ ] src/main/java/com/petcare/dto/SubscriptionPreview.java → 03-dto.md
- [ ] src/main/java/com/petcare/dto/SubscriptionView.java → 03-dto.md
- [ ] src/main/java/com/petcare/dto/VaccinationView.java → 03-dto.md
- [ ] src/main/java/com/petcare/dto/package-info.java → 03-dto.md

## src/main/java/com/petcare/dto/validation

- [ ] src/main/java/com/petcare/dto/validation/AccountProfileValidator.java → 03-dto.md
- [ ] src/main/java/com/petcare/dto/validation/PhoneValidator.java → 03-dto.md
- [ ] src/main/java/com/petcare/dto/validation/ValidAccountProfile.java → 03-dto.md
- [ ] src/main/java/com/petcare/dto/validation/ValidPhone.java → 03-dto.md

## src/main/java/com/petcare/event

- [ ] src/main/java/com/petcare/event/AppointmentCompletedEvent.java → 03-event.md
- [ ] src/main/java/com/petcare/event/LoyaltyEventListener.java → 03-event.md
- [ ] src/main/java/com/petcare/event/OrderCompletedEvent.java → 03-event.md
- [ ] src/main/java/com/petcare/event/OrderTimestampListener.java → 03-event.md
- [ ] src/main/java/com/petcare/event/ProductTimestampListener.java → 03-event.md
- [ ] src/main/java/com/petcare/event/SubscriptionEventListener.java → 03-event.md
- [ ] src/main/java/com/petcare/event/UserTimestampListener.java → 03-event.md
- [ ] src/main/java/com/petcare/event/VaccinationStatusChangedEvent.java → 03-event.md
- [ ] src/main/java/com/petcare/event/VaccinationStatusChangedListener.java → 03-event.md
- [ ] src/main/java/com/petcare/event/package-info.java → 03-event.md

## src/main/java/com/petcare/repository

- [ ] src/main/java/com/petcare/repository/AppointmentRepository.java → 03-repository.md
- [ ] src/main/java/com/petcare/repository/AppointmentServiceRepository.java → 03-repository.md
- [ ] src/main/java/com/petcare/repository/CartRepository.java → 03-repository.md
- [ ] src/main/java/com/petcare/repository/HealthRecordRepository.java → 03-repository.md
- [ ] src/main/java/com/petcare/repository/LoyaltyAccountRepository.java → 03-repository.md
- [ ] src/main/java/com/petcare/repository/MatchingPetRepository.java → 03-repository.md
- [ ] src/main/java/com/petcare/repository/OrderRepository.java → 03-repository.md
- [ ] src/main/java/com/petcare/repository/OwnedPetRepository.java → 03-repository.md
- [ ] src/main/java/com/petcare/repository/PointTransactionRepository.java → 03-repository.md
- [ ] src/main/java/com/petcare/repository/ProductRepository.java → 03-repository.md
- [ ] src/main/java/com/petcare/repository/QuizResultRepository.java → 03-repository.md
- [ ] src/main/java/com/petcare/repository/SubscriptionGrantRepository.java → 03-repository.md
- [ ] src/main/java/com/petcare/repository/SubscriptionRepository.java → 03-repository.md
- [ ] src/main/java/com/petcare/repository/UserRepository.java → 03-repository.md
- [ ] src/main/java/com/petcare/repository/VaccinationRecordRepository.java → 03-repository.md
- [ ] src/main/java/com/petcare/repository/package-info.java → 03-repository.md

## src/main/java/com/petcare/scheduler

- [ ] src/main/java/com/petcare/scheduler/SubscriptionScheduler.java → 03-scheduler.md
- [ ] src/main/java/com/petcare/scheduler/VaccinationScheduler.java → 03-scheduler.md
- [ ] src/main/java/com/petcare/scheduler/package-info.java → 03-scheduler.md

## src/main/java/com/petcare/service

- [ ] src/main/java/com/petcare/service/AccountService.java → 02-service-01-thuong-mai-tai-khoan.md
- [ ] src/main/java/com/petcare/service/AppointmentPolicy.java → 02-service-02-cham-soc.md
- [ ] src/main/java/com/petcare/service/AppointmentService.java → 02-service-02-cham-soc.md
- [ ] src/main/java/com/petcare/service/CartService.java → 02-service-01-thuong-mai-tai-khoan.md
- [ ] src/main/java/com/petcare/service/CommerceAccess.java → 02-service-01-thuong-mai-tai-khoan.md
- [ ] src/main/java/com/petcare/service/CommerceLocks.java → 02-service-01-thuong-mai-tai-khoan.md
- [ ] src/main/java/com/petcare/service/CommerceService.java → 02-service-01-thuong-mai-tai-khoan.md
- [ ] src/main/java/com/petcare/service/CustomerDirectoryService.java → 02-service-01-thuong-mai-tai-khoan.md
- [ ] src/main/java/com/petcare/service/DashboardService.java → 02-service-01-thuong-mai-tai-khoan.md
- [ ] src/main/java/com/petcare/service/DatabaseUserDetailsService.java → 02-service-01-thuong-mai-tai-khoan.md
- [ ] src/main/java/com/petcare/service/DemoDateService.java → 02-service-02-cham-soc.md
- [ ] src/main/java/com/petcare/service/LoyaltyAccounts.java → 02-service-01-thuong-mai-tai-khoan.md
- [ ] src/main/java/com/petcare/service/LoyaltyPricingService.java → 02-service-01-thuong-mai-tai-khoan.md
- [ ] src/main/java/com/petcare/service/LoyaltyService.java → 02-service-01-thuong-mai-tai-khoan.md
- [ ] src/main/java/com/petcare/service/MatchingService.java → 02-service-03-ghep-doi.md
- [ ] src/main/java/com/petcare/service/OrderService.java → 02-service-01-thuong-mai-tai-khoan.md
- [ ] src/main/java/com/petcare/service/OwnedPetService.java → 02-service-02-cham-soc.md
- [ ] src/main/java/com/petcare/service/PetHealthService.java → 02-service-02-cham-soc.md
- [ ] src/main/java/com/petcare/service/ProductDeletionPolicy.java → 02-service-01-thuong-mai-tai-khoan.md
- [ ] src/main/java/com/petcare/service/ProductService.java → 02-service-01-thuong-mai-tai-khoan.md
- [ ] src/main/java/com/petcare/service/RegistrationService.java → 02-service-01-thuong-mai-tai-khoan.md
- [ ] src/main/java/com/petcare/service/SubscriptionService.java → 02-service-02-cham-soc.md
- [ ] src/main/java/com/petcare/service/VaccinationService.java → 02-service-02-cham-soc.md
- [ ] src/main/java/com/petcare/service/package-info.java → 02-service-01-thuong-mai-tai-khoan.md

## src/main/java/com/petcare/service/matching

- [ ] src/main/java/com/petcare/service/matching/AbstractScoreStrategy.java → 02-service-03-ghep-doi.md
- [ ] src/main/java/com/petcare/service/matching/BudgetFirstStrategy.java → 02-service-03-ghep-doi.md
- [ ] src/main/java/com/petcare/service/matching/MatchCriterion.java → 02-service-03-ghep-doi.md
- [ ] src/main/java/com/petcare/service/matching/MatchingStrategy.java → 02-service-03-ghep-doi.md
- [ ] src/main/java/com/petcare/service/matching/WeightedScoreStrategy.java → 02-service-03-ghep-doi.md

## src/main/resources

- [ ] src/main/resources/application.properties → 07-static-resources.md
- [ ] src/main/resources/messages.properties → 07-static-resources.md

## src/main/resources/static/css

- [ ] src/main/resources/static/css/petcare.css → 07-static-resources.md

## src/main/resources/static/images

- [ ] src/main/resources/static/images/friends.svg → 07-static-resources.md

## src/main/resources/templates

- [ ] src/main/resources/templates/403.html → 06-template-loi.md
- [ ] src/main/resources/templates/admin.html → 06-template-quan-tri-nhan-vien.md
- [ ] src/main/resources/templates/home.html → 06-template-cong-khai.md
- [ ] src/main/resources/templates/login.html → 06-template-cong-khai.md
- [ ] src/main/resources/templates/register.html → 06-template-cong-khai.md
- [ ] src/main/resources/templates/staff.html → 06-template-quan-tri-nhan-vien.md

## src/main/resources/templates/account

- [ ] src/main/resources/templates/account/conflict.html → 06-template-tai-khoan-khach-hang.md
- [ ] src/main/resources/templates/account/customer.html → 06-template-tai-khoan-khach-hang.md
- [ ] src/main/resources/templates/account/customers.html → 06-template-tai-khoan-khach-hang.md
- [ ] src/main/resources/templates/account/fragments.html → 06-template-tai-khoan-khach-hang.md
- [ ] src/main/resources/templates/account/profile.html → 06-template-tai-khoan-khach-hang.md

## src/main/resources/templates/appointments

- [ ] src/main/resources/templates/appointments/confirm.html → 06-template-lich-hen.md
- [ ] src/main/resources/templates/appointments/detail.html → 06-template-lich-hen.md
- [ ] src/main/resources/templates/appointments/fragments.html → 06-template-lich-hen.md
- [ ] src/main/resources/templates/appointments/list.html → 06-template-lich-hen.md
- [ ] src/main/resources/templates/appointments/services.html → 06-template-lich-hen.md
- [ ] src/main/resources/templates/appointments/slots.html → 06-template-lich-hen.md

## src/main/resources/templates/commerce

- [ ] src/main/resources/templates/commerce/cart.html → 06-template-gio-hang-don-hang.md
- [ ] src/main/resources/templates/commerce/checkout.html → 06-template-gio-hang-don-hang.md
- [ ] src/main/resources/templates/commerce/order-fragments.html → 06-template-gio-hang-don-hang.md
- [ ] src/main/resources/templates/commerce/order.html → 06-template-gio-hang-don-hang.md
- [ ] src/main/resources/templates/commerce/orders.html → 06-template-gio-hang-don-hang.md
- [ ] src/main/resources/templates/commerce/purchase.html → 06-template-gio-hang-don-hang.md

## src/main/resources/templates/error

- [ ] src/main/resources/templates/error/403.html → 06-template-loi.md
- [ ] src/main/resources/templates/error/404.html → 06-template-loi.md
- [ ] src/main/resources/templates/error/500.html → 06-template-loi.md
- [ ] src/main/resources/templates/error/request.html → 06-template-loi.md

## src/main/resources/templates/fragments

- [ ] src/main/resources/templates/fragments/layout.html → 06-template-layout-fragments.md
- [ ] src/main/resources/templates/fragments/money.html → 06-template-layout-fragments.md
- [ ] src/main/resources/templates/fragments/pagination.html → 06-template-layout-fragments.md

## src/main/resources/templates/health

- [ ] src/main/resources/templates/health/alerts.html → 06-template-thu-cung-tiem-phong.md
- [ ] src/main/resources/templates/health/demo.html → 06-template-thu-cung-tiem-phong.md
- [ ] src/main/resources/templates/health/detail.html → 06-template-thu-cung-tiem-phong.md
- [ ] src/main/resources/templates/health/navigation.html → 06-template-thu-cung-tiem-phong.md
- [ ] src/main/resources/templates/health/pet-form.html → 06-template-thu-cung-tiem-phong.md
- [ ] src/main/resources/templates/health/pets.html → 06-template-thu-cung-tiem-phong.md
- [ ] src/main/resources/templates/health/record-form.html → 06-template-thu-cung-tiem-phong.md
- [ ] src/main/resources/templates/health/vaccination.html → 06-template-thu-cung-tiem-phong.md

## src/main/resources/templates/loyalty

- [ ] src/main/resources/templates/loyalty/card.html → 06-template-than-thiet.md
- [ ] src/main/resources/templates/loyalty/fragments.html → 06-template-than-thiet.md
- [ ] src/main/resources/templates/loyalty/members.html → 06-template-than-thiet.md
- [ ] src/main/resources/templates/loyalty/navigation.html → 06-template-than-thiet.md

## src/main/resources/templates/matching

- [ ] src/main/resources/templates/matching/history.html → 06-template-quiz.md
- [ ] src/main/resources/templates/matching/navigation.html → 06-template-quiz.md
- [ ] src/main/resources/templates/matching/quiz.html → 06-template-quiz.md
- [ ] src/main/resources/templates/matching/results.html → 06-template-quiz.md

## src/main/resources/templates/products

- [ ] src/main/resources/templates/products/delete.html → 06-template-san-pham.md
- [ ] src/main/resources/templates/products/detail.html → 06-template-san-pham.md
- [ ] src/main/resources/templates/products/form.html → 06-template-san-pham.md
- [ ] src/main/resources/templates/products/image.html → 06-template-san-pham.md
- [ ] src/main/resources/templates/products/list.html → 06-template-san-pham.md

## src/main/resources/templates/subscriptions

- [ ] src/main/resources/templates/subscriptions/list.html → 06-template-goi-cham-soc.md
- [ ] src/main/resources/templates/subscriptions/navigation.html → 06-template-goi-cham-soc.md

## src/test/java/com/petcare

- [ ] src/test/java/com/petcare/AccountConcurrencyTest.java → 08-test-02-service-dong-thoi.md
- [ ] src/test/java/com/petcare/AccountDemoTest.java → 08-test-04-schema-du-lieu.md
- [ ] src/test/java/com/petcare/AccountSchemaTest.java → 08-test-04-schema-du-lieu.md
- [ ] src/test/java/com/petcare/AccountWebTest.java → 08-test-03-web-phan-quyen.md
- [ ] src/test/java/com/petcare/AppointmentDemoTest.java → 08-test-04-schema-du-lieu.md
- [ ] src/test/java/com/petcare/AppointmentPolicyTest.java → 08-test-01-domain-state.md
- [ ] src/test/java/com/petcare/AppointmentStateTest.java → 08-test-01-domain-state.md
- [ ] src/test/java/com/petcare/AppointmentWebTest.java → 08-test-03-web-phan-quyen.md
- [ ] src/test/java/com/petcare/CartPurchaseTest.java → 08-test-02-service-dong-thoi.md
- [ ] src/test/java/com/petcare/CheckoutPhoneTest.java → 08-test-02-service-dong-thoi.md
- [ ] src/test/java/com/petcare/CommerceWebTest.java → 08-test-03-web-phan-quyen.md
- [ ] src/test/java/com/petcare/CustomerDirectoryRepositoryTest.java → 08-test-04-schema-du-lieu.md
- [ ] src/test/java/com/petcare/DashboardIntegrationTest.java → 08-test-02-service-dong-thoi.md
- [ ] src/test/java/com/petcare/DomainDependencyTest.java → 08-test-01-domain-state.md
- [ ] src/test/java/com/petcare/GroomingDetailsViewTest.java → 08-test-05-giao-dien.md
- [ ] src/test/java/com/petcare/LoyaltyDomainTest.java → 08-test-01-domain-state.md
- [ ] src/test/java/com/petcare/LoyaltyIntegrationTest.java → 08-test-02-service-dong-thoi.md
- [ ] src/test/java/com/petcare/LoyaltyReviewIntegrationTest.java → 08-test-02-service-dong-thoi.md
- [ ] src/test/java/com/petcare/MatchingDemoTest.java → 08-test-04-schema-du-lieu.md
- [ ] src/test/java/com/petcare/MatchingServiceTest.java → 08-test-02-service-dong-thoi.md
- [ ] src/test/java/com/petcare/MatchingStrategyTest.java → 08-test-01-domain-state.md
- [ ] src/test/java/com/petcare/MatchingWebTest.java → 08-test-03-web-phan-quyen.md
- [ ] src/test/java/com/petcare/MenuNavigationTest.java → 08-test-05-giao-dien.md
- [ ] src/test/java/com/petcare/MoneyFormatterTest.java → 08-test-01-domain-state.md
- [ ] src/test/java/com/petcare/MoneyTemplateTest.java → 08-test-05-giao-dien.md
- [ ] src/test/java/com/petcare/MoneyWebTest.java → 08-test-05-giao-dien.md
- [ ] src/test/java/com/petcare/MutableClockTest.java → 08-test-01-domain-state.md
- [ ] src/test/java/com/petcare/OrderPhoneSchemaTest.java → 08-test-04-schema-du-lieu.md
- [ ] src/test/java/com/petcare/OrderServiceIntegrationTest.java → 08-test-02-service-dong-thoi.md
- [ ] src/test/java/com/petcare/OrderStateTest.java → 08-test-01-domain-state.md
- [ ] src/test/java/com/petcare/OrderSummaryRepositoryTest.java → 08-test-04-schema-du-lieu.md
- [ ] src/test/java/com/petcare/PackageCoverageValidationTest.java → 08-test-01-domain-state.md
- [ ] src/test/java/com/petcare/PetHealthDemoTest.java → 08-test-04-schema-du-lieu.md
- [ ] src/test/java/com/petcare/PetHealthDomainTest.java → 08-test-01-domain-state.md
- [ ] src/test/java/com/petcare/PetHealthPersistenceTest.java → 08-test-04-schema-du-lieu.md
- [ ] src/test/java/com/petcare/PetHealthWebTest.java → 08-test-03-web-phan-quyen.md
- [ ] src/test/java/com/petcare/ProductDemoTest.java → 08-test-04-schema-du-lieu.md
- [ ] src/test/java/com/petcare/ProductFactoryTest.java → 08-test-01-domain-state.md
- [ ] src/test/java/com/petcare/ProductFlowTest.java → 08-test-03-web-phan-quyen.md
- [ ] src/test/java/com/petcare/ProductImageTest.java → 08-test-05-giao-dien.md
- [ ] src/test/java/com/petcare/ProductLifecycleIntegrationTest.java → 08-test-02-service-dong-thoi.md
- [ ] src/test/java/com/petcare/ProductLifecycleWebTest.java → 08-test-03-web-phan-quyen.md
- [ ] src/test/java/com/petcare/ProductNavigationTest.java → 08-test-05-giao-dien.md
- [ ] src/test/java/com/petcare/ProductServiceTest.java → 08-test-02-service-dong-thoi.md
- [ ] src/test/java/com/petcare/StageNineDemoTest.java → 08-test-04-schema-du-lieu.md
- [ ] src/test/java/com/petcare/StageOneTest.java → 08-test-03-web-phan-quyen.md
- [ ] src/test/java/com/petcare/SubscriptionDemoTest.java → 08-test-04-schema-du-lieu.md
- [ ] src/test/java/com/petcare/SubscriptionIntegrationTest.java → 08-test-02-service-dong-thoi.md
- [ ] src/test/java/com/petcare/SubscriptionSchedulingConfigTest.java → 08-test-02-service-dong-thoi.md
- [ ] src/test/java/com/petcare/SubscriptionStateTest.java → 08-test-01-domain-state.md
- [ ] src/test/java/com/petcare/UnicodePersistenceTest.java → 08-test-04-schema-du-lieu.md
- [ ] src/test/java/com/petcare/VaccinationScheduleTemplateTest.java → 08-test-01-domain-state.md
- [ ] src/test/java/com/petcare/VaccinationSchedulerTest.java → 08-test-02-service-dong-thoi.md
- [ ] src/test/java/com/petcare/VaccinationSchedulingConfigTest.java → 08-test-02-service-dong-thoi.md
- [ ] src/test/java/com/petcare/VaccinationStateTest.java → 08-test-01-domain-state.md

## src/test/java/com/petcare/config

- [ ] src/test/java/com/petcare/config/DataSeederTest.java → 08-test-04-schema-du-lieu.md

## src/test/java/com/petcare/domain

- [ ] src/test/java/com/petcare/domain/PetQuantityTest.java → 08-test-01-domain-state.md

## src/test/java/com/petcare/dto

- [ ] src/test/java/com/petcare/dto/RegistrationRequestTest.java → 08-test-01-domain-state.md

## src/test/resources

- [ ] src/test/resources/application-test.properties → 07-static-resources.md

## src/test/resources/schema

- [ ] src/test/resources/schema/orders-before-recipient-phone.sql → 07-static-resources.md
- [ ] src/test/resources/schema/users-before-account.sql → 07-static-resources.md

## THỐNG KÊ

- Tổng số file: 457.
- Số file đã xong: 95.
- Số file chưa xong: 362.
- Nhóm đã hoàn tất: 24 file sản phẩm, Factory và chính sách mua trong `01-domain-01-san-pham-factory-purchase.md`; 15 file giỏ hàng và State đơn hàng trong `01-domain-02-gio-hang-don-hang.md`; 12 file lịch hẹn và State lịch hẹn trong `01-domain-03-lich-hen.md`; 14 file hồ sơ thú cưng và tiêm phòng trong `01-domain-04-thu-cung-tiem-phong.md`; 12 file thân thiết và giảm giá trong `01-domain-05-than-thiet-giam-gia.md`; 11 file gói chăm sóc và State đăng ký gói trong `01-domain-06-goi-cham-soc.md`; 7 file tài khoản và quiz trong `01-domain-07-tai-khoan-quiz.md`.
- Nhóm tiếp theo: 16 file repository trong `03-repository.md`, sau đó DTO và event theo thứ tự đã chốt.
- Domain đã xong 95/95 file, còn 0. Toàn bộ dự án chưa hoàn tất; chưa viết tài liệu tổng hợp cuối hoặc COVERAGE.md.

