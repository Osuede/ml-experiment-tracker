package com.example.tracker.domain;

/**
 * Pattern: Strategy (a concrete {@link MetricRule}).
 *
 * <p>F1 score, from 0 to 1. Higher is better.
 */
public final class F1Rule implements MetricRule {

    F1Rule() {
        // Created only by MetricRuleFactory.
    }

    @Override
    public String name() {
        return "f1";
    }

    @Override
    public boolean isValid(double value) {
        return Double.isFinite(value) && value >= 0.0 && value <= 1.0;
    }

    @Override
    public boolean isBetter(double candidate, double current) {
        return candidate > current;
    }
}
