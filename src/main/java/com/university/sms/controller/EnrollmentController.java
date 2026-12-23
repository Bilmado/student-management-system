package com.university.sms.controller;

import com.university.sms.dto.EnrollmentRequest;
import com.university.sms.dto.EnrollmentResponse;
import com.university.sms.dto.GradeRequest;
import com.university.sms.service.EnrollmentService;
import com.university.sms.service.GradeService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/enrollments")
@PreAuthorize("hasAnyRole('ADMIN','TEACHER')")
public class EnrollmentController {

    private final EnrollmentService enrollmentService;
    private final GradeService gradeService;

    public EnrollmentController(EnrollmentService enrollmentService, GradeService gradeService) {
        this.enrollmentService = enrollmentService;
        this.gradeService = gradeService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public EnrollmentResponse enroll(@Valid @RequestBody EnrollmentRequest req) {
        return enrollmentService.enroll(req);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void unenroll(@PathVariable Long id) {
        enrollmentService.unenroll(id);
    }

    /** Enter or change a score (0-100). Letter grade, grade point and GPA update automatically. */
    @PutMapping("/{id}/grade")
    public EnrollmentResponse grade(@PathVariable Long id, @Valid @RequestBody GradeRequest req) {
        return gradeService.recordGrade(id, req.score());
    }
}
