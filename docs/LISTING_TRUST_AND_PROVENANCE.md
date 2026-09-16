# WANAIA — Listing Trust & Provenance Architecture

## Field-Level Provenance, Trust Badges, and Verification Standards

---

## 1. Principles of Listing Trust

Every marketplace listing in WANAIA maintains transparent, audit-ready data provenance. AI models and unverified claims are **never** treated as authoritative ground truth.

---

## 2. Field-Level Provenance Taxonomy

| Source Enum | Description | Trust Weight | Example Use |
|---|---|---|---|
| `CATALOG_GROUNDED` | Linked directly to official manufacturer/homologation catalog | 100% | Horsepower, dimensions, fuel economy, safety rating |
| `INSPECTION_VERIFIED` | Verified through third-party or physical inspection report | 98% | Mechanical condition, paint thickness, frame integrity |
| `DEALER_VERIFIED` | Declared and guaranteed by verified partner dealership | 95% | Mileage, service history, pre-delivery inspection |
| `SELLER_DECLARED` | Sourced directly from private seller declaration | 75% | Odometer reading, description, optional equipment |
| `SYSTEM_CALCULATED` | Computed deterministically by versioned WANAIA algorithms | 100% | Fair Market Valuation, Deal Score, Quality Score |

---

## 3. Privacy & Vehicle Passport Protection

1. **Masked Identifiers:** VINs are stored hashed (`vin_hash`) for duplicate/fraud detection and masked (`vin_masked`, e.g. `JTMBF***1234`) on all public views.
2. **Passport Access Controls:** Vehicle Passport service records and private ownership documents are protected by consent protocols and never exposed on public marketplace listings.
3. **Seller Data Privacy:** Direct seller contact numbers are protected behind in-app communication and tiered response metrics to prevent scraping and harassment.
