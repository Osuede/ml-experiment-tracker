package com.example.tracker.domain;

import java.util.List;
import java.util.Objects;

/**
 * Pattern: Observer (the event). TrackingService publishes it; NewBestNotifier listens for it.
 *
 * <p>Published after a run is stored (UC-5). {@code newBestFor} lists the metrics for which the
 * run is now the best in its experiment, and is empty when it set no new best.
 *
 * <p>A plain record, so the domain needs no Spring types to publish it.
 */
public record RunLoggedEvent(ExperimentRun run, List<String> newBestFor) {

    public RunLoggedEvent {
        Objects.requireNonNull(run, "run");
        newBestFor = List.copyOf(Objects.requireNonNull(newBestFor, "newBestFor"));
    }
}
