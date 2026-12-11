package com.example.tracker.web;

import com.example.tracker.domain.DuplicateRunException;
import com.example.tracker.domain.ExperimentNotFoundException;
import com.example.tracker.domain.InvalidRunException;
import com.example.tracker.domain.NoRunForMetricException;
import com.example.tracker.domain.UnknownMetricException;
import com.example.tracker.domain.UnsupportedFormatException;
import jakarta.servlet.http.HttpServletRequest;
import java.util.Arrays;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.ErrorResponse;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.NoHandlerFoundException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

/**
 * Turns every failure into an HTTP status and the error body {@code {"code": ..., "message": ...}}
 * (spec section 5): the domain exceptions, a body that is not a run, and the request errors Spring
 * detects itself, such as an unknown URL. Anything unexpected becomes 500 INTERNAL_ERROR.
 */
@RestControllerAdvice
public class ApiExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(ApiExceptionHandler.class);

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

    /** A URL that matches no endpoint. */
    @ExceptionHandler({NoResourceFoundException.class, NoHandlerFoundException.class})
    ResponseEntity<ErrorBody> unknownEndpoint(HttpServletRequest request) {
        return error(HttpStatus.NOT_FOUND, "ENDPOINT_NOT_FOUND",
                "No endpoint " + request.getMethod() + " " + request.getRequestURI());
    }

    /** A known URL called with the wrong HTTP method. Keeps Spring's Allow header. */
    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    ResponseEntity<ErrorBody> methodNotAllowed(HttpRequestMethodNotSupportedException e) {
        String message = "Method " + e.getMethod() + " is not allowed here";
        if (e.getSupportedMethods() != null) {
            message += "; allowed methods: "
                    + Arrays.stream(e.getSupportedMethods()).sorted().collect(Collectors.joining(", "));
        }
        return error(HttpStatus.METHOD_NOT_ALLOWED, e.getHeaders(), "METHOD_NOT_ALLOWED", message);
    }

    /** A request body sent as something other than JSON. Keeps Spring's Accept header. */
    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    ResponseEntity<ErrorBody> unsupportedMediaType(HttpMediaTypeNotSupportedException e) {
        MediaType sent = e.getContentType();
        String problem = sent == null
                ? "The request has no content type"
                : "Content type '" + sent.getType() + "/" + sent.getSubtype() + "' is not supported";
        return error(HttpStatus.UNSUPPORTED_MEDIA_TYPE, e.getHeaders(), "UNSUPPORTED_MEDIA_TYPE",
                problem + "; send JSON (application/json)");
    }

    /**
     * Anything else. A request error Spring detected that has no handler above (for example 406
     * when the Accept header asks for a type the endpoint cannot produce) keeps its status, and the
     * status name becomes the code. Any other exception is a bug: it is logged, and the client gets
     * 500 INTERNAL_ERROR without internal details.
     */
    @ExceptionHandler(Exception.class)
    ResponseEntity<ErrorBody> unexpected(Exception e) {
        if (e instanceof ErrorResponse springError) {
            HttpStatusCode status = springError.getStatusCode();
            HttpStatus known = HttpStatus.resolve(status.value());
            String code = known != null ? known.name() : "HTTP_" + status.value();
            String detail = springError.getBody().getDetail();
            String message = detail != null ? detail : (known != null ? known.getReasonPhrase() : code);
            return error(status, springError.getHeaders(), code, message);
        }
        log.error("Unexpected error while handling a request", e);
        return error(HttpStatus.INTERNAL_SERVER_ERROR, "INTERNAL_ERROR", "Unexpected server error");
    }

    private static ResponseEntity<ErrorBody> error(HttpStatusCode status, String code, String message) {
        return error(status, HttpHeaders.EMPTY, code, message);
    }

    /** The content type is set here so an error is JSON whatever the request asked to accept. */
    private static ResponseEntity<ErrorBody> error(HttpStatusCode status, HttpHeaders headers,
                                                   String code, String message) {
        return ResponseEntity.status(status)
                .headers(headers)
                .contentType(MediaType.APPLICATION_JSON)
                .body(new ErrorBody(code, message));
    }
}
