package com.taxease.repository;

import com.taxease.dto.enums.AgeCategory;
import com.taxease.entity.FinancialYear;
import com.taxease.entity.TaxRegime;
import com.taxease.entity.TaxSlab;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface TaxSlabRepository extends JpaRepository<TaxSlab, Long> {

    List<TaxSlab> findByFinancialYearAndTaxRegimeAndAgeCategoryAndIsActiveTrueOrderByDisplayOrderAsc(
            FinancialYear financialYear, TaxRegime taxRegime, AgeCategory ageCategory);

    List<TaxSlab> findByFinancialYearAndTaxRegimeAndIsActiveTrueOrderByDisplayOrderAsc(
            FinancialYear financialYear, TaxRegime taxRegime);
}
