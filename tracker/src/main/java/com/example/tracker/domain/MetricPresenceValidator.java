package com.example.tracker.domain;

/**
 * Pattern: Chain of Responsibility (one link in the {@link RunValidator} chain).
 *
 * <p>Validation rule 2: at least one metric is present.
 */
public final class MetricPresenceValidator extends RunValidator {

    @Override
    public void validate(ExperimentRun run) {
        if (run.getMetrics().isEmpty()) {
            throw new InvalidRunException("At least one metric is required");
        }
        super.validate(run);
    }
}
