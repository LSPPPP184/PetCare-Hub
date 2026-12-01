package com.petcare;

import com.petcare.domain.ProductType;
import com.petcare.domain.factory.ProductFactory;
import com.petcare.dto.ProductView;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

class GroomingDetailsViewTest {
    @Test void domainKeepsOriginalRawSurchargeAndViewFormatsOnlyItsCopy() {
        var form = ProductFactoryTest.form(ProductType.GROOMING, "Tắm tỉa", "80000.00");
        form.setPetSizeSurcharge(new BigDecimal("950.50"));
        var product = new ProductFactory().create(form);
        var raw = product.getDetails();
        assertThat(raw).containsEntry("Phụ phí kích thước", "950.50");

        var view = ProductView.from(product);
        assertThat(view.details()).containsEntry("Phụ phí kích thước", "951 VNĐ");
        assertThat(view.details().get("Thời lượng (phút)")).isEqualTo(raw.get("Thời lượng (phút)"));
        assertThat(raw).containsEntry("Phụ phí kích thước", "950.50");
        assertThat(product.getDetails()).isEqualTo(raw);
        assertThat(product.calculatePrice()).isEqualByComparingTo("80950.50");
        assertThat(view.price()).isEqualByComparingTo("80950.50");
    }
}
