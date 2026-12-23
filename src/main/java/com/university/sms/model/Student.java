package com.university.sms.model;

import jakarta.persistence.*;
import java.util.ArrayList;
import java.util.List;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;

@Entity
@Table(name = "students")
@Getter
@Setter
@NoArgsConstructor
public class Student extends BaseEntity {
    // Child records are deleted together with the student.
    @OneToMany(mappedBy = "student", cascade = CascadeType.REMOVE)
    private List<Enrollment> enrollments = new ArrayList<>();
    @OneToMany(mappedBy = "student", cascade = CascadeType.REMOVE)
    private List<Attendance> attendanceRecords = new ArrayList<>();
    @OneToMany(mappedBy = "student", cascade = CascadeType.REMOVE)
    private List<Fee> fees = new ArrayList<>();
    @OneToMany(mappedBy = "student", cascade = CascadeType.REMOVE)
    private List<Submission> submissions = new ArrayList<>();


    @Column(name = "student_number", nullable = false, unique = true, length = 20)
    private String studentNumber;

    @Column(name = "first_name", nullable = false, length = 50)
    private String firstName;

    @Column(name = "last_name", nullable = false, length = 50)
    private String lastName;

    @Column(nullable = false, unique = true, length = 120)
    private String email;

    @Column(length = 30)
    private String phone;

    @Enumerated(EnumType.STRING)
    @Column(length = 10)
    private Gender gender;

    @Column(name = "date_of_birth")
    private LocalDate dateOfBirth;

    @Column(length = 255)
    private String address;

    @Column(name = "enrollment_date")
    private LocalDate enrollmentDate;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private StudentStatus status = StudentStatus.ACTIVE;

    @ManyToOne
    @JoinColumn(name = "class_id")
    private SchoolClass schoolClass;

    /** The student's own login account (optional). */
    @OneToOne
    @JoinColumn(name = "user_id", unique = true)
    private User user;

    /** The parent / guardian login account (optional). */
    @ManyToOne
    @JoinColumn(name = "parent_id")
    private User parent;

    public String getFullName() {
        return firstName + " " + lastName;
    }
}
