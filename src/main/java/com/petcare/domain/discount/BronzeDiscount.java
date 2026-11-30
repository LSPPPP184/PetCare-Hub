package com.petcare.domain.discount;

import com.petcare.config.LoyaltyProperties;
import com.petcare.domain.loyalty.MembershipTier;

public class BronzeDiscount extends AbstractTierDiscount {
    public BronzeDiscount(LoyaltyProperties properties) { super(properties, MembershipTier.BRONZE); }
}
