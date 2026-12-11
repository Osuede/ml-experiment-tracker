package com.example.tracker.domain;

import java.util.List;

/**
 * Pattern: Port and Adapter (the port).
 *
 * <p>Stores runs. The domain depends only on this interface; storage adapters
 * implement it. Implementations must be thread-safe.
 */
public interface RunRepository {

    /**
     * Stores {@code run} unless its experiment already has a run with the same run name.
     * The check and the store happen as one atomic step.
     *
     * @return {@code true} if the run was stored, {@code false} if it was a duplicate
     */
    boolean saveIfAbsent(ExperimentRun run);

    /**
     * Returns the stored runs of {@code experiment}, in no particular order. Changing the
     * returned list does not change what is stored.
     *
     * @return the runs, or an empty list if the experiment has none
     */
    List<ExperimentRun> findByExperiment(String experiment);
}
