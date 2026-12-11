package com.example.tracker.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class MetricPresenceValidatorTest {

    private final RunValidator validator = new MetricPresenceValidator();
    private final CapturingValidator next = new CapturingValidator();

    @BeforeEach
    void linkNext() {
        validator.setNext(next);
    }

    @Test
    void rejectsARunWithNoMetrics() {
        ExperimentRun run = new RunBuilder().experiment("churn").runName("rf").build();

        assertThatThrownBy(() -> validator.validate(run))
                .isInstanceOf(InvalidRunException.class)
                .hasMessage("At least one metric is required");
        assertThat(next.received).isEmpty();
    }

    @Test
    void passesOnARunWithAMetric() {
        ExperimentRun run = new RunBuilder().experiment("churn").runName("rf").metric("rmse", 1.9).build();

        validator.validate(run);

        assertThat(next.received).containsExactly(run);
    }
}
