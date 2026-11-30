package com.petcare.domain.subscription;

public enum SubscriptionStatus {
    ACTIVE("Đang hoạt động"), EXPIRED("Đã hết hạn / hết lượt"), CANCELLED("Đã hủy");
    private final String label;
    SubscriptionStatus(String label) { this.label = label; }
    public String getLabel() { return label; }
}
