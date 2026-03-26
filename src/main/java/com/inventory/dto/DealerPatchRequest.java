package com.inventory.dto;

import com.inventory.domain.SubscriptionType;
import jdk.jshell.JShell;

public record DealerPatchRequest(
        String name,
        String email,
        SubscriptionType subscriptionType
) {}