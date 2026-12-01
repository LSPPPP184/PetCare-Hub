package com.petcare.domain;

import com.petcare.domain.purchase.PurchaseException;
import java.util.regex.Pattern;

/** Quy tắc số điện thoại dùng chung cho đăng ký và bản sao liên hệ của đơn hàng. */
public final class PhoneNumber {
    public static final int MAX_LENGTH = 20;
    private static final Pattern FORMAT = Pattern.compile("^$|(?=(?:[^0-9]*[0-9]){8,20}[^0-9]*$)\\+?[0-9 ()-]+");

    private PhoneNumber() {}

    public static String normalize(String value) {
        return value == null ? null : value.strip().replaceAll("\\s+", " ");
    }

    /** Trả về thông báo lỗi; null nghĩa là hợp lệ, kể cả số tùy chọn đang để trống. */
    public static String validationError(String value, boolean required) {
        var normalized = normalize(value);
        if (normalized == null || normalized.isEmpty())
            return required ? "Vui lòng nhập số điện thoại người nhận." : null;
        if (normalized.length() > MAX_LENGTH) return "Số điện thoại tối đa 20 ký tự.";
        return FORMAT.matcher(normalized).matches() ? null : "Số điện thoại không hợp lệ.";
    }

    /** Chốt số hợp lệ đã chuẩn hóa; mọi đường tạo đơn mới đều phải qua kiểm tra này. */
    public static String requireRecipient(String value) {
        var error = validationError(value, true);
        if (error != null) throw new PurchaseException(error);
        return normalize(value);
    }
}
