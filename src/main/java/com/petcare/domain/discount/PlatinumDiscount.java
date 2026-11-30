package com.petcare.domain.discount;

import com.petcare.config.LoyaltyProperties;
import com.petcare.domain.loyalty.MembershipTier;

public class PlatinumDiscount extends AbstractTierDiscount {
    public PlatinumDiscount(LoyaltyProperties properties) { super(properties, MembershipTier.PLATINUM); }
}
