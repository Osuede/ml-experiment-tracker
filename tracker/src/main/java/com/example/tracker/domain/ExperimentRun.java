package com.example.tracker.domain;

import java.time.Instant;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/**
 * One recorded training run: its parameters and evaluation metrics.
 *
 * <p>Immutable. Built only by {@link RunBuilder}, which supplies the generated id and the UTC
 * timestamp. A freshly built run is not yet validated: that is the job of the
 * {@link RunValidator} chain.
 */
public final class ExperimentRun {

    private final String id;
    private final String experiment;
    private final String runName;
    private final Map<String, String> params;
    private final Map<String, Double> metrics;
    private final Instant createdAt;

    ExperimentRun(String id, String experiment, String runName,
                  Map<String, String> params, Map<String, Double> metrics, Instant createdAt) {
        this.id = Objects.requireNonNull(id, "id");
        this.experiment = experiment;
        this.runName = runName;
        this.params = Collections.unmodifiableMap(new LinkedHashMap<>(params));
        this.metrics = Collections.unmodifiableMap(new LinkedHashMap<>(metrics));
        this.createdAt = Objects.requireNonNull(createdAt, "createdAt");
    }

    public String getId() {
        return id;
    }

    public String getExperiment() {
        return experiment;
    }

    public String getRunName() {
        return runName;
    }

    /** Free-form parameters, in the order they were added. Unmodifiable. */
    public Map<String, String> getParams() {
        return params;
    }

    /** Metric values by metric name, in the order they were added. Unmodifiable. */
    public Map<String, Double> getMetrics() {
        return metrics;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    /** Runs are entities: two runs are equal when they have the same id. */
    @Override
    public boolean equals(Object other) {
        return this == other || (other instanceof ExperimentRun run && id.equals(run.id));
    }

    @Override
    public int hashCode() {
        return id.hashCode();
    }

    @Override
    public String toString() {
        return "ExperimentRun[id=" + id + ", experiment=" + experiment + ", runName=" + runName
                + ", params=" + params + ", metrics=" + metrics + ", createdAt=" + createdAt + "]";
    }
}
