package com.loanapp.common;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;

// Builds the standard error body (Problem Details) used by every module's exception handler.
public final class Problems {

    private Problems() {
    }

    public static ProblemDetail of(HttpStatus status, String title, String detail) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detail);
        problem.setTitle(title);
        return problem;
    }
}
