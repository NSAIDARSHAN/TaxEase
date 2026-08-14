# TaxEase - System Architecture & Technical Specification

> **Project Name**: TaxEase  
> **Domain**: Personal Tax Management, Tax Estimation, Regime Comparison, Tax History, Document Vault, & AI-Assisted Tax Explanation  
> **Target Platform**: Full-Stack Web Application (Spring Boot + MySQL + Vanilla JS/HTML5/CSS3/Bootstrap/Chart.js)  
> **Standard**: Clean Layered Architecture with Isolated Deterministic Tax Engine & Guarded AI Layer  

---

## Table of Contents
1. [Overall System Architecture](#1-overall-system-architecture)
2. [Frontend Architecture](#2-frontend-architecture)
3. [Backend Architecture](#3-backend-architecture)
4. [Database Architecture](#4-database-architecture)
5. [REST API Architecture](#5-rest-api-architecture)
6. [Security Architecture](#6-security-architecture)
7. [Tax-Rule Engine Architecture](#7-tax-rule-engine-architecture)
8. [AI Integration Architecture & Safety Boundaries](#8-ai-integration-architecture--safety-boundaries)
9. [User and Admin Roles & Permissions](#9-user-and-admin-roles--permissions)
10. [Module Boundaries & Clean Architecture](#10-module-boundaries--clean-architecture)
11. [Recommended Package Structure](#11-recommended-package-structure)
12. [Database Entity Relationships (ERD)](#12-database-entity-relationships-erd)

---

## 1. Overall System Architecture

TaxEase is structured as a **3-Tier Enterprise Web Application** with clear physical and logical separation:
1. **Client Tier (Presentation Layer)**: Responsive web application built with HTML5, CSS3, Vanilla JavaScript (ES6+ modules), Bootstrap components, and Chart.js for data visualization, communicating strictly via REST APIs using Fetch API.
2. **Application Tier (Business & Logic Layer)**: Spring Boot 3.x monolithic modular backend hosting the REST controllers, business services, security filters, document processor, guarded AI advisor, and the **independent, standalone Java Tax Calculation Engine**.
3. **Data Tier (Persistence Layer)**: MySQL 8.0 relational database storing relational user profiles, tax assessments, regime comparison data, document metadata, audit trails, and tax slab definitions. File storage is managed locally or via object storage with secure checksum validation.

```mermaid
graph TB
    subgraph Client_Tier["Presentation Tier (Browser Client)"]
        UI["Vanilla JS UI / HTML5 / CSS3 / Bootstrap"]
        Charts["Chart.js Analytics Engine"]
        APIService["Fetch API Client Wrapper (api.js)"]
        State["Client State & Auth Store (localStorage / sessionStorage)"]
    end

    subgraph Security_Gate["Spring Security Gateway & Filters"]
        CORS["CORS Filter"]
        CSRF["CSRF Protection / Header Verification"]
        JWTFilter["JwtAuthenticationFilter"]
        RateLimit["Rate Limiting & Input Sanitizer"]
    end

    subgraph Backend_Tier["Application Tier (Spring Boot 3.x)"]
        subgraph Web_Layer["REST Controller Layer"]
            AuthController["AuthController"]
            TaxController["TaxCalculatorController"]
            CompareController["RegimeCompareController"]
            DocController["DocumentController"]
            AIController["AITaxAdvisorController"]
            AdminController["AdminController"]
        end

        subgraph Service_Layer["Business Service Layer"]
            AuthService["AuthService"]
            TaxService["TaxAssessmentService"]
            CompareService["RegimeComparisonService"]
            DocService["DocumentService"]
            AIService["AIAssistantService"]
            AdminService["AdminManagementService"]
        end

        subgraph Engine_Layer["Independent Deterministic Tax Engine"]
            TaxEngine["TaxCalculationEngine"]
            OldRegime["OldRegimeStrategy (FY 23-24 / 24-25)"]
            NewRegime["NewRegimeStrategy (115BAC)"]
            DeductionEngine["Chapter VI-A & Sec 10 Deductions Engine"]
            RebateEngine["Section 87A Rebate & Marginal Relief Calculator"]
            CessEngine["Surcharge & 4% Health/Edu Cess Calculator"]
        end

        subgraph AI_Layer["Guarded AI Advisory Layer"]
            PromptSanitizer["Prompt Builder & Context Injector"]
            LLMClient["AI Model Client (Gemini API / REST Client)"]
            TaxGuard["Tax Guardrail: Strictly Explain Verified Results"]
        end
    end

    subgraph Data_Tier["Persistence Tier (Data Store)"]
        SpringDataJPA["Spring Data JPA / Hibernate ORM"]
        MySQL[("MySQL 8.0 Database")]
        DocVault[("Secure Document Storage / Encrypted Vault")]
    end

    UI --> APIService
    APIService -->|HTTPS REST Request + JWT| Security_Gate
    Security_Gate --> Web_Layer
    Web_Layer --> Service_Layer
    Service_Layer --> Engine_Layer
    Service_Layer --> AI_Layer
    Service_Layer --> SpringDataJPA
    SpringDataJPA --> MySQL
    DocService --> DocVault
    TaxEngine --> Engine_Layer
    Engine_Layer -->|Verified Calculation Results| Service_Layer
    Service_Layer -->|Verified Result Context Only| AI_Layer
```

---

## 2. Frontend Architecture

The frontend follows a **Modular Vanilla JavaScript Architecture** designed for high performance, zero build-step overhead, and rich user interactivity without external heavy frameworks (no React/Angular/Vue).

### 2.1 Core Architectural Principles
* **Component-Style Vanilla JS Modules**: Each view/page is governed by a dedicated ES6 JavaScript module managing its DOM elements, event listeners, and dynamic rendering.
* **Centralized API Client (`api.js`)**: An abstracted Fetch API wrapper that automatically attaches JWT Authorization headers, handles token expiration (401 interceptor), formats JSON payloads, and translates error responses.
* **Visual Data Representation (`charts.js`)**: Chart.js integration for:
  - Old vs. New Regime tax breakdown comparison (Doughnut and Grouped Bar charts).
  - Income vs. Deductions vs. Net Taxable Income visual waterfall.
  - Historical tax liability trends over financial years.
* **CSS Design System (`style.css` & tokens)**: Modern, custom-crafted CSS variables (colors, typography, elevation, border-radii) complementing Bootstrap 5 grid utilities.

```
frontend/
├── index.html                  # Landing Page / Product Overview
├── pages/
│   ├── login.html              # User Authentication (Login)
│   ├── register.html           # User Registration
│   ├── dashboard.html          # User Home / Quick Stats / Recent Calculations
│   ├── calculator.html         # Interactive Tax Calculator
│   ├── comparison.html         # Old vs New Regime Comparison Matrix & Visualizer
│   ├── history.html            # Historical Tax Assessments & Reports
│   ├── documents.html          # Document Vault (Form 16, 80C Receipts, ITR Ack)
│   ├── ai-advisor.html         # AI Tax Assistant & Optimization Chat
│   └── admin/
│       ├── dashboard.html      # Admin System Overview & Analytics
│       ├── users.html          # User Management & Roles
│       └── tax-slabs.html      # Tax Slab & Rule Configuration
├── css/
│   ├── main.css                # Base stylesheet, typography, and reset
│   ├── design-tokens.css       # Custom design tokens, color palette, spacing
│   ├── components.css          # Cards, tables, modals, badges, inputs
│   └── responsive.css          # Breakpoints and mobile responsiveness
└── js/
    ├── config.js               # Global constants (API base URL, endpoints)
    ├── api.js                  # Centralized Fetch API client with interceptors
    ├── auth.js                 # Authentication state, token storage, session guard
    ├── calculator.js           # Calculator form controller & real-time client preview
    ├── comparison.js           # Regime comparison logic & Chart.js renderer
    ├── history.js              # Assessment history viewer & export
    ├── documents.js            # Document upload/download & validation controller
    ├── ai-advisor.js           # AI chat interface & context sender
    ├── charts.js               # Chart.js reusable chart builder factories
    └── utils.js                # Currency formatters, date formatters, validators
```

---

## 3. Backend Architecture

The backend is built with **Java 17/21** and **Spring Boot 3.x** using a strict **Layered Clean Architecture**. 

### 3.1 Layer Responsibilities & Rules

| Layer | Package | Responsibilities & Constraints |
|---|---|---|
| **Controller Layer** | `com.taxease.controller` | Handles HTTP requests, deserializes JSON, validates inputs with `@Valid`, extracts security context, and delegates immediately to services. **ZERO business logic allowed.** |
| **Service Layer** | `com.taxease.service` | Orchestrates business workflows, transaction boundaries (`@Transactional`), security authorization checks, coordination between persistence and tax calculation engine. |
| **Tax Engine Layer** | `com.taxease.engine` | Pure deterministic calculation core. Standalone, thread-safe, independent of Web/HTTP abstractions. Computes tax, slabs, deductions, rebates, marginal relief, and cess. |
| **AI Integration Layer** | `com.taxease.ai` | Ingests verified calculation results, constructs constrained prompts, invokes LLM client, and formats advice. Strictly isolated from calculating or altering numbers. |
| **Repository Layer** | `com.taxease.repository` | Spring Data JPA interfaces extending `JpaRepository` and `JpaSpecificationExecutor` for data access. |
| **Entity Layer** | `com.taxease.entity` | JPA/Hibernate entities representing database tables with audit annotations. |
| **DTO Layer** | `com.taxease.dto` | Request, Response, and Projection objects isolating internal database schema from external API consumers. |
| **Mapper Layer** | `com.taxease.mapper` | Clean conversion between JPA Entities and DTOs. |
| **Exception Layer** | `com.taxease.exception` | Custom exceptions and `@RestControllerAdvice` delivering RFC 7807 compliant error envelopes. |
| **Security Layer** | `com.taxease.security` | JWT token generation, parsing, authentication filters, user principal modeling, and method security configs. |
| **Validation Layer** | `com.taxease.validation` | Custom Bean Validation annotations (e.g. `@ValidPAN`, `@ValidFinancialYear`, `@ValidPassword`). |

```mermaid
graph TD
    Client[HTTP Client / Frontend] -->|JSON Request| Controller[Controller Layer]
    Controller -->|DTO Validation @Valid| Validation[Bean Validation]
    Controller -->|Calls Service| Service[Service Layer @Transactional]
    
    Service -->|Input Details| Engine[Deterministic Tax Engine]
    Engine -->|Verified Computation Breakdown| Service
    
    Service -->|Verified Context Only| AI[AI Advisor Service]
    AI -->|Explanation & Savings Tips| Service
    
    Service -->|Map to Entity| Mapper[Mapper Layer]
    Service -->|Entity Operations| Repository[Repository Layer (Spring Data JPA)]
    Repository -->|SQL Queries| DB[(MySQL Database)]
    
    Controller -.->|Captures Exceptions| GlobalExceptionHandler[Global Exception Handler]
    GlobalExceptionHandler -.->|RFC 7807 ProblemDetails| Client
```

---

## 4. Database Architecture

MySQL 8.0 serves as the primary relational database. The schema is normalized to **3rd Normal Form (3NF)** with explicit foreign key integrity, cascade constraints where appropriate, and performance indexes on high-frequency query columns (e.g., `user_id`, `financial_year`, `assessment_year`, `status`).

### 4.1 Key Design Highlights
* **Auditing Superclass (`BaseAuditableEntity`)**: All domain tables inherit `created_at`, `updated_at`, `created_by`, `updated_by`.
* **UUID / BIGINT Strategy**: Primary keys use `BIGINT AUTO_INCREMENT` for high indexing efficiency, with unique `UUID` columns exposed externally to prevent ID enumeration vulnerabilities.
* **Financial Integrity**: All monetary values use `DECIMAL(14, 2)` (never float/double) to prevent floating-point rounding errors.
* **Document Security**: Documents store file metadata, MIME type, storage path, SHA-256 hash, and ownership links; physical binaries are stored securely on the filesystem/storage volume outside web root.

---

## 5. REST API Architecture

All endpoints follow strict RESTful conventions using appropriate HTTP verbs (`GET`, `POST`, `PUT`, `PATCH`, `DELETE`) and standard HTTP status codes.

### 5.1 Standard Response Envelope (`ApiResponse<T>`)
All non-error responses are wrapped in a unified structure:
```json
{
  "success": true,
  "message": "Tax calculation completed successfully",
  "data": { ... },
  "timestamp": "2026-08-14T12:00:00Z"
}
```

### 5.2 Standard Error Response Envelope (RFC 7807 ProblemDetails)
```json
{
  "success": false,
  "status": 400,
  "error": "BAD_REQUEST",
  "message": "Validation failed on 2 fields",
  "errors": [
    { "field": "financialYear", "rejectedValue": "2020-21", "message": "Unsupported financial year" },
    { "field": "grossSalary", "rejectedValue": -50000, "message": "Gross salary cannot be negative" }
  ],
  "path": "/api/v1/tax/calculate",
  "timestamp": "2026-08-14T12:00:00Z"
}
```

### 5.3 REST Endpoint Inventory

| Module | Method | URI | Access | Description |
|---|---|---|---|---|
| **Auth** | `POST` | `/api/v1/auth/register` | Public | Register new user |
| **Auth** | `POST` | `/api/v1/auth/login` | Public | Authenticate user & receive JWT |
| **Auth** | `POST` | `/api/v1/auth/refresh` | Public | Refresh expired access token |
| **Auth** | `POST` | `/api/v1/auth/logout` | Authenticated | Invalidate token session |
| **User Profile** | `GET` | `/api/v1/users/me` | User | Get logged-in user profile & PAN |
| **User Profile** | `PUT` | `/api/v1/users/me` | User | Update personal details & tax preference |
| **Tax Engine** | `POST` | `/api/v1/tax/calculate` | User | Compute tax under specified regime |
| **Tax Engine** | `POST` | `/api/v1/tax/compare` | User | Compare Old vs New Regime with full breakdown |
| **Tax Assessment**| `POST` | `/api/v1/tax/assessments` | User | Save and persist a tax assessment record |
| **Tax Assessment**| `GET` | `/api/v1/tax/assessments` | User | List user's tax assessment history |
| **Tax Assessment**| `GET` | `/api/v1/tax/assessments/{id}` | User | Get details of a specific assessment |
| **Tax Assessment**| `DELETE`| `/api/v1/tax/assessments/{id}` | User | Delete a saved assessment |
| **Documents** | `POST` | `/api/v1/documents/upload` | User | Upload Form-16 / 80C proof / ITR Doc |
| **Documents** | `GET` | `/api/v1/documents` | User | List user documents |
| **Documents** | `GET` | `/api/v1/documents/{id}/download` | User | Download document by ID |
| **Documents** | `DELETE`| `/api/v1/documents/{id}` | User | Delete document |
| **AI Advisor** | `POST` | `/api/v1/ai/explain` | User | Request AI explanation of verified tax result |
| **AI Advisor** | `POST` | `/api/v1/ai/optimize` | User | Request AI tax-saving recommendations |
| **Admin** | `GET` | `/api/v1/admin/users` | Admin | List all registered users |
| **Admin** | `PATCH`| `/api/v1/admin/users/{id}/status` | Admin | Activate / Deactivate user |
| **Admin** | `GET` | `/api/v1/admin/stats` | Admin | System calculation & usage statistics |
| **Admin** | `GET` | `/api/v1/admin/tax-slabs` | Admin | View configured tax slab tables |
| **Admin** | `PUT` | `/api/v1/admin/tax-slabs/{id}` | Admin | Update slab limits and rates |

---

## 6. Security Architecture

Security is implemented using **Spring Security 6** configured for **Stateless JWT Authentication**.

### 6.1 Security Components
1. **Password Hashing**: BCrypt algorithm with a cost factor (strength) of 12.
2. **Stateless JWT Tokens**:
   - **Access Token**: Short-lived (15–60 minutes), signed with HMAC-SHA256 (or RSA-256), contains `sub` (username/email), `userId`, `roles`, and expiry.
   - **Refresh Token**: Stored securely in database, longer lifespan (7 days), rotatable.
3. **Role-Based Access Control (RBAC)**:
   - `ROLE_USER`: Standard access to personal profile, calculations, comparisons, documents, AI.
   - `ROLE_ADMIN`: Administrative endpoints for user management, system metrics, tax slab configurations.
   - Method security enforced via `@PreAuthorize("hasRole('ADMIN')")`.
4. **CORS Configuration**: Explicit origin whitelisting; credentials allowed; restricted headers.
5. **Document Access Guard**: Users can only read/download files matching `document.user.id == authenticatedUser.id`. Admins cannot view private tax documents without explicit audit logging.
6. **Input Sanitization & Injection Defense**: Parameterized queries via Hibernate/JPA, strict Bean Validation regex patterns, and XSS sanitization.

```mermaid
sequenceDiagram
    autonumber
    actor User as User Browser
    participant SecFilter as JwtAuthenticationFilter
    participant Provider as JwtTokenProvider
    participant Context as SecurityContextHolder
    participant Controller as REST Controller
    participant Service as Business Service

    User->>SecFilter: HTTP Request + Header `Authorization: Bearer <token>`
    alt Token Missing or Public Route
        SecFilter->>Controller: Pass through if route is permitted
    else Token Present
        SecFilter->>Provider: Validate token signature & expiry
        alt Token Valid
            Provider-->>SecFilter: Valid Claims (username, roles, userId)
            SecFilter->>Context: Set Authentication (UserDetails + Authorities)
            SecFilter->>Controller: Forward to Controller
            Controller->>Service: Execute business method (@PreAuthorize verified)
            Service-->>User: 200 OK Response
        else Token Invalid / Expired
            SecFilter-->>User: 401 Unauthorized (RFC 7807 Error Envelope)
        end
    end
```

---

## 7. Tax-Rule Engine Architecture

The tax calculation engine is **completely decoupled** from web/HTTP components, database entities, and frontend logic. It operates as a pure deterministic Java computation engine using the **Strategy Pattern**.

### 7.1 Calculation Workflow & Mathematical Models

```mermaid
graph TD
    Input[TaxCalculationRequest: Income, Deductions, Age Category, FY] --> Engine[TaxEngine Facade]
    
    Engine --> Deductions[Deductions & Exemptions Engine]
    Deductions --> HRA[HRA Exemption: Min of 3 Rules]
    Deductions --> StdDed[Standard Deduction: ₹50,000 / ₹75,000]
    Deductions --> ChapVIA[Chapter VI-A: 80C, 80D, 80CCD, 80G, 80E, 80TTA]
    
    HRA & StdDed & ChapVIA --> NetIncome[Net Taxable Income Calculation]
    
    NetIncome --> StrategySelector{Select Regime Strategy}
    StrategySelector -->|Old Regime| OldStrategy[OldRegimeCalculator]
    StrategySelector -->|New Regime 115BAC| NewStrategy[NewRegimeCalculator]
    
    OldStrategy --> SlabOld[Apply Old Progressive Slabs]
    NewStrategy --> SlabNew[Apply New 115BAC Progressive Slabs]
    
    SlabOld & SlabNew --> Rebate[Section 87A Rebate Engine]
    Rebate --> Surcharge[Surcharge & Marginal Relief Engine]
    Surcharge --> Cess[4% Health & Education Cess]
    
    Cess --> Output[TaxCalculationResult: Net Tax, Slab-by-Slab Breakdown, Step-by-Step Audit Log]
```

### 7.2 Income Tax Slab Matrix (Implemented in Engine)

#### New Tax Regime (Section 115BAC - FY 2024-25 / 2025-26):
* ₹0 to ₹3,00,000: **Nil (0%)**
* ₹3,00,001 to ₹7,00,000: **5%**
* ₹7,00,001 to ₹10,00,000: **10%**
* ₹10,00,001 to ₹12,00,000: **15%**
* ₹12,00,001 to ₹15,00,000: **20%**
* Above ₹15,00,000: **30%**
* *Standard Deduction*: ₹75,000 (Salaried individuals)
* *Section 87A Rebate*: Full rebate if taxable income $\le$ ₹7,00,000 (Tax payable = ₹0).

#### Old Tax Regime (Progressive Slabs):
* ₹0 to ₹2,50,000: **Nil (0%)** (₹3,00,000 for Senior Citizens 60–80; ₹5,00,000 for Super Senior >80)
* ₹2,50,001 to ₹5,00,000: **5%**
* ₹5,00,001 to ₹10,00,000: **20%**
* Above ₹10,00,000: **30%**
* *Standard Deduction*: ₹50,000
* *Section 87A Rebate*: Full rebate up to ₹12,500 if taxable income $\le$ ₹5,00,000.

#### Deduction Rules Under Chapter VI-A (Old Regime):
* **Section 80C / 80CCC / 80CCD(1)**: Combined cap of **₹1,50,000** (EPF, PPF, ELSS, Life Insurance, Tuition Fees, Principal on Home Loan).
* **Section 80CCD(1B)**: Additional NPS deduction up to **₹50,000**.
* **Section 80D**: Health insurance (Self & Family: ₹25,000 / Senior Citizen Parents: ₹50,000; Total max ₹75,000–₹1,00,000).
* **Section 24(b)**: Home loan interest up to **₹2,00,000** for self-occupied property.
* **Section 10(13A) HRA Exemption**: Minimum of:
  1. Actual HRA received.
  2. $50\%$ of Basic Salary (Metro) or $40\%$ (Non-Metro).
  3. Rent paid minus $10\%$ of Basic Salary.
* **Section 80E**: Full interest deduction on higher education loan (no upper ceiling).
* **Section 80TTA / 80TTB**: Savings account interest deduction up to ₹10,000 (80TTA) or ₹50,000 for Senior Citizens (80TTB).

#### Surcharge & Health & Education Cess:
* Surcharge applied if taxable income exceeds ₹50 Lakhs (with Marginal Relief calculation).
* Health and Education Cess: Exactly **4%** calculated on $(Tax + Surcharge - Rebate)$.

---

## 8. AI Integration Architecture & Safety Boundaries

### 8.1 The Immutable Safety Boundary Rule
> [!IMPORTANT]
> **Zero-Calculation Authority for AI**: The AI model is strictly prohibited from performing or modifying tax calculations.
> 1. The **deterministic Java engine** executes first and produces a verified, immutable `TaxCalculationResult`.
> 2. The backend serializes this verified result into a structured JSON context.
> 3. The AI service provides plain-English explanations, compares regimes, and provides tax-saving strategies based *only* on the verified computation context.

```mermaid
sequenceDiagram
    autonumber
    actor User as User
    participant App as TaxEase Backend
    participant Engine as Java Tax Engine
    participant Guard as AI Safety Guard & Prompt Sanitizer
    participant LLM as AI Language Model (Gemini API)

    User->>App: Request Tax Advice / Explanation
    App->>Engine: Run Deterministic Calculation (Income, Deductions)
    Engine-->>App: Verified Tax Result (Tax: ₹42,500, Old: ₹65,000, Breakdown: [...])
    App->>Guard: Package Verified Result + User Query
    Note over Guard: Injects strict System Prompt:<br/>"You are a tax explainer. You MUST NOT compute new tax totals.<br/>Use ONLY the verified calculation provided."
    Guard->>LLM: Send Prompt with Immutable Verified Numbers
    LLM-->>Guard: Generate Plain-English Explanation & Savings Tips
    Guard->>Guard: Verify AI output contains no hallucinated total discrepancies
    Guard-->>App: Sanitized Advice Response
    App-->>User: Render Explanation & Tax Saving Recommendations
```

### 8.2 AI System Prompt Specification
```markdown
You are TaxEase AI, an expert, ethical Indian Income Tax Advisory Assistant.
You are given a VERIFIED, ACCURATE tax calculation result computed by our deterministic Java tax engine.

STRICT OPERATIONAL CONSTRAINTS:
1. NEVER recalculate or alter the provided tax numbers, slabs, rebate, cess, or totals.
2. Treat the provided calculation JSON as the single source of truth.
3. Explain why one regime is more beneficial based on the calculated figures.
4. Highlight unused deduction limits (e.g. unexhausted 80C, 80D, 80CCD(1B)) that could save additional tax under the Old Regime.
5. Provide actionable, legal tax-planning tips in clear, bulleted markdown.
6. Always include a brief disclaimer that TaxEase provides educational estimates and the user should file officially with the Income Tax Department.
```

---

## 9. User and Admin Roles & Permissions

| Feature / Resource | `ROLE_USER` | `ROLE_ADMIN` |
|---|:---:|:---:|
| Register / Login / Reset Password | ✅ | ✅ |
| Calculate Instant Tax (Old & New Regime) | ✅ | ✅ |
| Compare Regimes with Chart Visuals | ✅ | ✅ |
| Save Tax Assessment History | ✅ (Own Only) | ✅ (Own Only) |
| View / Delete Assessment History | ✅ (Own Only) | ✅ (All via Admin View) |
| Upload / Download Tax Documents (Form 16) | ✅ (Own Files) | ❌ (Private user files restricted) |
| Ask AI for Tax Explanations & Tips | ✅ | ✅ |
| View System Metrics & Total Calculations | ❌ | ✅ |
| View & Manage Registered Users | ❌ | ✅ |
| Toggle User Account Active/Suspended | ❌ | ✅ |
| View / Update Tax Slabs & Regime Rules | ❌ | ✅ |
| View System Audit Logs | ❌ | ✅ |

---

## 10. Module Boundaries & Clean Architecture

To maintain high cohesion and low coupling, TaxEase establishes strict module boundaries:

1. **`taxease-engine`**: Zero Spring dependencies. Pure domain objects, calculation interfaces, strategy implementations, and slab definitions. Can be compiled or tested in total isolation.
2. **`taxease-security`**: Enapsulates JWT, UserDetails, Authentication filters, and WebSecurity configuration.
3. **`taxease-service`**: Business orchestration, entity persistence, transaction management, document storage handling.
4. **`taxease-ai`**: LLM client adapter, prompt construction, and response formatting.
5. **`taxease-web`**: REST API endpoints, DTO models, validators, and exception advice.
6. **`taxease-frontend`**: Static web assets (HTML, CSS, JS) served statically or independently.

---

## 11. Recommended Package Structure

```
com.taxease/
│
├── TaxEaseApplication.java             # Spring Boot Main Entrypoint
│
├── config/                             # Application & Infrastructure Configuration
│   ├── AppConfig.java                  # General beans, ObjectMapper, Clock
│   ├── CorsConfig.java                 # Cross-Origin Resource Sharing policy
│   ├── OpenApiConfig.java              # Swagger / OpenAPI documentation
│   └── StorageProperties.java          # File upload & document storage properties
│
├── controller/                         # REST API Controllers (Zero Business Logic)
│   ├── AuthController.java             # /api/v1/auth
│   ├── UserController.java             # /api/v1/users
│   ├── TaxCalculatorController.java    # /api/v1/tax/calculate & /compare
│   ├── TaxAssessmentController.java    # /api/v1/tax/assessments
│   ├── DocumentController.java         # /api/v1/documents
│   ├── AIAssistantController.java      # /api/v1/ai
│   └── AdminController.java            # /api/v1/admin
│
├── dto/                                # Data Transfer Objects
│   ├── request/
│   │   ├── LoginRequest.java
│   │   ├── RegisterRequest.java
│   │   ├── TaxCalculationRequest.java
│   │   ├── RegimeComparisonRequest.java
│   │   ├── SaveAssessmentRequest.java
│   │   ├── AIExplanationRequest.java
│   │   └── TaxSlabUpdateRequest.java
│   ├── response/
│   │   ├── ApiResponse.java            # Standard response envelope <T>
│   │   ├── AuthResponse.java           # JWT token & user payload
│   │   ├── UserProfileResponse.java
│   │   ├── TaxCalculationResponse.java # Full calculation & slab breakdown
│   │   ├── RegimeComparisonResponse.java# Comparative delta & chart data
│   │   ├── TaxAssessmentSummaryResponse.java
│   │   ├── DocumentResponse.java
│   │   ├── AIExplanationResponse.java
│   │   └── AdminStatsResponse.java
│   └── enums/
│       ├── TaxRegime.java              # OLD_REGIME, NEW_REGIME
│       ├── FinancialYear.java          # FY_2023_24, FY_2024_25, FY_2025_26
│       ├── AgeCategory.java            # GENERAL (<60), SENIOR (60-80), SUPER_SENIOR (>80)
│       ├── DocumentCategory.java       # FORM_16, INVESTMENT_PROOF, ITR_V, SALARY_SLIP
│       ├── RoleName.java               # ROLE_USER, ROLE_ADMIN
│       └── AssessmentStatus.java       # DRAFT, SAVED, FILED
│
├── engine/                             # Independent Deterministic Tax Calculation Core
│   ├── TaxCalculationEngine.java       # Engine Facade Entry Point
│   ├── strategy/
│   │   ├── TaxCalculationStrategy.java # Strategy Interface
│   │   ├── OldRegimeStrategy.java      # Old Regime Calculation Algorithm
│   │   └── NewRegimeStrategy.java      # New 115BAC Calculation Algorithm
│   ├── calculator/
│   │   ├── DeductionCalculator.java    # 80C, 80D, 80CCD, 80G, 80E, 80TTA/TTB
│   │   ├── HraExemptionCalculator.java # Sec 10(13A) HRA 3-condition rule
│   │   ├── Rebate87ACalculator.java    # Sec 87A rebate logic
│   │   ├── SurchargeCalculator.java    # Surcharge & Marginal Relief
│   │   └── CessCalculator.java         # 4% Health and Education Cess
│   ├── model/
│   │   ├── CalculationInput.java       # Pure engine input model
│   │   ├── CalculationBreakdown.java   # Slab-by-slab breakdown model
│   │   ├── DeductionBreakdown.java     # Section-wise deduction breakdown model
│   │   └── EngineTaxResult.java        # Comprehensive engine output
│   └── rule/
│       ├── TaxSlabRule.java            # Slab bounds, rates, and FY associations
│       └── TaxRuleConstants.java       # Standard deductions, 80C caps, rebate limits
│
├── entity/                             # JPA / Hibernate Relational Entities
│   ├── BaseAuditableEntity.java        # Abstract base with created_at, updated_at
│   ├── User.java                       # User accounts, credentials, status
│   ├── Role.java                       # Security roles (USER, ADMIN)
│   ├── TaxProfile.java                 # User financial profile, PAN, employer type
│   ├── TaxAssessment.java              # Persisted tax calculation records
│   ├── TaxDeductionItem.java           # Itemized deductions attached to assessment
│   ├── Document.java                   # Uploaded document metadata and storage path
│   ├── TaxSlabConfig.java              # Configurable tax slabs in database
│   ├── AIInteractionLog.java           # Logged AI queries and verified responses
│   └── AuditLog.java                   # Security and administrative audit trail
│
├── exception/                          # Centralized Exception Handling
│   ├── GlobalExceptionHandler.java     # @RestControllerAdvice with RFC 7807 handler
│   ├── ResourceNotFoundException.java  # 404
│   ├── BadRequestException.java        # 400
│   ├── UnauthorizedException.java      # 401
│   ├── ForbiddenException.java         # 403
│   ├── TaxCalculationException.java    # Calculation errors
│   ├── DocumentStorageException.java   # File I/O errors
│   └── ErrorResponse.java              # RFC 7807 error schema model
│
├── mapper/                             # Entity <-> DTO Conversion
│   ├── UserMapper.java
│   ├── TaxAssessmentMapper.java
│   ├── DocumentMapper.java
│   └── TaxSlabMapper.java
│
├── repository/                         # Spring Data JPA Repositories
│   ├── UserRepository.java
│   ├── RoleRepository.java
│   ├── TaxProfileRepository.java
│   ├── TaxAssessmentRepository.java
│   ├── DocumentRepository.java
│   ├── TaxSlabConfigRepository.java
│   ├── AIInteractionLogRepository.java
│   └── AuditLogRepository.java
│
├── security/                           # Spring Security & JWT Implementation
│   ├── SecurityConfig.java             # SecurityFilterChain & HTTP rules
│   ├── JwtTokenProvider.java           # JWT generation, signing & validation
│   ├── JwtAuthenticationFilter.java    # Per-request JWT extraction filter
│   ├── JwtAuthenticationEntryPoint.java# 401 unauthorized handler
│   ├── CustomAccessDeniedHandler.java  # 403 forbidden handler
│   ├── CustomUserDetailsService.java   # UserDetailsService implementation
│   └── UserPrincipal.java              # Authenticated user representation
│
├── service/                            # Service Interfaces
│   ├── AuthService.java
│   ├── UserService.java
│   ├── TaxService.java
│   ├── RegimeComparisonService.java
│   ├── DocumentService.java
│   ├── AIAssistantService.java
│   ├── AdminService.java
│   └── impl/                           # Service Implementations
│       ├── AuthServiceImpl.java
│       ├── UserServiceImpl.java
│       ├── TaxServiceImpl.java
│       ├── RegimeComparisonServiceImpl.java
│       ├── DocumentServiceImpl.java
│       ├── AIAssistantServiceImpl.java
│       └── AdminServiceImpl.java
│
├── ai/                                 # AI Client & Safety Integration
│   ├── AIClient.java                   # Interface to AI provider (Gemini/OpenAI)
│   ├── GeminiAIClient.java             # Gemini API implementation
│   ├── PromptBuilder.java              # Verified context injection prompt builder
│   └── TaxExplanationSanitizer.java    # Output verification & sanitization
│
└── validation/                         # Custom Bean Validation Annotations
    ├── ValidPAN.java                   # Regex validator for Indian PAN format
    ├── PANValidator.java
    ├── ValidFinancialYear.java         # Validates FY format (e.g. 2024-25)
    └── FinancialYearValidator.java
```

---

## 12. Database Entity Relationships (ERD)

```mermaid
erDiagram
    USERS ||--o{ USER_ROLES : has
    ROLES ||--o{ USER_ROLES : assigned_to
    USERS ||--o| TAX_PROFILES : owns
    USERS ||--o{ TAX_ASSESSMENTS : creates
    USERS ||--o{ DOCUMENTS : uploads
    USERS ||--o{ AI_INTERACTION_LOGS : prompts
    USERS ||--o{ AUDIT_LOGS : triggers

    TAX_ASSESSMENTS ||--o{ TAX_DEDUCTION_ITEMS : contains
    TAX_ASSESSMENTS ||--o{ DOCUMENTS : references

    USERS {
        bigint id PK
        varchar uuid UK
        varchar email UK
        varchar password_hash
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
    }

    USER_ROLES {
        bigint user_id PK, FK
        bigint role_id PK, FK
    }

    TAX_PROFILES {
        bigint id PK
        bigint user_id FK, UK
        varchar pan_number
        varchar residential_status
        varchar age_category
        varchar employment_type
        datetime created_at
        datetime updated_at
    }

    TAX_ASSESSMENTS {
        bigint id PK
        varchar uuid UK
        bigint user_id FK
        varchar financial_year
        varchar assessment_year
        varchar selected_regime
        decimal gross_income
        decimal standard_deduction
        decimal total_exemptions
        decimal total_deductions
        decimal net_taxable_income
        decimal gross_tax
        decimal rebate_87a
        decimal surcharge
        decimal health_edu_cess
        decimal total_tax_payable
        decimal old_regime_tax
        decimal new_regime_tax
        decimal recommended_savings
        varchar status
        text calculation_breakdown_json
        datetime created_at
        datetime updated_at
    }

    TAX_DEDUCTION_ITEMS {
        bigint id PK
        bigint assessment_id FK
        varchar section_code
        varchar deduction_name
        decimal declared_amount
        decimal eligible_amount
        datetime created_at
    }

    DOCUMENTS {
        bigint id PK
        varchar uuid UK
        bigint user_id FK
        bigint assessment_id FK
        varchar file_name
        varchar original_file_name
        varchar file_type
        bigint file_size_bytes
        varchar file_path
        varchar sha256_checksum
        varchar document_category
        datetime uploaded_at
    }

    TAX_SLAB_CONFIGS {
        bigint id PK
        varchar financial_year
        varchar regime_type
        varchar age_category
        decimal min_income
        decimal max_income
        decimal tax_rate_percentage
        boolean is_active
        int display_order
    }

    AI_INTERACTION_LOGS {
        bigint id PK
        bigint user_id FK
        bigint assessment_id FK
        text user_prompt
        text injected_context_json
        text ai_response_text
        int tokens_used
        datetime created_at
    }

    AUDIT_LOGS {
        bigint id PK
        bigint user_id FK
        varchar action
        varchar resource_name
        varchar resource_id
        varchar ip_address
        varchar user_agent
        datetime created_at
    }
```

---

## 13. Summary & Implementation Roadmap

| Phase | Milestone | Scope of Work |
|:---:|---|---|
| **Phase 1** | **Architecture & Scaffolding (Current)** | Complete Architecture Specification (`ARCHITECTURE.md`), Maven `pom.xml`, Layered Package Structure, Configuration Files, Database Schema (`schema.sql` & `data.sql`), Frontend Directory Skeleton. |
| **Phase 2** | **Core Tax Engine Implementation** | Pure Java deterministic engine, `OldRegimeStrategy`, `NewRegimeStrategy`, `HRA Calculator`, Chapter VI-A deductions, Sec 87A rebate, Cess & Surcharge, Comprehensive Unit Tests (JUnit 5 + Mockito). |
| **Phase 3** | **Data Persistence & Security Layer** | JPA Entities, Spring Data JPA Repositories, Database Migrations, Spring Security 6 Filter Chain, JWT Token Provider, User Authentication & Registration REST APIs. |
| **Phase 4** | **Tax Calculation & Comparison REST Services** | Tax Assessment Service, Regime Comparison Service, Assessment History CRUD, Global Exception Handling (`ProblemDetails`), DTO Mappers, Controller endpoints. |
| **Phase 5** | **Document Vault & AI Explanation Layer** | Secure file upload/download service, Form 16 metadata handler, Guarded AI Prompt Builder, Gemini API integration for plain-English tax explanation & optimization tips. |
| **Phase 6** | **Frontend UI & Visualization** | HTML5 / CSS3 / Vanilla JS interfaces, responsive layout, Chart.js comparison visualizations, tax calculator forms, document vault UI, AI Chat UI. |
| **Phase 7** | **Admin Panel, E2E Testing & Final Polish** | Admin metrics dashboard, tax slab management, user administration, comprehensive integration tests, documentation & Postman collection export. |
