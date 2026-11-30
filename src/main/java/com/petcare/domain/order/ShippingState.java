package com.petcare.domain.order;

import com.petcare.domain.Order;

public final class ShippingState extends AbstractOrderState {
    @Override public java.util.Set<OrderAction> getAllowedActions() {
        return java.util.Set.of(OrderAction.COMPLETE);
    }
    @Override public String getName() { return "SHIPPING"; }
    @Override public String getLabel() { return "Đang giao"; }
    @Override public OrderStatus complete(Order order) { return OrderStatus.COMPLETED; }
}
