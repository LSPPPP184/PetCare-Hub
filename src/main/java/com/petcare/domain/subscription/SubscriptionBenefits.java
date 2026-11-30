package com.petcare.domain.subscription;

import com.petcare.domain.MonthlyCarePackage;
import com.petcare.domain.ServiceItem;
import com.petcare.domain.purchase.PurchaseException;
import java.util.Set;

public record SubscriptionBenefits(MonthlyCarePackage carePackage, int includedUses, int durationMonths,
                                   Set<ServiceItem> coveredServices) {
    public SubscriptionBenefits {
        if (carePackage == null || includedUses <= 0 || durationMonths <= 0 || coveredServices == null)
            throw new PurchaseException("Thông tin quyền lợi gói chăm sóc không hợp lệ.");
        coveredServices = Set.copyOf(coveredServices);
        PackageCoverage.requireValid(coveredServices);
    }

    public static SubscriptionBenefits capture(MonthlyCarePackage pack) {
        if (pack == null || pack.getIncludedUses() == null || pack.getDurationMonths() == null)
            throw new PurchaseException("Thông tin quyền lợi gói chăm sóc không hợp lệ.");
        return new SubscriptionBenefits(pack, pack.getIncludedUses(), pack.getDurationMonths(), pack.getCoveredServices());
    }
}
