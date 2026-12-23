package com.university.sms.controller;

import com.university.sms.dto.*;
import com.university.sms.model.FeeStatus;
import com.university.sms.service.FeeService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/fees")
public class FeeController {

    private final FeeService feeService;

    public FeeController(FeeService feeService) {
        this.feeService = feeService;
    }

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public PageResponse<FeeResponse> search(@RequestParam(required = false) Long studentId,
                                            @RequestParam(required = false) FeeStatus status,
                                            @PageableDefault(size = 10, sort = "dueDate", direction = Sort.Direction.ASC)
                                            Pageable pageable) {
        return feeService.search(studentId, status, pageable);
    }

    @GetMapping("/summary")
    @PreAuthorize("hasRole('ADMIN')")
    public FeeSummary summary() {
        return feeService.summary();
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public FeeResponse get(@PathVariable Long id) {
        return feeService.get(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMIN')")
    public FeeResponse create(@Valid @RequestBody FeeRequest req) {
        return feeService.create(req);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public FeeResponse update(@PathVariable Long id, @Valid @RequestBody FeeRequest req) {
        return feeService.update(id, req);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('ADMIN')")
    public void delete(@PathVariable Long id) {
        feeService.delete(id);
    }

    @PostMapping("/{id}/payments")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMIN')")
    public PaymentResponse pay(@PathVariable Long id, @Valid @RequestBody PaymentRequest req) {
        return feeService.recordPayment(id, req);
    }

    @GetMapping("/{id}/payments")
    @PreAuthorize("hasRole('ADMIN')")
    public List<PaymentResponse> payments(@PathVariable Long id) {
        return feeService.payments(id);
    }
}
