package com.petcare;

import com.petcare.domain.*;
import com.petcare.domain.factory.ProductFactory;
import com.petcare.domain.purchase.*;
import com.petcare.dto.*;
import com.petcare.repository.*;
import com.petcare.service.*;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.*;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.context.annotation.Import;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import java.time.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.function.*;
import static org.assertj.core.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:product_lifecycle;MODE=MSSQLServer;DB_CLOSE_DELAY=-1;LOCK_TIMEOUT=10000")
@ActiveProfiles("test") @AutoConfigureMockMvc @Import(ProductLifecycleIntegrationTest.Time.class)
class ProductLifecycleIntegrationTest {
    static final LocalDate TODAY = LocalDate.of(2026, 12, 2);
    @TestConfiguration static class Time {
        @Bean @Primary Clock lifecycleClock() { return Clock.fixed(Instant.parse("2026-12-02T01:00:00Z"), ZoneId.of("Asia/Ho_Chi_Minh")); }
    }
    @Autowired ProductService service;
    @Autowired ProductRepository products;
    @Autowired UserRepository users;
    @Autowired CartRepository carts;
    @Autowired OrderRepository orders;
    @Autowired SubscriptionRepository subscriptions;
    @Autowired AppointmentRepository appointments;
    @Autowired MatchingPetRepository matchingPets;
    @Autowired QuizResultRepository quizzes;
    @Autowired CartService cartService;
    @Autowired OrderService orderService;
    @Autowired CommerceService commerce;
    @Autowired AppointmentService appointmentService;
    @Autowired SubscriptionService subscriptionService;
    @Autowired MatchingService matching;
    @Autowired CommerceLocks locks;
    @Autowired PlatformTransactionManager transactions;
    @Autowired EntityManager em;
    @Autowired MockMvc mvc;
    Long customerId, staffId;
    String email;

    <T> T db(Supplier<T> action) { return new TransactionTemplate(transactions).execute(s -> action.get()); }
    void change(Long id, Consumer<Product> action) { db(() -> { action.accept(products.findById(id).orElseThrow()); return null; }); }
    <T> T as(String name, String role, Supplier<T> action) {
        var previous = SecurityContextHolder.getContext();
        var context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(new UsernamePasswordAuthenticationToken(name, "", List.of(new SimpleGrantedAuthority("ROLE_" + role))));
        SecurityContextHolder.setContext(context);
        try { return action.get(); } finally { SecurityContextHolder.setContext(previous); }
    }
    <T> T admin(Supplier<T> action) { return as("admin", "ADMIN", action); }
    <T> T customer(Supplier<T> action) { return as(email, "CUSTOMER", action); }
    @BeforeEach void setup() {
        email = UUID.randomUUID() + "@test.vn";
        customerId = users.saveAndFlush(new User("Khách", email, "hash", "0901234567", Role.CUSTOMER)).getId();
        staffId = users.saveAndFlush(new User("Nhân viên", "staff-" + email, "hash", "", Role.STAFF)).getId();
    }
    Long product(ProductType type) {
        var form = ProductFactoryTest.form(type, "Sản phẩm " + UUID.randomUUID(), "80000");
        form.setStockQuantity(7); form.setSpecies(Species.CAT);
        return products.saveAndFlush(new ProductFactory().create(form)).getId();
    }
    Long pack(Long serviceId) {
        var id = product(ProductType.MONTHLY);
        change(id, p -> p.configureCoveredServices(List.of(em.find(ServiceItem.class, serviceId))));
        return id;
    }
    long version(Long id) { return products.findById(id).orElseThrow().getVersion(); }
    void delete(Long id) { admin(() -> { service.delete(id, version(id)); return null; }); }
    void hide(Long id) { admin(() -> service.hide(id, version(id))); }
    void show(Long id) { admin(() -> service.show(id, version(id))); }
    void rejected(Long id, String reason) {
        var before = db(() -> products.findById(id).orElseThrow().toForm());
        assertThatThrownBy(() -> delete(id)).isInstanceOf(ProductDeletionException.class).hasMessageContaining(reason);
        assertThat(db(() -> products.findById(id).orElseThrow().toForm())).usingRecursiveComparison().isEqualTo(before);
    }
    Long order(Long id) {
        return db(() -> {
            var cart = new Cart(em.find(User.class, customerId)); cart.add(em.find(Product.class, id), 1);
            return orders.saveAndFlush(Order.fromCart(cart, "Địa chỉ thử nghiệm", "0901234567")).getId();
        });
    }
    Long subscription(Long packId) {
        return db(() -> subscriptions.saveAndFlush(Subscription.create(em.find(User.class, customerId), null,
            em.find(MonthlyCarePackage.class, packId), TODAY, 1, "TEST:" + UUID.randomUUID())).getId());
    }

