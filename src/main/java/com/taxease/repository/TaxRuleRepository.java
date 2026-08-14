package com.taxease.repository;

import com.taxease.entity.FinancialYear;
import com.taxease.entity.TaxRegime;
import com.taxease.entity.TaxRule;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface TaxRuleRepository extends JpaRepository<TaxRule, Long> {

    List<TaxRule> findByFinancialYearAndIsActiveTrue(FinancialYear financialYear);

    Optional<TaxRule> findByFinancialYearAndTaxRegimeAndRuleKeyAndIsActiveTrue(
            FinancialYear financialYear, TaxRegime taxRegime, String ruleKey);

    Optional<TaxRule> findByFinancialYearAndRuleKeyAndIsActiveTrue(
            FinancialYear financialYear, String ruleKey);
}
