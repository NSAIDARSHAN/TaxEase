package com.taxease.repository;

import com.taxease.entity.DeductionRule;
import com.taxease.entity.FinancialYear;
import com.taxease.entity.TaxRegime;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface DeductionRuleRepository extends JpaRepository<DeductionRule, Long> {

    List<DeductionRule> findByFinancialYearAndIsActiveTrueOrderByDisplayOrderAsc(FinancialYear financialYear);

    List<DeductionRule> findByFinancialYearAndTaxRegimeAndIsActiveTrueOrderByDisplayOrderAsc(
            FinancialYear financialYear, TaxRegime taxRegime);

    Optional<DeductionRule> findByFinancialYearAndTaxRegimeAndSectionCodeAndIsActiveTrue(
            FinancialYear financialYear, TaxRegime taxRegime, String sectionCode);

    Optional<DeductionRule> findByFinancialYearAndSectionCodeAndIsActiveTrue(
            FinancialYear financialYear, String sectionCode);
}
