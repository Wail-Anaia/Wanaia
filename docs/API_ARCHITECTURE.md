# WANAIA — API Architecture & Contract

## RESTful API v1 Specification & Integration Standards

---

## 1. Core API Principles

1. **Single Source of Truth:** One unified Spring Boot REST API for both Angular Web and Native Android clients.
2. **Strict Epistemic DTO Isolation:** JPA entities are **never** returned directly. MapStruct mappers transform entities into strictly typed Request and Response DTOs.
3. **OpenAPI as the Contract:** The API contract is generated and validated via OpenAPI 3.0 (`springdoc-openapi`).
4. **Predictable Envelopes & Error Handling:** Standardized response wrapper and RFC 7807 compliant error format.

---

## 2. API Response & Error Envelopes

### 2.1 Standard Success Envelope

```json
{
  "success": true,
  "data": { ... },
  "meta": {
    "page": 0,
    "size": 20,
    "totalElements": 1420,
    "totalPages": 71,
    "isLast": false
  },
  "timestamp": "2026-08-17T12:00:00Z"
}
```

### 2.2 Standard Error Envelope

```json
{
  "success": false,
  "error": {
    "code": "VEHICLE_NOT_FOUND",
    "message": "The requested vehicle variant does not exist in market MAR.",
    "status": 404,
    "timestamp": "2026-08-17T12:00:00Z",
    "path": "/api/v1/vehicles/1209",
    "validationErrors": [
      {
        "field": "marketCode",
        "rejectedValue": "XYZ",
        "message": "Must be a valid ISO-3166-1 alpha-3 code."
      }
    ]
  }
}
```

---

## 3. Comprehensive REST Endpoint Catalog

### 3.1 Authentication & Security (`/api/v1/auth`)
| Method | Path | Description | Access |
|---|---|---|---|
| `POST` | `/api/v1/auth/register` | User registration (Email/Phone) | Public |
| `POST` | `/api/v1/auth/login` | Login returning JWT access + refresh token | Public |
| `POST` | `/api/v1/auth/refresh` | Refresh expired access token | Public (Cookie/Body) |
| `POST` | `/api/v1/auth/logout` | Revoke active refresh token | Authenticated |
| `POST` | `/api/v1/auth/forgot-password`| Request password reset OTP/Email | Public |
| `POST` | `/api/v1/auth/reset-password` | Complete password reset | Public |

### 3.2 Mobility Knowledge & Catalog (`/api/v1/mobility`)
| Method | Path | Description | Access |
|---|---|---|---|
| `GET` | `/api/v1/mobility/categories` | List active mobility categories (Car, Moto, Van) | Public |
| `GET` | `/api/v1/mobility/brands` | List brands with category & market filters | Public |
| `GET` | `/api/v1/mobility/brands/{slug}` | Brand details, logo, country of origin | Public |
| `GET` | `/api/v1/mobility/models/{brandSlug}/{modelSlug}` | Model info, generations, active years | Public |
| `GET` | `/api/v1/mobility/products/{id}` | Complete Mobility Product master page data | Public |
| `GET` | `/api/v1/mobility/products/{id}/provenance` | Attribute-level data provenance & trust breakdown | Public |
| `GET` | `/api/v1/mobility/products/{id}/alternatives` | Direct competitors and segment alternatives | Public |

### 3.3 Decision Engine & Scores (`/api/v1/decisions`)
| Method | Path | Description | Access |
|---|---|---|---|
| `GET` | `/api/v1/decisions/global-score/{productId}` | Calculate/retrieve versioned Global WANAIA Score | Public |
| `POST` | `/api/v1/decisions/fit-score/{productId}` | Calculate Personal Fit Score against supplied profile | Public / Auth |
| `POST` | `/api/v1/decisions/tco` | Calculate customized multi-year TCO calculation | Public / Auth |
| `GET` | `/api/v1/decisions/deal-score/{listingId}` | Calculate Deal Score for a specific listing | Public |

### 3.4 Mobility Profile (`/api/v1/profiles`)
| Method | Path | Description | Access |
|---|---|---|---|
| `GET` | `/api/v1/profiles/me` | Fetch authenticated user's Mobility Profile (`404` if not yet created) | Authenticated User (`401` if anonymous) |
| `PUT` | `/api/v1/profiles/me` | Create or update authenticated user's Mobility Profile | Authenticated User (`401` if anonymous) |

### 3.5 Search & Discovery (`/api/v1/search`)
| Method | Path | Description | Access |
|---|---|---|---|
| `POST` | `/api/v1/search/query` | Structured faceted search for catalog & listings | Public |
| `POST` | `/api/v1/search/natural-language`| Translate natural language prompt to criteria & search | Public |
| `GET` | `/api/v1/search/suggestions` | Typeahead autocomplete for brands, models, queries | Public |
| `GET` | `/api/v1/search/facets` | Dynamic facet counts based on current filters | Public |

