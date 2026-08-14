# TaxEase - Database Architecture & Entity Relationship Specification

> **Project**: TaxEase  
> **Database Engine**: MySQL 8.0  
> **ORM Layer**: Spring Data JPA / Hibernate 6.x  
> **Normalization Standard**: 3rd Normal Form (3NF)  

---

## 1. Executive Summary

The **TaxEase** database layer is designed for high relational integrity, auditability, precision in financial computations (`DECIMAL(14,2)`), and strict separation of concerns. It manages user accounts, tax profiles, itemized income/deduction streams, statutory tax rules/slabs, persisted calculation results, document vault records, notifications, AI interaction logs, and security audit trails.

---

## 2. Comprehensive Entity-Relationship Diagram (ERD)

```mermaid
erDiagram
    USERS ||--o| USER_PROFILES : has
    USERS ||--o{ USER_ROLES : assigned
    ROLES ||--o{ USER_ROLES : categorizes
    
    USERS ||--o{ INCOMES : earns
    FINANCIAL_YEARS ||--o{ INCOMES : periods
    INCOME_CATEGORIES ||--o{ INCOMES : classifies
    
    USERS ||--o{ DEDUCTIONS : claims
    FINANCIAL_YEARS ||--o{ DEDUCTIONS : periods
    DEDUCTION_CATEGORIES ||--o{ DEDUCTIONS : classifies
    DOCUMENTS ||--o{ DEDUCTIONS : proves
    
    FINANCIAL_YEARS ||--o{ TAX_SLABS : governs
    TAX_REGIMES ||--o{ TAX_SLABS : applies_to
    
    FINANCIAL_YEARS ||--o{ TAX_RULES : defines
    TAX_REGIMES ||--o{ TAX_RULES : configures
    
    USERS ||--o{ TAX_CALCULATIONS : computes
    FINANCIAL_YEARS ||--o{ TAX_CALCULATIONS : for_year
    TAX_REGIMES ||--o{ TAX_CALCULATIONS : under_regime
    
    TAX_CALCULATIONS ||--o{ TAX_CALCULATION_DETAILS : itemizes
    TAX_COMPONENTS ||--o{ TAX_CALCULATION_DETAILS : categorizes
    
    USERS ||--o{ DOCUMENTS : owns
    FINANCIAL_YEARS ||--o{ DOCUMENTS : relates_to
    
    USERS ||--o{ NOTIFICATIONS : receives
    
    USERS ||--o{ AI_CONVERSATIONS : conducts
    TAX_CALCULATIONS ||--o{ AI_CONVERSATIONS : references_verified_context
    AI_CONVERSATIONS ||--o{ AI_MESSAGES : contains
    
    USERS ||--o{ AUDIT_LOGS : triggers

    USERS {
        bigint id PK
        varchar uuid UK
        varchar email UK
        varchar password_hash "Excluded from JSON"
        varchar full_name
        varchar phone_number
        boolean is_active
        boolean is_verified
        datetime created_at
        datetime updated_at
    }

    ROLES {
        bigint id PK
        varchar name UK
        varchar description
        datetime created_at
        datetime updated_at
    }

    USER_ROLES {
        bigint id PK
        bigint user_id FK
        bigint role_id FK
        datetime assigned_at
    }

    USER_PROFILES {
        bigint id PK
        bigint user_id FK, UK
        varchar pan_number
        date date_of_birth
        varchar residential_status
        varchar age_category
        varchar employment_type
        varchar city
        boolean is_metro_city
        varchar address
        varchar pincode
        datetime created_at
        datetime updated_at
    }

    FINANCIAL_YEARS {
        bigint id PK
        varchar year_code UK
        varchar assessment_year
        date start_date
        date end_date
        boolean is_current
        boolean is_filing_active
        datetime created_at
        datetime updated_at
    }

    TAX_REGIMES {
        bigint id PK
        varchar regime_code UK
        varchar name
        varchar description
        boolean is_active
        datetime created_at
        datetime updated_at
    }

    INCOME_CATEGORIES {
        bigint id PK
        varchar category_code UK
        varchar category_name
        varchar description
        boolean is_taxable
        int display_order
        datetime created_at
        datetime updated_at
    }

    INCOMES {
        bigint id PK
        bigint user_id FK
        bigint financial_year_id FK
        bigint income_category_id FK
        varchar source_name
        decimal gross_amount
        decimal exempt_amount
        decimal taxable_amount
        varchar notes
        datetime created_at
        datetime updated_at
    }

    DEDUCTION_CATEGORIES {
        bigint id PK
        varchar section_code UK
        varchar section_name
        varchar description
        decimal max_limit
        varchar applicable_regime
        int display_order
        datetime created_at
        datetime updated_at
    }

    DEDUCTIONS {
        bigint id PK
        bigint user_id FK
        bigint financial_year_id FK
        bigint deduction_category_id FK
        varchar investment_name
        decimal declared_amount
        decimal verified_amount
        decimal eligible_amount
        bigint proof_document_id FK
        varchar notes
        datetime created_at
        datetime updated_at
    }

    TAX_SLABS {
        bigint id PK
        bigint financial_year_id FK
        bigint tax_regime_id FK
        varchar age_category
        decimal from_amount
        decimal to_amount
        decimal rate_percentage
        int display_order
        boolean is_active
        datetime created_at
        datetime updated_at
    }

    TAX_RULES {
        bigint id PK
        bigint financial_year_id FK
        bigint tax_regime_id FK
        varchar rule_key
        decimal rule_value
        varchar description
        boolean is_active
        datetime created_at
        datetime updated_at
    }

    TAX_COMPONENTS {
        bigint id PK
        varchar component_code UK
        varchar component_name
        varchar component_type
        varchar description
        datetime created_at
        datetime updated_at
    }

    TAX_CALCULATIONS {
        bigint id PK
        varchar uuid UK
        bigint user_id FK
        bigint financial_year_id FK
        bigint tax_regime_id FK
        decimal gross_income
        decimal total_exemptions
        decimal standard_deduction
        decimal total_deductions
        decimal net_taxable_income
        decimal gross_tax
        decimal rebate_87a
        decimal surcharge
        decimal cess
        decimal total_tax_payable
        decimal effective_tax_rate
        boolean is_final_assessment
        varchar notes
        datetime created_at
        datetime updated_at
    }

    TAX_CALCULATION_DETAILS {
        bigint id PK
        bigint tax_calculation_id FK
        bigint tax_component_id FK
        varchar item_description
        decimal amount
        int order_index
        datetime created_at
        datetime updated_at
    }

    DOCUMENTS {
        bigint id PK
        varchar uuid UK
        bigint user_id FK
        bigint financial_year_id FK
        varchar document_category
        varchar file_name
        varchar original_file_name
        varchar content_type
        bigint file_size_bytes
        varchar storage_path
        varchar sha256_checksum
        varchar upload_status
        varchar notes
        datetime created_at
        datetime updated_at
    }

    NOTIFICATIONS {
        bigint id PK
        bigint user_id FK
        varchar title
        varchar message
        varchar type
        boolean is_read
        datetime read_at
        datetime created_at
        datetime updated_at
    }

    AI_CONVERSATIONS {
        bigint id PK
        varchar uuid UK
        bigint user_id FK
        bigint tax_calculation_id FK
        varchar title
        text context_json
        int total_tokens_used
        datetime created_at
        datetime updated_at
    }

    AI_MESSAGES {
        bigint id PK
        bigint conversation_id FK
        varchar sender_role
        text content
        int tokens_used
        int sequence_number
        datetime created_at
        datetime updated_at
    }

    AUDIT_LOGS {
        bigint id PK
        bigint user_id FK
        varchar action
        varchar resource_name
        varchar resource_id
        varchar ip_address
        varchar user_agent
        text details
        datetime created_at
    }
```

