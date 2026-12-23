package com.university.sms.dto;

import com.university.sms.model.Submission;

import java.time.LocalDateTime;

public record SubmissionResponse(Long id, Long assignmentId, String assignmentTitle, Long studentId,
                                 String studentName, String originalFileName, String contentType, Long fileSize,
                                 LocalDateTime submittedAt, boolean late, Double marks, String feedback) {

    public static SubmissionResponse from(Submission s) {
        return new SubmissionResponse(s.getId(), s.getAssignment().getId(), s.getAssignment().getTitle(),
                s.getStudent().getId(), s.getStudent().getFullName(), s.getOriginalFileName(), s.getContentType(),
                s.getFileSize(), s.getSubmittedAt(), s.isLate(), s.getMarks(), s.getFeedback());
    }
}
