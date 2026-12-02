package com.petcare.dto;

import com.petcare.domain.ProfileAddress;
import com.petcare.domain.Role;
import com.petcare.domain.loyalty.MembershipTier;
import java.time.LocalDateTime;

/** Dữ liệu hiển thị không chứa mật khẩu, ID của phiên hay các trường nội bộ nghiệp vụ. */
public record AccountView(String fullName, String email, String phone, ProfileAddress address, Role role,
                          LocalDateTime createdAt, long profileRevision, MembershipTier tier, String tierName,
                          long currentPoints, long totalPoints) {
    public boolean isCustomer() { return role == Role.CUSTOMER; }
    public String getRoleLabel() {
        return java.util.Map.of(Role.CUSTOMER, "Khách hàng", Role.STAFF, "Nhân viên", Role.ADMIN, "Quản trị viên").get(role);
    }
}
