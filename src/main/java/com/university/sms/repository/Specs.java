package com.university.sms.repository;

import com.university.sms.model.*;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;

import java.util.ArrayList;
import java.util.List;

/**
 * Builds dynamic "WHERE" clauses for search and filtering.
 * Each parameter is optional: null or blank values are simply ignored.
 */
public final class Specs {

    private Specs() {
    }

    private static String like(String q) {
        return "%" + q.trim().toLowerCase() + "%";
    }

    private static boolean has(String s) {
        return s != null && !s.isBlank();
    }

    public static Specification<Student> students(String q, Long classId, StudentStatus status, Gender gender) {
        return (root, query, cb) -> {
            List<Predicate> p = new ArrayList<>();
            if (has(q)) {
                String l = like(q);
                p.add(cb.or(
                        cb.like(cb.lower(root.get("firstName")), l),
                        cb.like(cb.lower(root.get("lastName")), l),
                        cb.like(cb.lower(root.get("email")), l),
                        cb.like(cb.lower(root.get("studentNumber")), l)));
            }
            if (classId != null) p.add(cb.equal(root.get("schoolClass").get("id"), classId));
            if (status != null) p.add(cb.equal(root.get("status"), status));
            if (gender != null) p.add(cb.equal(root.get("gender"), gender));
            return cb.and(p.toArray(new Predicate[0]));
        };
    }

    public static Specification<Teacher> teachers(String q, String department) {
        return (root, query, cb) -> {
            List<Predicate> p = new ArrayList<>();
            if (has(q)) {
                String l = like(q);
                p.add(cb.or(
                        cb.like(cb.lower(root.get("firstName")), l),
                        cb.like(cb.lower(root.get("lastName")), l),
                        cb.like(cb.lower(root.get("email")), l),
                        cb.like(cb.lower(root.get("staffNumber")), l)));
            }
            if (has(department)) p.add(cb.equal(cb.lower(root.get("department")), department.trim().toLowerCase()));
            return cb.and(p.toArray(new Predicate[0]));
        };
    }

    public static Specification<Course> courses(String q, Long teacherId, Long classId, Integer credits) {
        return (root, query, cb) -> {
            List<Predicate> p = new ArrayList<>();
            if (has(q)) {
                String l = like(q);
                p.add(cb.or(
                        cb.like(cb.lower(root.get("code")), l),
                        cb.like(cb.lower(root.get("title")), l)));
            }
            if (teacherId != null) p.add(cb.equal(root.get("teacher").get("id"), teacherId));
            if (classId != null) p.add(cb.equal(root.get("schoolClass").get("id"), classId));
            if (credits != null) p.add(cb.equal(root.get("credits"), credits));
            return cb.and(p.toArray(new Predicate[0]));
        };
    }

    public static Specification<SchoolClass> classes(String q, Integer gradeLevel, String academicYear) {
        return (root, query, cb) -> {
            List<Predicate> p = new ArrayList<>();
            if (has(q)) {
                String l = like(q);
                p.add(cb.or(
                        cb.like(cb.lower(root.get("name")), l),
                        cb.like(cb.lower(root.get("room")), l)));
            }
            if (gradeLevel != null) p.add(cb.equal(root.get("gradeLevel"), gradeLevel));
            if (has(academicYear)) p.add(cb.equal(root.get("academicYear"), academicYear.trim()));
            return cb.and(p.toArray(new Predicate[0]));
        };
    }

    public static Specification<AuditLog> auditLogs(String username, String entityType, String action) {
        return (root, query, cb) -> {
            List<Predicate> p = new ArrayList<>();
            if (has(username)) p.add(cb.equal(root.get("username"), username.trim()));
            if (has(entityType)) p.add(cb.equal(cb.lower(root.get("entityType")), entityType.trim().toLowerCase()));
            if (has(action)) p.add(cb.equal(root.get("action"), action.trim().toUpperCase()));
            return cb.and(p.toArray(new Predicate[0]));
        };
    }
}
