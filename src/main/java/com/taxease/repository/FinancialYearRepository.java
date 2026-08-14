package com.taxease.repository;

import com.taxease.entity.FinancialYear;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface FinancialYearRepository extends JpaRepository<FinancialYear, Long> {

    Optional<FinancialYear> findByYearCode(String yearCode);

    Optional<FinancialYear> findByIsCurrentTrue();

    List<FinancialYear> findByIsFilingActiveTrueOrderByYearCodeDesc();
}
