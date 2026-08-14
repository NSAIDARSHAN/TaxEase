package com.taxease.repository;

import com.taxease.entity.TaxCalculation;
import com.taxease.entity.TaxCalculationDetail;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface TaxCalculationDetailRepository extends JpaRepository<TaxCalculationDetail, Long> {

    List<TaxCalculationDetail> findByTaxCalculationOrderByOrderIndexAsc(TaxCalculation taxCalculation);
}
