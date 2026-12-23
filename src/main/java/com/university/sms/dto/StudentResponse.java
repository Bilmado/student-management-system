package com.university.sms.dto;

import com.university.sms.model.Gender;
import com.university.sms.model.Student;
import com.university.sms.model.StudentStatus;

import java.time.LocalDate;

public record StudentResponse(Long id, String studentNumber, String firstName, String lastName, String fullName,
                              String email, String phone, Gender gender, LocalDate dateOfBirth, String address,
                              LocalDate enrollmentDate, StudentStatus status, Long classId, String className,
                              Long parentUserId, String parentName, String username) {

    public static StudentResponse from(Student s) {
        return new StudentResponse(s.getId(), s.getStudentNumber(), s.getFirstName(), s.getLastName(),
                s.getFullName(), s.getEmail(), s.getPhone(), s.getGender(), s.getDateOfBirth(), s.getAddress(),
                s.getEnrollmentDate(), s.getStatus(),
                s.getSchoolClass() == null ? null : s.getSchoolClass().getId(),
                s.getSchoolClass() == null ? null : s.getSchoolClass().getName(),
                s.getParent() == null ? null : s.getParent().getId(),
                s.getParent() == null ? null : s.getParent().getFullName(),
                s.getUser() == null ? null : s.getUser().getUsername());
    }
}
