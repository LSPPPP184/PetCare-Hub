package com.petcare.domain;

/** Địa chỉ hồ sơ gồm bốn phần; checkout chỉ nhận gợi ý đầy đủ dưới dạng văn bản sẵn có. */
public record ProfileAddress(String street, String ward, String district, String city) {
    public ProfileAddress {
        street = optional(street);
        ward = optional(ward);
        district = optional(district);
        city = optional(city);
    }

    public static String optional(String value) { return value == null || value.isBlank() ? null : value.strip(); }
    public boolean isEmpty() { return street == null && ward == null && district == null && city == null; }
    public boolean isComplete() { return street != null && ward != null && district != null && city != null; }
    public String formatted() { return isComplete() ? String.join(", ", street, ward, district, city) : null; }
}
