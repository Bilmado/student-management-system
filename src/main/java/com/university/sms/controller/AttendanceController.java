package com.university.sms.controller;

import com.university.sms.dto.*;
import com.university.sms.service.AttendanceService;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/attendance")
@PreAuthorize("hasAnyRole('ADMIN','TEACHER')")
public class AttendanceController {

    private final AttendanceService attendanceService;

    public AttendanceController(AttendanceService attendanceService) {
        this.attendanceService = attendanceService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public AttendanceResponse record(@Valid @RequestBody AttendanceRequest req) {
        return attendanceService.record(req);
    }

    @PostMapping("/bulk")
    @ResponseStatus(HttpStatus.CREATED)
    public List<AttendanceResponse> recordBulk(@Valid @RequestBody BulkAttendanceRequest req) {
        return attendanceService.recordBulk(req);
    }

    /** The register of one course on one date. */
    @GetMapping
    public List<AttendanceResponse> register(@RequestParam Long courseId,
                                             @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return attendanceService.register(courseId, date);
    }

    /** Students below the attendance threshold (default 75%). */
    @GetMapping("/alerts")
    public List<AttendanceSummary> alerts() {
        return attendanceService.lowAttendance();
    }
}
