package com.petcare.domain;

/** Từ chối xóa theo nghiệp vụ, không đưa lỗi khóa ngoại ra giao diện. */
public class ProductDeletionException extends RuntimeException {
    public ProductDeletionException(String reason) {
        super("Sản phẩm đã có dữ liệu liên quan nên chỉ có thể ẩn: " + reason + ".");
    }
}
