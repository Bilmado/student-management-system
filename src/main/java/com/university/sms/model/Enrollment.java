package com.university.sms.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;
import java.time.LocalDateTime;

/** A student taking a course. Holds the final score and grade for that course. */
@Entity
@Table(name = "enrollments",
        uniqueConstraints = @UniqueConstraint(columnNames = {"student_id", "course_id"}))
@Getter
@Setter
@NoArgsConstructor
public class Enrollment extends BaseEntity {

    @ManyToOne(optional = false)
    @JoinColumn(name = "student_id")
    private Student student;

    @ManyToOne(optional = false)
    @JoinColumn(name = "course_id")
    private Course course;

    @Column(name = "enrolled_on", nullable = false)
    private LocalDate enrolledOn;

    /** Score out of 100. Null until the teacher enters a grade. */
    private Double score;

    @Column(name = "letter_grade", length = 2)
    private String letterGrade;

    @Column(name = "grade_point")
    private Double gradePoint;

    @Column(name = "graded_at")
    private LocalDateTime gradedAt;

    public Enrollment(Student student, Course course) {
        this.student = student;
        this.course = course;
        this.enrolledOn = LocalDate.now();
    }
}
