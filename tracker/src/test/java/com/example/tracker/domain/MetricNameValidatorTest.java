package com.example.tracker.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class MetricNameValidatorTest {

    private final RunValidator validator = new MetricNameValidator(new MetricRuleFactory());
    private final CapturingValidator next = new CapturingValidator();

    @BeforeEach
    void linkNext() {
        validator.setNext(next);
    }

    private static RunBuilder churnRun() {
        return new RunBuilder().experiment("churn").runName("rf");
    }

    @Test
    void passesOnARunWhoseMetricsAreAllKnown() {
        ExperimentRun run = churnRun().metric("accuracy", 0.9).metric("f1", 0.8).metric("rmse", 1.9).build();

        validator.validate(run);

        assertThat(next.received).containsExactly(run);
    }

    @Test
    void rejectsAnUnknownMetric() {
        ExperimentRun run = churnRun().metric("accuracy", 0.9).metric("auc", 0.7).build();

        assertThatThrownBy(() -> validator.validate(run))
                .isInstanceOf(UnknownMetricException.class)
                .hasMessage("Unknown metric 'auc'");
        assertThat(next.received).isEmpty();
    }

    @Test
    void leavesRangeChecksToTheNextValidator() {
        ExperimentRun run = churnRun().metric("accuracy", 1.4).build();

        validator.validate(run);

        assertThat(next.received).containsExactly(run);
    }

    @Test
    void requiresAFactory() {
        assertThatNullPointerException().isThrownBy(() -> new MetricNameValidator(null));
    }
}
