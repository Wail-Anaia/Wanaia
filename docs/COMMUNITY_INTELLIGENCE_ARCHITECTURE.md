# WANAIA Community & Verified Owner Intelligence Architecture

## 1. Overview & Core Principles

The **Product Review & Owner Insights** bounded context (`com.wanaia.domain.review`) gathers structured driver reviews and aggregates them into deterministic, bias-resistant community intelligence (`OWNER_INSIGHTS_V1`).

### Key Tenets
1. **Verification Status as Evidence, Not Sentiment Bias**:
   - `ReviewVerificationStatus`: `VERIFIED_OWNER`, `COMMUNITY_MEMBER`, `UNVERIFIED`.
   - `ProductReviewService` verifies ownership strictly through `GaragePort.findOwnedVehicleForProduct(...)` (`OWNED`, `LEASED`, or `SOLD` matching `productId`), preserving strict modular-monolith boundaries with zero direct access to `GarageVehicleRepository`.
   - Users without a matching `GarageVehicle` receive `COMMUNITY_MEMBER`. Verification acts as an objective trust signal and does not artificially inflate ratings.
2. **Deterministic Bayesian Consensus (`OWNER_INSIGHTS_V1`)**:
   - Implemented in `OwnerInsightsAggregatorV1`. Filters to `ReviewStatus.PUBLISHED` reviews.
   - Smooths small sample sizes toward a neutral prior:
     $$\text{Consensus} = \frac{(M \times \mu_0) + \sum_{i=1}^N x_i}{M + N}$$
     where $\mu_0 = 7.0$ and $M = 2.0$.
   - Applied across `consensusOverallRating`, `consensusReliability`, `consensusComfort`, `consensusPerformance`, and `consensusConsumptionRating`.
3. **Real-World Consumption Consensus**:
   - Computes `averageReportedConsumption` from positive `reportedConsumptionMetric` entries (L/100km or kWh/100km).
4. **Data Sufficiency & Confidence Level**:
   - `SUFFICIENT` ($N \ge 5$), `PARTIAL` ($1 \le N < 5$), `INSUFFICIENT_DATA` ($N = 0$).
   - Confidence level:
     $$\text{Confidence} = \min(0.98, 0.45 + 0.08N + 0.15 \times \text{VerifiedRatio})$$

---

## 2. Domain Model & Entities (`V11__init_passport_garage_and_reviews_schema.sql`)

```
+-------------------------------------------------------------+
|                        ProductReview                        |
|-------------------------------------------------------------|
| id: BIGINT (PK)                                             |
| productId: BIGINT (FK -> mobility_products)                 |
| userId: BIGINT (FK -> users)                                |
| garageVehicleId: BIGINT (Optional FK -> garage_vehicles)    |
| passportId: BIGINT (Optional FK -> vehicle_passports)       |
| verificationStatus: VERIFIED_OWNER | COMMUNITY_MEMBER |     |
|                     UNVERIFIED                              |
| status: DRAFT | PENDING_MODERATION | PUBLISHED |            |
|         FLAGGED | REMOVED                                   |
| title / headline / reviewText / pros / cons                 |
| overallRating: NUMERIC(3,1) (1.0 - 10.0)                    |
| reliabilityRating / comfortRating / performanceRating       |
| realWorldConsumptionRating / reportedConsumptionMetric      |
| ownershipDurationMonths / mileageDrivenKm / helpfulVotes    |
| isRecommended: BOOLEAN                                      |
+-------------------------------------------------------------+
```
