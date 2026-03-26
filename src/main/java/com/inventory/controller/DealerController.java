package com.inventory.controller;

import com.inventory.dto.*;
import com.inventory.service.DealerService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.UUID;

@RestController
@RequestMapping("/dealers")
public class DealerController {

    private final DealerService service;

    public DealerController(DealerService service) {
        this.service = service;
    }

    private String tenantId() {
        return (String) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
    }

    @PostMapping
    public ResponseEntity<DealerResponse> create(@Valid @RequestBody DealerRequest req) {
        var dealer = service.create(tenantId(), req);
        return ResponseEntity.created(URI.create("/dealers/" + dealer.getId()))
                .body(DealerResponse.from(dealer));
    }

    @GetMapping
    public Page<DealerResponse> list(Pageable pageable) {
        return service.list(tenantId(), pageable).map(DealerResponse::from);
    }

    @GetMapping("/{id}")
    public DealerResponse get(@PathVariable UUID id) {
        return DealerResponse.from(service.get(tenantId(), id));
    }

    @PutMapping("/{id}")
    public DealerResponse update(@PathVariable UUID id, @Valid @RequestBody DealerRequest req) {
        return DealerResponse.from(service.update(tenantId(), id, req));
    }

    @PatchMapping("/{id}")
    public DealerResponse patch(@PathVariable UUID id, @RequestBody DealerPatchRequest req) {
        return DealerResponse.from(service.patch(tenantId(), id, req));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable UUID id) {
        service.delete(tenantId(), id);
        return ResponseEntity.noContent().build();
    }
}