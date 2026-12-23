package com.university.sms.dto;

import java.time.LocalDateTime;

public record BackupInfo(String fileName, long sizeBytes, LocalDateTime createdAt) {
}
