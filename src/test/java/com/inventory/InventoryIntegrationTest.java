package com.inventory;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.inventory.domain.SubscriptionType;
import com.inventory.domain.VehicleStatus;
import com.inventory.dto.DealerRequest;
import com.inventory.dto.VehicleRequest;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.math.BigDecimal;
import java.util.UUID;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(classes = InventoryApplication.class)
@AutoConfigureMockMvc
@ActiveProfiles("test")
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
@TestInstance(TestInstance.Lifecycle.PER_CLASS)  // allows non-static shared state
class InventoryIntegrationTest {

    @Autowired
    MockMvc mvc;

    @Autowired
    ObjectMapper mapper;

    // Non-static now — safe with PER_CLASS lifecycle
    UUID dealerIdTenantA;
    UUID dealerIdTenantB;
    UUID vehicleId;

    // ── Test 1: Missing X-Tenant-Id → 400 ──────────────────────────────────
    @Test @Order(1)
    void missingTenantHeader_returns400() throws Exception {
        mvc.perform(get("/dealers"))
                .andExpect(status().isBadRequest());
    }

    // ── Test 2: Create dealer for tenant-a → 201 ───────────────────────────
    @Test @Order(2)
    void createDealer_tenantA_returns201() throws Exception {
        String body = """
                {
                  "name": "Alpha Motors",
                  "email": "alpha@motors.com",
                  "subscriptionType": "PREMIUM"
                }
                """;

        MvcResult res = mvc.perform(post("/dealers")
                        .header("X-Tenant-Id", "tenant-a")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").exists())
                .andExpect(jsonPath("$.name", is("Alpha Motors")))
                .andReturn();

        dealerIdTenantA = UUID.fromString(
                mapper.readTree(res.getResponse().getContentAsString())
                        .get("id").asText());
    }

    // ── Test 3: Get dealer same tenant → 200 ──────────────────────────────
    @Test @Order(3)
    void getDealer_sameTenant_returns200() throws Exception {
        mvc.perform(get("/dealers/" + dealerIdTenantA)
                        .header("X-Tenant-Id", "tenant-a"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name", is("Alpha Motors")));
    }

    // ── Test 4: Create dealer for tenant-b ────────────────────────────────
    @Test @Order(4)
    void createDealer_tenantB() throws Exception {
        String body = """
                {
                  "name": "Beta Cars",
                  "email": "beta@cars.com",
                  "subscriptionType": "BASIC"
                }
                """;

        MvcResult res = mvc.perform(post("/dealers")
                        .header("X-Tenant-Id", "tenant-b")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andReturn();

        dealerIdTenantB = UUID.fromString(
                mapper.readTree(res.getResponse().getContentAsString())
                        .get("id").asText());
    }

    // ── Test 5: Cross-tenant GET → 403 ────────────────────────────────────
    @Test @Order(5)
    void getDealer_crossTenant_returns403() throws Exception {
        mvc.perform(get("/dealers/" + dealerIdTenantB)
                        .header("X-Tenant-Id", "tenant-a"))
                .andExpect(status().isForbidden());
    }

    // ── Test 6: Create vehicle under tenant-a PREMIUM dealer ──────────────
    @Test @Order(6)
    void createVehicle_tenantA_returns201() throws Exception {
        String body = String.format("""
                {
                  "dealerId": "%s",
                  "model": "Tesla Model 3",
                  "price": 45000.00,
                  "status": "AVAILABLE"
                }
                """, dealerIdTenantA);

        MvcResult res = mvc.perform(post("/vehicles")
                        .header("X-Tenant-Id", "tenant-a")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andReturn();

        vehicleId = UUID.fromString(
                mapper.readTree(res.getResponse().getContentAsString())
                        .get("id").asText());
    }

    // ── Test 7: Filter vehicles by subscription=PREMIUM ───────────────────
    @Test @Order(7)
    void listVehicles_premiumFilter_returnsOnlyPremium() throws Exception {
        mvc.perform(get("/vehicles")
                        .header("X-Tenant-Id", "tenant-a")
                        .param("subscription", "PREMIUM"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(greaterThanOrEqualTo(1))))
                .andExpect(jsonPath("$.content[0].model", is("Tesla Model 3")));
    }

    // ── Test 8: DELETE vehicle → 204 ──────────────────────────────────────
    @Test @Order(8)
    void deleteVehicle_returns204() throws Exception {
        mvc.perform(delete("/vehicles/" + vehicleId)
                        .header("X-Tenant-Id", "tenant-a"))
                .andExpect(status().isNoContent());
    }

    // ── Test 9: Admin without role → 403 ──────────────────────────────────
    @Test @Order(9)
    void adminEndpoint_withoutAdminRole_returns403() throws Exception {
        mvc.perform(get("/admin/dealers/countBySubscription")
                        .header("X-Tenant-Id", "tenant-a")
                        .header("X-User-Role", "USER"))
                .andExpect(status().isForbidden());
    }

    // ── Test 10: Admin with GLOBAL_ADMIN role → 200 ───────────────────────
    @Test @Order(10)
    void adminEndpoint_withAdminRole_returns200() throws Exception {
        mvc.perform(get("/admin/dealers/countBySubscription")
                        .header("X-Tenant-Id", "tenant-a")
                        .header("X-User-Role", "GLOBAL_ADMIN"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.PREMIUM", is(1)))
                .andExpect(jsonPath("$.BASIC", is(1)));
    }
}