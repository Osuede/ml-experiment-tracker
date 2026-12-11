package com.example.tracker.domain;

import java.util.ArrayList;
import java.util.List;

/** Test double linked after the validator under test: records every run that reaches it. */
final class CapturingValidator extends RunValidator {

    final List<ExperimentRun> received = new ArrayList<>();

    @Override
    public void validate(ExperimentRun run) {
        received.add(run);
    }
}
