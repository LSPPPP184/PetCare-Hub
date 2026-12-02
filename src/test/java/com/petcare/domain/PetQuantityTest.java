package com.petcare.domain;

import com.petcare.domain.factory.ProductFactory;
import com.petcare.domain.purchase.*;
import com.petcare.dto.CartView;
import com.petcare.dto.ProductForm;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.test.util.ReflectionTestUtils;
import java.math.BigDecimal;
import static org.assertj.core.api.Assertions.*;

/** Bất biến cá thể ở domain, kể cả gọi trực tiếp hoặc đọc giỏ lịch sử sai số lượng. */
class PetQuantityTest {
    private Product product(ProductType type, long id) {
        var form = new ProductForm();
        form.setType(type); form.setName("Sản phẩm " + id);
        form.setBasePrice(new BigDecimal("100.25")); form.setStockQuantity(10);
        form.setSpecies(Species.CAT); form.setIncludedUses(4); form.setDurationMonths(1);
        var product = new ProductFactory().create(form);
        ReflectionTestUtils.setField(product, "id", id);
        return product;
    }
    private Cart cart() { return new Cart(new User("Khách", "pet@petcare.vn", "hash", "", Role.CUSTOMER)); }

    @ParameterizedTest @ValueSource(ints = {0, 1, 2, -1, 999999, Integer.MIN_VALUE, Integer.MAX_VALUE})
    void addAlwaysCreatesOneIndividualAndDuplicateNeverChangesIt(int requested) {
        var cart = cart(); var pet = product(ProductType.PET, 1L);
        cart.add(pet, requested);
        assertThat(cart.getItems()).hasSize(1);
        var item = cart.getItems().getFirst();
        assertThat(item.getQuantity()).isEqualTo(1);
        assertThat(ReflectionTestUtils.getField(item, "quantity")).isEqualTo(1);
        assertThatThrownBy(() -> cart.add(pet, requested)).isInstanceOf(PurchaseException.class)
            .hasMessage("Thú cưng này đã có trong giỏ hàng");
        assertThat(cart.getItems()).containsExactly(item);
        assertThat(item.getQuantity()).isEqualTo(1);
    }

    @ParameterizedTest @ValueSource(ints = {0, 1, 2, -1, 999999, Integer.MAX_VALUE})
    void quantityChangeIsRejectedAtBothCartAndItem(int requested) {
        var cart = cart(); var pet = product(ProductType.PET, 1L);
        cart.add(pet, 1);
        var item = cart.getItems().getFirst();
        assertThatThrownBy(() -> cart.setQuantity(1L, requested)).isInstanceOf(PurchaseException.class)
            .hasMessage("Thú cưng chỉ có thể mua 1 cá thể");
        assertThatThrownBy(() -> item.changeQuantity(requested)).isInstanceOf(PurchaseException.class)
            .hasMessage("Thú cưng chỉ có thể mua 1 cá thể");
        assertThat(ReflectionTestUtils.getField(item, "quantity")).isEqualTo(1);
        assertThat(new CartItem(cart, pet, requested).getQuantity()).isEqualTo(1);
    }

    @ParameterizedTest @ValueSource(ints = {0, 2, -1, 999999, Integer.MIN_VALUE, Integer.MAX_VALUE})
    void orderItemRejectsInvalidPetQuantityEvenWhenCreatedDirectly(int quantity) {
        assertThatThrownBy(() -> new OrderItem(new Order(), product(ProductType.PET, 1L), quantity))
            .isInstanceOf(PurchaseException.class);
    }

    @Test void petPolicyNeverReadsRequestQuantity() {
        assertThat(new PetPurchasePolicy().cartQuantity(() -> { throw new AssertionError("Không được đọc form Pet"); }))
            .isEqualTo(1);
        var pet = product(ProductType.PET, 1L);
        assertThat(new OrderItem(new Order(), pet, 1).getQuantity()).isEqualTo(1);
    }

    @ParameterizedTest @ValueSource(ints = {0, 2, -1, 999999, Integer.MAX_VALUE})
    void legacyCartReadsAndChecksOutOnePetWithoutRewritingStoredQuantity(int legacyQuantity) {
        var cart = cart(); var pet = product(ProductType.PET, 1L);
        cart.add(pet, 1);
        var item = cart.getItems().getFirst();
        ReflectionTestUtils.setField(item, "quantity", legacyQuantity);
        var view = CartView.from(cart);
        assertThat(view.items().getFirst().quantity()).isEqualTo(1);
        assertThat(view.items().getFirst().individual()).isTrue();
        assertThat(view.isCheckoutAllowed()).isTrue();
        assertThat(view.total()).isEqualByComparingTo("100.25");
        var order = Order.fromCart(cart, "Địa chỉ", "0901234567");
        assertThat(order.getItems().getFirst().getQuantity()).isEqualTo(1);
        assertThat(order.getFinalAmount()).isEqualByComparingTo("100.25");
        assertThat(ReflectionTestUtils.getField(item, "quantity")).isEqualTo(legacyQuantity);
    }

    @Test void mixedCartKeepsAccessoryAndPackageAggregationUpdatesAndTotals() {
        var cart = cart(); var pet = product(ProductType.PET, 1L);
        var accessory = product(ProductType.ACCESSORY, 2L);
        var pack = product(ProductType.MONTHLY, 3L);
        pack.configureCoveredServices(java.util.List.of((ServiceItem) product(ProductType.GROOMING, 4L)));
        cart.add(pet, 999999);
        cart.add(accessory, 2); cart.add(accessory, 3); cart.setQuantity(2L, 4);
        cart.add(pack, 2); cart.add(pack, 3); cart.setQuantity(3L, 3);
        assertThatThrownBy(() -> cart.setQuantity(2L, 11)).isInstanceOf(PurchaseException.class)
            .hasMessage("Phụ kiện không đủ tồn kho.");
        assertThat(cart.getItems()).extracting(CartItem::getQuantity).containsExactly(1, 4, 3);
        var order = Order.fromCart(cart, "Địa chỉ", "0901234567");
        assertThat(order.getItems()).extracting(OrderItem::getQuantity).containsExactly(1, 4, 3);
        assertThat(order.getFinalAmount()).isEqualByComparingTo("802.00");
    }
}
