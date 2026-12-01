package com.petcare;

import com.petcare.domain.*;
import com.petcare.domain.factory.ProductFactory;
import com.petcare.domain.purchase.PurchaseException;
import com.petcare.dto.CheckoutForm;
import jakarta.validation.Validation;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.*;
import static org.assertj.core.api.Assertions.*;

/** Form và domain cùng kiểm tra quy tắc đăng ký, domain chốt bản sao đã chuẩn hóa. */
class CheckoutPhoneTest {
    private static ValidatorFactory validation;
    @BeforeAll static void openValidation() { validation = Validation.buildDefaultValidatorFactory(); }
    @AfterAll static void closeValidation() { validation.close(); }

    private Cart cart() {
        var cart = new Cart(new User("Khách", "phone@test.vn", "hash", "0987654321", Role.CUSTOMER));
        var product = ProductFactoryTest.form(ProductType.ACCESSORY, "Phụ kiện", "100");
        product.setStockQuantity(5);
        cart.add(new ProductFactory().create(product), 1);
        return cart;
    }

    @ParameterizedTest
    @CsvSource({"'  +84  901 234 567  ', '+84 901 234 567'", "' (090) 123-4567 ', '(090) 123-4567'",
        "' 0901234567 ', '0901234567'", "12345678, 12345678", "12345678901234567890, 12345678901234567890",
        "'090\t123\n4567', '090 123 4567'"})
    void formAcceptsRegistrationFormatsAndOrderStoresNormalizedSnapshot(String raw, String normalized) {
        var form = new CheckoutForm(); form.setRecipientPhone(raw);
        assertThat(validation.getValidator().validateProperty(form, "recipientPhone")).isEmpty();
        assertThat(form.getRecipientPhone()).isEqualTo(raw);
        var cart = cart();
        var order = Order.fromCart(cart, "Địa chỉ có dấu", raw);
        assertThat(order.getRecipientPhone()).isEqualTo(normalized);
        assertThat(cart.getCustomer().getPhone()).isEqualTo("0987654321");
    }

    @ParameterizedTest @NullAndEmptySource
    @ValueSource(strings = {"   ", "\t\n", "1234567", "--------", "() () ()", "090abc4567", "090+1234567",
        "++84901234567", "0901234567+", "123456789012345678901", "+12345678901234567890",
        "０９０１２３４５６７", "<b>0901234567</b>", "<script>alert(1)</script>", "0901234567\" onfocus=\"alert(1)"})
    void formAndDomainRejectMissingOrInvalidPhone(String raw) {
        var form = new CheckoutForm(); form.setRecipientPhone(raw);
        assertThat(validation.getValidator().validateProperty(form, "recipientPhone"))
            .hasSize(1).allSatisfy(error -> assertThat(error.getMessage()).contains("điện thoại"));
        assertThat(form.getRecipientPhone()).isEqualTo(raw);
        assertThatThrownBy(() -> Order.fromCart(cart(), "Địa chỉ", raw))
            .isInstanceOf(PurchaseException.class).hasMessageContaining("điện thoại");
    }
}
