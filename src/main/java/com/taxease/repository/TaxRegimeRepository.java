package com.taxease.repository;

import com.taxease.entity.TaxRegime;
import com.taxease.entity.enums.RegimeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface TaxRegimeRepository extends JpaRepository<TaxRegime, Long> {

    Optional<TaxRegime> findByRegimeCode(RegimeType regimeCode);

    List<TaxRegime> findByIsActiveTrue();
}
