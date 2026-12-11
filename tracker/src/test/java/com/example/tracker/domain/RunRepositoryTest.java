package com.example.tracker.domain;

import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

/**
 * Runs the {@link RunRepositoryContract} against a minimal reference implementation, so the
 * contract is known to be achievable before the real adapters exist. The infrastructure
 * adapters' tests will extend the same contract.
 */
class RunRepositoryTest extends RunRepositoryContract {

    @Override
    protected RunRepository newRepository() {
        return new ReferenceRunRepository();
    }

    /** The simplest correct adapter: a concurrent map keyed by experiment and run name. */
    private static final class ReferenceRunRepository implements RunRepository {

        private final ConcurrentMap<List<String>, ExperimentRun> runs = new ConcurrentHashMap<>();

        @Override
        public boolean saveIfAbsent(ExperimentRun run) {
            return runs.putIfAbsent(List.of(run.getExperiment(), run.getRunName()), run) == null;
        }

        @Override
        public List<ExperimentRun> findByExperiment(String experiment) {
            return runs.values().stream().filter(run -> run.getExperiment().equals(experiment)).toList();
        }
    }
}
