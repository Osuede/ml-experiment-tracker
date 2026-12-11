package com.example.tracker.domain;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/**
 * Pattern: Builder (builds {@link ExperimentRun}).
 *
 * <p>Collects the run's fields one call at a time, then
 * assembles the run with a generated UUID and the current UTC time.
 *
 * <p>The builder does not check names or metric values; the {@link RunValidator} chain does
 * that after the run is built (UC-1, step 3). It does reject {@code null} parameter keys,
 * parameter values and metric names, which are programming errors.
 */
public final class RunBuilder {

    private String experiment;
    private String runName;
    private final Map<String, String> params = new LinkedHashMap<>();
    private final Map<String, Double> metrics = new LinkedHashMap<>();

    public RunBuilder experiment(String name) {
        this.experiment = name;
        return this;
    }

    public RunBuilder runName(String name) {
        this.runName = name;
        return this;
    }

    /** Adds a parameter. A repeated key replaces the earlier value. */
    public RunBuilder param(String key, String value) {
        params.put(Objects.requireNonNull(key, "param key"), Objects.requireNonNull(value, "param value"));
        return this;
    }

    /** Adds a metric. A repeated name replaces the earlier value. */
    public RunBuilder metric(String name, double value) {
        metrics.put(Objects.requireNonNull(name, "metric name"), value);
        return this;
    }

    /** Assembles a new run. Every call gives a run with its own id and timestamp. */
    public ExperimentRun build() {
        return new ExperimentRun(UUID.randomUUID().toString(), experiment, runName,
                params, metrics, Instant.now());
    }
}
