package com.university.sms.controller;

import com.university.sms.dto.*;
import com.university.sms.service.GradeService;
import com.university.sms.service.SchoolClassService;
import com.university.sms.service.TimetableService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/classes")
public class SchoolClassController {

    private final SchoolClassService classService;
    private final GradeService gradeService;
    private final TimetableService timetableService;

    public SchoolClassController(SchoolClassService classService, GradeService gradeService,
                                 TimetableService timetableService) {
        this.classService = classService;
        this.gradeService = gradeService;
        this.timetableService = timetableService;
    }

    @GetMapping
    public PageResponse<SchoolClassResponse> search(@RequestParam(required = false) String q,
                                                    @RequestParam(required = false) Integer gradeLevel,
                                                    @RequestParam(required = false) String academicYear,
                                                    @PageableDefault(size = 10, sort = "name", direction = Sort.Direction.ASC)
                                                    Pageable pageable) {
        return classService.search(q, gradeLevel, academicYear, pageable);
    }

    @GetMapping("/{id}")
    public SchoolClassResponse get(@PathVariable Long id) {
        return classService.get(id);
    }

    @GetMapping("/{id}/students")
    @PreAuthorize("hasAnyRole('ADMIN','TEACHER')")
    public List<StudentResponse> students(@PathVariable Long id) {
        return classService.students(id);
    }

    /** Students of the class ranked by GPA (1 = best; equal GPAs share a rank). */
    @GetMapping("/{id}/ranking")
    @PreAuthorize("hasAnyRole('ADMIN','TEACHER')")
    public List<RankingEntry> ranking(@PathVariable Long id) {
        return gradeService.classRanking(id);
    }

    @GetMapping("/{id}/timetable")
    public List<TimetableResponse> timetable(@PathVariable Long id) {
        classService.get(id);
        return timetableService.list(id, null);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMIN')")
    public SchoolClassResponse create(@Valid @RequestBody SchoolClassRequest req) {
        return classService.create(req);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public SchoolClassResponse update(@PathVariable Long id, @Valid @RequestBody SchoolClassRequest req) {
        return classService.update(id, req);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('ADMIN')")
    public void delete(@PathVariable Long id) {
        classService.delete(id);
    }
}
