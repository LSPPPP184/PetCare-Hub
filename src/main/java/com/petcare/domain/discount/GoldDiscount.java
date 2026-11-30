package com.petcare.domain.discount;

import com.petcare.config.LoyaltyProperties;
import com.petcare.domain.loyalty.MembershipTier;

public class GoldDiscount extends AbstractTierDiscount {
    public GoldDiscount(LoyaltyProperties properties) { super(properties, MembershipTier.GOLD); }
}
