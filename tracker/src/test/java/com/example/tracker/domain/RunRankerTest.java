package com.example.tracker.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

/** Plain unit tests: no Spring, no repository. Each run gets an explicit timestamp. */
class RunRankerTest {

    private static final Instant T0 = Instant.parse("2026-01-01T00:00:00Z");

    private final RunRanker ranker = new RunRanker(new MetricRuleFactory());

    /** A run in experiment churn, logged {@code minute} minutes after T0. */
    private static ExperimentRun run(String name, int minute, Map<String, Double> metrics) {
        return new ExperimentRun(name + "-id", "churn", name, Map.of(), metrics, T0.plusSeconds(60L * minute));
    }

    @Test
    void requiresAFactory() {
        assertThatNullPointerException().isThrownBy(() -> new RunRanker(null));
    }

    @Nested
    class BestFirst {

        @Test
        void putsTheHighestFirstWhenHigherIsBetter() {
            ExperimentRun a = run("a", 1, Map.of("f1", 0.70));
            ExperimentRun b = run("b", 2, Map.of("f1", 0.88));
            ExperimentRun c = run("c", 3, Map.of("f1", 0.80));

            assertThat(List.of(a, b, c).stream().sorted(ranker.bestFirst("f1")).toList()).containsExactly(b, c, a);
        }

        @Test
        void putsTheLowestFirstWhenLowerIsBetter() {
            ExperimentRun a = run("a", 1, Map.of("rmse", 2.5));
            ExperimentRun b = run("b", 2, Map.of("rmse", 1.9));
            ExperimentRun c = run("c", 3, Map.of("rmse", 3.0));

            assertThat(List.of(a, b, c).stream().sorted(ranker.bestFirst("rmse")).toList()).containsExactly(b, a, c);
        }

        @Test
        void putsRunsWithoutTheMetricLast() {
            ExperimentRun noF1 = run("no-f1", 1, Map.of("accuracy", 0.99));
            ExperimentRun low = run("low", 2, Map.of("f1", 0.10));

            assertThat(List.of(noF1, low).stream().sorted(ranker.bestFirst("f1")).toList()).containsExactly(low, noF1);
        }

        @Test
        void putsTheEarlierRunFirstOnATie() {
            ExperimentRun earlier = run("earlier", 1, Map.of("accuracy", 0.9));
            ExperimentRun later = run("later", 2, Map.of("accuracy", 0.9));

            assertThat(List.of(later, earlier).stream().sorted(ranker.bestFirst("accuracy")).toList())
                    .containsExactly(earlier, later);
        }

        @Test
        void rejectsAnUnknownOrMissingMetric() {
            assertThatThrownBy(() -> ranker.bestFirst("auc")).isInstanceOf(UnknownMetricException.class);
            assertThatThrownBy(() -> ranker.bestFirst(null)).isInstanceOf(UnknownMetricException.class);
        }
    }

    @Nested
    class Best {

        @Test
        void returnsTheHighestValueWhenHigherIsBetter() {
            ExperimentRun low = run("low", 1, Map.of("accuracy", 0.80));
            ExperimentRun high = run("high", 2, Map.of("accuracy", 0.91));

            assertThat(ranker.best(List.of(low, high), "accuracy")).contains(high);
        }

        @Test
        void returnsTheLowestValueWhenLowerIsBetter() {
            ExperimentRun high = run("high", 1, Map.of("rmse", 2.5));
            ExperimentRun low = run("low", 2, Map.of("rmse", 1.9));

            assertThat(ranker.best(List.of(high, low), "rmse")).contains(low);
        }

        @Test
        void ignoresRunsWithoutTheMetric() {
            ExperimentRun withF1 = run("with-f1", 1, Map.of("f1", 0.1));
            ExperimentRun withoutF1 = run("without-f1", 2, Map.of("accuracy", 0.99));

            assertThat(ranker.best(List.of(withoutF1, withF1), "f1")).contains(withF1);
        }

        @Test
        void returnsTheEarlierRunOnATie() {
            ExperimentRun earlier = run("earlier", 1, Map.of("accuracy", 0.9));
            ExperimentRun later = run("later", 2, Map.of("accuracy", 0.9));

            assertThat(ranker.best(List.of(later, earlier), "accuracy")).contains(earlier);
        }

        @Test
        void isEmptyWhenNoRunRecordedTheMetric() {
            assertThat(ranker.best(List.of(run("a", 1, Map.of("accuracy", 0.9))), "rmse")).isEmpty();
            assertThat(ranker.best(List.of(), "rmse")).isEmpty();
        }

        @Test
        void rejectsAnUnknownMetricEvenWithNoRunsToCompare() {
            assertThatThrownBy(() -> ranker.best(List.of(), "auc")).isInstanceOf(UnknownMetricException.class);
        }
    }

    @Nested
    class NewBestFor {

        @Test
        void theFirstRunIsTheBestForEachOfItsMetrics() {
            ExperimentRun first = run("first", 1, Map.of("accuracy", 0.91, "rmse", 2.5));

            assertThat(ranker.newBestFor(first, List.of(first))).containsExactlyInAnyOrder("accuracy", "rmse");
            assertThat(ranker.newBestFor(first, List.of())).containsExactlyInAnyOrder("accuracy", "rmse");
        }

        @Test
        void aStrictlyBetterValueIsANewBest() {
            ExperimentRun baseline = run("baseline", 1, Map.of("accuracy", 0.80));
            ExperimentRun better = run("better", 2, Map.of("accuracy", 0.91));

            assertThat(ranker.newBestFor(better, List.of(baseline, better))).containsExactly("accuracy");
        }

        @Test
        void aWorseValueIsNotANewBest() {
            ExperimentRun baseline = run("baseline", 1, Map.of("accuracy", 0.80));
            ExperimentRun worse = run("worse", 2, Map.of("accuracy", 0.70));

            assertThat(ranker.newBestFor(worse, List.of(baseline, worse))).isEmpty();
        }

        @Test
        void aTieIsNotANewBest() {
            ExperimentRun baseline = run("baseline", 1, Map.of("accuracy", 0.80));
            ExperimentRun tie = run("tie", 2, Map.of("accuracy", 0.80));

            assertThat(ranker.newBestFor(tie, List.of(baseline, tie))).isEmpty();
        }

        @Test
        void usesEachMetricsOwnDirection() {
            ExperimentRun baseline = run("baseline", 1, Map.of("accuracy", 0.80, "rmse", 2.5));
            ExperimentRun mixed = run("mixed", 2, Map.of("accuracy", 0.75, "rmse", 1.9));

            assertThat(ranker.newBestFor(mixed, List.of(baseline, mixed))).containsExactly("rmse");
        }

        @Test
        void aMetricNoOtherRunRecordedIsANewBest() {
            ExperimentRun baseline = run("baseline", 1, Map.of("accuracy", 0.95));
            ExperimentRun addsF1 = run("adds-f1", 2, Map.of("accuracy", 0.50, "f1", 0.60));

            assertThat(ranker.newBestFor(addsF1, List.of(baseline, addsF1))).containsExactly("f1");
        }

        @Test
        void mustBeatEveryOtherRunNotJustTheLatest() {
            ExperimentRun best = run("best", 1, Map.of("accuracy", 0.95));
            ExperimentRun middle = run("middle", 2, Map.of("accuracy", 0.80));
            ExperimentRun candidate = run("candidate", 3, Map.of("accuracy", 0.90));

            assertThat(ranker.newBestFor(candidate, List.of(best, middle, candidate))).isEmpty();
        }
    }
}
