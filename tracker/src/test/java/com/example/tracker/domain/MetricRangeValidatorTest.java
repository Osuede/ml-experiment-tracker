package com.example.tracker.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class MetricRangeValidatorTest {

    private final RunValidator validator = new MetricRangeValidator(new MetricRuleFactory());
    private final CapturingValidator next = new CapturingValidator();

    @BeforeEach
    void linkNext() {
        validator.setNext(next);
    }

    private static ExperimentRun runWith(String metric, double value) {
        return new RunBuilder().experiment("churn").runName("rf").metric(metric, value).build();
    }

    @ParameterizedTest
    @CsvSource({"accuracy, 0.0", "accuracy, 1.0", "f1, 0.0", "f1, 1.0", "rmse, 0.0", "rmse, 1000000"})
    void acceptsValuesUpToTheEdgesOfTheRangeAndPassesTheRunOn(String metric, double value) {
        ExperimentRun run = runWith(metric, value);

        validator.validate(run);

        assertThat(next.received).containsExactly(run);
    }

    @ParameterizedTest
    @CsvSource({
            "accuracy, 1.4",
            "accuracy, -0.1",
            "f1, 1.01",
            "rmse, -0.5",
            "accuracy, NaN",
            "rmse, Infinity",
            "f1, -Infinity"
    })
    void rejectsValuesOutsideTheRangeOrNotFinite(String metric, double value) {
        assertThatThrownBy(() -> validator.validate(runWith(metric, value)))
                .isInstanceOf(InvalidRunException.class)
                .hasMessage("Metric '" + metric + "' has invalid value " + value);
        assertThat(next.received).isEmpty();
    }

    @Test
    void rejectsTheRunIfAnyOneValueIsInvalid() {
        ExperimentRun run = new RunBuilder().experiment("churn").runName("rf")
                .metric("accuracy", 0.9).metric("rmse", -1.0).build();

        assertThatThrownBy(() -> validator.validate(run)).isInstanceOf(InvalidRunException.class);
    }

    @Test
    void requiresAFactory() {
        assertThatNullPointerException().isThrownBy(() -> new MetricRangeValidator(null));
    }
}
