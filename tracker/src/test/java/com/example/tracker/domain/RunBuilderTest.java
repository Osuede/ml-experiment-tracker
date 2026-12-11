package com.example.tracker.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;
import static org.assertj.core.api.Assertions.entry;

import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class RunBuilderTest {

    private static RunBuilder validBuilder() {
        return new RunBuilder().experiment("churn").runName("rf-depth-8").metric("accuracy", 0.91);
    }

    @Test
    void buildsARunFromEveryField() {
        ExperimentRun run = new RunBuilder()
                .experiment("churn")
                .runName("rf-depth-8")
                .param("model", "random_forest")
                .param("maxDepth", "8")
                .metric("accuracy", 0.91)
                .metric("f1", 0.88)
                .build();

        assertThat(run.getExperiment()).isEqualTo("churn");
        assertThat(run.getRunName()).isEqualTo("rf-depth-8");
        assertThat(run.getParams()).containsExactly(entry("model", "random_forest"), entry("maxDepth", "8"));
        assertThat(run.getMetrics()).containsExactly(entry("accuracy", 0.91), entry("f1", 0.88));
    }

    @Test
    void generatesAUuidAndTheCurrentTime() {
        Instant before = Instant.now();
        ExperimentRun run = validBuilder().build();
        Instant after = Instant.now();

        assertThatCode(() -> UUID.fromString(run.getId())).doesNotThrowAnyException();
        assertThat(run.getCreatedAt()).isBetween(before, after);
    }

    @Test
    void eachBuildGivesANewRunUnaffectedByLaterBuilderCalls() {
        RunBuilder builder = validBuilder();
        ExperimentRun first = builder.build();
        builder.metric("f1", 0.5);
        ExperimentRun second = builder.build();

        assertThat(first.getId()).isNotEqualTo(second.getId());
        assertThat(first.getMetrics()).doesNotContainKey("f1");
        assertThat(second.getMetrics()).containsKey("f1");
    }

    @Test
    void paramsMayBeEmpty() {
        assertThat(validBuilder().build().getParams()).isEmpty();
    }

    @Test
    void aRepeatedKeyKeepsTheLastValue() {
        ExperimentRun run = validBuilder()
                .param("model", "svm").param("model", "random_forest")
                .metric("accuracy", 0.80).metric("accuracy", 0.91)
                .build();

        assertThat(run.getParams()).containsOnly(entry("model", "random_forest"));
        assertThat(run.getMetrics()).containsOnly(entry("accuracy", 0.91));
    }

    @Test
    void leavesValidationToTheValidatorChain() {
        ExperimentRun run = new RunBuilder().runName(" ").metric("auc", Double.NaN).build();

        assertThat(run.getExperiment()).isNull();
        assertThat(run.getRunName()).isEqualTo(" ");
        assertThat(run.getMetrics()).containsOnly(entry("auc", Double.NaN));
    }

    @Test
    void rejectsNullParamKeysParamValuesAndMetricNames() {
        RunBuilder builder = new RunBuilder();

        assertThatNullPointerException().isThrownBy(() -> builder.param(null, "v"));
        assertThatNullPointerException().isThrownBy(() -> builder.param("k", null));
        assertThatNullPointerException().isThrownBy(() -> builder.metric(null, 0.5));
    }
}
