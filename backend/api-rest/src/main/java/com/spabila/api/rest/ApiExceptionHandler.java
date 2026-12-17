package com.spabila.api.rest;

import com.spabila.domain.shared.error.AffectsBookingsException;
import com.spabila.domain.shared.error.NotFoundException;
import com.spabila.domain.shared.error.RuleViolationException;
import com.spabila.domain.shared.error.SeriesUpdateConflictException;
import com.spabila.domain.shared.error.TooManyAttemptsException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.support.MissingServletRequestPartException;

import java.time.format.DateTimeParseException;
import java.util.Set;

@RestControllerAdvice
class ApiExceptionHandler {

    /** Reglas de negocio que son un conflicto con el estado actual (409), no un dato inválido (422). */
    private static final Set<String> CONFLICT_CODES = Set.of("SLOT_UNAVAILABLE", "SERIES_CONFLICT", "EMAIL_TAKEN");

    @ExceptionHandler(NotFoundException.class)
    ProblemDetail notFound(NotFoundException e) {
        return problem(HttpStatus.NOT_FOUND, e.code(), e.getMessage());
    }

    @ExceptionHandler(AffectsBookingsException.class)
    ProblemDetail affectsBookings(AffectsBookingsException e) {
        var problem = problem(HttpStatus.CONFLICT, e.code(), e.getMessage());
        problem.setProperty("bookingIds", e.bookingIds());
        return problem;
    }

    @ExceptionHandler(SeriesUpdateConflictException.class)
    ProblemDetail seriesUpdateConflict(SeriesUpdateConflictException e) {
        var problem = problem(HttpStatus.CONFLICT, e.code(), e.getMessage());
        problem.setProperty("conflicts", e.conflicts().stream()
                .map(c -> java.util.Map.of("bookingId", c.bookingId(), "start", c.start().toString(), "code", c.code()))
                .toList());
        return problem;
    }

    @ExceptionHandler(TooManyAttemptsException.class)
    ResponseEntity<ProblemDetail> tooManyAttempts(TooManyAttemptsException e) {
        long seconds = Math.max(1, e.retryAfter().getSeconds());
        return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS)
                .header(HttpHeaders.RETRY_AFTER, String.valueOf(seconds))
                .body(problem(HttpStatus.TOO_MANY_REQUESTS, e.code(), e.getMessage()));
    }

    @ExceptionHandler(RuleViolationException.class)
    ProblemDetail ruleViolation(RuleViolationException e) {
        return problem(statusOf(e.code()), e.code(), e.getMessage());
    }

    @ExceptionHandler(IllegalArgumentException.class)
    ProblemDetail badInput(IllegalArgumentException e) {
        return problem(HttpStatus.BAD_REQUEST, "INVALID_INPUT", e.getMessage());
    }

    @ExceptionHandler(DateTimeParseException.class)
    ProblemDetail badTime(DateTimeParseException e) {
        return problem(HttpStatus.BAD_REQUEST, "INVALID_INPUT", "Formato de fecha u hora no válido");
    }

    @ExceptionHandler({HttpMessageNotReadableException.class, MethodArgumentTypeMismatchException.class,
            MissingServletRequestPartException.class})
    ProblemDetail unreadable(Exception e) {
        return problem(HttpStatus.BAD_REQUEST, "INVALID_INPUT", "La petición no tiene un formato válido");
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    ProblemDetail tooLarge(MaxUploadSizeExceededException e) {
        return problem(HttpStatus.PAYLOAD_TOO_LARGE, "PHOTO_TOO_LARGE", "La imagen es demasiado grande");
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    ProblemDetail invalid(MethodArgumentNotValidException e) {
        var field = e.getBindingResult().getFieldErrors().stream().findFirst();
        String detail = field.map(f -> "Dato no válido: " + f.getField()).orElse("Datos no válidos");
        return problem(HttpStatus.BAD_REQUEST, "INVALID_INPUT", detail);
    }

    private static HttpStatus statusOf(String code) {
        if (code.equals("BAD_CREDENTIALS")) {
            return HttpStatus.UNAUTHORIZED;
        }
        if (code.equals("PHOTO_TOO_LARGE") || code.equals("LOGO_TOO_LARGE")) {
            return HttpStatus.PAYLOAD_TOO_LARGE;
        }
        if (code.startsWith("ACCOUNT_") || code.equals("NOT_OWNER") || code.equals("SUPER_ADMIN_REQUIRED")) {
            return HttpStatus.FORBIDDEN;
        }
        return CONFLICT_CODES.contains(code) ? HttpStatus.CONFLICT : HttpStatus.UNPROCESSABLE_ENTITY;
    }

    private static ProblemDetail problem(HttpStatus status, String code, String message) {
        var problem = ProblemDetail.forStatusAndDetail(status, message);
        problem.setProperty("code", code);
        return problem;
    }
}
