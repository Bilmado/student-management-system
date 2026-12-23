package com.university.sms.controller;

import com.university.sms.dto.AssignmentRequest;
import com.university.sms.dto.AssignmentResponse;
import com.university.sms.dto.SubmissionGradeRequest;
import com.university.sms.dto.SubmissionResponse;
import com.university.sms.model.Submission;
import com.university.sms.service.AssignmentService;
import jakarta.validation.Valid;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/api/assignments")
public class AssignmentController {

    private final AssignmentService assignmentService;

    public AssignmentController(AssignmentService assignmentService) {
        this.assignmentService = assignmentService;
    }

    @GetMapping
    public List<AssignmentResponse> list(@RequestParam(required = false) Long courseId) {
        return assignmentService.list(courseId);
    }

    @GetMapping("/{id}")
    public AssignmentResponse get(@PathVariable Long id) {
        return assignmentService.get(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('ADMIN','TEACHER')")
    public AssignmentResponse create(@Valid @RequestBody AssignmentRequest req) {
        return assignmentService.create(req);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','TEACHER')")
    public AssignmentResponse update(@PathVariable Long id, @Valid @RequestBody AssignmentRequest req) {
        return assignmentService.update(id, req);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasAnyRole('ADMIN','TEACHER')")
    public void delete(@PathVariable Long id) {
        assignmentService.delete(id);
    }

    /** Upload as multipart/form-data with a "file" field (and "studentId" when an admin/teacher uploads). */
    @PostMapping(value = "/{id}/submissions", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('ADMIN','TEACHER','STUDENT')")
    public SubmissionResponse submit(@PathVariable Long id, @RequestParam("file") MultipartFile file,
                                     @RequestParam(required = false) Long studentId) {
        return assignmentService.submit(id, file, studentId);
    }

    @GetMapping("/{id}/submissions")
    @PreAuthorize("hasAnyRole('ADMIN','TEACHER')")
    public List<SubmissionResponse> submissions(@PathVariable Long id) {
        return assignmentService.submissions(id);
    }

    @PutMapping("/submissions/{submissionId}/grade")
    @PreAuthorize("hasAnyRole('ADMIN','TEACHER')")
    public SubmissionResponse grade(@PathVariable Long submissionId, @Valid @RequestBody SubmissionGradeRequest req) {
        return assignmentService.grade(submissionId, req);
    }

    @GetMapping("/submissions/{submissionId}/file")
    public ResponseEntity<Resource> download(@PathVariable Long submissionId) {
        Submission s = assignmentService.findSubmission(submissionId);
        Resource file = assignmentService.download(s);
        return ResponseEntity.ok()
                .contentType(s.getContentType() == null ? MediaType.APPLICATION_OCTET_STREAM
                        : MediaType.parseMediaType(s.getContentType()))
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename(s.getOriginalFileName()).build().toString())
                .body(file);
    }
}