### 3.6 Marketplace & Listing Intelligence (`/api/v1/marketplace`)
| Method | Path | Description | Access |
|---|---|---|---|
| `GET` | `/api/v1/marketplace/search` | Search published listings with dynamic filters, sorting (`MARKETPLACE_RANKING_V1`), and pagination | Public |
| `GET` | `/api/v1/marketplace/search/facets` | Dynamic facet distributions (categories, brands, conditions, seller types, cities, price ranges) | Public |
| `GET` | `/api/v1/marketplace/listings/{id}` | Complete listing detail by ID (canonical specs, photo gallery, price history, provenance, valuation report) | Public |
| `GET` | `/api/v1/marketplace/listings/slug/{slug}` | Complete listing detail by slug | Public |
| `POST` | `/api/v1/marketplace/valuation` | On-demand fair market valuation (`VALUATION_V1`), depreciation curves, mileage adjustment, and Deal Score (`DEAL_SCORE_V2`) | Public |
| `POST` | `/api/v1/marketplace/listings` | Create a new vehicle listing in `DRAFT` status | Authenticated Seller |
| `PUT` | `/api/v1/marketplace/listings/{id}` | Update listing details and specifications | Seller / Admin |
| `PATCH` | `/api/v1/marketplace/listings/{id}/price` | Update asking price with immutable price history recording | Seller / Admin |
| `PATCH` | `/api/v1/marketplace/listings/{id}/status` | Transition listing lifecycle (`PUBLISHED`, `PAUSED`, `SOLD`, etc.) | Seller / Admin |
| `DELETE`| `/api/v1/marketplace/listings/{id}` | Soft delete listing | Seller / Admin |
| `GET` | `/api/v1/marketplace/listings/my` | Retrieve authenticated user's listing inventory | Authenticated Seller |
| `GET` | `/api/v1/marketplace/listings/dealer/{dealerId}` | Retrieve all listings published by a specific verified dealer | Public |

### 3.8 Vehicle Passport & Digital Ledger (`/api/v1/passports`)
| Method | Path | Description | Access |
|---|---|---|---|
| `GET` | `/api/v1/passports/{publicId}` | Public passport summary (masked VIN, trust tier, verified event count) | Public |
| `GET` | `/api/v1/passports/{publicId}/history` | Privacy-enforced event/document history (`PUBLIC_ONLY` by default; scoped `CONSENT_REQUIRED` via `X-Consent-Token` header / `consentToken` param; `OWNER_FULL` for active owner; `SYSTEM_ONLY` never exposed; invalid token -> `403`) | Public / Consent Token / Active Owner |
| `GET` | `/api/v1/passports/{publicId}/trust` | Deterministic `PASSPORT_TRUST_V1` report (coverage, continuity, verification ratio) | Public |
| `POST` | `/api/v1/passports/{publicId}/events` | Append new lifecycle event (active owners limited to `OWNER_DECLARED` -> `UNVERIFIED`; dealers to `DEALER_SERVICE`; admins authoritative) | Active Owner / Dealer / Admin (`401`/`403`) |
| `POST` | `/api/v1/passports/{publicId}/consent` | Grant time-bound, scoped access consent token for private history | Active Vehicle Owner (`401`/`403`) |
| `DELETE`| `/api/v1/passports/{publicId}/consent/{consentToken}` | Revoke active consent token | Consent Grantor (`401`/`403`) |

### 3.9 My Garage & Lifecycle Tracking (`/api/v1/garage`)
| Method | Path | Description | Access |
|---|---|---|---|
| `GET` | `/api/v1/garage/vehicles` | List authenticated user's vehicles in garage | Authenticated User (`401` if anonymous) |
| `POST` | `/api/v1/garage/vehicles` | Add vehicle to garage (with optional catalog & passport linkage) | Authenticated User (`401` if anonymous) |
| `GET` | `/api/v1/garage/vehicles/{id}` | Get vehicle details | Vehicle Owner (`403` for other users) |
| `PUT` | `/api/v1/garage/vehicles/{id}` | Update vehicle info (mileage, nickname, status) | Vehicle Owner (`403` for other users) |
| `DELETE`| `/api/v1/garage/vehicles/{id}` | Remove vehicle from garage | Vehicle Owner (`403` for other users) |
| `GET` | `/api/v1/garage/vehicles/{id}/expenses` | List vehicle expense items (`FUEL`, `CHARGING`, `MAINTENANCE`, `INSURANCE`, `TAX`, etc.) | Vehicle Owner (`403` for other users) |
| `POST` | `/api/v1/garage/vehicles/{id}/expenses` | Log new expense item | Vehicle Owner (`403` for other users) |
| `GET` | `/api/v1/garage/vehicles/{id}/tco-analysis` | Deterministic `TCO_ACTUAL_V1` analysis comparing actual expenses against `DecisionEnginePort` (`TCO_V1`) | Vehicle Owner (`403` for other users) |

### 3.10 Community & Verified Owner Reviews (`/api/v1/reviews`)
| Method | Path | Description | Access |
|---|---|---|---|
| `GET` | `/api/v1/reviews/product/{productId}` | List published product reviews with verification status badges | Public |
| `GET` | `/api/v1/reviews/product/{productId}/insights` | Deterministic `OWNER_INSIGHTS_V1` Bayesian consensus report | Public |
| `POST` | `/api/v1/reviews` | Submit product review (verified against `GaragePort`) | Authenticated User (`401` if anonymous) |
| `DELETE`| `/api/v1/reviews/{id}` | Soft-remove review (`REMOVED`) | Review Author or Admin (`401`/`403`) |

### 3.11 WANAIA AI Advisor (`/api/v1/ai`)
| Method | Path | Description | Access |
|---|---|---|---|
| `POST` | `/api/v1/ai/chat` | Send message to AI Advisor with profile grounding | Public / User |
| `GET` | `/api/v1/ai/sessions/{sessionId}` | Retrieve conversational history | Public / User |
| `POST` | `/api/v1/ai/explain-comparison` | Generate structured comparison narrative | Public |

---

## 4. Client Integration Rules

1. **Angular Client:**
   - Interceptors automatically attach `Authorization: Bearer <token>` and `Accept-Language: {ar|fr|en}`.
   - Handles `401 Unauthorized` by triggering silent refresh via `/api/v1/auth/refresh`.
2. **Android Client:**
   - Retrofit client with OkHttp authenticator handling JWT refresh via encrypted tokens.
   - Network response models generated from OpenAPI schemas to ensure 100% alignment.

---

*This API contract ensures strict type-safety, maintainability, and clean integration between the backend core and all web and mobile clients.*
