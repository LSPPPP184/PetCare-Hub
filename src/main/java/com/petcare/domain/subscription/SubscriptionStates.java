package com.petcare.domain.subscription;

import java.util.Map;

public final class SubscriptionStates {
    private SubscriptionStates() {}
    private static final Map<SubscriptionStatus, SubscriptionState> STATES = Map.of(
        SubscriptionStatus.ACTIVE, new ActiveState(), SubscriptionStatus.EXPIRED, new ExpiredState(),
        SubscriptionStatus.CANCELLED, new CancelledState());
    public static SubscriptionState from(SubscriptionStatus status) { return STATES.get(status); }
}
