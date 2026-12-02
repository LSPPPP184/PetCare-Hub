package com.petcare.dto;

import com.petcare.domain.Order;
import com.petcare.domain.order.OrderAction;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record OrderView(Long id, Long customerId, String customerName, String customerEmail, String shippingAddress, String recipientPhone,
                        LocalDateTime createdAt, BigDecimal totalAmount, BigDecimal discountAmount,
                        BigDecimal finalAmount, OrderStatusView status, List<OrderAction> actions, List<Line> items) {
    public record Line(Long productId, String name, int quantity, BigDecimal unitPrice, BigDecimal total, boolean active, boolean individual) {}
    public boolean isCancellable() { return actions.contains(OrderAction.CANCEL); }
    public static OrderView from(Order order) {
        return new OrderView(order.getId(), order.getCustomer().getId(), order.getCustomer().getFullName(), order.getCustomer().getEmail(),
            order.getShippingAddress(), order.getRecipientPhone(), order.getCreatedAt(), order.getTotalAmount(), order.getDiscountAmount(),
            order.getFinalAmount(), OrderStatusView.from(order.getStateName()),
            order.getState().getAllowedActions().stream().sorted().toList(),
            order.getItems().stream().map(item -> new Line(item.getProduct().getId(), item.getProduct().getName(),
                item.getQuantity(), item.getUnitPrice(), item.getLineTotal(), item.getProduct().isActive(),
                com.petcare.domain.purchase.PurchasePolicies.forProduct(item.getProduct()).isIndividual())).toList());
    }
}
