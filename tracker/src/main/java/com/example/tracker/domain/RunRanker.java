package com.example.tracker.domain;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Decides which runs are better for a metric, using that metric's {@link MetricRule}
 * (Pattern: Strategy), so "higher is better" or "lower is better" is never hard-coded here.
 * Pure domain logic: no Spring and no storage.
 *
 * <p>On a tie the earlier run ranks first, so a later run must be strictly better to take the
 * lead. This matches UC-5, where a tie is not a new best.
 */
public final class RunRanker {

    private final MetricRuleFactory rules;

    public RunRanker(MetricRuleFactory rules) {
        this.rules = Objects.requireNonNull(rules, "rules");
    }

    /**
     * Orders runs best first for {@code metric}. Runs that did not record the metric go last;
     * ties go to the earlier run.
     *
     * @throws UnknownMetricException if {@code metric} is not a known metric
     */
    public Comparator<ExperimentRun> bestFirst(String metric) {
        MetricRule rule = rules.forName(metric);
        Comparator<Double> better = (a, b) -> rule.isBetter(a, b) ? -1 : rule.isBetter(b, a) ? 1 : 0;
        return Comparator
                .comparing((ExperimentRun run) -> run.getMetrics().get(metric), Comparator.nullsLast(better))
                .thenComparing(ExperimentRun::getCreatedAt);
    }

    /**
     * Returns the best of {@code runs} for {@code metric}, or empty if none of them recorded it.
     *
     * @throws UnknownMetricException if {@code metric} is not a known metric, even when
     *                                {@code runs} is empty
     */
    public Optional<ExperimentRun> best(List<ExperimentRun> runs, String metric) {
        Comparator<ExperimentRun> bestFirst = bestFirst(metric);
        return runs.stream()
                .filter(run -> run.getMetrics().containsKey(metric))
                .min(bestFirst);
    }

    /**
     * UC-5: the metrics for which {@code run} is strictly better than every other run in
     * {@code experimentRuns} that recorded them. A metric no other run recorded counts as a new
     * best. {@code run} itself may be in the list; it is skipped.
     */
    public List<String> newBestFor(ExperimentRun run, List<ExperimentRun> experimentRuns) {
        List<ExperimentRun> others = experimentRuns.stream()
                .filter(other -> !other.equals(run))
                .toList();
        List<String> newBest = new ArrayList<>();
        run.getMetrics().forEach((metric, value) -> {
            MetricRule rule = rules.forName(metric);
            boolean beatsEveryOtherRun = others.stream()
                    .map(other -> other.getMetrics().get(metric))
                    .filter(Objects::nonNull)
                    .allMatch(otherValue -> rule.isBetter(value, otherValue));
            if (beatsEveryOtherRun) {
                newBest.add(metric);
            }
        });
        return List.copyOf(newBest);
    }
}
