# TaxEase Deterministic Tax Rule Engine Architecture

## 1. Executive Summary & Design Principles

The **TaxEase Tax Rule Engine** is a deterministic, high-precision calculation subsystem designed to compute direct personal income taxes in strict compliance with the **Income Tax Act, 1961** and union budget finance bills (including **Budget 2024 updates**).

### Core Architectural Guarantees:
1. **Zero Hardcoded Rates & Limits**: Tax slabs, slab boundary percentages, Section 87A rebate thresholds, maximum standard deduction amounts, surcharge brackets, and Chapter VI-A deduction ceilings are **never hardcoded in Java source code**.
2. **Hierarchical Dynamic Configuration**: All execution parameters resolve dynamically through the database configuration chain:
   $$\text{Financial Year} \longrightarrow \text{Tax Regime} \longrightarrow \text{Tax Slabs} \longrightarrow \text{Deduction Rules} \longrightarrow \text{Tax Rules} \longrightarrow \text{Calculation Engine}$$
3. **Future-Proof Extensibility**: Future financial years (e.g. FY 2025-26, FY 2026-27, FY 2027-28) or mid-year statutory revisions can be applied at runtime via **Admin REST APIs** or database migrations with **zero downtime and zero code changes**.
4. **Deterministic Precision**: All monetary arithmetic is executed using `java.math.BigDecimal` with explicit scale control and legal rounding compliance under **Section 288A** (Taxable income rounded to nearest ₹10) and **Section 288B** (Total tax payable rounded to nearest ₹10).
5. **AI Isolation Guarantee**: The deterministic Java calculation engine **alone** computes the verified numbers. The AI explanation layer is strictly downstream and only explains computed results.

---

## 2. Configuration Hierarchy & Domain Model

```mermaid
classDiagram
    direction TB
    class FinancialYear {
        +Long id
        +String yearCode
        +String assessmentYear
        +LocalDate startDate
        +LocalDate endDate
        +boolean isCurrent
        +boolean isFilingActive
    }

    class TaxRegime {
        +Long id
        +RegimeType regimeCode
        +String name
        +String description
        +boolean isActive
    }

    class TaxSlab {
        +Long id
        +AgeCategory ageCategory
        +BigDecimal fromAmount
        +BigDecimal toAmount
        +BigDecimal ratePercentage
        +int displayOrder
        +boolean isActive
    }

    class DeductionRule {
        +Long id
        +String sectionCode
        +BigDecimal maxLimit
        +boolean isAllowedInRegime
        +String description
        +int displayOrder
        +boolean isActive
    }

    class TaxRule {
        +Long id
        +String ruleKey
        +BigDecimal ruleValue
        +String description
        +boolean isActive
    }

    FinancialYear "1" --> "*" TaxSlab : configures
    FinancialYear "1" --> "*" DeductionRule : configures
    FinancialYear "1" --> "*" TaxRule : configures
    TaxRegime "1" --> "*" TaxSlab : categorizes
    TaxRegime "1" --> "*" DeductionRule : governs
```

---

## 3. Official Indian Tax Rules Grounding

### 3.1 New Tax Regime (Section 115BAC - FY 2024-25 & FY 2025-26)
* **Standard Deduction on Salary**: **₹75,000** (increased from ₹50,000 in Budget 2024).
* **Tax Slabs**:
  - ₹0 to ₹3,00,000: **Nil (0%)**
  - ₹3,00,001 to ₹7,00,000: **5%**
  - ₹7,00,001 to ₹10,00,000: **10%**
  - ₹10,00,001 to ₹12,00,000: **15%**
  - ₹12,00,001 to ₹15,00,000: **20%**
  - Above ₹15,00,000: **30%**
* **Section 87A Rebate**: Full tax rebate up to **₹25,000** for net taxable income $\le$ **₹7,00,000** (making gross income up to **₹7,75,000 completely tax-free** for salaried individuals).
* **Section 87A Marginal Relief**: If taxable income slightly exceeds ₹7,00,000, total tax payable cannot exceed $(Income - 7,00,000)$.
* **Deductions Allowed**: Standard Deduction (₹75k), Employer NPS contribution under Section 80CCD(2). (80C, 80D, 24(b) are disallowed).

---

### 3.2 Old Tax Regime (With Deductions & Exemptions)
* **Standard Deduction on Salary**: **₹50,000**.
* **Tax Slabs (General Individual < 60 years)**:
  - ₹0 to ₹2,50,000: **Nil (0%)**
  - ₹2,50,001 to ₹5,00,000: **5%**
  - ₹5,00,001 to ₹10,00,000: **20%**
  - Above ₹10,00,000: **30%**
