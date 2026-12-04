package com.petcare.domain.order;

import com.petcare.domain.Order;

public interface OrderState {
    OrderStatus confirm(Order order);
    OrderStatus ship(Order order);
    OrderStatus complete(Order order);
    OrderStatus cancel(Order order);
    String getName();
    String getLabel();
        default java.util.Set<OrderAction> getAllowedActions() { return java.util.Set.of(); }
    default boolean restoresStockOnCancel() { return false; }
}
