package com.petcare.domain;

public class ProductDeletionException extends RuntimeException {
    public ProductDeletionException(String reason) {
        super("Sản phẩm đã có dữ liệu liên quan nên chỉ có thể ẩn: " + reason + ".");
    }
}
