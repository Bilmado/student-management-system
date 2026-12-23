package com.university.sms.service;

import com.university.sms.dto.AttendanceSummary;
import com.university.sms.model.Enrollment;
import com.university.sms.model.Student;
import org.springframework.stereotype.Service;

import java.util.LinkedHashSet;
import java.util.Set;

/** Builds the text of result and low-attendance emails and sends them to the student and parent. */
@Service
public class NotificationService {

    private final EmailSender emailSender;

    public NotificationService(EmailSender emailSender) {
        this.emailSender = emailSender;
    }

    public void notifyResult(Enrollment e) {
        Student s = e.getStudent();
        String subject = "New result: " + e.getCourse().getCode() + " - " + e.getCourse().getTitle();
        String body = """
                Dear %s,

                A result has been published for %s.

                Course : %s - %s
                Score  : %.1f / 100
                Grade  : %s (%.1f grade points)

                Log in to the Student Management System to see your full report card.
                """.formatted(s.getFullName(), s.getFullName(), e.getCourse().getCode(), e.getCourse().getTitle(),
                e.getScore(), e.getLetterGrade(), e.getGradePoint());
        recipients(s).forEach(to -> emailSender.send(to, subject, body));
    }

    public void notifyLowAttendance(Student s, AttendanceSummary summary, double threshold) {
        String subject = "Attendance alert: " + s.getFullName() + " is below " + (int) threshold + "%";
        String body = """
                Dear %s,

                The attendance of %s has fallen to %.1f%%, below the required %.0f%%.

                Present: %d   Late: %d   Absent: %d   Excused: %d

                Please contact the class teacher if there is a reason for these absences.
                """.formatted(s.getFullName(), s.getFullName(), summary.percentage(), threshold,
                summary.present(), summary.late(), summary.absent(), summary.excused());
        recipients(s).forEach(to -> emailSender.send(to, subject, body));
    }

    private Set<String> recipients(Student s) {
        Set<String> to = new LinkedHashSet<>();
        if (s.getEmail() != null) to.add(s.getEmail());
        if (s.getParent() != null && s.getParent().getEmail() != null) to.add(s.getParent().getEmail());
        return to;
    }
}