* **Senior Citizen Slabs (Age 60 to 80)**: ₹0 to ₹3,00,000 (0%), ₹3,00,001 to ₹5,00,000 (5%), ₹5L-10L (20%), >10L (30%).
* **Super Senior Citizen Slabs (Age > 80)**: ₹0 to ₹5,00,000 (0%), ₹5,00,001 to ₹10,00,000 (20%), >10L (30%).
* **Section 87A Rebate**: Up to **₹12,500** for net taxable income $\le$ **₹5,00,000**.
* **Chapter VI-A Deductions**: Section 80C (₹1.5L), Section 80CCD(1B) (₹50k), Section 80D (₹25k/₹50k), Section 24(b) (₹2L), Section 80E (uncapped), Section 80G, Section 80TTA (₹10k) / 80TTB (₹50k).
* **Section 10(13A) HRA Exemption**: Deterministic minimum of $(HRA_{actual}, Rent - 10\% Basic, 50\%/40\% Basic)$.

---

### 3.3 Surcharge & Cess Matrix
* **Surcharges**:
  - ₹50,00,001 to ₹1,00,00,000: **10%**
  - ₹1,00,00,001 to ₹2,00,00,000: **15%**
  - ₹2,00,00,001 to ₹5,00,00,000: **25%**
  - Above ₹5,00,00,000: **37%** (Old Regime) / **25%** (New Regime capped).
  - **Marginal Relief on Surcharge**: Automatically calculated to avoid tax exceeding income growth above thresholds.
* **Health & Education Cess**: **4.00%** mandatory levy on $(Tax + Surcharge - Rebate)$.

---

## 4. REST API Reference

### 4.1 Admin Management APIs (`/api/v1/admin/tax-config`)
| Method | Endpoint | Description | Auth Role |
|---|---|---|---|
| `POST` | `/financial-years` | Create a new financial year | `ROLE_ADMIN` |
| `PUT` | `/financial-years/{id}` | Update financial year metadata | `ROLE_ADMIN` |
| `POST` | `/slabs` | Insert a new tax slab for FY/Regime | `ROLE_ADMIN` |
| `PUT` | `/slabs/{id}` | Modify slab rates or boundaries | `ROLE_ADMIN` |
| `DELETE` | `/slabs/{id}` | Delete a tax slab | `ROLE_ADMIN` |
| `POST` | `/rules` | Add dynamic tax rule (e.g. standard deduction, 87A limit) | `ROLE_ADMIN` |
| `PUT` | `/rules/{id}` | Update tax rule value | `ROLE_ADMIN` |
| `DELETE` | `/rules/{id}` | Delete tax rule | `ROLE_ADMIN` |
| `POST` | `/deduction-rules` | Add statutory deduction cap for FY/Regime | `ROLE_ADMIN` |
| `PUT` | `/deduction-rules/{id}` | Update deduction rule limit or regime allowance | `ROLE_ADMIN` |
| `DELETE` | `/deduction-rules/{id}` | Delete deduction rule | `ROLE_ADMIN` |

### 4.2 Public / User Read APIs (`/api/v1/tax-config`)
| Method | Endpoint | Description | Auth Role |
|---|---|---|---|
| `GET` | `/financial-years` | List all active filing financial years | Public / Authenticated |
| `GET` | `/regimes` | List active tax regimes | Public / Authenticated |
| `GET` | `/slabs?financialYear=2024-25&regimeType=NEW_REGIME` | Get configured tax slabs | Public / Authenticated |
| `GET` | `/rules?financialYear=2024-25&regimeType=NEW_REGIME` | Get configured tax rules | Public / Authenticated |
| `GET` | `/deduction-rules?financialYear=2024-25&regimeType=OLD_REGIME` | Get statutory deduction caps | Public / Authenticated |

---

## 5. Verification & Unit Testing Summary

The unit test suite in [`TaxRuleEngineTest.java`](file:///c:/Users/darsh/OneDrive/Desktop/TaxEase/src/test/java/com/taxease/TaxRuleEngineTest.java) validates:
1. **New Regime Slabs & 87A Rebate**: Salaried employee with ₹7,75,000 gross salary pays **₹0.00** tax after ₹75,000 standard deduction and ₹20,000 Section 87A rebate.
2. **New Regime ₹12.75L Bracket**: Gross salary ₹12,75,000 pays exact **₹83,200.00** tax (₹80,000 slab tax + ₹3,200 cess).
3. **Old Regime with Full Deductions**: Salaried employee with 80C (capped at ₹1.5L), 80D (₹25k), and Section 24(b) (₹1.75L) pays exact **₹44,200.00** tax.
4. **Senior Citizen Old Regime Threshold**: Slabs start taxing only above ₹3,00,000.
5. **Section 10(13A) HRA Exemption**: Formula correctly computes minimum of $(HRA_{actual}, Rent - 10\% Basic, 50\% Basic)$.
6. **Future Financial Year Extensibility**: Simulated future FY 2026-27 with ₹1,00,000 standard deduction and custom slabs calculates accurately without modifying Java source code.
