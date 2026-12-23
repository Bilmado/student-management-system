package com.university.sms.dto;

import com.university.sms.model.AuditLog;

import java.time.LocalDateTime;

public record AuditLogResponse(Long id, String username, String action, String entityType, String entityId,
                               String details, String ipAddress, LocalDateTime timestamp) {

    public static AuditLogResponse from(AuditLog a) {
        return new AuditLogResponse(a.getId(), a.getUsername(), a.getAction(), a.getEntityType(), a.getEntityId(),
                a.getDetails(), a.getIpAddress(), a.getTimestamp());
    }
}