    @Test void hideShowAndRepeatedActionsPreserveAllCatalogAndStockFields() {
        var id = product(ProductType.ACCESSORY);
        var before = products.findById(id).orElseThrow().toForm();
        hide(id); long hiddenVersion = version(id);
        assertThat(admin(() -> service.hide(id, hiddenVersion))).isEqualTo("Sản phẩm đã được ẩn rồi");
        assertThat(admin(() -> service.hide(id, before.getVersion()))).isEqualTo("Sản phẩm đã được ẩn rồi");
        assertThat(version(id)).isEqualTo(hiddenVersion);
        show(id); long shownVersion = version(id);
        assertThat(admin(() -> service.show(id, shownVersion))).isEqualTo("Sản phẩm đang được hiển thị");
        assertThat(admin(() -> service.show(id, hiddenVersion))).isEqualTo("Sản phẩm đang được hiển thị");
        assertThat(version(id)).isEqualTo(shownVersion);
        assertThat(products.findById(id).orElseThrow().toForm()).usingRecursiveComparison().ignoringFields("version").isEqualTo(before);
    }
    @Test void staleVersionsRejectBothHideAndShow() {
        var id = product(ProductType.ACCESSORY); long old = version(id);
        change(id, p -> { var f = p.toForm(); f.setName("Đã sửa"); p.updateCatalog(f); });
        assertThatThrownBy(() -> admin(() -> service.hide(id, old))).isInstanceOf(ProductVersionConflictException.class);
        hide(id); long hidden = version(id); show(id); hide(id);
        assertThatThrownBy(() -> admin(() -> service.show(id, hidden))).isInstanceOf(ProductVersionConflictException.class);
        assertThat(products.findById(id).orElseThrow().isActive()).isFalse();
    }
    @Test void staleEditAndDeletionStillRejectAfterIdempotentHide() {
        var id = product(ProductType.ACCESSORY);
        var stale = service.form(id);
        hide(id); long hiddenVersion = version(id);
        assertThat(admin(() -> service.hide(id, stale.getVersion()))).isEqualTo("Sản phẩm đã được ẩn rồi");
        stale.setName("Tên từ form cũ");
        assertThatThrownBy(() -> admin(() -> { service.save(id, stale); return null; })).isInstanceOf(ProductVersionConflictException.class);
        assertThatThrownBy(() -> admin(() -> { service.delete(id, stale.getVersion()); return null; })).isInstanceOf(ProductVersionConflictException.class);
        assertThat(products.findById(id).orElseThrow().isActive()).isFalse();
        assertThat(products.findById(id).orElseThrow().getName()).isNotEqualTo("Tên từ form cũ");
        assertThat(version(id)).isEqualTo(hiddenVersion);
    }

