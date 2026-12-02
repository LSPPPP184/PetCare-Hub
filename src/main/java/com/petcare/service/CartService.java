package com.petcare.service;

import com.petcare.domain.*;
import com.petcare.domain.purchase.PurchasePolicies;
import java.util.function.IntSupplier;
import com.petcare.repository.CartRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
@RequiredArgsConstructor
public class CartService {
    private final CartRepository carts;
    private final CommerceAccess access;
    private final CommerceLocks locks;

    private Cart cart(Long customerId) {
        access.customer(customerId);
        User customer = locks.lock(User.class, customerId);
        return carts.findByCustomerId(customerId).orElseGet(() -> carts.save(new Cart(customer)));
    }
    public Cart addItem(Long customerId, Long productId, int quantity) {
        return addItem(customerId, productId, () -> quantity);
    }
    /** Chỉ đọc số lượng request nếu policy cần; Pet bỏ qua cả lỗi binding của QuantityForm. */
    public Cart addItem(Long customerId, Long productId, IntSupplier quantity) {
        var cart = cart(customerId);
        var product = locks.lock(Product.class, productId);
        cart.add(product, PurchasePolicies.forProduct(product).cartQuantity(quantity));
        return cart;
    }
    public Cart setQuantity(Long customerId, Long productId, int quantity) {
        return setQuantity(customerId, productId, () -> quantity);
    }
    /** Từ chối sửa Pet trước khi đọc form, kể cả request thiếu/sai định dạng số lượng. */
    public Cart setQuantity(Long customerId, Long productId, IntSupplier quantity) {
        var cart = cart(customerId);
        var product = locks.lock(Product.class, productId);
        PurchasePolicies.forProduct(product).requireQuantityChange();
        cart.setQuantity(productId, quantity.getAsInt());
        return cart;
    }
    public Cart removeItem(Long customerId, Long productId) {
        var cart = cart(customerId);
        cart.remove(productId);
        return cart;
    }
    /** Chỉ gỡ sau POST xác nhận; đọc lại dưới khóa để không gỡ sản phẩm vừa được hiện lại. */
    public void removeHiddenItems(Long customerId) {
        var cart = cart(customerId);
        locks.products(cart.getItems().stream().map(i -> i.getProduct().getId()).toList());
        var ids = cart.getItems().stream().filter(i -> !i.getProduct().isActive())
            .map(i -> i.getProduct().getId()).toList();
        ids.forEach(cart::remove);
    }
}
