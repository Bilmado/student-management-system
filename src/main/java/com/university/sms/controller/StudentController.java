package com.university.sms.controller;

import com.university.sms.dto.*;
import com.university.sms.model.Gender;
import com.university.sms.model.StudentStatus;
import com.university.sms.service.*;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/students")
public class StudentController {

    private final StudentService studentService;
    private final GradeService gradeService;
    private final AttendanceService attendanceService;
    private final EnrollmentService enrollmentService;
    private final RiskService riskService;
    private final FeeService feeService;
    private final AssignmentService assignmentService;

    public StudentController(StudentService studentService, GradeService gradeService,
                             AttendanceService attendanceService, EnrollmentService enrollmentService,
                             RiskService riskService, FeeService feeService,
                             AssignmentService assignmentService) {
        this.studentService = studentService;
        this.gradeService = gradeService;
        this.attendanceService = attendanceService;
        this.enrollmentService = enrollmentService;
        this.riskService = riskService;
        this.feeService = feeService;
        this.assignmentService = assignmentService;
    }

    /**
     * Search + filter + sort + paginate, e.g.
     * GET /api/students?q=john&classId=1&status=ACTIVE&gender=FEMALE&page=0&size=10&sort=lastName,asc
     */
    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN','TEACHER')")
    public PageResponse<StudentResponse> search(@RequestParam(required = false) String q,
                                                @RequestParam(required = false) Long classId,
                                                @RequestParam(required = false) StudentStatus status,
                                                @RequestParam(required = false) Gender gender,
                                                @PageableDefault(size = 10, sort = "lastName", direction = Sort.Direction.ASC)
                                                Pageable pageable) {
        return studentService.search(q, classId, status, gender, pageable);
    }

    /** Logged-in student: own record. Logged-in parent: their children. */
    @GetMapping("/mine")
    @PreAuthorize("hasAnyRole('STUDENT','PARENT')")
    public List<StudentResponse> mine() {
        return studentService.mine();
    }

    @GetMapping("/{id}")
    @PreAuthorize("@access.canViewStudent(#id)")
    public StudentResponse get(@PathVariable Long id) {
        return studentService.get(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMIN')")
    public StudentResponse create(@Valid @RequestBody StudentRequest req) {
        return studentService.create(req);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public StudentResponse update(@PathVariable Long id, @Valid @RequestBody StudentRequest req) {
        return studentService.update(id, req);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('ADMIN')")
    public void delete(@PathVariable Long id) {
        studentService.delete(id);
    }

    @GetMapping("/{id}/enrollments")
    @PreAuthorize("@access.canViewStudent(#id)")
    public List<EnrollmentResponse> enrollments(@PathVariable Long id) {
        return enrollmentService.byStudent(id);
    }

    @GetMapping("/{id}/gpa")
    @PreAuthorize("@access.canViewStudent(#id)")
    public GpaResponse gpa(@PathVariable Long id) {
        return gradeService.calculateGpa(id);
    }

    @GetMapping("/{id}/attendance")
    @PreAuthorize("@access.canViewStudent(#id)")
    public AttendanceSummary attendance(@PathVariable Long id) {
        return attendanceService.summary(id);
    }

    @GetMapping("/{id}/attendance/history")
    @PreAuthorize("@access.canViewStudent(#id)")
    public List<AttendanceResponse> attendanceHistory(@PathVariable Long id) {
        return attendanceService.history(id);
    }

    @GetMapping("/{id}/risk")
    @PreAuthorize("hasAnyRole('ADMIN','TEACHER')")
    public RiskAssessment risk(@PathVariable Long id) {
        return riskService.assess(id);
    }

    @GetMapping("/{id}/fees")
    @PreAuthorize("@access.canViewStudent(#id)")
    public List<FeeResponse> fees(@PathVariable Long id) {
        return feeService.byStudent(id);
    }

    @GetMapping("/{id}/payments")
    @PreAuthorize("@access.canViewStudent(#id)")
    public List<PaymentResponse> payments(@PathVariable Long id) {
        return feeService.paymentsByStudent(id);
    }

    @GetMapping("/{id}/submissions")
    @PreAuthorize("@access.canViewStudent(#id)")
    public List<SubmissionResponse> submissions(@PathVariable Long id) {
        return assignmentService.submissionsByStudent(id);
    }
}
