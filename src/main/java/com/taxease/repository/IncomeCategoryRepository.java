package com.taxease.repository;

import com.taxease.entity.IncomeCategory;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface IncomeCategoryRepository extends JpaRepository<IncomeCategory, Long> {

    Optional<IncomeCategory> findByCategoryCode(String categoryCode);

    List<IncomeCategory> findAllByOrderByDisplayOrderAsc();
}
