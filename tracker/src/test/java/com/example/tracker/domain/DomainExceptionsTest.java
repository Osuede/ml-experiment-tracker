package com.example.tracker.domain;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

/** The messages here become the {@code message} field of the API's error body. */
class DomainExceptionsTest {

    @Test
    void invalidRunKeepsTheGivenMessage() {
        assertThat(new InvalidRunException("At least one metric is required"))
                .hasMessage("At least one metric is required");
    }

    @Test
    void unknownMetricNamesTheMetric() {
        assertThat(new UnknownMetricException("auc")).hasMessage("Unknown metric 'auc'");
    }

    @Test
    void unknownMetricWithNoMetricSaysTheParameterIsRequired() {
        assertThat(new UnknownMetricException(null)).hasMessage("Parameter 'metric' is required");
    }

    @Test
    void duplicateRunNamesTheRunAndTheExperiment() {
        assertThat(new DuplicateRunException("churn", "rf-depth-8"))
                .hasMessage("Run 'rf-depth-8' already exists in experiment 'churn'");
    }

    @Test
    void experimentNotFoundNamesTheExperiment() {
        assertThat(new ExperimentNotFoundException("nope")).hasMessage("Experiment 'nope' not found");
    }

    @Test
    void noRunForMetricNamesTheExperimentAndTheMetric() {
        assertThat(new NoRunForMetricException("churn", "rmse"))
                .hasMessage("No run in experiment 'churn' has metric 'rmse'");
    }

    @Test
    void unsupportedFormatNamesTheFormat() {
        assertThat(new UnsupportedFormatException("pdf")).hasMessage("Unsupported report format 'pdf'");
    }

    @Test
    void unsupportedFormatWithNoFormatSaysTheParameterIsRequired() {
        assertThat(new UnsupportedFormatException(null)).hasMessage("Parameter 'format' is required");
    }
}
