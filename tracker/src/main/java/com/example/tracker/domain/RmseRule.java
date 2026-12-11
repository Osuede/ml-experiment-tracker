package com.example.tracker.domain;

/**
 * Pattern: Strategy (a concrete {@link MetricRule}).
 *
 * <p>Root mean squared error, 0 or more. Lower is better.
 */
public final class RmseRule implements MetricRule {

    RmseRule() {
        // Created only by MetricRuleFactory.
    }

    @Override
    public String name() {
        return "rmse";
    }

    @Override
    public boolean isValid(double value) {
        return Double.isFinite(value) && value >= 0.0;
    }

    @Override
    public boolean isBetter(double candidate, double current) {
        return candidate < current;
    }
}
