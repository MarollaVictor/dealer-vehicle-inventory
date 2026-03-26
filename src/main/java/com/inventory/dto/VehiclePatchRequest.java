package com.inventory.dto;

import com.inventory.domain.VehicleStatus;

import java.math.BigDecimal;
import java.util.UUID;

public record VehiclePatchRequest(
        UUID dealerId,
        String model,
        BigDecimal price,
        VehicleStatus status
) {}