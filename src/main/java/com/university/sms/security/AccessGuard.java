package com.university.sms.security;

import com.university.sms.exception.ForbiddenException;
import com.university.sms.model.Course;
import com.university.sms.model.Teacher;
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

    /**
     * A teacher may only change things (grades, attendance, exams, assignments ...) in courses they teach.
     * Services call this before every such change, so the rule holds for the web page, Swagger and Postman.
     */
    public static void requireOwnCourse(Course course) {
        if (!SecurityUtils.hasRole("TEACHER")) return; // other roles are checked by @PreAuthorize
        Teacher teacher = course.getTeacher();
        if (teacher == null || teacher.getUser() == null
                || !SecurityUtils.currentUsername().equals(teacher.getUser().getUsername())) {
            throw new ForbiddenException("You can only make changes in courses you teach. "
                    + course.getCode() + " is not one of them.");
        }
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
