package com.petcare.domain.order;

public final class CompletedState extends AbstractOrderState {
    @Override public String getName() { return "COMPLETED"; }
    @Override public String getLabel() { return "Hoàn thành"; }

}
