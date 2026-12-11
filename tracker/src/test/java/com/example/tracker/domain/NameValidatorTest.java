package com.example.tracker.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

class NameValidatorTest {

    private final RunValidator validator = new NameValidator();
    private final CapturingValidator next = new CapturingValidator();

    @BeforeEach
    void linkNext() {
        validator.setNext(next);
    }

    private static ExperimentRun run(String experiment, String runName) {
        return new RunBuilder().experiment(experiment).runName(runName).metric("accuracy", 0.9).build();
    }

    @ParameterizedTest
    @ValueSource(strings = {"churn", "rf-depth-8", "run_2", "A1", "x", "-_-"})
    void acceptsLettersDigitsDashAndUnderscoreAndPassesTheRunOn(String name) {
        ExperimentRun run = run(name, name);

        validator.validate(run);

        assertThat(next.received).containsExactly(run);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   ", "\t"})
    void rejectsABlankExperimentName(String name) {
        assertThatThrownBy(() -> validator.validate(run(name, "rf")))
                .isInstanceOf(InvalidRunException.class)
                .hasMessage("Experiment name must not be blank");
        assertThat(next.received).isEmpty();
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   ", "\t"})
    void rejectsABlankRunName(String name) {
        assertThatThrownBy(() -> validator.validate(run("churn", name)))
                .isInstanceOf(InvalidRunException.class)
                .hasMessage("Run name must not be blank");
        assertThat(next.received).isEmpty();
    }

    @ParameterizedTest
    @ValueSource(strings = {"churn data", "churn/2026", "churn.v2", "rf+8", "café", " churn"})
    void rejectsOtherCharactersInTheExperimentName(String name) {
        assertThatThrownBy(() -> validator.validate(run(name, "rf")))
                .isInstanceOf(InvalidRunException.class)
                .hasMessage("Experiment name '" + name + "' may only contain letters, digits, '-' and '_'");
        assertThat(next.received).isEmpty();
    }

    @ParameterizedTest
    @ValueSource(strings = {"rf depth", "rf/8", "rf.8", "rf#8", "café"})
    void rejectsOtherCharactersInTheRunName(String name) {
        assertThatThrownBy(() -> validator.validate(run("churn", name)))
                .isInstanceOf(InvalidRunException.class)
                .hasMessage("Run name '" + name + "' may only contain letters, digits, '-' and '_'");
        assertThat(next.received).isEmpty();
    }
}
