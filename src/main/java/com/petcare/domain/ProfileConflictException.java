package com.petcare.domain;

/** Báo form hồ sơ cũ mà không đưa dữ liệu cá nhân vào thông báo lỗi hay log. */
public class ProfileConflictException extends RuntimeException {
    public ProfileConflictException() { super("Hồ sơ vừa được thay đổi. Vui lòng tải lại trang Tài khoản của tôi trước khi lưu."); }
}
