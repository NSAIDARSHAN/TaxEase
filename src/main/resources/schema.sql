-- =============================================================================
-- TaxEase Database Schema (MySQL 8.0)
-- 3rd Normal Form (3NF) relational design with full foreign key constraints
-- =============================================================================

CREATE TABLE IF NOT EXISTS roles (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(50) NOT NULL UNIQUE,
    description VARCHAR(255),
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS users (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    uuid VARCHAR(36) NOT NULL UNIQUE,
    email VARCHAR(100) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    full_name VARCHAR(100) NOT NULL,
    phone_number VARCHAR(15),
    is_active BOOLEAN DEFAULT TRUE,
    is_verified BOOLEAN DEFAULT FALSE,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_users_email (email),
    INDEX idx_users_uuid (uuid)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS user_roles (
    user_id BIGINT NOT NULL,
    role_id BIGINT NOT NULL,
    PRIMARY KEY (user_id, role_id),
    CONSTRAINT fk_user_roles_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    CONSTRAINT fk_user_roles_role FOREIGN KEY (role_id) REFERENCES roles(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS tax_profiles (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL UNIQUE,
    pan_number VARCHAR(10),
    date_of_birth DATE,
    residential_status VARCHAR(30) DEFAULT 'RESIDENT_INDIVIDUAL',
    age_category VARCHAR(30) DEFAULT 'GENERAL',
    employment_type VARCHAR(30) DEFAULT 'SALARIED',
    default_regime VARCHAR(20) DEFAULT 'NEW_REGIME',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_tax_profiles_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    INDEX idx_tax_profiles_pan (pan_number)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS tax_assessments (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    uuid VARCHAR(36) NOT NULL UNIQUE,
    user_id BIGINT NOT NULL,
    financial_year VARCHAR(10) NOT NULL,
    assessment_year VARCHAR(10) NOT NULL,
    selected_regime VARCHAR(20) NOT NULL,
    gross_income DECIMAL(14, 2) NOT NULL DEFAULT 0.00,
    salary_income DECIMAL(14, 2) DEFAULT 0.00,
    other_income DECIMAL(14, 2) DEFAULT 0.00,
    house_property_income DECIMAL(14, 2) DEFAULT 0.00,
    capital_gains_income DECIMAL(14, 2) DEFAULT 0.00,
    standard_deduction DECIMAL(14, 2) DEFAULT 0.00,
    total_exemptions DECIMAL(14, 2) DEFAULT 0.00,
    total_deductions DECIMAL(14, 2) DEFAULT 0.00,
    net_taxable_income DECIMAL(14, 2) NOT NULL DEFAULT 0.00,
    gross_tax DECIMAL(14, 2) NOT NULL DEFAULT 0.00,
    rebate_87a DECIMAL(14, 2) DEFAULT 0.00,
    surcharge DECIMAL(14, 2) DEFAULT 0.00,
    health_edu_cess DECIMAL(14, 2) DEFAULT 0.00,
    total_tax_payable DECIMAL(14, 2) NOT NULL DEFAULT 0.00,
    old_regime_tax DECIMAL(14, 2) DEFAULT 0.00,
    new_regime_tax DECIMAL(14, 2) DEFAULT 0.00,
    recommended_savings DECIMAL(14, 2) DEFAULT 0.00,
    status VARCHAR(20) DEFAULT 'SAVED',
    calculation_breakdown_json LONGTEXT,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_tax_assessments_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    INDEX idx_tax_assessments_user_fy (user_id, financial_year)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS tax_deduction_items (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    assessment_id BIGINT NOT NULL,
    section_code VARCHAR(30) NOT NULL,
    deduction_name VARCHAR(100) NOT NULL,
    declared_amount DECIMAL(14, 2) NOT NULL DEFAULT 0.00,
    eligible_amount DECIMAL(14, 2) NOT NULL DEFAULT 0.00,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_deduction_items_assessment FOREIGN KEY (assessment_id) REFERENCES tax_assessments(id) ON DELETE CASCADE,
    INDEX idx_deduction_assessment (assessment_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS documents (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    uuid VARCHAR(36) NOT NULL UNIQUE,
    user_id BIGINT NOT NULL,
    assessment_id BIGINT NULL,
    file_name VARCHAR(255) NOT NULL,
    original_file_name VARCHAR(255) NOT NULL,
    file_type VARCHAR(100) NOT NULL,
    file_size_bytes BIGINT NOT NULL,
    file_path VARCHAR(500) NOT NULL,
    sha256_checksum VARCHAR(64) NOT NULL,
    document_category VARCHAR(50) NOT NULL,
    uploaded_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_documents_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    CONSTRAINT fk_documents_assessment FOREIGN KEY (assessment_id) REFERENCES tax_assessments(id) ON DELETE SET NULL,
    INDEX idx_documents_user (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS tax_slab_configs (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    financial_year VARCHAR(10) NOT NULL,
    regime_type VARCHAR(20) NOT NULL,
    age_category VARCHAR(30) NOT NULL DEFAULT 'GENERAL',
    min_income DECIMAL(14, 2) NOT NULL,
    max_income DECIMAL(14, 2) NULL,
    tax_rate_percentage DECIMAL(5, 2) NOT NULL,
    is_active BOOLEAN DEFAULT TRUE,
    display_order INT DEFAULT 1,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_tax_slabs_lookup (financial_year, regime_type, age_category)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS ai_interaction_logs (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    assessment_id BIGINT NULL,
    user_prompt TEXT NOT NULL,
    injected_context_json LONGTEXT NOT NULL,
    ai_response_text LONGTEXT NOT NULL,
    tokens_used INT DEFAULT 0,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_ai_logs_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    INDEX idx_ai_logs_user (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS audit_logs (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NULL,
    action VARCHAR(100) NOT NULL,
    resource_name VARCHAR(100) NOT NULL,
    resource_id VARCHAR(100),
    ip_address VARCHAR(45),
    user_agent VARCHAR(255),
    details TEXT,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_audit_user (user_id),
    INDEX idx_audit_action (action)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
