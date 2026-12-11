package com.example.tracker.web;

import com.example.tracker.domain.DuplicateRunException;
import com.example.tracker.domain.ExperimentNotFoundException;
import com.example.tracker.domain.InvalidRunException;
import com.example.tracker.domain.NoRunForMetricException;
import com.example.tracker.domain.UnknownMetricException;
import com.example.tracker.domain.UnsupportedFormatException;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * Maps each domain exception to an HTTP status and error code (spec section 5), with the error
 * body {@code {"code": ..., "message": ...}}.
 */
@RestControllerAdvice
public class ApiExceptionHandler {

    /** The error body the spec uses for every failure. */
    public record ErrorBody(String code, String message) {
    }

    @ExceptionHandler(InvalidRunException.class)
    ResponseEntity<ErrorBody> invalidRun(InvalidRunException e) {
        return error(HttpStatus.BAD_REQUEST, "INVALID_RUN", e.getMessage());
    }

    @ExceptionHandler(UnknownMetricException.class)
    ResponseEntity<ErrorBody> unknownMetric(UnknownMetricException e) {
        return error(HttpStatus.BAD_REQUEST, "UNKNOWN_METRIC", e.getMessage());
    }

    @ExceptionHandler(DuplicateRunException.class)
    ResponseEntity<ErrorBody> duplicateRun(DuplicateRunException e) {
        return error(HttpStatus.CONFLICT, "DUPLICATE_RUN", e.getMessage());
    }

    @ExceptionHandler(ExperimentNotFoundException.class)
    ResponseEntity<ErrorBody> experimentNotFound(ExperimentNotFoundException e) {
        return error(HttpStatus.NOT_FOUND, "EXPERIMENT_NOT_FOUND", e.getMessage());
    }

    @ExceptionHandler(NoRunForMetricException.class)
    ResponseEntity<ErrorBody> noRunForMetric(NoRunForMetricException e) {
        return error(HttpStatus.NOT_FOUND, "NO_RUN_FOR_METRIC", e.getMessage());
    }

    @ExceptionHandler(UnsupportedFormatException.class)
    ResponseEntity<ErrorBody> unsupportedFormat(UnsupportedFormatException e) {
        return error(HttpStatus.BAD_REQUEST, "UNSUPPORTED_FORMAT", e.getMessage());
    }

    /** A POST body that is missing or is not a run, for example a metric value that is not a number. */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    ResponseEntity<ErrorBody> unreadableBody(HttpMessageNotReadableException e) {
        return error(HttpStatus.BAD_REQUEST, "INVALID_RUN",
                "Request body must be JSON with runName, params (text values) and metrics (numbers)");
    }

    /** The content type is set here so an error is JSON whatever the request asked to accept. */
    private static ResponseEntity<ErrorBody> error(HttpStatus status, String code, String message) {
        return ResponseEntity.status(status)
                .contentType(MediaType.APPLICATION_JSON)
                .body(new ErrorBody(code, message));
    }
}
