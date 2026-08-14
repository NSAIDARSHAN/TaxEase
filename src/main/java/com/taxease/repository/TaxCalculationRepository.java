package com.taxease.repository;

import com.taxease.entity.FinancialYear;
import com.taxease.entity.TaxCalculation;
import com.taxease.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface TaxCalculationRepository extends JpaRepository<TaxCalculation, Long>, JpaSpecificationExecutor<TaxCalculation> {

    Optional<TaxCalculation> findByUuid(String uuid);

    Optional<TaxCalculation> findByUuidAndUser(String uuid, User user);

    List<TaxCalculation> findByUserOrderByCreatedAtDesc(User user);

    List<TaxCalculation> findByUserAndFinancialYearOrderByCreatedAtDesc(User user, FinancialYear financialYear);

    Optional<TaxCalculation> findTopByUserAndFinancialYearAndIsFinalAssessmentTrue(User user, FinancialYear financialYear);
}
