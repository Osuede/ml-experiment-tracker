package com.example.tracker.web;

import static org.assertj.core.api.Assertions.assertThat;

import com.example.tracker.domain.DuplicateRunException;
import com.example.tracker.domain.ExperimentNotFoundException;
import com.example.tracker.domain.InvalidRunException;
import com.example.tracker.domain.NoRunForMetricException;
import com.example.tracker.domain.UnknownMetricException;
import com.example.tracker.domain.UnsupportedFormatException;
import com.example.tracker.web.ApiExceptionHandler.ErrorBody;
import jakarta.servlet.http.HttpServletRequest;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.mock.http.MockHttpInputMessage;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.HttpMediaTypeNotAcceptableException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.servlet.NoHandlerFoundException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

@ExtendWith(OutputCaptureExtension.class)
class ApiExceptionHandlerTest {

    private final ApiExceptionHandler handler = new ApiExceptionHandler();

    private static void assertError(ResponseEntity<ErrorBody> response, HttpStatus status, String code, String message) {
        assertThat(response.getStatusCode()).isEqualTo(status);
        assertThat(response.getHeaders().getContentType()).isEqualTo(MediaType.APPLICATION_JSON);
        assertThat(response.getBody()).isEqualTo(new ErrorBody(code, message));
    }

    @Test
    void invalidRunIs400InvalidRun() {
        assertError(handler.invalidRun(new InvalidRunException("At least one metric is required")),
                HttpStatus.BAD_REQUEST, "INVALID_RUN", "At least one metric is required");
    }

    @Test
    void unknownMetricIs400UnknownMetric() {
        assertError(handler.unknownMetric(new UnknownMetricException("auc")),
                HttpStatus.BAD_REQUEST, "UNKNOWN_METRIC", "Unknown metric 'auc'");
    }

    @Test
    void aMissingMetricIs400UnknownMetricSayingItIsRequired() {
        assertError(handler.unknownMetric(new UnknownMetricException(null)),
                HttpStatus.BAD_REQUEST, "UNKNOWN_METRIC", "Parameter 'metric' is required");
    }

    @Test
    void duplicateRunIs409DuplicateRun() {
        assertError(handler.duplicateRun(new DuplicateRunException("churn", "rf-depth-8")),
                HttpStatus.CONFLICT, "DUPLICATE_RUN", "Run 'rf-depth-8' already exists in experiment 'churn'");
    }

    @Test
    void experimentNotFoundIs404ExperimentNotFound() {
        assertError(handler.experimentNotFound(new ExperimentNotFoundException("nope")),
                HttpStatus.NOT_FOUND, "EXPERIMENT_NOT_FOUND", "Experiment 'nope' not found");
    }

    @Test
    void noRunForMetricIs404NoRunForMetric() {
        assertError(handler.noRunForMetric(new NoRunForMetricException("churn", "rmse")),
                HttpStatus.NOT_FOUND, "NO_RUN_FOR_METRIC", "No run in experiment 'churn' has metric 'rmse'");
    }

    @Test
    void unsupportedFormatIs400UnsupportedFormat() {
        assertError(handler.unsupportedFormat(new UnsupportedFormatException("pdf")),
                HttpStatus.BAD_REQUEST, "UNSUPPORTED_FORMAT", "Unsupported report format 'pdf'");
    }

    @Test
    void aMissingFormatIs400UnsupportedFormatSayingItIsRequired() {
        assertError(handler.unsupportedFormat(new UnsupportedFormatException(null)),
                HttpStatus.BAD_REQUEST, "UNSUPPORTED_FORMAT", "Parameter 'format' is required");
    }

    @Test
    void anUnreadableBodyIs400InvalidRun() {
        HttpMessageNotReadableException e =
                new HttpMessageNotReadableException("bad JSON", new MockHttpInputMessage(new byte[0]));

        assertError(handler.unreadableBody(e), HttpStatus.BAD_REQUEST, "INVALID_RUN",
                "Request body must be JSON with runName, params (text values) and metrics (numbers)");
    }

