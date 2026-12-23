package com.university.sms.controller;

import com.university.sms.dto.*;
import com.university.sms.service.CourseService;
import com.university.sms.service.EnrollmentService;
import com.university.sms.service.GradeService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/courses")
public class CourseController {

    private final CourseService courseService;
    private final EnrollmentService enrollmentService;
    private final GradeService gradeService;

    public CourseController(CourseService courseService, EnrollmentService enrollmentService,
                            GradeService gradeService) {
        this.courseService = courseService;
        this.enrollmentService = enrollmentService;
        this.gradeService = gradeService;
    }

    @GetMapping
    public PageResponse<CourseResponse> search(@RequestParam(required = false) String q,
                                               @RequestParam(required = false) Long teacherId,
                                               @RequestParam(required = false) Long classId,
                                               @RequestParam(required = false) Integer credits,
                                               @PageableDefault(size = 10, sort = "code", direction = Sort.Direction.ASC)
                                               Pageable pageable) {
        return courseService.search(q, teacherId, classId, credits, pageable);
    }

    @GetMapping("/{id}")
    public CourseResponse get(@PathVariable Long id) {
        return courseService.get(id);
    }

    @GetMapping("/{id}/enrollments")
    @PreAuthorize("hasAnyRole('ADMIN','TEACHER')")
    public List<EnrollmentResponse> enrollments(@PathVariable Long id) {
        return enrollmentService.byCourse(id);
    }

    @GetMapping("/{id}/ranking")
    @PreAuthorize("hasAnyRole('ADMIN','TEACHER')")
    public List<RankingEntry> ranking(@PathVariable Long id) {
        return gradeService.courseRanking(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMIN')")
    public CourseResponse create(@Valid @RequestBody CourseRequest req) {
        return courseService.create(req);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public CourseResponse update(@PathVariable Long id, @Valid @RequestBody CourseRequest req) {
        return courseService.update(id, req);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('ADMIN')")
    public void delete(@PathVariable Long id) {
        courseService.delete(id);
    }
}
