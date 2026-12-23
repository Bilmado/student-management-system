package com.university.sms.service;

import com.university.sms.dto.AuditLogResponse;
import com.university.sms.dto.PageResponse;
import com.university.sms.model.AuditLog;
import com.university.sms.repository.AuditLogRepository;
import com.university.sms.repository.Specs;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
public class AuditService {

    private final AuditLogRepository repository;

    public AuditService(AuditLogRepository repository) {
        this.repository = repository;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void record(String username, String action, String entityType, String entityId, String details,
                       String ipAddress) {
        AuditLog log = new AuditLog();
        log.setUsername(username);
        log.setAction(action);
        log.setEntityType(entityType);
        log.setEntityId(entityId);
        log.setDetails(details != null && details.length() > 4000 ? details.substring(0, 3997) + "..." : details);
        log.setIpAddress(ipAddress);
        log.setTimestamp(LocalDateTime.now());
        repository.save(log);
    }

    @Transactional(readOnly = true)
    public PageResponse<AuditLogResponse> search(String username, String entityType, String action,
                                                 Pageable pageable) {
        return PageResponse.of(repository.findAll(Specs.auditLogs(username, entityType, action), pageable),
                AuditLogResponse::from);
    }
}
