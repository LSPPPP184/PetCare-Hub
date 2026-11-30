package com.petcare.domain.subscription;

import com.petcare.domain.Subscription;
import java.time.LocalDate;

public interface SubscriptionState {
    SubscriptionStatus useOnce(Subscription subscription, LocalDate today);
    SubscriptionStatus expire(Subscription subscription, LocalDate today);
    SubscriptionStatus cancel(Subscription subscription);
    SubscriptionStatus renew(Subscription subscription, LocalDate today);
}
