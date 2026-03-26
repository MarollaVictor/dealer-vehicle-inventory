package com.inventory.domain;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.util.UUID;

@Entity
@Table(name = "vehicles")
public class Vehicle {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "tenant_id", nullable = false)
    private String tenantId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "dealer_id", nullable = false)
    private Dealer dealer;

    @Column(nullable = false)
    private String model;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal price;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private VehicleStatus status;

    public Vehicle() {}

    public Vehicle(String tenantId, Dealer dealer, String model, BigDecimal price, VehicleStatus status) {
        this.tenantId = tenantId;
        this.dealer = dealer;
        this.model = model;
        this.price = price;
        this.status = status;
    }

    public UUID getId() { return id; }
    public String getTenantId() { return tenantId; }
    public Dealer getDealer() { return dealer; }
    public String getModel() { return model; }
    public BigDecimal getPrice() { return price; }
    public VehicleStatus getStatus() { return status; }

    public void setModel(String model) { this.model = model; }
    public void setPrice(BigDecimal price) { this.price = price; }
    public void setStatus(VehicleStatus status) { this.status = status; }
    public void setDealer(Dealer dealer) { this.dealer = dealer; }
}