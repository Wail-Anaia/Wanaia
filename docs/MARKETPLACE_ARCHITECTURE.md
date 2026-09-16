# WANAIA — Marketplace & Listing Intelligence Architecture

## Core Marketplace Engine, Listing Lifecycle, and Multi-Category Catalog Separation

---

## 1. Vision & Core Principles

The WANAIA Marketplace is designed as an **intelligence platform for vehicle buyers and sellers**, rather than a plain classifieds board. Key principles include:

1. **Strict Catalog vs. Listing Decoupling:**
   - Canonical definitions (`MobilityCategory` → `Brand` → `Model` → `Generation` → `MobilityProduct` → `PowertrainConfiguration`) represent the immutable factory specifications.
   - `MarketplaceListing` represents the actual marketplace offering (specific year, mileage, condition, asking price, location, seller, photos).
2. **Deterministic Versioned Intelligence:**
   - Valuation (`VALUATION_V1`), Deal Score (`DEAL_SCORE_V2`), Listing Quality (`LISTING_QUALITY_V1`), and Marketplace Ranking (`MARKETPLACE_RANKING_V1`) are deterministic, explainable, and auditable.
3. **Immutable Price History:**
   - Every price modification produces an immutable `ListingPriceHistory` event with reason codes (`INITIAL_LISTING`, `PRICE_REDUCTION`, `PRICE_INCREASE`, `PROMOTIONAL_DISCOUNT`), enabling time-series deal analytics.
4. **First-Class Provenance:**
   - Field-level provenance tracking (`SELLER_DECLARED`, `DEALER_VERIFIED`, `INSPECTION_VERIFIED`, `SYSTEM_CALCULATED`, `CATALOG_GROUNDED`) guarantees transparency.
5. **Private / Public Data Separation:**
   - Private seller personal data (raw phone, email, private address) and sensitive Vehicle Passport records are shielded behind privacy and authorization guards.

---

## 2. Listing Aggregate Architecture

```
com.wanaia.domain.marketplace
 ├── model
 │    ├── MarketplaceListing.java            (Aggregate Root)
 │    ├── Dealer.java                        (Dealer Entity)
 │    ├── DealerMember.java                  (Dealer-User Membership)
 │    ├── ListingPhoto.java                  (Photo Metadata & Order)
 │    ├── ListingPriceHistory.java           (Immutable Price Events)
 │    └── ListingProvenanceRecord.java       (Field-Level Trust & Source)
 ├── engine
 │    ├── ListingQualityCalculatorV1.java    (0-100 Quality Score & Suggestions)
 │    ├── MarketValuationEngineV1.java       (Fair Value & Statistical Valuation)
 │    └── MarketplaceRankingAlgorithmV1.java (Marketplace Search Ranking)
 ├── port.inbound
 │    ├── MarketplaceListingCommandPort.java (Create, Update, Price, Status)
 │    ├── MarketplaceListingQueryPort.java   (Detail, Search, Facets)
 │    └── MarketValuationPort.java           (Valuation & Deal Assessment)
 ├── service
 │    ├── MarketplaceListingService.java
 │    └── MarketValuationService.java
 └── controller
      ├── MarketplaceListingController.java  (/api/v1/marketplace/listings/**)
      ├── MarketplaceSearchController.java   (/api/v1/marketplace/search/**)
      └── MarketValuationController.java     (/api/v1/marketplace/valuation/**)
```

---

## 3. Listing Lifecycle State Machine

```
      ┌───────────┐
      │   DRAFT   │
      └─────┬─────┘
            │  (Validation: price > 0, city specified)
            ▼
      ┌───────────┐         (User / Dealer action)
      │ PUBLISHED │ ──────────────────────────────┐
      └─────┬─────┘                               │
            │                                     │
    ┌───────┼──────────────────┐                  │
    │       │                  │                  │
    ▼       ▼                  ▼                  ▼
┌───────┐ ┌──────┐         ┌─────────┐       ┌─────────┐
│ PAUSED│ │ SOLD │         │ EXPIRED │       │ REMOVED │
└───────┘ └──────┘         └─────────┘       └─────────┘
```

- **DRAFT:** Initial creation state. Quality scores calculated; not visible in public search.
- **PUBLISHED:** Active offering visible across marketplace search. `publishedAt` and `expiresAt` (30-day window) initialized.
- **PAUSED:** Temporarily hidden by seller.
- **SOLD:** Marked as transacted. Retained for historical valuation analytics and market statistics.
- **EXPIRED:** Auto-transitioned when `expiresAt` passes without renewal.
- **REMOVED:** Soft-deleted by seller or moderator.

---

## 4. Marketplace Search & Ranking Model

The search engine executes structured querying over PostgreSQL with trigram title matching and multi-dimensional ranking via [`MARKETPLACE_RANKING_V1`](file:///c:/Users/Wail%20Anaia/Desktop/Wanaia/backend/src/main/java/com/wanaia/domain/marketplace/engine/MarketplaceRankingAlgorithmV1.java):

$$\text{Composite Score} = (0.40 \times \text{Relevance}) + (0.25 \times \text{Deal Score}) + (0.15 \times \text{Quality Score}) + (0.10 \times \text{Freshness}) + (0.10 \times \text{Seller Trust})$$

- **Freshness Factor:** 100 pts ($\le 3$ days), 85 pts ($\le 7$ days), 70 pts ($\le 14$ days), 50 pts ($\le 30$ days), 30 pts ($> 30$ days).
- **Seller Trust Factor:** 100 pts (Certified Partner Dealer), 85 pts (Verified Dealer), 65 pts (Private Seller).
