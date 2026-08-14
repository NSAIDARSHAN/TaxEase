package com.taxease.repository;

import com.taxease.entity.TaxComponent;
import com.taxease.entity.enums.TaxComponentType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface TaxComponentRepository extends JpaRepository<TaxComponent, Long> {

    Optional<TaxComponent> findByComponentCode(String componentCode);

    List<TaxComponent> findByComponentType(TaxComponentType componentType);
}
