# WANAIA — Multi-Vehicle Comparison Engine Architecture

## Multi-Category Mobility Comparison & Decision Intelligence

---

## 1. Vision & Core Philosophy

The **WANAIA Multi-Vehicle Comparison Engine** transforms raw spec sheets into actionable, intelligent decision tools. Rather than simply displaying tabular specifications side-by-side, WANAIA evaluates dimensions, identifies metric winners, calculates absolute and percentage advantages, computes pros and cons, and incorporates personalized buyer priorities to generate an **Automated Intelligent Verdict**.

---

## 2. Architectural Structure & Ports

The Comparison engine resides within the `com.wanaia.domain.comparison` package in accordance with hexagonal Ports & Adapters architecture:

```
com.wanaia.domain.comparison
 ├── controller
 │    └── ComparisonController.java          (HTTP Adapter: /api/v1/compare)
 ├── port.inbound
 │    └── ComparisonPort.java                (Port Contract)
 ├── service
 │    └── ComparisonService.java             (Application Service Orchestrator)
 ├── engine
 │    └── ComparisonEngineV1.java            (Deterministic Comparison Domain Engine)
 └── dto
      ├── ComparisonRequest.java             (Product IDs + Optional Profile)
      ├── ProductComparisonResponse.java     (Compared Products + Metric Deltas + Verdict)
      ├── ComparedProductDto.java            (Product Specs + Scores + Pros/Cons)
      └── MetricDeltaDto.java                (Winner ID + Deliberate Advantage Percentages)
```

---

## 3. Comparison Dimensions & Metric Evaluations

The comparison engine performs evaluations across 6 mobility dimensions:

1. **Price & Financial Value:**
   - MSRP and estimated TCO over 3 years.
   - Winner: Lowest cost.
2. **Efficiency & Running Costs:**
   - WLTP consumption (L/100km or kWh/100km) and Electric Range (km).
   - Winner: Lowest consumption / Highest electric range.
3. **Performance & Dynamics:**
   - Combined Power (HP) and 0-100 km/h acceleration (s).
   - Winner: Highest power / Fastest acceleration.
4. **Safety & Security:**
   - Euro NCAP safety rating (stars / percentage).
   - Winner: Highest rating.
5. **Practicality & Usability:**
   - Boot capacity (Liters) and seating capacity.
   - Winner: Largest boot / Most seats.
6. **WANAIA Intelligence Scores:**
   - Global WANAIA Score V1 and Personal Fit Score V2 (when user profile is supplied).

---

## 4. Multi-Category Support

Comparisons support all mobility categories:
- **Cars:** Hatchbacks, Sedans, SUVs, Coupes, Wagons.
- **Motorcycles:** Standard, Sport, Cruiser, Adventure, Touring.
- **Commercial Vans:** Light Commercial Vehicles, Cargo, Passenger.

Category-specific metrics are dynamically evaluated, ensuring sensible comparisons whether comparing 2 electric sedans or comparing a scooter and a commuter motorcycle.

---

## 5. API Contracts

### 5.1 POST `/api/v1/compare`
Executes comprehensive 2-to-4 vehicle comparison with optional buyer mobility profile:
```json
{
  "productIds": [1, 2],
  "marketCode": "MAR",
  "userProfile": {
    "annualMileageKm": 20000,
    "importanceBudget": 0.8,
    "importanceEfficiency": 0.9,
    "importancePerformance": 0.4
  }
}
```

### 5.2 GET `/api/v1/compare`
Direct URL-shareable comparison:
`GET /api/v1/compare?productIds=1,2&market=MAR`

---

## 6. Deterministic Verdict Generation

The verdict is deterministically derived from:
1. **Personal Fit Score Delta:** If a profile is provided, the highest Personal Fit Score dictates the overall recommendation.
2. **Global WANAIA Score Delta:** In anonymous mode, the highest Global WANAIA score is recommended.
3. **Key Win Summary:** Contextual bullet points highlighting specific category wins (e.g. *"+15% lower fuel consumption", "+120L larger boot space"*).
