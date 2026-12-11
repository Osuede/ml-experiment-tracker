package com.example.tracker.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;

class ExperimentRunTest {

    private static final Instant T0 = Instant.parse("2026-01-01T00:00:00Z");

    private static ExperimentRun run(String id, String experiment, String runName) {
        return new ExperimentRun(id, experiment, runName, Map.of(), Map.of("accuracy", 0.9), T0);
    }

    @Test
    void exposesAllFields() {
        ExperimentRun run = new ExperimentRun("id-1", "churn", "rf-depth-8",
                Map.of("model", "random_forest"), Map.of("accuracy", 0.91), T0);

        assertThat(run.getId()).isEqualTo("id-1");
        assertThat(run.getExperiment()).isEqualTo("churn");
        assertThat(run.getRunName()).isEqualTo("rf-depth-8");
        assertThat(run.getParams()).containsOnly(Map.entry("model", "random_forest"));
        assertThat(run.getMetrics()).containsOnly(Map.entry("accuracy", 0.91));
        assertThat(run.getCreatedAt()).isEqualTo(T0);
    }

    @Test
    void copiesMapsSoLaterChangesToTheSourceDoNotLeakIn() {
        Map<String, String> params = new HashMap<>(Map.of("model", "rf"));
        Map<String, Double> metrics = new HashMap<>(Map.of("accuracy", 0.9));
        ExperimentRun run = new ExperimentRun("id-1", "churn", "rf", params, metrics, T0);

        params.put("maxDepth", "8");
        metrics.put("f1", 0.8);

        assertThat(run.getParams()).containsOnlyKeys("model");
        assertThat(run.getMetrics()).containsOnlyKeys("accuracy");
    }

    @Test
    void mapsAreUnmodifiable() {
        ExperimentRun run = run("id-1", "churn", "rf");

        assertThatThrownBy(() -> run.getParams().put("k", "v"))
                .isInstanceOf(UnsupportedOperationException.class);
        assertThatThrownBy(() -> run.getMetrics().put("f1", 0.5))
                .isInstanceOf(UnsupportedOperationException.class);
    }

    @Test
    void keepsMetricsInTheOrderTheyWereAdded() {
        Map<String, Double> metrics = new LinkedHashMap<>();
        metrics.put("rmse", 1.9);
        metrics.put("accuracy", 0.9);
        metrics.put("f1", 0.8);

        ExperimentRun run = new ExperimentRun("id-1", "churn", "rf", Map.of(), metrics, T0);

        assertThat(run.getMetrics().keySet()).containsExactly("rmse", "accuracy", "f1");
    }

    @Test
    void runsWithTheSameIdAreEqual() {
        ExperimentRun original = run("id-1", "churn", "a");
        ExperimentRun sameId = run("id-1", "other", "b");
        ExperimentRun otherId = run("id-2", "churn", "a");

        assertThat(original).isEqualTo(sameId).hasSameHashCodeAs(sameId).isNotEqualTo(otherId);
    }

    @Test
    void requiresAnIdAndATimestamp() {
        assertThatNullPointerException().isThrownBy(
                () -> new ExperimentRun(null, "churn", "rf", Map.of(), Map.of(), T0));
        assertThatNullPointerException().isThrownBy(
                () -> new ExperimentRun("id-1", "churn", "rf", Map.of(), Map.of(), null));
    }
}
