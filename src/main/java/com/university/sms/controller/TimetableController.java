package com.university.sms.controller;

import com.university.sms.dto.TimetableRequest;
import com.university.sms.dto.TimetableResponse;
import com.university.sms.service.TimetableService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/timetable")
public class TimetableController {

    private final TimetableService timetableService;

    public TimetableController(TimetableService timetableService) {
        this.timetableService = timetableService;
    }

    @GetMapping
    public List<TimetableResponse> list(@RequestParam(required = false) Long classId,
                                        @RequestParam(required = false) Long teacherId) {
        return timetableService.list(classId, teacherId);
    }

    /** Returns 409 Conflict with a description when the class, teacher or room is already booked. */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMIN')")
    public TimetableResponse create(@Valid @RequestBody TimetableRequest req) {
        return timetableService.create(req);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public TimetableResponse update(@PathVariable Long id, @Valid @RequestBody TimetableRequest req) {
        return timetableService.update(id, req);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('ADMIN')")
    public void delete(@PathVariable Long id) {
        timetableService.delete(id);
    }
}
