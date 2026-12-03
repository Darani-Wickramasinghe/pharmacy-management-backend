package com.pharmacy.core.controller;

import com.pharmacy.core.entity.AuditLog;
import com.pharmacy.core.service.AuditLogService;
import com.pharmacy.core.service.CurrentUserService;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/audit-logs")
public class AuditLogController {

    private final AuditLogService auditLogService;
    private final CurrentUserService currentUserService;

    public AuditLogController(
            AuditLogService auditLogService,
            CurrentUserService currentUserService) {

        this.auditLogService = auditLogService;
        this.currentUserService = currentUserService;
    }

    @GetMapping
    public List<AuditLog> getAllAuditLogs() {
        return auditLogService.getAllAuditLogs();
    }

    @GetMapping("/{id}")
    public AuditLog getAuditLogById(@PathVariable UUID id) {
        return auditLogService.getAuditLogById(id);
    }

    @GetMapping("/user/{userId}")
    public List<AuditLog> getAuditLogsByUser(
            @PathVariable UUID userId) {
        return auditLogService.getAuditLogsByUser(userId);
    }

    @GetMapping("/entity/{entityName}")
    public List<AuditLog> getAuditLogsByEntity(
            @PathVariable String entityName) {
        return auditLogService.getAuditLogsByEntity(entityName);
    }

    @GetMapping("/action/{action}")
    public List<AuditLog> getAuditLogsByAction(
            @PathVariable String action) {
        return auditLogService.getAuditLogsByAction(action);
    }

    // The user on a log entry is always the logged-in user.
    @PostMapping
    public AuditLog createAuditLog(@RequestBody AuditLog auditLog) {
        auditLog.setUser(currentUserService.getCurrentUser());
        return auditLogService.createAuditLog(auditLog);
    }
}
