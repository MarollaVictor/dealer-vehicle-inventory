package com.inventory.controller;

import com.inventory.domain.SubscriptionType;
import com.inventory.service.DealerService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/admin")
public class AdminController {

    private final DealerService service;

    public AdminController(DealerService service) {
        this.service = service;
    }

    @GetMapping("/dealers/countBySubscription")
    @PreAuthorize("hasRole('GLOBAL_ADMIN')")
    public Map<SubscriptionType, Long> countBySubscription() {
        return service.countBySubscription();
    }
}