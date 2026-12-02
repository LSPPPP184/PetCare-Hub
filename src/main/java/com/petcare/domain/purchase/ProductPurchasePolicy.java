package com.petcare.domain.purchase;

import com.petcare.domain.Product;
import java.util.function.IntSupplier;

/** Đa hình quy tắc mua: từng loại quyết định số lượng, tránh phân nhánh theo loại ở giỏ hàng. */
public interface ProductPurchasePolicy {
    default boolean isIndividual() { return false; }
    default int cartQuantity(IntSupplier requestedQuantity) { return requestedQuantity.getAsInt(); }
    default void checkCartAddition(boolean alreadyInCart) {}
    default void requireQuantityChange() {}
    void validate(Product product, int quantity);
    void consume(Product product, int quantity);
    void restore(Product product, int quantity);
}
