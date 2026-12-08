# WANAIA Vehicle Passport Architecture

## 1. Overview & Core Principles

The **WANAIA Vehicle Passport** is an authoritative, append-oriented digital ledger for individual physical vehicles. It is maintained and verified within WANAIA's infrastructure (PostgreSQL) — **not** a blockchain, cryptocurrency, or public decentralised ledger.

### Key Tenets
1. **Separation of Physical Identity & Ownership**:
   - `VehiclePassport` represents the physical vehicle (`public_id`, `vin_hash`, `vin_masked`, `product_id`, `market_id`, `model_year`, `first_registration_date`, `first_registration_country`, `current_mileage_km`).
   - Ownership is tracked independently in the `garage` bounded context via `GarageVehicle` (`OWNED`, `LEASED`, `SOLD`, `ARCHIVED`) and queried cross-module strictly through `GaragePort`.
2. **Immutable Append-Only Audit Trail**:
   - History events (`PassportEvent`) cannot be edited or deleted in-place through public or user APIs.
   - Mileage discrepancies trigger `isAnomaly = true` and `hasMileageRollbackAnomaly = true` without erasing prior records.
3. **Four-Tier Visibility Model (Enforced in Domain Service Layer)**:
   - `PUBLIC`: Visible to everyone (non-identifying summary and public events such as registration or public mileage/service checkpoints).
   - `CONSENT_REQUIRED`: Visible only to the active owner or when a valid, unexpired, unrevoked `PassportAccessConsent` token authorizes the requested scope.
   - `OWNER_ONLY`: Visible **only** to authorized active owners (`isActiveOwnerOfPassport`). Buyer consent tokens — including `FULL_HISTORY` — **never** expose `OWNER_ONLY` events or documents.
   - `SYSTEM_ONLY`: Never exposed through public or buyer-consent history APIs.
4. **Role- & Ownership-Based Event Provenance Authorization**:
   - **Non-owners**: Rejected (`403 Forbidden`) when attempting to add events or grant/revoke consent.
   - **Ordinary active owners (`ROLE_USER`)**: May only append `EventSourceType.OWNER_DECLARED` events (always stored as `EventVerificationStatus.UNVERIFIED`). Cannot create `VERIFIED` events, `REGISTRATION`/`ANOMALY_RECORD` events, `SYSTEM_ONLY` events, or impersonate dealers, inspection centers, or government registries (`403 Forbidden`).
   - **Dealers (`ROLE_DEALER`, `ROLE_DEALER_ADMIN`)**: May record `DEALER_SERVICE` (`VERIFIED`) events, but cannot impersonate `GOVERNMENT_REGISTRY`, `INSPECTION_CENTER`, or `SYSTEM_DETECTED`.
   - **Administrators (`ROLE_ADMIN`, `ROLE_SUPER_ADMIN`)**: May record authoritative events across sources (`GOVERNMENT_REGISTRY`, `INSPECTION_CENTER`, `DEALER_SERVICE`, `SYSTEM_DETECTED`).

---

## 2. Domain Model & Entities (`V11__init_passport_garage_and_reviews_schema.sql`)

```
+-------------------------------------------------------------+
|                       VehiclePassport                       |
|-------------------------------------------------------------|
| id: BIGINT (PK)                                             |
| publicId: UUID (Unique external identifier)                 |
| vinHash: VARCHAR(64) (SHA-256 hash of normalized VIN)       |
| vinMasked: VARCHAR(50) (e.g. "JTDKN3DU*P0****28")           |
| productId / marketId: BIGINT                                |
| modelYear / firstRegistrationDate / firstRegistrationCountry|
| currentMileageKm / lastMileageRecordedAt                    |
| passportTrustScore / trustConfidenceLevel                   |
| trustTier: UNVERIFIED | BRONZE | SILVER | GOLD | PLATINUM   |
| hasMileageRollbackAnomaly: BOOLEAN                          |
+-------------------------------------------------------------+
           | 1                                 | 1
           | *                                 | *
+-----------------------+           +-----------------------+
|     PassportEvent     |           | PassportAccessConsent |
|-----------------------|           |-----------------------|
| eventType             |           | consentToken (64 hex) |
| eventDate / mileageKm |           | scope                 |
| sourceType            |           | grantorUserId         |
| verificationStatus    |           | granteeUserId / Email |
| visibility            |           | status: ACTIVE |      |
| isAnomaly / details   |           |   EXPIRED | REVOKED   |
+-----------------------+           | grantedAt / expiresAt |
           | 1                      +-----------------------+
           | *
+-----------------------+
|   PassportDocument    |
|-----------------------|
| documentType          |
| privacyLevel          |
| fileReference / hash  |
+-----------------------+
```

---

## 3. Scoped & Time-Bound Consent Protocol

Access to `CONSENT_REQUIRED` history uses cryptographic consent tokens managed through `VehiclePassportController`:
1. **Grant**: Only an authenticated active owner (`OWNED` or `LEASED` in `GaragePort`) may call `POST /api/v1/passports/{publicId}/consent` with `GrantConsentRequest` (`scope`: `FULL_HISTORY`, `MAINTENANCE_ONLY`, `TECHNICAL_INSPECTION_ONLY`; `validForDays`; optional `granteeEmail`, `purpose`). Unauthorized attempts return `403 Forbidden` (or `401 Unauthorized` when unauthenticated).
2. **Access**: Callers pass the token via header `X-Consent-Token` (or query param `consentToken`) on `GET /api/v1/passports/{publicId}/history`.
3. **Strict Validation**: Unknown, wrong-passport, grantee-mismatched, expired, or revoked tokens are **never** silently downgraded to public access when provided; they fail deterministically with `403 Forbidden`.
4. **Revocation**: Only the grantor may call `DELETE /api/v1/passports/{publicId}/consent/{consentToken}`.

---

## 4. Deterministic Trust Algorithm (`PASSPORT_TRUST_V1`)

Implemented in `PassportTrustCalculatorV1` (max 100 points):
- **Event Coverage (max 30 pts)**: `REGISTRATION` (+10), `SERVICE` (+3 each, max 15), `INSPECTION` (+2.5 each, max 5).
- **Mileage Continuity (max 30 pts)**: +30 pts for clean chronological progression (10 pts if history empty); drops to 5 pts and caps overall `trustScore` at **50.00** if any chronological mileage rollback is detected.
- **Verification Ratio (max 25 pts)**: `((verifiedEvents / totalEvents) * 25.0)`.
- **Document Backing (max 15 pts)**: `min(15.0, verifiedDocuments * 5.0)`.
- **Confidence Level**: `min(0.98, 0.40 + 0.10 * eventCount + 0.05 * docCount)` (or `0.95` when an anomaly is detected).
- **Tier Assignment**:
  - `>= 90` (no anomaly) -> `PLATINUM`
  - `>= 75` (no anomaly) -> `GOLD`
  - `>= 55` (no anomaly) -> `SILVER`
  - `>= 30` -> `BRONZE`
  - `< 30` -> `UNVERIFIED`
