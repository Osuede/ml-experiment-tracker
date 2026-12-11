package com.example.tracker.domain;

import java.util.regex.Pattern;

/**
 * Pattern: Chain of Responsibility (one link in the {@link RunValidator} chain).
 *
 * <p>Validation rule 1: the experiment name and the run name are not blank and use only
 * letters, digits, dash and underscore.
 */
public final class NameValidator extends RunValidator {

    private static final Pattern ALLOWED = Pattern.compile("[A-Za-z0-9_-]+");

    @Override
    public void validate(ExperimentRun run) {
        check("Experiment name", run.getExperiment());
        check("Run name", run.getRunName());
        super.validate(run);
    }

    private static void check(String label, String name) {
        if (name == null || name.isBlank()) {
            throw new InvalidRunException(label + " must not be blank");
        }
        if (!ALLOWED.matcher(name).matches()) {
            throw new InvalidRunException(
                    label + " '" + name + "' may only contain letters, digits, '-' and '_'");
        }
    }
}
