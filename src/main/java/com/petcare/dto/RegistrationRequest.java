package com.petcare.dto;

import com.petcare.domain.PhoneNumber;
import com.petcare.dto.validation.ValidPhone;
import jakarta.validation.constraints.*;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class RegistrationRequest {
    @NotBlank(message = "Vui lòng nhập họ tên.")
    @Size(max = 100, message = "Họ tên tối đa 100 ký tự.")
    private String fullName;

    @NotBlank(message = "Vui lòng nhập email.")
    @Email(message = "Email không hợp lệ.")
    @Size(max = 254, message = "Email tối đa 254 ký tự.")
    private String email;

    @NotBlank(message = "Vui lòng nhập mật khẩu.")
    @Size(min = 8, max = 72, message = "Mật khẩu cần từ 8 đến 72 ký tự.")
    @Pattern(regexp = "[\\x20-\\x7E]*", message = "Mật khẩu chỉ dùng ký tự ASCII có thể in.")
    private String password;

    @ValidPhone
    private String phone;

    public void setPhone(String phone) {
        this.phone = PhoneNumber.normalize(phone);
    }
}
