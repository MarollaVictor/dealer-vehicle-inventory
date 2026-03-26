package com.inventory.controller;

import com.inventory.domain.SubscriptionType;
import com.inventory.domain.VehicleStatus;
import com.inventory.dto.*;
import com.inventory.service.VehicleService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.net.URI;
import java.util.UUID;

@RestController
@RequestMapping("/vehicles")
public class VehicleController {

    private final VehicleService service;

    public VehicleController(VehicleService service) {
        this.service = service;
    }

    private String tenantId() {
        return (String) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
    }

    @PostMapping
    public ResponseEntity<VehicleResponse> create(@Valid @RequestBody VehicleRequest req) {
        var v = service.create(tenantId(), req);
        return ResponseEntity.created(URI.create("/vehicles/" + v.getId()))
                .body(VehicleResponse.from(v));
    }

    @GetMapping
    public Page<VehicleResponse> list(
            @RequestParam(required = false) String model,
            @RequestParam(required = false) VehicleStatus status,
            @RequestParam(required = false) BigDecimal priceMin,
            @RequestParam(required = false) BigDecimal priceMax,
            @RequestParam(required = false) SubscriptionType subscription,
            Pageable pageable) {
        return service.list(tenantId(), model, status, priceMin, priceMax, subscription, pageable)
                .map(VehicleResponse::from);
    }

    @GetMapping("/{id}")
    public VehicleResponse get(@PathVariable UUID id) {
        return VehicleResponse.from(service.get(tenantId(), id));
    }

    @PutMapping("/{id}")
    public VehicleResponse update(@PathVariable UUID id, @Valid @RequestBody VehicleRequest req) {
        return VehicleResponse.from(service.update(tenantId(), id, req));
    }

    @PatchMapping("/{id}")
    public VehicleResponse patch(@PathVariable UUID id, @RequestBody VehiclePatchRequest req) {
        return VehicleResponse.from(service.patch(tenantId(), id, req));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable UUID id) {
        service.delete(tenantId(), id);
        return ResponseEntity.noContent().build();
    }
}