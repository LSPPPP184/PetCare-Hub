package com.petcare.config;

import com.petcare.domain.Role;
import com.petcare.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.annotation.Profile;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import java.util.Objects;

/** Bổ sung hồ sơ sau các runner demo; khóa email ổn định, không tạo tài khoản hay ghi đè hồ sơ đã sửa. */
@Component @Profile("demo") @RequiredArgsConstructor
public class AccountDemoSeeder {
    private final UserRepository users;
    private final LoyaltyProperties loyalty;

    @EventListener(ApplicationReadyEvent.class) @Transactional
    public void seed() {
        fill("customer@petcare.vn", Role.CUSTOMER, "Khách hàng", "0901234567", "0901234567", "12 Nguyễn Trãi");
        fill("staff@petcare.vn", Role.STAFF, "Nhân viên", "", "0902345678", "25 Nguyễn Tuân");
        fill("admin@petcare.vn", Role.ADMIN, "Quản trị viên", "", "0903456789", "36 Vũ Trọng Phụng");
        fill("loyalty.bronze@petcare.vn", Role.CUSTOMER, "Khách hạng " + loyalty.tier(com.petcare.domain.loyalty.MembershipTier.BRONZE).getName(),
            "", "0904567890", "48 Khương Đình");
        fill("loyalty.silver@petcare.vn", Role.CUSTOMER, "Khách hạng " + loyalty.tier(com.petcare.domain.loyalty.MembershipTier.SILVER).getName(),
            "", "0905678901", "60 Nguyễn Xiển");
        // Khách hạng Vàng/Kim cương giữ hồ sơ chưa cập nhật để minh họa trạng thái trống.
    }
    private void fill(String email, Role role, String originalName, String originalPhone, String phone, String street) {
        var user = users.findByEmail(email).orElse(null);
        if (user == null || user.getRole() != role || user.getProfileRevision() != null || !user.getAddress().isEmpty()
            || !Objects.equals(user.getFullName(), originalName) || !Objects.equals(user.getPhone(), originalPhone)) return;
        users.updateProfile(user.getId(), 0, user.getFullName(), phone, street, "Phường Hạ Đình", "Quận Thanh Xuân", "Thành phố Hà Nội");
    }
}
