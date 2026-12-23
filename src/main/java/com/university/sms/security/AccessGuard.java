package com.university.sms.security;

import com.university.sms.repository.StudentRepository;
import org.springframework.stereotype.Component;

/**
 * Row-level checks used in @PreAuthorize, e.g. @PreAuthorize("@access.canViewStudent(#id)").
 * Admins and teachers see every student, a student sees only themself, a parent only their children.
 */
@Component("access")
public class AccessGuard {

    private final StudentRepository studentRepository;

    public AccessGuard(StudentRepository studentRepository) {
        this.studentRepository = studentRepository;
    }

    public boolean canViewStudent(Long studentId) {
        if (studentId == null) return false;
        if (SecurityUtils.hasRole("ADMIN") || SecurityUtils.hasRole("TEACHER")) return true;
        String me = SecurityUtils.currentUsername();
        return studentRepository.findById(studentId).map(s ->
                (s.getUser() != null && me.equals(s.getUser().getUsername()))
                        || (s.getParent() != null && me.equals(s.getParent().getUsername()))
        ).orElse(true); // let the service return a clear 404 for unknown ids
    }
}
