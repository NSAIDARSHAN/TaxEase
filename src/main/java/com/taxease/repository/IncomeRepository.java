package com.taxease.repository;

import com.taxease.entity.FinancialYear;
import com.taxease.entity.Income;
import com.taxease.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface IncomeRepository extends JpaRepository<Income, Long> {

    List<Income> findByUserAndFinancialYear(User user, FinancialYear financialYear);

    List<Income> findByUser(User user);

    void deleteByUserAndFinancialYear(User user, FinancialYear financialYear);
}
