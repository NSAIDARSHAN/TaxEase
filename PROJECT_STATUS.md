# TaxEase - B.Tech CSE Final-Year Engineering Project Status & Audit Report

---

## 1. Executive Summary

**TaxEase** is an individual direct taxation management, deterministic computation, and multi-regime optimization web application built for Indian taxpayers under the provisions of the **Income Tax Act, 1961** and the amendments introduced in the **Union Budget 2024 (FY 2024-25 / AY 2025-26)**.

The core architecture follows a **deterministic single-source-of-truth Java engine** for mathematical computations and statutory rounding under **Section 288A and Section 288B**, paired with an **AI explanation and document extraction layer** that never computes or overrides taxes independently.

---

## 2. Completed Modules & Architectural Matrix

| Module | Core Responsibility | Technologies & Implementation | Status |
|---|---|---|---|
| **1. Authentication & Security** | Stateless JWT issuance, role management (`ROLE_USER`, `ROLE_ADMIN`), BCrypt-12 password hashing, and user profile verification. | Spring Security 6, JJWT 0.12.6, BCrypt, `UserPrincipal` | ✅ Tested & Complete |
| **2. Deterministic Tax Engine** | Progressive slab evaluation, standard deduction (₹75,000 / ₹50,000), Section 87A rebate & marginal relief, 4% cess, and legal rounding. | Pure Java Engine, `BigDecimal`, Surcharge & Cess Calculators | ✅ Tested & Complete |
| **3. Dual-Regime Optimizer** | Evaluates taxpayer financial input once and computes tax under both New (115BAC) and Old Regimes to recommend the lowest liability. | `TaxComparisonService`, `TaxCalculationService` | ✅ Tested & Complete |
| **4. Income Streams Ledger** | Multi-head income tracking (Salary, House Property, Capital Gains, Other Sources, Interest). | Spring Data JPA, Hibernate, `IncomeService` | ✅ Tested & Complete |
| **5. Deductions & Chapter VI-A** | Statutory capping and tracking of Section 80C (₹1.5L), 80CCD(1B) (₹50k), 80D (Mediclaim), and 24(b) Home Loan interest. | `DeductionService`, Category Validation | ✅ Tested & Complete |
| **6. Saved Tax History** | Filterable, searchable, and sortable calculation history with deep audit drill-down. | JPA Pagination, `TaxCalculationRepository` | ✅ Tested & Complete |
| **7. Statements & Reports** | Printable Annual Tax Computation Statement with taxpayer identity and slab breakdown. | `reports.js`, CSS `@media print` | ✅ Tested & Complete |
| **8. Tax Document Vault & Extraction** | Encrypted proof storage ($\le$ 10MB) with AI candidate metadata extraction (`[Accept]`, `[Edit]`, `[Reject]`). | `DocumentService`, `AIDocumentExtractor` | ✅ Tested & Complete |
| **9. AI Tax Assistant** | Multi-turn conversational tax explanation grounded strictly in the verified Java engine with statutory disclaimers. | `AITaxService`, `GroundedAITaxClient`, JPA Messages | ✅ Tested & Complete |
| **10. Admin Console** | System metrics, user account activation/deactivation, dynamic tax slab and financial year creation, audit logs. | `AdminService`, `TaxRuleConfigService`, `AuditLog` | ✅ Tested & Complete |

---

## 3. Database Schema & Tables

The relational database architecture is backed by MySQL 8 / H2:

```
[ users ] ──< [ user_roles ] >── [ roles ]
   │
   ├── [ user_profiles ]
   ├── [ incomes ] >── [ income_categories ]
   ├── [ deductions ] >── [ deduction_categories ]
   ├── [ tax_calculations ] ──< [ tax_calculation_details ]
   ├── [ documents ]
   ├── [ ai_conversations ] ──< [ ai_messages ]
   ├── [ notifications ]
   └── [ audit_logs ]

[ financial_years ] ──< [ tax_slabs ] >── [ tax_regimes ]
         │                  │
         ├── [ tax_rules ]   └── [ deduction_rules ]
```

