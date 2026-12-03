package com.pharmacy.core.service;

import com.pharmacy.core.entity.AuditLog;
import com.pharmacy.core.entity.User;
import com.pharmacy.core.exception.ResourceNotFoundException;
import com.pharmacy.core.repository.AuditLogRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
public class AuditLogService {

    private final AuditLogRepository auditLogRepository;

    public AuditLogService(AuditLogRepository auditLogRepository) {
        this.auditLogRepository = auditLogRepository;
    }

    public AuditLog log(
            User user,
            String action,
            String entityName,
            UUID entityId,
            String details) {

        AuditLog auditLog = new AuditLog();

        auditLog.setUser(user);
        auditLog.setAction(action);
        auditLog.setEntityName(entityName);
        auditLog.setEntityId(entityId);
        auditLog.setDetails(details);
        auditLog.setCreatedAt(LocalDateTime.now());

        return auditLogRepository.save(auditLog);
    }

    public AuditLog createAuditLog(AuditLog auditLog) {
        auditLog.setAuditLogId(null);

        if (auditLog.getCreatedAt() == null) {
            auditLog.setCreatedAt(LocalDateTime.now());
        }

        return auditLogRepository.save(auditLog);
    }

    public List<AuditLog> getAllAuditLogs() {
        return auditLogRepository.findAll();
    }

    public AuditLog getAuditLogById(UUID id) {
        return auditLogRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Audit log not found"));
    }

    public List<AuditLog> getAuditLogsByUser(UUID userId) {
        return auditLogRepository.findByUser_UserId(userId);
    }

    public List<AuditLog> getAuditLogsByEntity(String entityName) {
        return auditLogRepository.findByEntityName(entityName);
    }

    public List<AuditLog> getAuditLogsByAction(String action) {
        return auditLogRepository.findByAction(action);
    }
}