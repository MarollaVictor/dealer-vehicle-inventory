package com.inventory.dto;

import com.inventory.domain.VehicleStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;
import java.util.UUID;

public record VehicleRequest(
        @NotNull UUID dealerId,
        @NotBlank String model,
        @NotNull @Positive BigDecimal price,
        @NotNull VehicleStatus status
) {}