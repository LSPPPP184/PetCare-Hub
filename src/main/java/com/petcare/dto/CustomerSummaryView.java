package com.petcare.dto;

import com.petcare.domain.loyalty.MembershipTier;

/** DTO danh sách chỉ đọc, hạng tính theo cấu hình hiện hành từ tổng điểm truy vấn cùng hồ sơ. */
public record CustomerSummaryView(Long id, String fullName, String email, String phone, MembershipTier tier, String tierName) {}
