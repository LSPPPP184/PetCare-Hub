package com.petcare.domain.purchase;

import com.petcare.domain.Product;

public interface ProductPurchasePolicy {
    void validate(Product product, int quantity);
    void consume(Product product, int quantity);
    void restore(Product product, int quantity);
}
