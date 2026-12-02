package com.petcare.service;

import com.petcare.config.LoyaltyProperties;
import com.petcare.domain.*;
import com.petcare.dto.*;
import com.petcare.repository.*;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Validator;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/** Hồ sơ là nguồn dữ liệu duy nhất; điểm/hạng luôn đọc trực tiếp, không tạo tài khoản điểm khi xem. */
@Service @RequiredArgsConstructor @Transactional(readOnly = true)
public class AccountService {
    private final CommerceAccess access;
    private final UserRepository users;
    private final LoyaltyAccountRepository loyalty;
    private final LoyaltyProperties properties;
    private final Validator validator;

    public AccountView mine() { return view(access.currentUser()); }

    @Transactional
    public void updateMine(AccountForm form) {
        var current = access.currentUser();
        var violations = validator.validate(form);
        if (!violations.isEmpty()) throw new ConstraintViolationException(violations);
        var address = new ProfileAddress(form.getStreet(), form.getWard(), form.getDistrict(), form.getCity());
        int updated = users.updateProfile(current.getId(), form.getProfileRevision(), form.getFullName().strip(),
            ProfileAddress.optional(PhoneNumber.normalize(form.getPhone())), address.street(), address.ward(), address.district(), address.city());
        if (updated != 1) throw new ProfileConflictException();
    }

    public AccountView customer(Long id) {
        access.staff();
        return view(users.findById(id).filter(u -> u.getRole() == Role.CUSTOMER)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy khách hàng.")));
    }

    private AccountView view(User user) {
        var account = user.getRole() == Role.CUSTOMER ? loyalty.findByCustomerId(user.getId()).orElse(null) : null;
        long total = account == null ? 0 : account.getTotalPoints();
        var tier = user.getRole() == Role.CUSTOMER ? properties.tierFor(total) : null;
        return new AccountView(user.getFullName(), user.getEmail(), user.getPhone(), user.getAddress(), user.getRole(), user.getCreatedAt(),
            user.getProfileRevision() == null ? 0 : user.getProfileRevision(), tier, tier == null ? null : properties.tier(tier).getName(),
            account == null ? 0 : account.getCurrentPoints(), total);
    }
}
