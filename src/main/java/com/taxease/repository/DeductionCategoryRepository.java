package com.taxease.repository;

import com.taxease.entity.DeductionCategory;
import com.taxease.entity.enums.ApplicableRegime;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface DeductionCategoryRepository extends JpaRepository<DeductionCategory, Long> {

    Optional<DeductionCategory> findBySectionCode(String sectionCode);

    List<DeductionCategory> findByApplicableRegimeInOrderByDisplayOrderAsc(List<ApplicableRegime> regimes);

    List<DeductionCategory> findAllByOrderByDisplayOrderAsc();
}
