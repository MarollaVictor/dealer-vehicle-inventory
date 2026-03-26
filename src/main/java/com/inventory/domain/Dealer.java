package com.inventory.domain;

import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import jakarta.persistence.*;
import java.util.UUID;

@Entity
@Table(
        name = "dealers",
        uniqueConstraints = @UniqueConstraint(columnNames = {"tenant_id", "email"})
)
public class Dealer {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "tenant_id", nullable = false)
    private String tenantId;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false)
    private String email;;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private SubscriptionType subscriptionType;

    public Dealer() {}

    public Dealer(String tenantId, String name, String email, SubscriptionType subscriptionType) {
        this.tenantId = tenantId;
        this.name = name;
        this.email = email;
        this.subscriptionType = subscriptionType;
    }

    public UUID getId() { return id; }
    public String getTenantId() { return tenantId; }
    public String getName() { return name; }
    public String getEmail() { return email; }
    public SubscriptionType getSubscriptionType() { return subscriptionType; }

    public void setName(String name) { this.name = name; }
    public void setEmail(String email) { this.email = email; }
    public void setSubscriptionType(SubscriptionType subscriptionType) { this.subscriptionType = subscriptionType; }
}