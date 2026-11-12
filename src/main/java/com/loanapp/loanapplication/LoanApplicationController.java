package com.loanapp.loanapplication;

import com.loanapp.common.PageResponse;
import jakarta.validation.Valid;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;

@RestController
@RequestMapping("/api/loan-applications")
public class LoanApplicationController {

    private final LoanApplicationService service;

    public LoanApplicationController(LoanApplicationService service) {
        this.service = service;
    }

    // POST /api/loan-applications  ->  201, already APPROVED or REJECTED
    @PostMapping
    public ResponseEntity<LoanApplicationResponse> apply(@Valid @RequestBody CreateLoanApplicationRequest request) {
        LoanApplication application = service.apply(request);
        return ResponseEntity.created(URI.create("/api/loan-applications/" + application.getId()))
                .body(LoanApplicationResponse.from(application));
    }

    // GET /api/loan-applications/7
    @GetMapping("/{id}")
    public LoanApplicationResponse get(@PathVariable long id) {
        return LoanApplicationResponse.from(service.getById(id));
    }

    // GET /api/loan-applications?userId=1&page=0&size=20
    @GetMapping
    public PageResponse<LoanApplicationResponse> list(
            @RequestParam(required = false) Long userId,
            @ParameterObject @PageableDefault(size = 20, sort = "id") Pageable pageable) {
        return PageResponse.from(service.list(userId, pageable), LoanApplicationResponse::from);
    }
}