    @Test
    void anUnknownUrlIs404EndpointNotFoundNamingTheRequest() {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/nothing-here");

        assertError(handler.unknownEndpoint(request),
                HttpStatus.NOT_FOUND, "ENDPOINT_NOT_FOUND", "No endpoint GET /api/nothing-here");
    }

    @Test
    void theUnknownUrlHandlerCoversSpringsNotFoundExceptions() throws Exception {
        Class<?>[] handled = ApiExceptionHandler.class
                .getDeclaredMethod("unknownEndpoint", HttpServletRequest.class)
                .getAnnotation(ExceptionHandler.class).value();

        assertThat(handled).containsExactlyInAnyOrder(NoResourceFoundException.class, NoHandlerFoundException.class);
    }

    @Test
    void aWrongMethodIs405MethodNotAllowedAndKeepsTheAllowHeader() {
        var e = new HttpRequestMethodNotSupportedException("DELETE", List.of("POST", "GET"));

        ResponseEntity<ErrorBody> response = handler.methodNotAllowed(e);

        assertError(response, HttpStatus.METHOD_NOT_ALLOWED, "METHOD_NOT_ALLOWED",
                "Method DELETE is not allowed here; allowed methods: GET, POST");
        assertThat(response.getHeaders().getAllow()).containsExactlyInAnyOrder(HttpMethod.GET, HttpMethod.POST);
    }

    @Test
    void aWrongMethodWithNoKnownAlternativesStillHasAMessage() {
        var e = new HttpRequestMethodNotSupportedException("PATCH");

        assertError(handler.methodNotAllowed(e), HttpStatus.METHOD_NOT_ALLOWED, "METHOD_NOT_ALLOWED",
                "Method PATCH is not allowed here");
    }

    @Test
    void aWrongContentTypeIs415UnsupportedMediaTypeAndKeepsTheAcceptHeader() {
        var e = new HttpMediaTypeNotSupportedException(MediaType.parseMediaType("text/plain;charset=UTF-8"),
                List.of(MediaType.APPLICATION_JSON));

        ResponseEntity<ErrorBody> response = handler.unsupportedMediaType(e);

        assertError(response, HttpStatus.UNSUPPORTED_MEDIA_TYPE, "UNSUPPORTED_MEDIA_TYPE",
                "Content type 'text/plain' is not supported; send JSON (application/json)");
        assertThat(response.getHeaders().getAccept()).containsExactly(MediaType.APPLICATION_JSON);
    }

    @Test
    void aMissingContentTypeIs415UnsupportedMediaType() {
        var e = new HttpMediaTypeNotSupportedException((MediaType) null, List.of(MediaType.APPLICATION_JSON));

        assertError(handler.unsupportedMediaType(e), HttpStatus.UNSUPPORTED_MEDIA_TYPE, "UNSUPPORTED_MEDIA_TYPE",
                "The request has no content type; send JSON (application/json)");
    }

    @Test
    void anotherSpringRequestErrorKeepsItsStatusAndUsesTheStatusNameAsCode() {
        var e = new HttpMediaTypeNotAcceptableException(List.of(MediaType.APPLICATION_JSON));

        ResponseEntity<ErrorBody> response = handler.unexpected(e);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_ACCEPTABLE);
        assertThat(response.getHeaders().getContentType()).isEqualTo(MediaType.APPLICATION_JSON);
        assertThat(response.getBody().code()).isEqualTo("NOT_ACCEPTABLE");
        assertThat(response.getBody().message()).isEqualTo(e.getBody().getDetail());
        assertThat(response.getHeaders().getAccept()).containsExactly(MediaType.APPLICATION_JSON);
    }

    @Test
    void anyOtherExceptionIs500InternalErrorWithoutItsDetails(CapturedOutput output) {
        ResponseEntity<ErrorBody> response = handler.unexpected(new IllegalStateException("secret internals"));

        assertError(response, HttpStatus.INTERNAL_SERVER_ERROR, "INTERNAL_ERROR", "Unexpected server error");
        assertThat(output).contains("Unexpected error while handling a request").contains("secret internals");
    }
}
