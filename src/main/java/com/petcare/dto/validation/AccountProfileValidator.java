package com.petcare.dto.validation;

import com.petcare.domain.ProfileAddress;
import com.petcare.dto.AccountForm;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

/** Áp dụng giới hạn sau khi cắt khoảng trắng; địa chỉ có thể trống hoàn toàn. */
public class AccountProfileValidator implements ConstraintValidator<ValidAccountProfile, AccountForm> {
    @Override public boolean isValid(AccountForm form, ConstraintValidatorContext context) {
        if (form == null) return true;
        context.disableDefaultConstraintViolation();
        var address = new ProfileAddress(form.getStreet(), form.getWard(), form.getDistrict(), form.getCity());
        boolean valid = field(context, "fullName", ProfileAddress.optional(form.getFullName()), 100, "Họ tên", true);
        valid &= field(context, "street", address.street(), 200, "Số nhà/đường", !address.isEmpty());
        valid &= field(context, "ward", address.ward(), 100, "Phường/xã", !address.isEmpty());
        valid &= field(context, "district", address.district(), 100, "Quận/huyện", !address.isEmpty());
        valid &= field(context, "city", address.city(), 100, "Tỉnh/thành phố", !address.isEmpty());
        return valid;
    }
    private boolean field(ConstraintValidatorContext context, String property, String value, int max, String label, boolean required) {
        String message = value == null && required ? "Vui lòng nhập " + label.toLowerCase(java.util.Locale.ROOT) + "."
            : value != null && value.length() > max ? label + " tối đa " + max + " ký tự." : null;
        if (message == null) return true;
        context.buildConstraintViolationWithTemplate(message).addPropertyNode(property).addConstraintViolation();
        return false;
    }
}
