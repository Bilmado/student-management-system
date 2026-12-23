package com.university.sms.controller;

import com.university.sms.dto.PageResponse;
import com.university.sms.dto.TeacherRequest;
import com.university.sms.dto.TeacherResponse;
import com.university.sms.dto.TimetableResponse;
import com.university.sms.service.TeacherService;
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
@RequestMapping("/api/teachers")
public class TeacherController {

    private final TeacherService teacherService;
    private final TimetableService timetableService;

    public TeacherController(TeacherService teacherService, TimetableService timetableService) {
        this.teacherService = teacherService;
        this.timetableService = timetableService;
    }

    @GetMapping
    public PageResponse<TeacherResponse> search(@RequestParam(required = false) String q,
                                                @RequestParam(required = false) String department,
                                                @PageableDefault(size = 10, sort = "lastName", direction = Sort.Direction.ASC)
                                                Pageable pageable) {
        return teacherService.search(q, department, pageable);
    }

    /** The teacher record of the logged-in teacher. */
    @GetMapping("/me")
    @PreAuthorize("hasRole('TEACHER')")
    public TeacherResponse me() {
        return teacherService.me();
    }

    @GetMapping("/{id}")
    public TeacherResponse get(@PathVariable Long id) {
        return teacherService.get(id);
    }

    @GetMapping("/{id}/timetable")
    public List<TimetableResponse> timetable(@PathVariable Long id) {
        teacherService.get(id);
        return timetableService.list(null, id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMIN')")
    public TeacherResponse create(@Valid @RequestBody TeacherRequest req) {
        return teacherService.create(req);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public TeacherResponse update(@PathVariable Long id, @Valid @RequestBody TeacherRequest req) {
        return teacherService.update(id, req);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('ADMIN')")
    public void delete(@PathVariable Long id) {
        teacherService.delete(id);
    }
}
