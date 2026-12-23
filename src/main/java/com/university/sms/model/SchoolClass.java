package com.university.sms.model;

import jakarta.persistence.*;
import java.util.ArrayList;
import java.util.List;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** A class / form / group of students, e.g. "Year 1 - Group A". */
@Entity
@Table(name = "school_classes")
@Getter
@Setter
@NoArgsConstructor
public class SchoolClass extends BaseEntity {
    @OneToMany(mappedBy = "schoolClass", cascade = CascadeType.REMOVE)
    private List<TimetableEntry> timetableEntries = new ArrayList<>();


    @Column(nullable = false, unique = true, length = 60)
    private String name;

    @Column(name = "grade_level", nullable = false)
    private Integer gradeLevel;

    @Column(name = "academic_year", nullable = false, length = 20)
    private String academicYear;

    @Column(length = 30)
    private String room;

    private Integer capacity;

    @ManyToOne
    @JoinColumn(name = "class_teacher_id")
    private Teacher classTeacher;
}
