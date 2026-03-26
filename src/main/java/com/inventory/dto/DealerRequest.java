package com.inventory.dto;

import com.inventory.domain.SubscriptionType;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record DealerRequest (
    @NotBlank String name,
    @NotBlank @Email String email,
    @NotNull SubscriptionType subscriptionType
) {}