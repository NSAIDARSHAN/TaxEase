package com.taxease.repository;

import com.taxease.entity.Deduction;
import com.taxease.entity.FinancialYear;
import com.taxease.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface DeductionRepository extends JpaRepository<Deduction, Long> {

    List<Deduction> findByUserAndFinancialYear(User user, FinancialYear financialYear);

    List<Deduction> findByUser(User user);

    void deleteByUserAndFinancialYear(User user, FinancialYear financialYear);
}
