package com.university.sms.dto;

import com.university.sms.model.Teacher;

import java.time.LocalDate;

public record TeacherResponse(Long id, String staffNumber, String firstName, String lastName, String fullName,
                              String email, String phone, String department, LocalDate hireDate, String username) {

    public static TeacherResponse from(Teacher t) {
        return new TeacherResponse(t.getId(), t.getStaffNumber(), t.getFirstName(), t.getLastName(), t.getFullName(),
                t.getEmail(), t.getPhone(), t.getDepartment(), t.getHireDate(),
                t.getUser() == null ? null : t.getUser().getUsername());
    }
}
