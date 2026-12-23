package com.university.sms.controller;

import com.university.sms.dto.ExamRequest;
import com.university.sms.dto.ExamResponse;
import com.university.sms.service.ExamService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/exams")
public class ExamController {

    private final ExamService examService;

    public ExamController(ExamService examService) {
        this.examService = examService;
    }

    @GetMapping
    public List<ExamResponse> list(@RequestParam(required = false) Long courseId) {
        return examService.list(courseId);
    }

    @GetMapping("/{id}")
    public ExamResponse get(@PathVariable Long id) {
        return examService.get(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('ADMIN','TEACHER')")
    public ExamResponse create(@Valid @RequestBody ExamRequest req) {
        return examService.create(req);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','TEACHER')")
    public ExamResponse update(@PathVariable Long id, @Valid @RequestBody ExamRequest req) {
        return examService.update(id, req);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasAnyRole('ADMIN','TEACHER')")
    public void delete(@PathVariable Long id) {
        examService.delete(id);
    }
}