    @ParameterizedTest @ValueSource(strings = {"hide", "show"})
    void simultaneousVisibilityRequestsBothSucceedWithOnlyOneVersionIncrement(String action) throws Exception {
        var id = product(ProductType.ACCESSORY);
        if (action.equals("show")) hide(id);
        long before = version(id);
        String name = products.findById(id).orElseThrow().getName();
        var ready = new CyclicBarrier(2);
        Callable<String> request = () -> {
            ready.await(10, TimeUnit.SECONDS);
            return (String) mvc.perform(post("/staff/products/{id}/" + action, id)
                    .with(user("staff-" + email).roles("STAFF")).with(csrf()).param("version", Long.toString(before)))
                .andExpect(redirectedUrl(action.equals("hide") ? "/staff/products" : "/staff/products?status=HIDDEN"))
                .andExpect(flash().attributeCount(1)).andReturn().getFlashMap().get("success");
        };
        try (var pool = Executors.newFixedThreadPool(2)) {
            var first = pool.submit(request); var second = pool.submit(request);
            assertThat(List.of(first.get(20, TimeUnit.SECONDS), second.get(20, TimeUnit.SECONDS)))
                .containsExactlyInAnyOrder(
                    (action.equals("hide") ? "Đã ẩn sản phẩm " : "Đã hiển thị lại sản phẩm ") + name + ".",
                    action.equals("hide") ? "Sản phẩm đã được ẩn rồi" : "Sản phẩm đang được hiển thị");
        }
        assertThat(version(id)).isEqualTo(before + 1);
        assertThat(products.findById(id).orElseThrow().isActive()).isEqualTo(action.equals("show"));
    }
    @Test void repositoryFiltersAllThreeStatusesAndPaginatesBeforeMapping() {
        String prefix = "Bộ lọc " + UUID.randomUUID();
        for (int i = 0; i < 14; i++) {
            var id = product(ProductType.ACCESSORY);
            change(id, p -> { var f = p.toForm(); f.setName(prefix); p.updateCatalog(f); });
            if (i < 13) hide(id);
        }
        admin(() -> {
            assertThat(service.searchManagement("", prefix, 0, false, "ACTIVE").getTotalElements()).isEqualTo(1);
            assertThat(service.searchManagement("", prefix, 0, false, "HIDDEN").getContent()).hasSize(12).allMatch(p -> !p.active());
            assertThat(service.searchManagement("", prefix, 1, false, "HIDDEN").getNumberOfElements()).isEqualTo(1);
            assertThat(service.searchManagement("", prefix, 0, false, "ALL").getTotalElements()).isEqualTo(14);
            assertThat(service.searchManagement("", prefix, 0, false, "invalid").getTotalElements()).isEqualTo(1);
            return null;
        });
    }
    @Test void deletesPetWithOwnedProfileWithoutOrphans() {
        var id = product(ProductType.PET);
        Long profileId = db(() -> em.find(Pet.class, id).getProfile().getId());
        delete(id);
        assertThat(products.existsById(id)).isFalse();
        assertThat(db(() -> em.find(PetProfile.class, profileId))).isNull();
    }
    @Test void deletesPackageOwnedLinksButKeepsServices() {
        var serviceId = product(ProductType.GROOMING); var id = pack(serviceId); delete(id);
        assertThat(products.existsById(id)).isFalse(); assertThat(products.existsById(serviceId)).isTrue();
        assertThat(db(() -> ((Number) em.createNativeQuery("select count(*) from monthly_package_services where package_id = :id")
            .setParameter("id", id).getSingleResult()).intValue())).isZero();
    }
    @Test void orderItemBlocksDeletion() { var id = product(ProductType.ACCESSORY); order(id); rejected(id, "đơn hàng"); }
    @Test void cartItemBlocksDeletion() {
        var id = product(ProductType.ACCESSORY); customer(() -> cartService.addItem(customerId, id, 1)); rejected(id, "giỏ hàng");
    }
    @Test void packageCoverageBlocksServiceDeletion() {
        var id = product(ProductType.GROOMING); pack(id); rejected(id, "gói chăm sóc áp dụng");
    }
    @Test void snapshotServicesBlockEvenAfterPackageCoverageChanges() {
        var id = product(ProductType.GROOMING); var packId = pack(id); order(packId);
        var replacement = product(ProductType.VET); change(packId, p -> p.configureCoveredServices(List.of(em.find(ServiceItem.class, replacement))));
        rejected(id, "chụp dịch vụ");
    }
    @Test void snapshotPackageIsCheckedIndependentlyOfCurrentOrderProduct() {
        var id = pack(product(ProductType.GROOMING)); var orderId = order(id); var replacement = product(ProductType.ACCESSORY);
        // Mô phỏng dữ liệu lịch sử có sản phẩm hiện tại khác bản chụp, để kiểm tra riêng FK snapshot_package_id.
        db(() -> em.createNativeQuery("update order_items set product_id = :replacement where order_id = :id")
            .setParameter("replacement", replacement).setParameter("id", orderId).executeUpdate());
        rejected(id, "chụp quyền lợi gói");
    }
    @Test void subscriptionPackageBlocksDeletion() {
        var id = pack(product(ProductType.GROOMING)); subscription(id); rejected(id, "gói đăng ký");
    }
    @Test void subscriptionSnapshotServicesBlockAfterPackageChanges() {
        var id = product(ProductType.GROOMING); var packId = pack(id); subscription(packId);
        var replacement = product(ProductType.VET); change(packId, p -> p.configureCoveredServices(List.of(em.find(ServiceItem.class, replacement))));
        rejected(id, "quyền lợi dịch vụ");
    }
    @Test void appointmentBlocksServiceDeletion() {
        var id = product(ProductType.GROOMING);
        db(() -> appointments.saveAndFlush(Appointment.create(em.find(User.class, customerId), "Mướp", Species.CAT,
            em.find(ServiceItem.class, id), em.find(User.class, staffId), TODAY.plusDays(1).atTime(10, 0), "")));
        rejected(id, "lịch hẹn");
    }
    @Test void quizScalarReferenceBlocksPetDeletionAndKeepsProfile() {
        var id = product(ProductType.PET);
        db(() -> quizzes.saveAndFlush(new QuizResult(em.find(User.class, customerId),
            MatchingStrategyTest.answers(HomeSize.SMALL, false, 3, 3, 3, false, 3), "weighted", "Ghép đôi", TODAY.atStartOfDay(),
            List.of(new MatchResult(em.find(Pet.class, id), 80, List.of("Phù hợp"), List.of())))));
        rejected(id, "lịch sử quiz");
        assertThat(db(() -> em.find(Pet.class, id).getProfile().getId())).isNotNull();
    }
    @ParameterizedTest @EnumSource(value = PetStatus.class, names = {"RESERVED", "SOLD"})
    void reservedAndSoldPetsCannotBeDeleted(PetStatus status) {
        var id = product(ProductType.PET);
        change(id, p -> { var f = p.toForm(); f.setStatus(status); p.update(f); });
        rejected(id, "giữ chỗ hoặc đã bán");
    }
    @Test void confirmedOrderIsInventoryHistoryAndBlocksDeletion() {
        var id = product(ProductType.ACCESSORY); var orderId = order(id);
        as("staff-" + email, "STAFF", () -> orderService.confirm(orderId));
        rejected(id, "lịch sử kho");
        assertThat(((Accessory) products.findById(id).orElseThrow()).getStockQuantity()).isEqualTo(6);
    }
    @Test void rollbackRestoresDeletedPetAndOwnedProfile() {
        var id = product(ProductType.PET); Long profileId = db(() -> em.find(Pet.class, id).getProfile().getId());
        assertThatThrownBy(() -> admin(() -> db(() -> { service.delete(id, version(id)); throw new IllegalStateException("rollback"); })))
            .isInstanceOf(IllegalStateException.class);
        assertThat(products.existsById(id)).isTrue();
        assertThat(db(() -> em.find(PetProfile.class, profileId))).isNotNull();
    }
    @Test @org.junit.jupiter.api.extension.ExtendWith(org.springframework.boot.test.system.OutputCaptureExtension.class)
    void successfulDeleteLogsActorProductAndInjectedClock(org.springframework.boot.test.system.CapturedOutput output) {
        var id = product(ProductType.ACCESSORY); delete(id);
        assertThat(output.getOut()).contains("actor=admin, productId=" + id + ", time=2026-12-02T01:00:00Z");
    }
    @Test void lastLineForeignKeyGuardRollsBackOwnedProfileDeletion() {
        var id = product(ProductType.PET); var profileId = db(() -> em.find(Pet.class, id).getProfile().getId());
        // Bên ghi ngoài ứng dụng có FK mới chưa được ánh xạ: không để SQL lỗi thành 500 hay xóa nửa chừng.
        db(() -> em.createNativeQuery("create table if not exists lifecycle_external_ref (product_id bigint references products(id))").executeUpdate());
        db(() -> em.createNativeQuery("insert into lifecycle_external_ref(product_id) values (:id)").setParameter("id", id).executeUpdate());
        try {
            assertThatThrownBy(() -> delete(id)).isInstanceOf(ProductDeletionException.class).hasMessageContaining("vừa phát sinh tham chiếu");
            assertThat(products.existsById(id)).isTrue();
            assertThat(db(() -> em.find(PetProfile.class, profileId))).isNotNull();
        } finally {
            db(() -> em.createNativeQuery("delete from lifecycle_external_ref where product_id = :id").setParameter("id", id).executeUpdate());
        }
    }
    @Test void hiddenCartRejectsCheckoutWithoutOrderOrStockChangeAndRemovesOnlyOnConfirmation() {
        var id = product(ProductType.ACCESSORY); var kept = product(ProductType.ACCESSORY);
        customer(() -> { cartService.addItem(customerId, id, 2); return cartService.addItem(customerId, kept, 1); });
        hide(id); long count = orders.count();
        assertThat(customer(() -> commerce.cart()).hasHiddenItems()).isTrue();
        assertThatThrownBy(() -> customer(() -> orderService.placeOrderFromCart(customerId, "Địa chỉ", "0901234567")))
            .isInstanceOf(PurchaseException.class).hasMessageContaining("gỡ khỏi giỏ");
        assertThat(orders.count()).isEqualTo(count);
        assertThat(((Accessory) products.findById(id).orElseThrow()).getStockQuantity()).isEqualTo(7);
        assertThat(customer(() -> commerce.cart()).items()).hasSize(2);
        customer(() -> { commerce.removeHiddenItems(); return null; });
        assertThat(customer(() -> commerce.cart()).items()).extracting(CartView.Line::productId).containsExactly(kept);
        assertThat(orders.count()).isEqualTo(count);
    }
    @Test void confirmationKeepsProductIfItHasBecomeVisibleAgain() {
        var id = product(ProductType.ACCESSORY); customer(() -> cartService.addItem(customerId, id, 1)); hide(id); show(id);
        customer(() -> { commerce.removeHiddenItems(); return null; });
        assertThat(customer(() -> commerce.cart()).items()).extracting(CartView.Line::productId).containsExactly(id);
    }
    @Test void oldOrdersKeepHiddenProductAndSnapshotPrice() {
        var id = product(ProductType.ACCESSORY); var orderId = order(id); hide(id);
        var view = customer(() -> commerce.myOrder(orderId));
        assertThat(view.items()).hasSize(1);
        assertThat(view.items().getFirst().unitPrice()).isEqualByComparingTo("80000");
    }
    @Test void hiddenServiceCannotBeBookedAndExistingAppointmentSurvives() {
        var id = product(ProductType.GROOMING);
        var form = new AppointmentForm(); form.setServiceId(id); form.setStaffId(staffId);
        form.setStartTime(TODAY.plusDays(1).atTime(10, 0)); form.setPetName("Mướp"); form.setPetSpecies(Species.CAT);
        var old = customer(() -> appointmentService.book(form)); hide(id);
        form.setStartTime(TODAY.plusDays(1).atTime(11, 0));
        assertThatThrownBy(() -> customer(() -> appointmentService.book(form))).isInstanceOf(com.petcare.domain.appointment.AppointmentException.class);
        assertThat(customer(() -> appointmentService.myDetail(old)).id()).isEqualTo(old);
        assertThat(appointmentService.services()).noneMatch(s -> s.id().equals(id));
        assertThat(service.bookableServices()).noneMatch(s -> s.id().equals(id));
    }
    @Test void hiddenPackageCannotBeBoughtOrRenewedButGrantedBenefitsRemainUsable() {
        var serviceId = product(ProductType.GROOMING); var packId = pack(serviceId); var subId = subscription(packId); hide(packId);
        assertThatThrownBy(() -> customer(() -> cartService.addItem(customerId, packId, 1))).isInstanceOf(PurchaseException.class);
        var form = new AppointmentForm(); form.setServiceId(serviceId); form.setStaffId(staffId);
        form.setStartTime(TODAY.plusDays(1).atTime(10, 0)); form.setPetName("Mướp"); form.setPetSpecies(Species.CAT);
        var appointment = customer(() -> appointmentService.book(form));
        assertThat(db(() -> appointments.findById(appointment).orElseThrow().getSubscription().getId())).isEqualTo(subId);
        assertThat(subscriptions.findById(subId).orElseThrow().getRemainingUses()).isEqualTo(3);
        // Gói đã hết hạn giúp kiểm tra riêng điều kiện ẩn khi gia hạn.
        db(() -> { em.find(Subscription.class, subId).expire(TODAY.plusMonths(2)); return null; });
        long count = orders.count();
        assertThatThrownBy(() -> customer(() -> subscriptionService.renew(subId))).isInstanceOf(PurchaseException.class).hasMessage("Sản phẩm không còn bán.");
        assertThat(orders.count()).isEqualTo(count);
        assertThat(subscriptions.findById(subId).orElseThrow().isRenewalPending()).isFalse();
    }
    @Test void hiddenPetNeverAppearsInQuizAndAppearsAfterRestoration() {
        var id = product(ProductType.PET); hide(id);
        var answers = MatchingStrategyTest.answers(HomeSize.SMALL, false, 3, 3, 3, false, 3);
        var result = matching.submit(answers, "weighted", null);
        assertThat(result.matches()).noneMatch(m -> m.petId().equals(id));
        assertThat(matchingPets.findCandidates()).noneMatch(p -> p.getId().equals(id));
        show(id);
        assertThat(matchingPets.findCandidates()).anyMatch(p -> p.getId().equals(id));
    }
    @Test void deletionAndOrderCreationShareProductLockWithOnlyOneSuccess() throws Exception {
        for (boolean deletionFirst : new boolean[]{true, false}) {
            var id = product(ProductType.ACCESSORY);
            var acquired = new CountDownLatch(1); var contenderStarted = new CountDownLatch(1);
            try (var pool = Executors.newFixedThreadPool(2)) {
                Supplier<Boolean> createOrder = () -> customer(() -> db(() -> {
                    cartService.addItem(customerId, id, 1);
                    orderService.placeOrderFromCart(customerId, "Địa chỉ", "0901234567"); return true;
                }));
                Supplier<Boolean> remove = () -> admin(() -> { service.delete(id, 0); return true; });
                var first = pool.submit(() -> db(() -> {
                    locks.lock(Product.class, id); acquired.countDown();
                    try { assertThat(contenderStarted.await(10, TimeUnit.SECONDS)).isTrue(); }
                    catch (InterruptedException ex) { throw new IllegalStateException(ex); }
                    return (deletionFirst ? remove : createOrder).get();
                }));
                assertThat(acquired.await(10, TimeUnit.SECONDS)).isTrue();
                var second = pool.submit(() -> {
                    contenderStarted.countDown();
                    try { return (deletionFirst ? createOrder : remove).get(); }
                    catch (ProductDeletionException | PurchaseException | org.springframework.web.server.ResponseStatusException ex) { return false; }
                });
                assertThat(first.get(20, TimeUnit.SECONDS)).isTrue();
                assertThat(second.get(20, TimeUnit.SECONDS)).isFalse();
                assertThat(products.existsById(id)).isEqualTo(!deletionFirst);
                assertThat(db(() -> em.createQuery("select count(i) from OrderItem i where i.product.id = :id", Long.class)
                    .setParameter("id", id).getSingleResult())).isEqualTo(deletionFirst ? 0 : 1);
            }
        }
    }
}
