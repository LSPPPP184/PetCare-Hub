package com.petcare.service;

import com.petcare.domain.*;
import com.petcare.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import java.util.Locale;
import java.util.Optional;

@Component
@RequiredArgsConstructor
public class CommerceAccess {
    private final UserRepository users;
    private User actor() {
        var auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated()) throw denied();
        return users.findByEmail(auth.getName().strip().toLowerCase(Locale.ROOT)).orElseThrow(this::denied);
    }
    private AccessDeniedException denied() { return new AccessDeniedException("Bạn không có quyền thực hiện thao tác này."); }
    /** Hồ sơ của mọi vai trò đều lấy từ phiên đăng nhập, không nhận ID từ request. */
    public User currentUser() { return actor(); }
    public User customer(Long customerId) {
        var actor = actor();
        if (actor.getRole() != Role.CUSTOMER || !actor.getId().equals(customerId)) throw denied();
        return actor;
    }
    /** Lấy khách hiện tại từ phiên đăng nhập, không nhận ID khách từ form. */
    public User currentCustomer() {
        var actor = actor();
        if (actor.getRole() != Role.CUSTOMER) throw denied();
        return actor;
    }
    /** Trang sản phẩm công khai chỉ tra giỏ riêng khi phiên hiện tại thuộc khách hàng đã lưu. */
    public Optional<Long> currentCustomerIdIfPresent() {
        var auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated()) return Optional.empty();
        return users.findByEmail(auth.getName().strip().toLowerCase(Locale.ROOT))
            .filter(user -> user.getRole() == Role.CUSTOMER).map(User::getId);
    }
    public void staff() {
        var role = actor().getRole();
        if (role != Role.ADMIN && role != Role.STAFF) throw denied();
    }
    public User currentStaff() {
        var actor = actor();
        if (actor.getRole() != Role.ADMIN && actor.getRole() != Role.STAFF) throw denied();
        return actor;
    }
    public void ownerOrStaff(Order order) {
        var actor = actor();
        if (actor.getRole() == Role.ADMIN || actor.getRole() == Role.STAFF) return;
        if (actor.getRole() != Role.CUSTOMER || !actor.getId().equals(order.getCustomer().getId())) throw denied();
    }
}
