package com.petcare.domain;

import jakarta.persistence.*;
import lombok.*;

@Entity @Table(name = "subscription_grants") @Getter @NoArgsConstructor(access = AccessLevel.PROTECTED)
public class SubscriptionGrant {
    @Id private Long id;
    @MapsId @OneToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "order_id") private Order order;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) private Subscription subscription;
    public SubscriptionGrant(Order order, Subscription subscription) { this.order = order; this.subscription = subscription; }
}
