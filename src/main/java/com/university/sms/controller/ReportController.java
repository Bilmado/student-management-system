package com.university.sms.controller;

import com.university.sms.service.ReportService;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/reports")
public class ReportController {

    private final ReportService reportService;

    public ReportController(ReportService reportService) {
        this.reportService = reportService;
    }

    @GetMapping("/report-card/{studentId}")
    @PreAuthorize("@access.canViewStudent(#studentId)")
    public ResponseEntity<byte[]> reportCard(@PathVariable Long studentId) {
        return file(reportService.reportCard(studentId), "report-card-" + studentId + ".pdf", MediaType.APPLICATION_PDF);
    }

    @GetMapping("/students.csv")
    @PreAuthorize("hasAnyRole('ADMIN','TEACHER')")
    public ResponseEntity<byte[]> students() {
        return csv(reportService.studentsCsv(), "students.csv");
    }

    @GetMapping("/grades.csv")
    @PreAuthorize("hasAnyRole('ADMIN','TEACHER')")
    public ResponseEntity<byte[]> grades() {
        return csv(reportService.gradesCsv(), "grades.csv");
    }

    @GetMapping("/attendance.csv")
    @PreAuthorize("hasAnyRole('ADMIN','TEACHER')")
    public ResponseEntity<byte[]> attendance() {
        return csv(reportService.attendanceCsv(), "attendance.csv");
    }

    @GetMapping("/fees.csv")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<byte[]> fees() {
        return csv(reportService.feesCsv(), "fees.csv");
    }

    private ResponseEntity<byte[]> csv(byte[] body, String name) {
        return file(body, name, new MediaType("text", "csv"));
    }

    private ResponseEntity<byte[]> file(byte[] body, String name, MediaType type) {
        return ResponseEntity.ok().contentType(type)
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment().filename(name).build().toString())
                .body(body);
    }
}
