package com.petcare.service;

import com.petcare.domain.Order;
import com.petcare.domain.order.OrderStatus;
import com.petcare.dto.*;
import com.petcare.repository.CartRepository;
import com.petcare.repository.OrderRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.util.List;
import java.util.function.IntSupplier;

@Service @RequiredArgsConstructor @Transactional(readOnly = true)
public class CommerceService {
    private final CommerceAccess access;
    private final CartService carts;
    private final OrderService orders;
    private final CartRepository cartRepository;
    private final OrderRepository orderRepository;

    public CartView cart() {
        return cartRepository.findByCustomerId(access.currentCustomer().getId())
            .map(CartView::from).orElseGet(CartView::empty);
    }
    public boolean isInCurrentCart(Long productId) {
        return access.currentCustomerIdIfPresent()
            .map(id -> cartRepository.existsByCustomerIdAndItemsProductId(id, productId)).orElse(false);
    }
    @Transactional public void addItem(Long productId, int quantity) { addItem(productId, () -> quantity); }
    @Transactional public void addItem(Long productId, IntSupplier quantity) {
        carts.addItem(access.currentCustomer().getId(), productId, quantity);
    }
    @Transactional public void setQuantity(Long productId, int quantity) { setQuantity(productId, () -> quantity); }
    @Transactional public void setQuantity(Long productId, IntSupplier quantity) {
        carts.setQuantity(access.currentCustomer().getId(), productId, quantity);
    }
    @Transactional public void removeItem(Long productId) {
        carts.removeItem(access.currentCustomer().getId(), productId);
    }
    @Transactional public void removeHiddenItems() { carts.removeHiddenItems(access.currentCustomer().getId()); }
    public CheckoutForm checkoutForm() {
        var form = new CheckoutForm();
        var customer = access.currentCustomer();
        form.setRecipientPhone(customer.getPhone());
        form.setShippingAddress(customer.getAddress().formatted());
        return form;
    }
    @Transactional public Long placeOrder(String address, String recipientPhone) {
        return orders.placeOrderFromCart(access.currentCustomer().getId(), address, recipientPhone).getId();
    }
    public List<OrderSummaryView> myOrders() {
        return orderRepository.findSummaries(access.currentCustomer().getId(), null);
    }
    private Order findOrder(Long id) {
        return orderRepository.findById(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy đơn hàng."));
    }
    public OrderView myOrder(Long id) {
        var order = findOrder(id);
        access.customer(order.getCustomer().getId());
        return OrderView.from(order);
    }
    @Transactional public void cancelOwnOrder(Long id) {
        var order = findOrder(id);
        access.customer(order.getCustomer().getId());
        orders.cancel(id);
    }
    public List<OrderSummaryView> staffOrders(OrderStatus status) {
        access.staff();
        return orderRepository.findSummaries(null, status);
    }
    public OrderView staffOrder(Long id) {
        access.staff();
        return OrderView.from(findOrder(id));
    }
}
