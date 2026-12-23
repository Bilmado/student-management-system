package com.university.sms.dto;

import com.university.sms.model.Assignment;

import java.time.LocalDateTime;

public record AssignmentResponse(Long id, Long courseId, String courseCode, String title, String description,
                                 LocalDateTime dueDate, Integer maxMarks) {

    public static AssignmentResponse from(Assignment a) {
        return new AssignmentResponse(a.getId(), a.getCourse().getId(), a.getCourse().getCode(), a.getTitle(),
                a.getDescription(), a.getDueDate(), a.getMaxMarks());
    }
}
