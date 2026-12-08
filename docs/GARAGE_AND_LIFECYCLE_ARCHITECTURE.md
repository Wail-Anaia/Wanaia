# WANAIA My Garage, Lifecycle Tracking & Actual TCO Architecture

## 1. Overview & Core Principles

The **My Garage** bounded context (`com.wanaia.domain.garage`) manages a user's operational relationship with mobility vehicles, itemized expense logs, and actual-vs-theoretical TCO deviation analysis.

### Key Tenets
1. **Separation of Physical Vehicle Identity & Garage Ownership**:
   - `VehiclePassport` is the immutable digital identity of a physical vehicle.
   - `GarageVehicle` is a user's ownership relationship (`OWNED`, `LEASED`, `SOLD`, `ARCHIVED`).
   - All `GarageController` operations enforce strict authenticated user ownership (`vehicle.getUserId().equals(userId)`), returning `401 Unauthorized` for anonymous calls and `403 Forbidden` for cross-user access attempts.
   - Cross-module ownership verification for `passport` and `review` is exposed exclusively via `GaragePort` (`isActiveOwnerOfPassport`, `findOwnedVehicleForProduct`), never via direct repository access.
2. **Itemized Multi-Powertrain Expense Logging (`VehicleExpense`)**:
   - Expense types: `FUEL`, `CHARGING`, `MAINTENANCE`, `REPAIR`, `INSURANCE`, `TAX`, `TYRES`, `PARKING_TOLL`, `OTHER`.
   - Sources: `USER_ENTERED`, `RECEIPT_ATTACHED`, `VERIFIED_PARTNER`, `SYSTEM_CALCULATED`.
   - Tracks `amount`, `currencyCode`, `expenseDate`, `odometerKm`, `energyQuantity` (liters or kWh), `unitPrice`, `serviceProvider`, `notes`, and optional `receiptDocumentId`.
3. **Theoretical vs. Actual TCO Integrity (`TCO_ACTUAL_V1` + `TCO_V1`)**:
   - `GarageService` integrates with `DecisionEnginePort.calculateTco(productId, "MAR")` to fetch the deterministic `TCO_V1` theoretical baseline (`TcoOutput` with `snapshotHash`, horizon breakdown, and version).
   - No hardcoded fallback values are ever substituted if theoretical data is unavailable: if `TcoOutput` cannot be computed, `theoreticalMonthlyTco`, `theoreticalCostPerKm`, and `deviationPct` are explicitly `null` with `deviationEvaluation = "THEORETICAL_TCO_UNAVAILABLE"`.
   - `ActualTcoReportDto` keeps `ACTUAL_TCO`, `THEORETICAL_TCO`, and `TCO_DEVIATION` explicitly distinct.

---

## 2. Domain Model & Entities (`V11__init_passport_garage_and_reviews_schema.sql`)

```
+-------------------------------------------------------------+
|                        GarageVehicle                        |
|-------------------------------------------------------------|
| id: BIGINT (PK)                                             |
| uuid: UUID (Unique)                                         |
| userId: BIGINT (Owner FK -> users)                          |
| productId: BIGINT (Catalog FK -> mobility_products)         |
| passportId: BIGINT (Optional FK -> vehicle_passports)       |
| customNickname / licensePlateMasked / registrationYear      |
| purchaseDate / purchasePrice / purchaseMileageKm            |
| currentMileageKm                                            |
| ownershipStatus: OWNED | LEASED | SOLD | ARCHIVED           |
| isPrimaryVehicle: BOOLEAN                                   |
+-------------------------------------------------------------+
           | 1
           | *
+-------------------------------------------------------------+
|                        VehicleExpense                       |
|-------------------------------------------------------------|
| id: BIGINT (PK)                                             |
| garageVehicleId: BIGINT (FK -> garage_vehicles)             |
| expenseType: FUEL | CHARGING | MAINTENANCE | REPAIR |       |
|              INSURANCE | TAX | TYRES | PARKING_TOLL | OTHER |
| expenseSource: USER_ENTERED | RECEIPT_ATTACHED |            |
|                VERIFIED_PARTNER | SYSTEM_CALCULATED         |
| expenseDate / amount / currencyCode / odometerKm            |
| energyQuantity / unitPrice / serviceProvider / notes        |
| receiptDocumentId (Optional FK -> passport_documents)       |
+-------------------------------------------------------------+
```

---

## 3. Actual TCO Engine (`TCO_ACTUAL_V1`) & Assumptions

Implemented in `ActualTcoDeviationEngineV1`:
- **ACTUAL_TCO**:
  - `totalActualExpenses`: Sum of positive logged expenses.
  - `ownershipMonths`: `max(1, daysBetween(startDate, today) / 30)` where `startDate` resolves from `purchaseDate`, else earliest expense date, else 1 month prior.
  - `actualMonthlyAverage`: `totalActualExpenses / ownershipMonths`.
  - `actualCostPerKm`: `totalActualExpenses / max(1, currentMileageKm - purchaseMileageKm)`.
- **Data Coverage Quality**:
  - `COMPLETE`: Has energy (`FUEL`/`CHARGING`), maintenance (`MAINTENANCE`/`REPAIR`), fixed (`INSURANCE`/`TAX`), and `>= 4` expenses.
  - `PARTIAL`: `>= 2` categories and `>= 2` expenses.
  - `INSUFFICIENT`: Otherwise (returns `deviationEvaluation = "INSUFFICIENT_DATA"`).
- **THEORETICAL_TCO & TCO_DEVIATION**:
  - Horizon selection from `TcoOutput` (`TCO_V1`): 1-year (`months <= 12`), 3-year (`months <= 36`), or 5-year (`months > 36`).
  - Note: `TCO_V1` theoretical monthly TCO includes estimated depreciation and financing opportunity cost in addition to operating costs, whereas `ACTUAL_TCO` sums logged operational expenses; assumptions are recorded transparently in `assumptions.THEORETICAL_TCO` and `assumptions.ACTUAL_TCO`.
  - Deviation evaluation:
    - `< -10%` -> `BELOW_EXPECTED`
    - `-10% to +15%` -> `AS_EXPECTED`
    - `> +15%` -> `HIGHER_THAN_EXPECTED`
    - Insufficient actual data -> `INSUFFICIENT_DATA`
    - Missing theoretical TCO -> `THEORETICAL_TCO_UNAVAILABLE`
