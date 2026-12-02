package com.petcare.dto;

import com.petcare.dto.validation.ValidAccountProfile;
import com.petcare.dto.validation.ValidPhone;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

/** Form chỉ chứa trường hồ sơ được sửa; giữ nguyên dữ liệu nhập để hiển thị lỗi cạnh ô. */
@Getter @Setter @ValidAccountProfile
public class AccountForm {
    private String fullName;
    @ValidPhone private String phone;
    private String street;
    private String ward;
    private String district;
    private String city;
    @NotNull(message = "Vui lòng tải lại trang trước khi lưu hồ sơ.")
    @Min(value = 0, message = "Phiên bản hồ sơ không hợp lệ. Vui lòng tải lại trang.")
    private Long profileRevision;

    public static AccountForm from(AccountView view) {
        var form = new AccountForm();
        form.fullName = view.fullName(); form.phone = view.phone();
        form.street = view.address().street(); form.ward = view.address().ward();
        form.district = view.address().district(); form.city = view.address().city();
        form.profileRevision = view.profileRevision();
        return form;
    }
}
