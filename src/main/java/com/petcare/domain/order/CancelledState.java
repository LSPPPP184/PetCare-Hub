package com.petcare.domain.order;

public final class CancelledState extends AbstractOrderState {
    @Override public String getName() { return "CANCELLED"; }
    @Override public String getLabel() { return "Đã hủy"; }

}
