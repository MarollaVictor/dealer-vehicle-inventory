package com.inventory.dto;

import com.inventory.domain.Dealer;
import com.inventory.domain.SubscriptionType;

import java.util.UUID;

public record DealerResponse(
        UUID id,
        String tenantId,
        String name,
        String email,
        SubscriptionType subscriptionType
) {
    public static DealerResponse from(Dealer d) {
        return new DealerResponse(d.getId(),d.getTenantId(), d.getName(), d.getEmail(), d.getSubscriptionType());
    }
}