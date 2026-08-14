# TaxEase - Personal Tax Management & AI Advisor

**TaxEase** is an enterprise-grade full-stack web application designed for personal income tax estimation, regime comparison (Old vs. New Section 115BAC), historical tax tracking, secure document storage, and AI-assisted tax explanation.

---

## 🏛️ Key Architectural Features

1. **Deterministic Java Tax Engine**: Completely independent from the web and frontend layers. Implements Indian Income Tax slabs (FY 2024-25 / FY 2025-26), Chapter VI-A deductions (80C, 80D, 80CCD, 80E, 80G, 80TTA), Section 10(13A) HRA calculations, Section 87A rebates, and 4% Health & Education cess.
2. **Guarded AI Layer**: AI functions strictly as an educational advisor and explainer. Calculations are executed by the verified Java engine first; the AI is constrained by strict guardrails and prompt boundaries against hallucinating or altering calculation totals.
3. **Stateless Security**: Spring Security 6 with JWT authentication, BCrypt password encryption, and Role-Based Access Control (`ROLE_USER` and `ROLE_ADMIN`).
4. **Lightweight Modern Frontend**: High-performance UI built with HTML5, CSS3 design tokens, Vanilla JavaScript ES6 modules, Bootstrap grid utilities, and Chart.js analytics.

---

## 📁 Project Structure

```
TaxEase/
├── ARCHITECTURE.md                  # Comprehensive 12-section technical architecture specification
├── pom.xml                          # Maven build definition (Spring Boot 3.3.4, Java 17+)
├── src/
│   ├── main/
│   │   ├── java/com/taxease/
│   │   │   ├── TaxEaseApplication.java
│   │   │   ├── config/              # Security, CORS, storage, and OpenAPI configs
│   │   │   ├── controller/          # REST endpoints (Zero business logic)
│   │   │   ├── dto/                 # Request & Response envelopes, Enums
│   │   │   ├── engine/              # Isolated deterministic calculation engine
│   │   │   │   ├── strategy/        # TaxCalculationStrategy (Old vs New Regime)
│   │   │   │   ├── calculator/      # Deduction, HRA, Rebate, Surcharge calculators
│   │   │   │   ├── model/           # Engine-specific models
│   │   │   │   └── rule/            # Slab rules and constants
│   │   │   ├── entity/              # JPA / Hibernate entities (3NF normalized)
│   │   │   ├── exception/           # Global RFC 7807 ProblemDetails handlers
│   │   │   ├── mapper/              # Entity <-> DTO conversion
│   │   │   ├── repository/          # Spring Data JPA repositories
│   │   │   ├── security/            # JWT filters, UserDetails, and Auth entrypoints
│   │   │   ├── service/             # Business services and interfaces
│   │   │   ├── ai/                  # AI client adapter, prompt builder, sanitizers
│   │   │   └── validation/          # Custom Bean Validation constraints
│   │   └── resources/
│   │       ├── application.yml      # Base application configuration
│   │       ├── application-dev.yml  # Development profile (MySQL & Hibernate logging)
│   │       ├── schema.sql           # MySQL 8.0 schema definition
│   │       ├── data.sql             # Default seed data (Roles & Tax Slabs)
│   │       └── static/              # Frontend static web application
│   │           ├── index.html       # Landing page portal
│   │           ├── css/             # CSS design tokens & stylesheets
│   │           ├── js/              # Vanilla JS modules (api.js, auth.js, etc.)
│   │           └── pages/           # Application views
│   └── test/                        # Unit & Integration tests (JUnit 5, Mockito)
```

---

## 🛠️ Technology Stack

* **Backend**: Java 17+, Spring Boot 3.x, Spring Web, Spring Data JPA, Spring Security, Hibernate, Bean Validation, Maven.
* **Database**: MySQL 8.0.
* **Frontend**: HTML5, CSS3 (Custom Design System), Vanilla JavaScript (ES6+), Bootstrap Grid, Chart.js, Fetch API.
* **Testing**: JUnit 5, Mockito, Spring Security Test, H2 In-Memory DB (test profile).

---

## 📖 Architecture Specification

For exhaustive details on mathematical models, slab tables, ER diagrams, REST API endpoints, and security sequences, consult [ARCHITECTURE.md](file:///c:/Users/darsh/OneDrive/Desktop/TaxEase/ARCHITECTURE.md).
