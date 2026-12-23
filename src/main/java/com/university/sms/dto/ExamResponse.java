package com.university.sms.dto;

import com.university.sms.model.Exam;

import java.time.LocalDate;
import java.time.LocalTime;

public record ExamResponse(Long id, Long courseId, String courseCode, String courseTitle, String title,
                           LocalDate examDate, LocalTime startTime, LocalTime endTime, String room, Integer maxMarks) {

    public static ExamResponse from(Exam e) {
        return new ExamResponse(e.getId(), e.getCourse().getId(), e.getCourse().getCode(), e.getCourse().getTitle(),
                e.getTitle(), e.getExamDate(), e.getStartTime(), e.getEndTime(), e.getRoom(), e.getMaxMarks());
    }
}
