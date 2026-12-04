package com.petcare.domain;

public class ProfileConflictException extends RuntimeException {
    public ProfileConflictException() { super("Hồ sơ vừa được thay đổi. Vui lòng tải lại trang Tài khoản của tôi trước khi lưu."); }
}
