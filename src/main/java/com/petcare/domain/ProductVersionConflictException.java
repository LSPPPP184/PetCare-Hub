package com.petcare.domain;

public class ProductVersionConflictException extends RuntimeException {
    public ProductVersionConflictException() {
        super("Dữ liệu đã được thay đổi, vui lòng tải lại trang");
    }
}
