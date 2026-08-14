package com.taxease.repository;

import com.taxease.entity.AuditLog;
import com.taxease.entity.User;
import com.taxease.entity.enums.AuditActionType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface AuditLogRepository extends JpaRepository<AuditLog, Long> {

    List<AuditLog> findByUserOrderByCreatedAtDesc(User user);

    List<AuditLog> findByActionOrderByCreatedAtDesc(AuditActionType action);

    List<AuditLog> findTop100ByOrderByCreatedAtDesc();
}