### Table Definitions:
1. `users`: Stores user identity, email, BCrypt password hash, verification and active flags.
2. `roles`: Master lookup for `ROLE_USER` and `ROLE_ADMIN`.
3. `user_roles`: Many-to-many join table for user authorization roles.
4. `user_profiles`: Taxpayer PAN number, DOB, employment type, residential status, and city.
5. `financial_years`: Versioned financial years (`2023-24`, `2024-25`, `2025-26`) with filing active window flags.
6. `tax_regimes`: Tax regimes (`NEW_REGIME` / `OLD_REGIME`).
7. `tax_slabs`: Progressive slab brackets (From Amount, To Amount, Tax Rate %, Display Order).
8. `tax_rules`: Rule key-value configurations (Standard deduction, Section 87A threshold & rebate cap, Cess rate).
9. `deduction_rules`: Maximum allowed statutory limits per section per financial year.
10. `income_categories`: Master heads of income under Income Tax Act.
11. `incomes`: Taxpayer income entries with financial year foreign key and gross/exempt amounts.
12. `deduction_categories`: Master Chapter VI-A sections.
13. `deductions`: User deduction claims with attachment reference and verified amount.
14. `tax_calculations`: Master calculation records with gross income, deductions, taxable base, and final tax.
15. `tax_calculation_details`: Immutable calculation snapshot breakdown (slab itemization, components, audit trail notes).
16. `documents`: Tax proof metadata, storage path, SHA-256 checksum, and AI extraction review state.
17. `ai_conversations`: Chat sessions attached to user and optional verified calculation.
18. `ai_messages`: Sequence-ordered chat messages with sender role (`USER` / `ASSISTANT`) and token usage.
19. `notifications`: Tax calendar deadlines, advance tax reminders, and system alerts.
20. `audit_logs`: Chronological security ledger tracking user logins, status changes, and tax rule modifications.

---

## 4. REST API Endpoints Specification

### 4.1 Public & Authentication Endpoints
* `POST /api/v1/auth/register` — Register new taxpayer account
* `POST /api/v1/auth/login` — Authenticate and receive JWT token
* `POST /api/tax/calculate` — Public & authenticated instant tax calculation
* `POST /api/tax/compare` — Public & authenticated dual-regime comparison
* `GET /api/v1/tax-config/financial-years` — List active financial years
* `GET /api/v1/tax-config/slabs` — Public inspection of progressive tax slabs

### 4.2 Taxpayer Workspace Endpoints (Requires `ROLE_USER`)
* `GET /api/v1/user/profile` — Fetch taxpayer profile
* `PUT /api/v1/user/profile` — Update PAN and personal details
* `GET /api/v1/incomes` — List user incomes (with FY filter)
* `POST /api/v1/incomes` — Record new income stream
* `PUT /api/v1/incomes/{id}` — Update income stream (Ownership guarded)
* `DELETE /api/v1/incomes/{id}` — Delete income stream (Ownership guarded)
* `GET /api/v1/incomes/summary` — Aggregate income by head
* `GET /api/v1/deductions` — List deductions & 80C investments
* `POST /api/v1/deductions` — Record deduction claim
* `PUT /api/v1/deductions/{id}` — Update deduction claim (Ownership guarded)
* `DELETE /api/v1/deductions/{id}` — Delete deduction claim (Ownership guarded)
* `GET /api/tax/calculations` — List saved calculations (with pagination & sorting)
* `GET /api/tax/calculations/{uuid}` — Fetch itemized transparent calculation audit breakdown
* `DELETE /api/tax/calculations/{id}` — Delete calculation (Ownership guarded)
* `GET /api/v1/documents` — List uploaded tax proofs
* `POST /api/v1/documents` — Record uploaded proof metadata
* `GET /api/v1/documents/{id}/download` — Authenticated binary file streaming
* `DELETE /api/v1/documents/{id}` — Delete document from vault
* `POST /api/v1/documents/{id}/extract` — Run AI information extraction
* `POST /api/v1/documents/{id}/extraction/action` — Process user decision (`ACCEPT`, `EDIT`, `REJECT`)
* `POST /api/v1/ai/chat` — Ask AI tax assistant (Statutory grounded)
* `GET /api/v1/ai/conversations` — List chat history threads
* `GET /api/v1/ai/conversations/{uuid}` — Get chat transcript
* `DELETE /api/v1/ai/conversations/{uuid}` — Delete conversation thread

### 4.3 System Administration Endpoints (Requires `ROLE_ADMIN`)
* `GET /api/v1/admin/stats` — Real-time system metrics and KPI aggregates
* `GET /api/v1/admin/users` — Paginated user directory with search & status filters
* `PATCH /api/v1/admin/users/{id}/status` — Activate/deactivate user account with audit trail
* `GET /api/v1/admin/activity` — Retrieve system security audit logs
* `POST /api/v1/admin/tax-config/financial-years` — Configure new financial year
* `POST /api/v1/admin/tax-config/slabs` — Add progressive tax slab
* `DELETE /api/v1/admin/tax-config/slabs/{id}` — Delete tax slab

---

## 5. Technology Stack

* **Backend**: Java 21, Spring Boot 3.3.4, Spring Security 6, Spring Data JPA, Hibernate ORM, JJWT 0.12.6, Maven.
* **Frontend**: HTML5, CSS3 (Vanilla Design System), JavaScript (Fetch API Modules), Chart.js 4.4.1.
* **Database**: MySQL 8.0 (Production & Local Dev), H2 Database (In-Memory Testing).
* **Testing**: JUnit 5, Mockito 5, AssertJ, Spring Boot Test.

