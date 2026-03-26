# Dealer & Vehicle Inventory Module

A production-ready, multi-tenant REST API built with **Spring Boot 3.2**, **Spring Security**, and **PostgreSQL 16**.  
Implements a modular monolith architecture for managing Dealers and their Vehicles with strict per-tenant data isolation enforced at both the security filter and service layers.

---

## Table of Contents

- [Architecture Overview](#architecture-overview)
- [Data Model](#data-model)
- [Security & Tenant Model](#security--tenant-model)
- [API Reference](#api-reference)
- [Acceptance Checks](#acceptance-checks)
- [Implementation Notes & Design Decisions](#implementation-notes--design-decisions)
- [Running the Application](#running-the-application)
- [Running Tests](#running-tests)
- [Project Structure](#project-structure)
- [Tech Stack](#tech-stack)

---

## Architecture Overview

```
┌─────────────────────────────────────────────────────────┐
│                      HTTP Request                       │
└───────────────────────┬─────────────────────────────────┘
                        ▼
         ┌──────────────────────────────┐
         │   TenantAuthenticationFilter  │  reads X-Tenant-Id + X-User-Role
         │   (Spring Security Chain)     │  → sets Authentication in SecurityContext
         └──────────────┬───────────────┘
                        ▼
         ┌──────────────────────────────┐
         │       Controller Layer        │  /dealers  /vehicles  /admin
         │  DealerController             │  extracts tenantId from SecurityContext
         │  VehicleController            │  delegates to service
         │  AdminController              │  @PreAuthorize("hasRole('GLOBAL_ADMIN')")
         └──────────────┬───────────────┘
                        ▼
         ┌──────────────────────────────┐
         │        Service Layer          │  tenant-scoped CRUD
         │  DealerService                │  cross-tenant detection → 403
         │  VehicleService               │  dealer ownership validation
         └──────────────┬───────────────┘
                        ▼
         ┌──────────────────────────────┐
         │      Repository Layer         │  JpaRepository + JpaSpecificationExecutor
         │  DealerRepository             │  findByIdAndTenantId
         │  VehicleRepository            │  dynamic filters via Specification
         └──────────────┬───────────────┘
                        ▼
         ┌──────────────────────────────┐
         │    PostgreSQL 16 (Docker)     │
         └──────────────────────────────┘
```

---

## Data Model

### Dealer
| Field | Type | Notes |
|---|---|---|
| `id` | UUID | Auto-generated |
| `tenantId` | String | Set from `X-Tenant-Id` header |
| `name` | String | Required |
| `email` | String | Required, valid email, unique per tenant |
| `subscriptionType` | Enum | `BASIC` or `PREMIUM` |

### Vehicle
| Field | Type | Notes |
|---|---|---|
| `id` | UUID | Auto-generated |
| `tenantId` | String | Inherited from dealer's tenant |
| `dealerId` | UUID (FK) | References Dealer |
| `model` | String | Required |
| `price` | BigDecimal | Required, must be positive |
| `status` | Enum | `AVAILABLE` or `SOLD` |

---

## Security & Tenant Model

Tenant and role information flows through the standard Spring Security `SecurityContext`:

```
Request Header            Filter                      SecurityContext
──────────────────        ──────────────────────      ──────────────────────────────
X-Tenant-Id: tenant-A  →  TenantAuthFilter       →   principal  = "tenant-A"
X-User-Role: USER          sets Authentication        authority  = ROLE_USER

X-Tenant-Id: tenant-A  →  TenantAuthFilter       →   principal  = "tenant-A"
X-User-Role: GLOBAL_ADMIN  sets Authentication        authority  = ROLE_GLOBAL_ADMIN
```

**Rules:**
- Missing `X-Tenant-Id` → `400 Bad Request` (caught in filter before Spring Security)
- `X-User-Role` defaults to `USER` if omitted
- Every service method scopes queries to the calling tenant's ID
- Accessing a resource that exists but belongs to another tenant → `CrossTenantAccessException` → `403 Forbidden`
- `/admin/**` requires `ROLE_GLOBAL_ADMIN` enforced at the `SecurityFilterChain` level AND via `@PreAuthorize`

---

## API Reference

All endpoints require the `X-Tenant-Id` header.

### Dealers

| Method | Endpoint | Description | Success |
|---|---|---|---|
| `POST` | `/dealers` | Create a dealer | `201 Created` |
| `GET` | `/dealers` | List all dealers (paginated + sortable) | `200 OK` |
| `GET` | `/dealers/{id}` | Get dealer by ID | `200 OK` |
| `PATCH` | `/dealers/{id}` | Partial update | `200 OK` |
| `PUT` | `/dealers/{id}` | Full update | `200 OK` |
| `DELETE` | `/dealers/{id}` | Delete dealer | `204 No Content` |

**Create Dealer — Request Body:**
```json
{
  "name": "Premium Auto",
  "email": "premium@auto.com",
  "subscriptionType": "PREMIUM"
}
```

**Pagination & Sorting:**
```
GET /dealers?page=0&size=10&sort=name,asc
```

---

### Vehicles

| Method | Endpoint | Query Params | Description | Success |
|---|---|---|---|---|
| `POST` | `/vehicles` | — | Create a vehicle | `201 Created` |
| `GET` | `/vehicles` | `model`, `status`, `priceMin`, `priceMax`, `subscription` | List + filter (paginated) | `200 OK` |
| `GET` | `/vehicles/{id}` | — | Get vehicle by ID | `200 OK` |
| `PATCH` | `/vehicles/{id}` | — | Partial update | `200 OK` |
| `PUT` | `/vehicles/{id}` | — | Full update | `200 OK` |
| `DELETE` | `/vehicles/{id}` | — | Delete vehicle | `204 No Content` |

**Create Vehicle — Request Body:**
```json
{
  "dealerId": "uuid-of-dealer",
  "model": "Tesla Model S",
  "price": 79999.00,
  "status": "AVAILABLE"
}
```

**Filter Examples:**
```
GET /vehicles?subscription=PREMIUM
GET /vehicles?model=Tesla&status=AVAILABLE
GET /vehicles?priceMin=50000&priceMax=90000
GET /vehicles?page=0&size=5&sort=price,desc
```

---

### Admin

Requires `X-User-Role: GLOBAL_ADMIN`.

| Method | Endpoint | Description |
|---|---|---|
| `GET` | `/admin/dealers/countBySubscription` | Dealer count grouped by subscription type |

**Response:**
```json
{
  "BASIC": 3,
  "PREMIUM": 2
}
```

> **Note on scope:** This count is **cross-tenant** (global aggregate across all tenants), by design. It is an administrative overview endpoint intended for platform-level reporting, not per-tenant querying. The `X-Tenant-Id` header is still required for filter-chain authentication but does not restrict the results.

---

## Acceptance Checks

All acceptance criteria from the task are fully satisfied:

| Check | Requirement | Result |
|---|---|---|
| ✅ | Missing `X-Tenant-Id` → `400` | Enforced in `TenantAuthenticationFilter` before any controller logic |
| ✅ | Cross-tenant access blocked → `403` | Service layer detects existence without ownership → `CrossTenantAccessException` |
| ✅ | `subscription=PREMIUM` returns only PREMIUM dealer vehicles within caller's tenant | `VehicleSpecification` joins Dealer table and applies both `tenantId` and `subscriptionType` predicates simultaneously |
| ✅ | Admin count endpoint requires `GLOBAL_ADMIN` | Enforced at `SecurityFilterChain` level + `@PreAuthorize("hasRole('GLOBAL_ADMIN')")` |

---

## Implementation Notes & Design Decisions

### 1. Dual-Layer Tenant Enforcement
Tenant isolation is enforced at **two independent layers**:
- **Filter layer** (`TenantAuthenticationFilter`): rejects requests with no tenant header immediately with `400`
- **Service layer** (`DealerService`, `VehicleService`): every read/write/delete calls `findByIdAndTenantId`, so even if the filter were bypassed, cross-tenant data access is impossible at the database query level

### 2. Security-Conscious Cross-Tenant Detection
Rather than returning a generic `404` for cross-tenant access (which would leak resource existence), the service performs a two-step check:
```java
// Step 1: find scoped to tenant
repo.findByIdAndTenantId(id, tenantId).orElseThrow(() -> {
    // Step 2: if it exists globally but not for this tenant → cross-tenant attempt
    if (repo.existsById(id)) throw new CrossTenantAccessException(); // 403
    return new EntityNotFoundException("Not found");                  // 404
});
```
This means `403` signals a cross-tenant attempt while `404` confirms the resource genuinely doesn't exist — an intentional, security-conscious distinction.

### 3. Dynamic Vehicle Filtering via JPA Specifications
Instead of writing a separate repository method for every filter combination, `VehicleSpecification` builds a dynamic `Predicate` list at runtime using `JpaSpecificationExecutor`. The `tenantId` predicate is **always prepended first**, making it structurally impossible to query across tenants regardless of which optional filters are applied. The `subscription=PREMIUM` filter performs an `INNER JOIN` on the Dealer table inside the specification — no additional service logic needed.

### 4. Spring Security Native Integration
`TenantAuthenticationFilter` is registered **inside** the Spring Security filter chain via `addFilterBefore()`, not as a standalone servlet filter. This means:
- Tenant and role flow through the standard `Authentication` / `SecurityContext` mechanism
- `@PreAuthorize` and `hasRole()` work natively without any custom role-checking code
- Defense-in-depth: `/admin/**` role enforcement happens at both the `SecurityFilterChain` level (URL matcher) and the method level (`@PreAuthorize`)

### 5. Java Records for DTOs — No Lombok
All request/response DTOs are Java records, providing immutability, concise syntax, and built-in `equals`/`hashCode` without the annotation-processor overhead of Lombok. Bean Validation annotations (`@NotBlank`, `@Email`, `@Positive`) work natively on record components.

### 6. Minimal Memory Footprint
Only 4 Spring starters are used (web, data-jpa, security, validation). JVM memory is capped at `256 MB` via `JAVA_TOOL_OPTIONS=-Xmx256m` defined in `pom.xml` properties, ensuring the constraint is applied consistently regardless of how the app is launched.

### 7. Zero-Docker Test Strategy
Tests use `application-test.yml` with H2 in-memory (`ddl-auto: create-drop`), meaning the full integration test suite runs in any environment — local, CI, or otherwise — with no infrastructure dependencies. Docker and PostgreSQL are only required to run the live application.

---

## Running the Application

### Prerequisites
- Java 17+
- Maven 3.9+ (or IntelliJ's built-in Maven)
- Docker Desktop

### 1. Start PostgreSQL
```bash
docker compose up -d
```
PostgreSQL available at `localhost:5432`, database `inventory_db`.

### 2. Run the Application
In IntelliJ: click the green **▶ Run** button on `InventoryApplication`

App starts on **http://localhost:8080**.

### 3. Quick Smoke Test
Use IntelliJ's built-in HTTP client — create `test.http`:
```http
### Missing header → 400
GET http://localhost:8080/dealers

### Create dealer
POST http://localhost:8080/dealers
Content-Type: application/json
X-Tenant-Id: tenant-A

{
  "name": "Premium Auto",
  "email": "premium@auto.com",
  "subscriptionType": "PREMIUM"
}

### Admin count (requires GLOBAL_ADMIN)
GET http://localhost:8080/admin/dealers/countBySubscription
X-Tenant-Id: tenant-A
X-User-Role: GLOBAL_ADMIN
```

---

## Running Tests

No Docker required — uses H2 in-memory.

In IntelliJ: **Maven panel → Lifecycle → double-click test**

### Results
```
Tests run: 10, Failures: 0, Errors: 0, Skipped: 0
BUILD SUCCESS
```

### Test Coverage

| # | Test | Acceptance Check Covered |
|---|---|---|
| 1 | `missingTenantHeader_returns400` | Missing `X-Tenant-Id` → `400` |
| 2 | `createDealer_tenantA_returns201` | POST dealer → `201` + valid response body |
| 3 | `getDealer_sameTenant_returns200` | GET own dealer → `200` |
| 4 | `createDealer_tenantB` | Multi-tenant setup for isolation test |
| 5 | `getDealer_crossTenant_returns403` | Cross-tenant access → `403` |
| 6 | `createVehicle_tenantA_returns201` | POST vehicle under correct dealer → `201` |
| 7 | `listVehicles_premiumFilter_returnsOnlyPremium` | `subscription=PREMIUM` scoped to tenant |
| 8 | `deleteVehicle_returns204` | DELETE → `204 No Content` |
| 9 | `adminEndpoint_withoutAdminRole_returns403` | No `GLOBAL_ADMIN` → `403` |
| 10 | `adminEndpoint_withAdminRole_returns200` | `GLOBAL_ADMIN` → `200` + correct counts |

---

## Project Structure

```
src/
├── main/java/com/inventory/
│   ├── InventoryApplication.java               # Entry point
│   ├── controller/
│   │   ├── DealerController.java               # CRUD + pagination
│   │   ├── VehicleController.java              # CRUD + dynamic filters
│   │   └── AdminController.java                # Cross-tenant admin aggregate
│   ├── service/
│   │   ├── DealerService.java                  # Tenant-scoped CRUD
│   │   ├── VehicleService.java                 # CRUD + dealer ownership validation
│   │   └── VehicleSpecification.java           # Dynamic JPA Specification
│   ├── repository/
│   │   ├── DealerRepository.java
│   │   └── VehicleRepository.java              # extends JpaSpecificationExecutor
│   ├── domain/
│   │   ├── Dealer.java / Vehicle.java          # JPA entities
│   │   ├── SubscriptionType.java               # BASIC, PREMIUM
│   │   └── VehicleStatus.java                  # AVAILABLE, SOLD
│   ├── dto/                                    # Java records (no Lombok)
│   │   ├── DealerRequest/PatchRequest/Response
│   │   └── VehicleRequest/PatchRequest/Response
│   ├── security/
│   │   ├── SecurityConfig.java                 # SecurityFilterChain
│   │   └── TenantAuthenticationFilter.java     # Sets SecurityContext from headers
│   └── exception/
│       ├── GlobalExceptionHandler.java         # @RestControllerAdvice
│       ├── EntityNotFoundException.java        # → 404
│       └── CrossTenantAccessException.java     # → 403
├── main/resources/
│   └── application.yml                         # PostgreSQL + JPA config
└── test/
    ├── java/com/inventory/
    │   └── InventoryIntegrationTest.java        # 10 ordered integration tests
    └── resources/
        └── application-test.yml                # H2 in-memory config
```

---

## Tech Stack

| Technology | Version | Purpose |
|---|---|---|
| Java | 17 | Language |
| Spring Boot | 3.2.5 | Framework |
| Spring Security | 6.2.4 | Filter chain + role enforcement |
| Spring Data JPA | 3.2.5 | Repository + Specifications |
| Hibernate | 6.4.4 | ORM |
| PostgreSQL | 16 Alpine | Production database |
| H2 | 2.2.224 | Test database (in-memory) |
| Docker Compose | — | PostgreSQL container |
| JUnit 5 | 5.10.2 | Test framework |
| MockMvc | 6.1.6 | Integration test HTTP layer |