---

## 3. Entity Catalog & Table Mapping

| # | Entity Name | Table Name | Key Foreign Keys | Purpose |
|---|---|---|---|---|
| 1 | `User` | `users` | — | User authentication & credential identity |
| 2 | `Role` | `roles` | — | Security roles (`ROLE_USER`, `ROLE_ADMIN`) |
| 3 | `UserRole` | `user_roles` | `user_id`, `role_id` | Join table for user-to-role assignment |
| 4 | `UserProfile` | `user_profiles` | `user_id` (1:1) | Demographics, PAN, employment, age group |
| 5 | `FinancialYear` | `financial_years` | — | Master cycle years (`2024-25`, `2025-26`) |
| 6 | `TaxRegime` | `tax_regimes` | — | Master regime types (`OLD_REGIME`, `NEW_REGIME`) |
| 7 | `IncomeCategory` | `income_categories` | — | Heads of income (Salary, HP, Capital Gains) |
| 8 | `Income` | `incomes` | `user_id`, `financial_year_id`, `income_category_id` | Declared line-item income items |
| 9 | `DeductionCategory`| `deduction_categories`| — | Chapter VI-A sections (`80C`, `80D`, `24B`) |
| 10| `Deduction` | `deductions` | `user_id`, `financial_year_id`, `deduction_category_id`, `proof_document_id` | Declared investment & deduction claims |
| 11| `TaxSlab` | `tax_slabs` | `financial_year_id`, `tax_regime_id` | Progressive slab boundaries & rate % |
| 12| `TaxRule` | `tax_rules` | `financial_year_id`, `tax_regime_id` | Statutory parameters (Rebate 87A, Std Ded, Cess) |
| 13| `TaxComponent` | `tax_components` | — | Line item classification for tax breakdowns |
| 14| `TaxCalculation`| `tax_calculations`| `user_id`, `financial_year_id`, `tax_regime_id` | Verified persisted tax assessment calculation |
| 15| `TaxCalculationDetail`| `tax_calculation_details`| `tax_calculation_id`, `tax_component_id` | Itemized calculation audit line items |
| 16| `Document` | `documents` | `user_id`, `financial_year_id` | Vault metadata for Form 16, proofs, ITR docs |
| 17| `Notification` | `notifications` | `user_id` | Alerts, filing reminders, upload status |
| 18| `AIConversation` | `ai_conversations` | `user_id`, `tax_calculation_id` | AI advisory session with verified immutable context |
| 19| `AIMessage` | `ai_messages` | `conversation_id` | Turn-by-turn chat history |
| 20| `AuditLog` | `audit_logs` | `user_id` | Security & compliance audit log |

