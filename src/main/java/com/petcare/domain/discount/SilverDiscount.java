package com.petcare.domain.discount;

import com.petcare.config.LoyaltyProperties;
import com.petcare.domain.loyalty.MembershipTier;

public class SilverDiscount extends AbstractTierDiscount {
    public SilverDiscount(LoyaltyProperties properties) { super(properties, MembershipTier.SILVER); }
}
