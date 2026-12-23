package com.university.sms.model;

import jakarta.persistence.*;
import java.util.ArrayList;
import java.util.List;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "courses")
@Getter
@Setter
@NoArgsConstructor
public class Course extends BaseEntity {
    // Child records are deleted together with the course.
    @OneToMany(mappedBy = "course", cascade = CascadeType.REMOVE)
    private List<Enrollment> enrollments = new ArrayList<>();
    @OneToMany(mappedBy = "course", cascade = CascadeType.REMOVE)
    private List<Attendance> attendanceRecords = new ArrayList<>();
    @OneToMany(mappedBy = "course", cascade = CascadeType.REMOVE)
    private List<TimetableEntry> timetableEntries = new ArrayList<>();
    @OneToMany(mappedBy = "course", cascade = CascadeType.REMOVE)
    private List<Exam> exams = new ArrayList<>();
    @OneToMany(mappedBy = "course", cascade = CascadeType.REMOVE)
    private List<Assignment> assignments = new ArrayList<>();


    @Column(nullable = false, unique = true, length = 20)
    private String code;

    @Column(nullable = false, length = 120)
    private String title;

    @Column(length = 1000)
    private String description;

    @Column(nullable = false)
    private Integer credits;

    @ManyToOne
    @JoinColumn(name = "teacher_id")
    private Teacher teacher;

    @ManyToOne
    @JoinColumn(name = "class_id")
    private SchoolClass schoolClass;
}
