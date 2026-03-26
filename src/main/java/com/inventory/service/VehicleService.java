package com.inventory.service;

import com.inventory.domain.*;
import com.inventory.dto.VehiclePatchRequest;
import com.inventory.dto.VehicleRequest;
import com.inventory.exception.CrossTenantAccessException;
import com.inventory.exception.EntityNotFoundException;
import com.inventory.repository.DealerRepository;
import com.inventory.repository.VehicleRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.UUID;

@Service
@Transactional
public class VehicleService {

    private final VehicleRepository vehicleRepo;
    private final DealerRepository dealerRepo;

    public VehicleService(VehicleRepository vehicleRepo, DealerRepository dealerRepo) {
        this.vehicleRepo = vehicleRepo;
        this.dealerRepo = dealerRepo;
    }

    public Vehicle create(String tenantId, VehicleRequest req) {
        Dealer dealer = dealerRepo.findByIdAndTenantId(req.dealerId(), tenantId)
                .orElseThrow(() -> new EntityNotFoundException(
                        "Dealer not found in your tenant: " + req.dealerId()));
        return vehicleRepo.save(new Vehicle(tenantId, dealer, req.model(), req.price(), req.status()));
    }

    @Transactional(readOnly = true)
    public Page<Vehicle> list(String tenantId, String model, VehicleStatus status,
                              BigDecimal priceMin, BigDecimal priceMax,
                              SubscriptionType subscription, Pageable pageable) {
        return vehicleRepo.findAll(
                com.inventory.service.VehicleSpecification.filter(tenantId, model, status, priceMin, priceMax, subscription),
                pageable
        );
    }

    @Transactional(readOnly = true)
    public Vehicle get(String tenantId, UUID id) {
        return (Vehicle) vehicleRepo.findByIdAndTenantId(id, tenantId)
                .orElseThrow(() -> {
                    if (vehicleRepo.existsById(id)) throw new CrossTenantAccessException();
                    return new EntityNotFoundException("Vehicle not found: " + id);
                });
    }

    public Vehicle update(String tenantId, UUID id, VehicleRequest req) {
        Vehicle v = get(tenantId, id);
        Dealer dealer = dealerRepo.findByIdAndTenantId(req.dealerId(), tenantId)
                .orElseThrow(() -> new EntityNotFoundException(
                        "Dealer not found in your tenant: " + req.dealerId()));
        v.setDealer(dealer);
        v.setModel(req.model());
        v.setPrice(req.price());
        v.setStatus(req.status());
        return vehicleRepo.save(v);
    }

    public Vehicle patch(String tenantId, UUID id, VehiclePatchRequest req) {
        Vehicle v = get(tenantId, id);
        if (req.dealerId() != null) {
            Dealer dealer = dealerRepo.findByIdAndTenantId(req.dealerId(), tenantId)
                    .orElseThrow(() -> new EntityNotFoundException(
                            "Dealer not found in your tenant: " + req.dealerId()));
            v.setDealer(dealer);
        }
        if (req.model() != null) v.setModel(req.model());
        if (req.price() != null) v.setPrice(req.price());
        if (req.status() != null) v.setStatus(req.status());
        return vehicleRepo.save(v);
    }

    public void delete(String tenantId, UUID id) {
        vehicleRepo.delete(get(tenantId, id));
    }
}