package com.inventory.service;

import com.inventory.domain.Dealer;
import com.inventory.domain.SubscriptionType;
import com.inventory.dto.DealerPatchRequest;
import com.inventory.dto.DealerRequest;
import com.inventory.exception.CrossTenantAccessException;
import com.inventory.exception.EntityNotFoundException;
import com.inventory.repository.DealerRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

@Service
@Transactional
public class DealerService {

    private final DealerRepository repo;

    public DealerService(DealerRepository repo) {
        this.repo = repo;
    }

    public Dealer create(String tenantId, DealerRequest req) {
        return repo.save(new Dealer(tenantId, req.name(), req.email(), req.subscriptionType()));
    }

    @Transactional(readOnly = true)
    public Page<Dealer> list(String tenantId, Pageable pageable) {
        return repo.findAllByTenantId(tenantId, pageable);
    }

    @Transactional(readOnly = true)
    public Dealer get(String tenantId, UUID id) {
        return repo.findByIdAndTenantId(id, tenantId)
                .orElseThrow(() -> {
                    // Check if it exists at all — if yes, it's cross-tenant
                    if (repo.existsById(id)) throw new CrossTenantAccessException();
                    return new EntityNotFoundException("Dealer not found: " + id);
                });
    }

    public Dealer update(String tenantId, UUID id, DealerRequest req) {
        Dealer d = get(tenantId, id);
        d.setName(req.name());
        d.setEmail(req.email());
        d.setSubscriptionType(req.subscriptionType());
        return repo.save(d);
    }

    public Dealer patch(String tenantId, UUID id, DealerPatchRequest req) {
        Dealer d = get(tenantId, id);
        if (req.name() != null) d.setName(req.name());
        if (req.email() != null) d.setEmail(req.email());
        if (req.subscriptionType() != null) d.setSubscriptionType(req.subscriptionType());
        return repo.save(d);
    }

    public void delete(String tenantId, UUID id) {
        Dealer d = get(tenantId, id);
        repo.delete(d);
    }

    @Transactional(readOnly = true)
    public Map<SubscriptionType, Long> countBySubscription() {
        Map<SubscriptionType, Long> result = new LinkedHashMap<>();
        repo.countGroupedBySubscription()
                .forEach(row -> result.put((SubscriptionType) row[0], (Long) row[1]));
        return result;
    }
}