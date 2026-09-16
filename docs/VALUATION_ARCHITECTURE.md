# WANAIA — Market Valuation & Deal Score Architecture

## Algorithmic Fair Valuation, Mileage Adjustments, Observed Statistics, and Deal Rating

---

## 1. Overview & Vision

WANAIA's Market Valuation Engine (`VALUATION_V1`) and Deal Score Model (`DEAL_SCORE_V2`) deliver transparent, grounded vehicle valuations.

Unlike simple black-box estimations, WANAIA separates:
1. **Algorithmic Fair Value:** Base factory MSRP depreciated by age curve, mileage $\Delta$, condition, and market context.
2. **Observed Market Statistics:** Sample size $N$, median price, P25, P75 from actual verified marketplace listings.
3. **Data Sufficiency:** Explicitly returns `SUFFICIENT` ($N \ge 5$) or `INSUFFICIENT_DATA` ($N < 5$).
4. **Deal Score & Rating:** Relative delta vs fair valuation (`GREAT_DEAL`, `GOOD_DEAL`, `FAIR_DEAL`, `OVERPRICED`, `INSUFFICIENT_DATA`).

---

## 2. Mathematical Valuation Formula (`VALUATION_V1`)

$$\text{Estimated Fair Value} = \text{MSRP} \times R(\text{age}) + \text{Adj}_{\text{mileage}} + \text{Adj}_{\text{condition}}$$

### 2.1 Base Age Retention Curve $R(\text{age})$
- **Year 0:** 95% retention
- **Year 1:** 82% retention
- **Year 2:** 72% retention
- **Year 3:** 65% retention
- **Year 4:** 58% retention
- **Year 5:** 52% retention
- **Year 6:** 46% retention
- **Year 7:** 40% retention
- **Year 8:** 35% retention
- **Year 9+:** Floor at 25%

### 2.2 Mileage Adjustment $\text{Adj}_{\text{mileage}}$
- **Annual Benchmark:** 15,000 km / year.
- **Expected Mileage:** $\text{Age}_{\text{years}} \times 15,000\text{ km}$.
- **Adjustment Rate:** $\pm 0.50\text{ MAD per km}$ delta vs expected, capped at 20% of depreciated value.

### 2.3 Condition Premium $\text{Adj}_{\text{condition}}$
- `CERTIFIED_PRE_OWNED`: +5% valuation premium.
- `USED` / `NEW`: 0%.

---

## 3. Observed Statistics & Sufficiency Blending

When $N \ge 5$ verified market comparables exist for the same model and generation:
$$\text{Final Fair Value} = (0.60 \times \text{Observed Median}) + (0.40 \times \text{Model Fair Value})$$
- `dataSufficiency`: `SUFFICIENT`
- `confidenceLevel`: `HIGH`

When $N < 5$:
- `Final Fair Value` = `Model Fair Value`
- `dataSufficiency`: `INSUFFICIENT_DATA`
- `confidenceLevel`: `MEDIUM` ($N \in [1,4]$) or `LOW` ($N = 0$)
- Deal Rating is explicitly marked `INSUFFICIENT_DATA` rather than inventing false precision.

---

## 4. Deal Rating Thresholds (`DEAL_SCORE_V2`)

$$\text{Price Delta \%} = \frac{\text{Estimated Fair Value} - \text{Asking Price}}{\text{Estimated Fair Value}} \times 100$$

| Price Delta % | Rating | Score Range | Description |
|---|---|---|---|
| $\ge +10\%$ | `GREAT_DEAL` | 85 – 100 | Significantly below market fair value |
| $+3\%$ to $+10\%$ | `GOOD_DEAL` | 75 – 84 | Below market fair value |
| $-5\%$ to $+3\%$ | `FAIR_DEAL` | 60 – 74 | Within standard fair market price band |
| $< -5\%$ | `OVERPRICED` | 30 – 59 | Significantly above market fair value |
| $N < 5$ | `INSUFFICIENT_DATA` | 70 (Baseline) | Comparable volume below statistical threshold |
