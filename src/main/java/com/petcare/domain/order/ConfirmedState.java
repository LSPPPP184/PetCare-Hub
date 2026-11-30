package com.petcare.domain.order;

import com.petcare.domain.Order;

public final class ConfirmedState extends AbstractOrderState {
    @Override public java.util.Set<OrderAction> getAllowedActions() {
        return java.util.Set.of(OrderAction.SHIP, OrderAction.CANCEL);
    }
    @Override public String getName() { return "CONFIRMED"; }
    @Override public String getLabel() { return "Đã xác nhận"; }
    @Override public OrderStatus ship(Order order) { return OrderStatus.SHIPPING; }
    @Override public OrderStatus cancel(Order order) { return OrderStatus.CANCELLED; }
    @Override public boolean restoresStockOnCancel() { return true; }
}
