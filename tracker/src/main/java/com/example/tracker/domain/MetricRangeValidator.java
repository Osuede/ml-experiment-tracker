package com.example.tracker.domain;

import java.util.Map;
import java.util.Objects;

/**
 * Pattern: Chain of Responsibility (one link in the {@link RunValidator} chain).
 *
 * <p>Validation rule 4: every metric value is a finite number inside its metric's valid range.
 * Expects to run after {@link MetricNameValidator}.
 */
public final class MetricRangeValidator extends RunValidator {

    private final MetricRuleFactory rules;

    public MetricRangeValidator(MetricRuleFactory rules) {
        this.rules = Objects.requireNonNull(rules, "rules");
    }

    @Override
    public void validate(ExperimentRun run) {
        for (Map.Entry<String, Double> metric : run.getMetrics().entrySet()) {
            if (!rules.forName(metric.getKey()).isValid(metric.getValue())) {
                throw new InvalidRunException(
                        "Metric '" + metric.getKey() + "' has invalid value " + metric.getValue());
            }
        }
        super.validate(run);
    }
}
