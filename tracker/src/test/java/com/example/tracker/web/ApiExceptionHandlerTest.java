package com.example.tracker.web;

import static org.assertj.core.api.Assertions.assertThat;

import com.example.tracker.domain.DuplicateRunException;
import com.example.tracker.domain.ExperimentNotFoundException;
import com.example.tracker.domain.InvalidRunException;
import com.example.tracker.domain.NoRunForMetricException;
import com.example.tracker.domain.UnknownMetricException;
import com.example.tracker.domain.UnsupportedFormatException;
import com.example.tracker.web.ApiExceptionHandler.ErrorBody;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.mock.http.MockHttpInputMessage;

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
    void anUnreadableBodyIs400InvalidRun() {
        HttpMessageNotReadableException e =
                new HttpMessageNotReadableException("bad JSON", new MockHttpInputMessage(new byte[0]));

        assertError(handler.unreadableBody(e), HttpStatus.BAD_REQUEST, "INVALID_RUN",
                "Request body must be JSON with runName, params (text values) and metrics (numbers)");
    }
}
