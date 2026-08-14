-- =============================================================================
-- TaxEase Seed Data (Roles & Default Tax Slabs for FY 2024-25 / 2025-26)
-- =============================================================================

-- Seed System Roles
INSERT INTO roles (name, description) VALUES
('ROLE_USER', 'Standard registered user with access to personal tax calculations and documents')
ON DUPLICATE KEY UPDATE description=VALUES(description);

INSERT INTO roles (name, description) VALUES
('ROLE_ADMIN', 'System administrator with user and tax rule management access')
ON DUPLICATE KEY UPDATE description=VALUES(description);

-- Seed New Tax Regime (Section 115BAC) Slabs for FY 2024-25
INSERT INTO tax_slab_configs (financial_year, regime_type, age_category, min_income, max_income, tax_rate_percentage, is_active, display_order) VALUES
('2024-25', 'NEW_REGIME', 'GENERAL', 0.00, 300000.00, 0.00, true, 1),
('2024-25', 'NEW_REGIME', 'GENERAL', 300000.01, 700000.00, 5.00, true, 2),
('2024-25', 'NEW_REGIME', 'GENERAL', 700000.01, 1000000.00, 10.00, true, 3),
('2024-25', 'NEW_REGIME', 'GENERAL', 1000000.01, 1200000.00, 15.00, true, 4),
('2024-25', 'NEW_REGIME', 'GENERAL', 1200000.01, 1500000.00, 20.00, true, 5),
('2024-25', 'NEW_REGIME', 'GENERAL', 1500000.01, NULL, 30.00, true, 6);

-- Seed Old Tax Regime Slabs for FY 2024-25 (General Category: Age < 60)
INSERT INTO tax_slab_configs (financial_year, regime_type, age_category, min_income, max_income, tax_rate_percentage, is_active, display_order) VALUES
('2024-25', 'OLD_REGIME', 'GENERAL', 0.00, 250000.00, 0.00, true, 1),
('2024-25', 'OLD_REGIME', 'GENERAL', 250000.01, 500000.00, 5.00, true, 2),
('2024-25', 'OLD_REGIME', 'GENERAL', 500000.01, 1000000.00, 20.00, true, 3),
('2024-25', 'OLD_REGIME', 'GENERAL', 1000000.01, NULL, 30.00, true, 4);

-- Seed Old Tax Regime Slabs for Senior Citizens (Age 60 - 80)
INSERT INTO tax_slab_configs (financial_year, regime_type, age_category, min_income, max_income, tax_rate_percentage, is_active, display_order) VALUES
('2024-25', 'OLD_REGIME', 'SENIOR', 0.00, 300000.00, 0.00, true, 1),
('2024-25', 'OLD_REGIME', 'SENIOR', 300000.01, 500000.00, 5.00, true, 2),
('2024-25', 'OLD_REGIME', 'SENIOR', 500000.01, 1000000.00, 20.00, true, 3),
('2024-25', 'OLD_REGIME', 'SENIOR', 1000000.01, NULL, 30.00, true, 4);

-- Seed Old Tax Regime Slabs for Super Senior Citizens (Age > 80)
INSERT INTO tax_slab_configs (financial_year, regime_type, age_category, min_income, max_income, tax_rate_percentage, is_active, display_order) VALUES
('2024-25', 'OLD_REGIME', 'SUPER_SENIOR', 0.00, 500000.00, 0.00, true, 1),
('2024-25', 'OLD_REGIME', 'SUPER_SENIOR', 500000.01, 1000000.00, 20.00, true, 2),
('2024-25', 'OLD_REGIME', 'SUPER_SENIOR', 1000000.01, NULL, 30.00, true, 3);
