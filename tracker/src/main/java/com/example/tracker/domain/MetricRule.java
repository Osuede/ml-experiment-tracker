package com.example.tracker.domain;

/**
 * Pattern: Strategy (the strategy interface).
 *
 * <p>The rule for one metric: its name, its valid range, and which direction is better.
 * Get instances from {@link MetricRuleFactory}.
 */
public interface MetricRule {

    /** The metric's name as used in requests, for example {@code "accuracy"}. */
    String name();

    /** Whether {@code value} is a finite number inside this metric's valid range. */
    boolean isValid(double value);

    /** Whether {@code candidate} is strictly better than {@code current}. A tie is not better. */
    boolean isBetter(double candidate, double current);
}
