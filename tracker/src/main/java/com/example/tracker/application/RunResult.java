package com.example.tracker.application;

import com.example.tracker.domain.ExperimentRun;
import java.util.List;
import java.util.Objects;

/** What logging a run returns: the stored run and the metrics it is now best for (UC-1, step 6). */
public record RunResult(ExperimentRun run, List<String> newBestFor) {

    public RunResult {
        Objects.requireNonNull(run, "run");
        newBestFor = List.copyOf(Objects.requireNonNull(newBestFor, "newBestFor"));
    }
}
