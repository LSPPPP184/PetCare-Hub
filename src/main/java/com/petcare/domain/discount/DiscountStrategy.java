package com.petcare.domain.discount;

import java.math.BigDecimal;

public interface DiscountStrategy {
    BigDecimal discountRate();
    BigDecimal apply(BigDecimal amount);
}