---

## 6. Automated Testing Status

The project includes **14 test suites** covering **71 automated unit and integration tests**:

1. `TaxRuleEngineTest.java` — Tests Budget 2024 slabs, boundaries (₹7.75L, ₹12.75L), Section 87A rebate & marginal relief, HRA 3-rule formula, senior citizen brackets.
2. `TaxCalculationServiceTest.java` — Tests calculation persistence, negative income/deduction rejection, invalid FY handling, anonymous calculations.
3. `TaxComparisonServiceTest.java` — Tests dual-regime comparison, equal liability boundary, and breakeven recommendation.
4. `SecurityAuditIntegrationTest.java` — Tests cross-user tenant isolation (User A cannot access User B's income, deductions, calculations, documents, or AI chats).
5. `SecurityAuthorizationTest.java` — Tests role enforcement (non-admin blocked from admin endpoints).
6. `ResourceOwnershipTest.java` — Unit tests on `ResourceOwnershipGuard`.
7. `AuthServiceTest.java` — Tests registration, login, BCrypt hashing, JWT issuance.
8. `IncomeServiceTest.java` — Tests income CRUD, category mapping, FY totals.
9. `DeductionServiceTest.java` — Tests deduction statutory caps (80C capped at ₹1.5L).
10. `DocumentServiceTest.java` — Tests vault lifecycle, download streaming, AI extraction candidate approval/rejection.
11. `AITaxServiceTest.java` — Tests AI grounded explanations, conversation persistence.
12. `AdminServiceTest.java` — Tests admin metrics, user status modification, audit logging, calculation immutability.
13. `EndToEndFilingFlowTest.java` — Tests complete taxpayer journey.
14. `DatabaseEntityMappingTest.java` — Tests JPA entity relationships, cascading, constraints.

---

## 7. Security Posture & Compliance Summary

* **Password Protection**: Passwords hashed with BCrypt (strength 12); hashes excluded from JSON responses using `@JsonIgnore` and write-only annotations.
* **IDOR Protection**: `ResourceOwnershipGuard` verifies `userId` ownership on all entity queries and mutations.
* **No Hardcoded Secrets**: Secrets and API keys loaded via server-side configuration/environment variables.
* **Parameterized SQL**: All database queries executed through Spring Data JPA / Hibernate to eliminate SQL injection risks.
* **Zero Stack Trace Leaks**: Uniform RFC 7807 compliant error responses via `GlobalExceptionHandler`.
* **File Upload Safeguards**: MIME-type validation (`application/pdf`, `image/jpeg`, `image/png`), 10MB size ceiling, authenticated binary download stream.

---

## 8. Known Limitations & Future Enhancements

### Known Limitations:
1. **OCR Text Extraction**: Document extraction currently parses text patterns and file heuristics; direct integration with cloud OCR (Tesseract / Google Document AI) can be plugged into `AIDocumentExtractor` in production.
2. **Presumptive Taxation**: Section 44AD/44ADA for small businesses and freelance professionals is planned for the subsequent phase.

### Future Enhancements:
1. **ITR-1 / ITR-2 JSON Schema Generation**: Direct export to JSON format compliant with the Income Tax e-Filing portal.
2. **AIS / TIS Statement Sync**: Automated reconciliation of Annual Information Statement (AIS) data against taxpayer records.

---

## 9. Instructions to Run the Project

### Prerequisites:
* **Java Development Kit (JDK)**: Version 17 or 21
* **Apache Maven**: Version 3.9+
* **MySQL Server**: Version 8.0+

### Step 1: Database Setup
```sql
CREATE DATABASE IF NOT EXISTS taxease_db CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
```

### Step 2: Configure Application Properties (Optional)
If your local MySQL credentials differ from `root` / `root`, set environment variables:
```bash
export DB_USERNAME=root
export DB_PASSWORD=your_mysql_password
```

### Step 3: Run Automated Test Suites
```bash
mvn clean test
```

### Step 4: Start the Spring Boot Application
```bash
mvn spring-boot:run
```

### Step 5: Access the Web Application
* **Public Landing Page**: `http://localhost:8080/index.html`
* **Interactive Tax Calculator**: `http://localhost:8080/calculator.html`
* **Regime Comparison**: `http://localhost:8080/comparison.html`
* **Taxpayer Portal**: `http://localhost:8080/dashboard.html`
* **Admin Console**: `http://localhost:8080/admin-dashboard.html`

### Seeded Demonstration Credentials:
* **Taxpayer Account**: `user@taxease.com` / `User@12345`
* **Administrator Account**: `admin@taxease.com` / `Admin@12345`
