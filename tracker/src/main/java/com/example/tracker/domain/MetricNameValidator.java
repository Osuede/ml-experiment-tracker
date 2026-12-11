package com.example.tracker.domain;

import java.util.Objects;

/**
 * Pattern: Chain of Responsibility (one link in the {@link RunValidator} chain).
 *
 * <p>Validation rule 3: every metric name is a known metric. Fails with
 * {@link UnknownMetricException} rather than {@link InvalidRunException}.
 */
public final class MetricNameValidator extends RunValidator {

    private final MetricRuleFactory rules;

    public MetricNameValidator(MetricRuleFactory rules) {
        this.rules = Objects.requireNonNull(rules, "rules");
    }

    @Override
    public void validate(ExperimentRun run) {
        for (String name : run.getMetrics().keySet()) {
            rules.forName(name); // throws UnknownMetricException if the name is not known
        }
        super.validate(run);
    }
}
