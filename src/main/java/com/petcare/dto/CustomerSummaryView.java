package com.petcare.dto;

import com.petcare.domain.loyalty.MembershipTier;

public record CustomerSummaryView(Long id, String fullName, String email, String phone, MembershipTier tier, String tierName) {}
