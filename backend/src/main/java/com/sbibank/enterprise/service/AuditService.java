package com.sbibank.enterprise.service;

import com.sbibank.enterprise.model.AuditLog;
import com.sbibank.enterprise.repository.AuditLogRepository;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

@Service
public class AuditService {

    private final AuditLogRepository auditLogRepository;

    public AuditService(AuditLogRepository auditLogRepository) {
        this.auditLogRepository = auditLogRepository;
    }

    @Async
    public void log(String username, String action, String details, String ipAddress, String status) {
        try {
            AuditLog log = new AuditLog(username, action, details, ipAddress, status);
            auditLogRepository.save(log);
        } catch (Exception e) {
            // Log silently to avoid breaking core banking flows
        }
    }
}
