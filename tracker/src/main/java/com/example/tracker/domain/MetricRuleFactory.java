package com.example.tracker.domain;

import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Pattern: Factory (creates {@link MetricRule}s).
 *
 * <p>The one place where rules are created. Callers ask for a
 * rule by metric name and never instantiate one themselves.
 *
 * <p>Rules are stateless, so each is created once and shared, and the factory is thread-safe.
 * Metric names are matched exactly (case-sensitive).
 */
public final class MetricRuleFactory {

    private final Map<String, MetricRule> rulesByName =
            Stream.<MetricRule>of(new AccuracyRule(), new F1Rule(), new RmseRule())
                    .collect(Collectors.toUnmodifiableMap(MetricRule::name, Function.identity()));

    /**
     * Returns the rule for the metric called {@code name}.
     *
     * @throws UnknownMetricException if no metric has that name
     */
    public MetricRule forName(String name) {
        MetricRule rule = name == null ? null : rulesByName.get(name);
        if (rule == null) {
            throw new UnknownMetricException(name);
        }
        return rule;
    }
}
