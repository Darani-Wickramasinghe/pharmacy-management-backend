package com.pharmacy.core.repository;

import com.pharmacy.core.entity.AuditLog;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface AuditLogRepository extends JpaRepository<AuditLog, UUID> {

    List<AuditLog> findByUser_UserId(UUID userId);

    List<AuditLog> findByEntityName(String entityName);

    List<AuditLog> findByAction(String action);
}