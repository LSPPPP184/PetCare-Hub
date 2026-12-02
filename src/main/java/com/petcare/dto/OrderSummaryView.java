package com.petcare.dto;

import com.petcare.domain.order.OrderAction;
import com.petcare.domain.order.OrderStateFactory;
import com.petcare.domain.order.OrderStatus;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record OrderSummaryView(Long id, LocalDateTime createdAt, OrderStatus stateName,
                               BigDecimal finalAmount, long itemCount, String customerName, Long customerId) {
    public OrderStatusView getStatus() { return OrderStatusView.from(stateName); }
    public List<OrderAction> getActions() {
        return OrderStateFactory.from(stateName).getAllowedActions().stream().sorted().toList();
    }
    public boolean isCancellable() { return getActions().contains(OrderAction.CANCEL); }
}
