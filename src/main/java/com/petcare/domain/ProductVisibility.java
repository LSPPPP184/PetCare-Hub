package com.petcare.domain;

public enum ProductVisibility {
    ACTIVE(true, "Đang bán"), HIDDEN(false, "Đã ẩn"), ALL(null, "Tất cả");

    private final Boolean active;
    private final String label;
    ProductVisibility(Boolean active, String label) { this.active = active; this.label = label; }
    public Boolean getActive() { return active; }
    public String getLabel() { return label; }
    public static ProductVisibility parse(String value) {
        for (var status : values()) if (status.name().equals(value)) return status;
        return ACTIVE;
    }
}
