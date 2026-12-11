package com.example.tracker.infrastructure;

import com.example.tracker.domain.ExperimentRun;
import com.example.tracker.domain.RunRepository;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

/**
 * Pattern: Port and Adapter (the adapter). Implements the {@link RunRepository} port with a
 * thread-safe map, so a database adapter could replace it without touching the domain.
 * Data is lost on restart.
 */
public class InMemoryRunRepository implements RunRepository {

    /** Keyed by experiment and run name, so the duplicate check is one atomic putIfAbsent. */
    private final ConcurrentMap<String, ExperimentRun> runs = new ConcurrentHashMap<>();

    @Override
    public boolean saveIfAbsent(ExperimentRun run) {
        return runs.putIfAbsent(key(run.getExperiment(), run.getRunName()), run) == null;
    }

    @Override
    public List<ExperimentRun> findByExperiment(String experiment) {
        return runs.values().stream()
                .filter(run -> run.getExperiment().equals(experiment))
                .toList();
    }

    /** Validated names contain only letters, digits, '-' and '_', so '/' cannot cause a clash. */
    private static String key(String experiment, String runName) {
        return experiment + "/" + runName;
    }
}