---

## 4. Key Architectural Safeguards

### 4.1 Circular Serialization Prevention
- Parent-to-Child associations (`User` $\rightarrow$ `UserRoles`, `Incomes`, `Deductions`, `TaxCalculations`, `Documents`, `Notifications`, `AIConversations`) are annotated with `@JsonIgnore` on the collections.
- Parent-to-Child composite relationships (`TaxCalculation` $\leftrightarrow$ `TaxCalculationDetail` and `AIConversation` $\leftrightarrow$ `AIMessage`) utilize Jackson's `@JsonManagedReference` on the parent and `@JsonBackReference` on the child to eliminate infinite recursion loops during serialization.

### 4.2 Credential Protection
- The `passwordHash` field in `User` is annotated with `@JsonProperty(access = Access.WRITE_ONLY)` and `@JsonIgnore` ensuring that passwords can be bound on incoming registration/login DTOs but are **never serialized** into outgoing JSON responses.

### 4.3 Monetary Arithmetic Safety
- All monetary columns (e.g. `gross_amount`, `declared_amount`, `eligible_amount`, `gross_income`, `total_tax_payable`, `rate_percentage`) use `DECIMAL(14, 2)` or `DECIMAL(5, 2)` mapped to Java `BigDecimal` to eliminate IEEE-754 floating-point inaccuracies.

### 4.4 Cascade & Orphan Removal Policy
- Tight aggregate roots (`User` $\rightarrow$ `UserProfile`, `TaxCalculation` $\rightarrow$ `TaxCalculationDetail`, `AIConversation` $\rightarrow$ `AIMessage`) use `CascadeType.ALL` with `orphanRemoval = true`.
- Loose reference associations (`Document` $\rightarrow$ `Deduction`, `AuditLog` $\rightarrow$ `User`) do not cascade deletion to prevent accidental loss of financial audit history.

### 4.5 Indexing Strategy
- High-frequency query columns and foreign keys are explicitly indexed (e.g. `(user_id, financial_year_id)`, `pan_number`, `uuid`, `(financial_year_id, tax_regime_id, age_category)`).
