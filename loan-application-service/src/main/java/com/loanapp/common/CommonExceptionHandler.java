package com.loanapp.common;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.mapping.PropertyReferenceException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.util.List;

/**
 * Errors that can happen in any module: bad input, bad sort, database conflicts.
 * Each module handles its own exceptions in its own handler (LoanExceptionHandler,
 * UserClientExceptionHandler), so this class doesn't need to know any module.
 */
@RestControllerAdvice
public class CommonExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(CommonExceptionHandler.class);

    // @Valid failed. Nested fields come out as "address.pincode".
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ProblemDetail handleInvalidBody(MethodArgumentNotValidException e) {
        List<String> errors = e.getBindingResult().getFieldErrors().stream()
                .map(error -> error.getField() + ": " + error.getDefaultMessage())
                .sorted()
                .toList();
        ProblemDetail problem = Problems.of(HttpStatus.BAD_REQUEST, "Invalid request", "Some fields are not valid");
        problem.setProperty("errors", errors);
        return problem;
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ProblemDetail handleUnreadableBody(HttpMessageNotReadableException e) {
        return Problems.of(HttpStatus.BAD_REQUEST, "Unreadable request body",
                "The JSON is not valid, or a value has the wrong type (for example text where a number is expected, "
                        + "or an unknown purpose).");
    }

    // /api/users/abc, ?userId=abc
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ProblemDetail handleTypeMismatch(MethodArgumentTypeMismatchException e) {
        return Problems.of(HttpStatus.BAD_REQUEST, "Invalid request",
                "'" + e.getValue() + "' is not a valid value for '" + e.getName() + "'");
    }

    // ?sort=colour
    @ExceptionHandler(PropertyReferenceException.class)
    public ProblemDetail handleBadSort(PropertyReferenceException e) {
        return Problems.of(HttpStatus.BAD_REQUEST, "Invalid sort", e.getMessage());
    }

    // Hibernate's @Version check: two updates of the same record at the same moment.
    @ExceptionHandler(ObjectOptimisticLockingFailureException.class)
    public ProblemDetail handleOptimisticLock(ObjectOptimisticLockingFailureException e) {
        return Problems.of(HttpStatus.CONFLICT, "Changed by someone else",
                "Another request changed this record at the same moment. Read it again and retry.");
    }

    // A database constraint refused the data, e.g. two requests with the same email at once.
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ProblemDetail handleConstraint(DataIntegrityViolationException e) {
        log.warn("Database constraint violated: {}", e.getMostSpecificCause().getMessage());
        return Problems.of(HttpStatus.CONFLICT, "Conflicts with existing data",
                "The database refused the change, for example because the email is already used.");
    }
}
