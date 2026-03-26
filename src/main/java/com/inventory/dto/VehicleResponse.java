package com.inventory.dto;

import com.inventory.domain.Vehicle;
import com.inventory.domain.VehicleStatus;

import java.math.BigDecimal;
import java.util.UUID;

public record VehicleResponse(
        UUID id,
        String tenantId,
        UUID dealerId,
        String model,
        BigDecimal price,
        VehicleStatus status
) {
    public static VehicleResponse from(Vehicle v) {
        return new VehicleResponse(
                v.getId(), v.getTenantId(), v.getDealer().getId(),
                v.getModel(), v.getPrice(), v.getStatus()
        );
    }
}