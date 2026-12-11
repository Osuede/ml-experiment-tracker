package com.example.tracker.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.entry;

import com.example.tracker.domain.DuplicateRunException;
import com.example.tracker.domain.ExperimentNotFoundException;
import com.example.tracker.domain.ExperimentRun;
import com.example.tracker.domain.InvalidRunException;
import com.example.tracker.domain.MetricNameValidator;
import com.example.tracker.domain.MetricPresenceValidator;
import com.example.tracker.domain.MetricRangeValidator;
import com.example.tracker.domain.MetricRuleFactory;
import com.example.tracker.domain.NameValidator;
import com.example.tracker.domain.NoRunForMetricException;
import com.example.tracker.domain.ReportExporter;
import com.example.tracker.domain.RunLoggedEvent;
import com.example.tracker.domain.RunRanker;
import com.example.tracker.domain.RunRepository;
import com.example.tracker.domain.RunValidator;
import com.example.tracker.domain.UnknownMetricException;
import com.example.tracker.domain.UnsupportedFormatException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

/** Unit tests for the facade, using the real domain objects and an in-memory test repository. */
class TrackingServiceTest {

    private final TestRunRepository repository = new TestRunRepository();
    private final List<Object> published = new ArrayList<>();
    private final TrackingService service = newService();

    private TrackingService newService() {
        MetricRuleFactory rules = new MetricRuleFactory();
        RunValidator chain = new NameValidator();
        chain.setNext(new MetricPresenceValidator())
                .setNext(new MetricNameValidator(rules))
                .setNext(new MetricRangeValidator(rules));
        List<ReportExporter> exporters = List.of(new NamesExporter("names"), new NamesExporter("other"));
        return new TrackingService(chain, repository, new RunRanker(rules), exporters, published::add);
    }

    /**
     * Logs a run in experiment "churn", then waits for the clock to move on so the next run
     * gets a strictly later timestamp. That keeps "newest first" and tie-breaking deterministic.
     */
    private RunResult log(String runName, Map<String, Double> metrics) {
        RunResult result = service.logRun("churn", runName, Map.of(), metrics);
        Instant loggedAt = result.run().getCreatedAt();
        while (!Instant.now().isAfter(loggedAt)) {
            Thread.onSpinWait();
        }
        return result;
    }

    private void assertNothingStoredOrPublished() {
        assertThat(repository.findByExperiment("churn")).isEmpty();
        assertThat(published).isEmpty();
    }

    @Nested
    class LogRun {

        @Test
        void storesTheRunAndReturnsItWithAnId() {
            RunResult result = service.logRun("churn", "rf-depth-8",
                    Map.of("model", "random_forest", "maxDepth", "8"), Map.of("accuracy", 0.91, "f1", 0.88));

            ExperimentRun run = result.run();
            assertThat(run.getId()).isNotBlank();
            assertThat(run.getExperiment()).isEqualTo("churn");
            assertThat(run.getRunName()).isEqualTo("rf-depth-8");
            assertThat(run.getParams()).containsOnly(entry("model", "random_forest"), entry("maxDepth", "8"));
            assertThat(run.getMetrics()).containsOnly(entry("accuracy", 0.91), entry("f1", 0.88));
            assertThat(repository.findByExperiment("churn")).containsExactly(run);
        }

        @Test
        void acceptsMissingParams() {
            RunResult result = service.logRun("churn", "rf", null, Map.of("accuracy", 0.9));

            assertThat(result.run().getParams()).isEmpty();
        }

        @Test
        void rejectsARunWithNoMetricsAndStoresNothing() {
            assertThatThrownBy(() -> service.logRun("churn", "rf", Map.of(), Map.of()))
                    .isInstanceOf(InvalidRunException.class)
                    .hasMessage("At least one metric is required");
            assertNothingStoredOrPublished();
        }

        @Test
        void treatsMissingMetricsAsNoMetrics() {
            assertThatThrownBy(() -> service.logRun("churn", "rf", Map.of(), null))
                    .isInstanceOf(InvalidRunException.class);
            assertNothingStoredOrPublished();
        }

        @Test
        void rejectsAnUnknownMetricAndStoresNothing() {
            assertThatThrownBy(() -> service.logRun("churn", "rf", Map.of(), Map.of("auc", 0.7)))
                    .isInstanceOf(UnknownMetricException.class);
            assertNothingStoredOrPublished();
        }

        @Test
        void rejectsAnOutOfRangeValueAndStoresNothing() {
            assertThatThrownBy(() -> service.logRun("churn", "rf", Map.of(), Map.of("accuracy", 1.4)))
                    .isInstanceOf(InvalidRunException.class);
            assertNothingStoredOrPublished();
        }

        @Test
        void rejectsAMissingMetricValue() {
            Map<String, Double> metrics = new HashMap<>();
            metrics.put("accuracy", null);

            assertThatThrownBy(() -> service.logRun("churn", "rf", Map.of(), metrics))
                    .isInstanceOf(InvalidRunException.class);
            assertNothingStoredOrPublished();
        }

        @Test
        void rejectsAMissingParamValue() {
            Map<String, String> params = new HashMap<>();
            params.put("model", null);

            assertThatThrownBy(() -> service.logRun("churn", "rf", params, Map.of("accuracy", 0.9)))
                    .isInstanceOf(InvalidRunException.class)
                    .hasMessage("Every parameter needs a name and a value");
            assertNothingStoredOrPublished();
        }

        @Test
        void rejectsADuplicateRunNameAndKeepsTheOriginal() {
            ExperimentRun original = log("rf-depth-8", Map.of("accuracy", 0.91)).run();
            published.clear();

            assertThatThrownBy(() -> service.logRun("churn", "rf-depth-8", Map.of(), Map.of("accuracy", 0.95)))
                    .isInstanceOf(DuplicateRunException.class)
                    .hasMessage("Run 'rf-depth-8' already exists in experiment 'churn'");
            assertThat(repository.findByExperiment("churn")).containsExactly(original);
            assertThat(published).isEmpty();
        }

        @Test
        void theFirstRunIsTheBestForEachOfItsMetrics() {
            assertThat(log("rf", Map.of("accuracy", 0.91, "rmse", 2.5)).newBestFor())
                    .containsExactlyInAnyOrder("accuracy", "rmse");
        }

        @Test
        void listsAMetricAsNewBestOnlyWhenStrictlyBetter() {
            log("baseline", Map.of("accuracy", 0.80));

            assertThat(log("better", Map.of("accuracy", 0.91)).newBestFor()).containsExactly("accuracy");
            assertThat(log("worse", Map.of("accuracy", 0.70)).newBestFor()).isEmpty();
            assertThat(log("tie", Map.of("accuracy", 0.91)).newBestFor()).isEmpty();
        }

        @Test
        void usesEachMetricsOwnDirection() {
            log("baseline", Map.of("accuracy", 0.80, "rmse", 2.5));

            assertThat(log("mixed", Map.of("accuracy", 0.75, "rmse", 1.9)).newBestFor()).containsExactly("rmse");
        }

        @Test
        void isTheBestForAMetricNoEarlierRunRecorded() {
            log("baseline", Map.of("accuracy", 0.95));

            assertThat(log("adds-f1", Map.of("accuracy", 0.50, "f1", 0.60)).newBestFor()).containsExactly("f1");
        }

        @Test
        void comparesOnlyWithRunsOfTheSameExperiment() {
            service.logRun("fraud", "rf", Map.of(), Map.of("accuracy", 0.99));

            assertThat(log("rf", Map.of("accuracy", 0.80)).newBestFor()).containsExactly("accuracy");
        }

        @Test
        void publishesOneEventPerStoredRunEvenWhenThereIsNoNewBest() {
            RunResult first = log("first", Map.of("accuracy", 0.90));
            RunResult second = log("second", Map.of("accuracy", 0.80));

            assertThat(published).containsExactly(
                    new RunLoggedEvent(first.run(), List.of("accuracy")),
                    new RunLoggedEvent(second.run(), List.of()));
        }
    }

    @Nested
    class ListRuns {

        @Test
        void listsNewestFirstWhenNoMetricIsGiven() {
            ExperimentRun a = log("a", Map.of("accuracy", 0.9)).run();
            ExperimentRun b = log("b", Map.of("accuracy", 0.8)).run();
            ExperimentRun c = log("c", Map.of("accuracy", 0.7)).run();

            assertThat(service.listRuns("churn", null)).containsExactly(c, b, a);
            assertThat(service.listRuns("churn", " ")).containsExactly(c, b, a);
        }

        @Test
        void ranksBestFirstWhenHigherIsBetter() {
            log("f1-070", Map.of("f1", 0.70));
            log("f1-088", Map.of("f1", 0.88));
            log("f1-080", Map.of("f1", 0.80));

            assertThat(service.listRuns("churn", "f1"))
                    .extracting(run -> run.getMetrics().get("f1"))
                    .containsExactly(0.88, 0.80, 0.70);
        }

        @Test
        void ranksBestFirstWhenLowerIsBetter() {
            log("a", Map.of("rmse", 2.5));
            log("b", Map.of("rmse", 1.9));
            log("c", Map.of("rmse", 3.0));

            assertThat(service.listRuns("churn", "rmse"))
                    .extracting(run -> run.getMetrics().get("rmse"))
                    .containsExactly(1.9, 2.5, 3.0);
        }

        @Test
        void putsRunsWithoutTheMetricLast() {
            ExperimentRun noF1 = log("no-f1", Map.of("accuracy", 0.9)).run();
            ExperimentRun low = log("low", Map.of("f1", 0.5)).run();
            ExperimentRun high = log("high", Map.of("f1", 0.8)).run();

            assertThat(service.listRuns("churn", "f1")).containsExactly(high, low, noF1);
        }

        @Test
        void putsTheEarlierRunFirstOnATie() {
            ExperimentRun earlier = log("earlier", Map.of("f1", 0.8)).run();
            ExperimentRun later = log("later", Map.of("f1", 0.8)).run();

            assertThat(service.listRuns("churn", "f1")).containsExactly(earlier, later);
        }

        @Test
        void rejectsAnUnknownExperiment() {
            assertThatThrownBy(() -> service.listRuns("nope", null))
                    .isInstanceOf(ExperimentNotFoundException.class);
        }

        @Test
        void rejectsAnUnknownMetric() {
            log("rf", Map.of("accuracy", 0.9));

            assertThatThrownBy(() -> service.listRuns("churn", "auc"))
                    .isInstanceOf(UnknownMetricException.class);
        }

        @Test
        void reportsAnUnknownExperimentBeforeAnUnknownMetric() {
            assertThatThrownBy(() -> service.listRuns("nope", "auc"))
                    .isInstanceOf(ExperimentNotFoundException.class);
        }
    }

    @Nested
    class BestRun {

        @Test
        void returnsTheHighestValueWhenHigherIsBetter() {
            log("low", Map.of("accuracy", 0.80));
            ExperimentRun high = log("high", Map.of("accuracy", 0.91)).run();

            assertThat(service.bestRun("churn", "accuracy")).isEqualTo(high);
        }

        @Test
        void returnsTheLowestValueWhenLowerIsBetter() {
            log("high", Map.of("rmse", 2.5));
            ExperimentRun low = log("low", Map.of("rmse", 1.9)).run();

            assertThat(service.bestRun("churn", "rmse")).isEqualTo(low);
        }

        @Test
        void ignoresRunsWithoutTheMetric() {
            ExperimentRun withF1 = log("with-f1", Map.of("f1", 0.1)).run();
            log("without-f1", Map.of("accuracy", 0.99));

            assertThat(service.bestRun("churn", "f1")).isEqualTo(withF1);
        }

        @Test
        void returnsTheEarlierRunOnATie() {
            ExperimentRun earlier = log("earlier", Map.of("accuracy", 0.9)).run();
            log("later", Map.of("accuracy", 0.9));

            assertThat(service.bestRun("churn", "accuracy")).isEqualTo(earlier);
        }

        @Test
        void rejectsAnUnknownExperiment() {
            assertThatThrownBy(() -> service.bestRun("nope", "accuracy"))
                    .isInstanceOf(ExperimentNotFoundException.class)
                    .hasMessage("Experiment 'nope' not found");
        }

        @Test
        void rejectsAnUnknownMetric() {
            log("rf", Map.of("accuracy", 0.9));

            assertThatThrownBy(() -> service.bestRun("churn", "auc"))
                    .isInstanceOf(UnknownMetricException.class);
        }

        @Test
        void rejectsAMetricNoRunRecorded() {
            log("rf", Map.of("accuracy", 0.9));

            assertThatThrownBy(() -> service.bestRun("churn", "rmse"))
                    .isInstanceOf(NoRunForMetricException.class)
                    .hasMessage("No run in experiment 'churn' has metric 'rmse'");
        }

        @Test
        void rejectsAMissingMetricSayingItIsRequired() {
            log("rf", Map.of("accuracy", 0.9));

            assertThatThrownBy(() -> service.bestRun("churn", null))
                    .isInstanceOf(UnknownMetricException.class)
                    .hasMessage("Parameter 'metric' is required");
        }

        @Test
        void reportsAnUnknownExperimentBeforeAnUnknownMetric() {
            assertThatThrownBy(() -> service.bestRun("nope", "auc"))
                    .isInstanceOf(ExperimentNotFoundException.class);
        }

        @Test
        void reportsAnUnknownExperimentBeforeAMissingMetric() {
            assertThatThrownBy(() -> service.bestRun("nope", null))
                    .isInstanceOf(ExperimentNotFoundException.class);
        }
    }

    @Nested
    class Report {

        @Test
        void usesTheExporterForTheFormatWithRunsNewestFirst() {
            log("a", Map.of("accuracy", 0.9));
            log("b", Map.of("accuracy", 0.8));
            log("c", Map.of("accuracy", 0.7));

            assertThat(service.report("churn", "names").content()).isEqualTo("names:\nc\nb\na\n");
            assertThat(service.report("churn", "other").content()).isEqualTo("other:\nc\nb\na\n");
        }

        @Test
        void returnsTheContentTypeTheExporterDeclares() {
            log("a", Map.of("accuracy", 0.9));

            assertThat(service.report("churn", "names").contentType()).isEqualTo("text/x-names");
            assertThat(service.report("churn", "other").contentType()).isEqualTo("text/x-other");
        }

        @Test
        void includesOnlyTheExperimentsRuns() {
            log("mine", Map.of("accuracy", 0.9));
            service.logRun("fraud", "theirs", Map.of(), Map.of("accuracy", 0.9));

            assertThat(service.report("churn", "names").content()).isEqualTo("names:\nmine\n");
        }

        @Test
        void rejectsAnUnsupportedFormat() {
            log("rf", Map.of("accuracy", 0.9));

            assertThatThrownBy(() -> service.report("churn", "pdf"))
                    .isInstanceOf(UnsupportedFormatException.class)
                    .hasMessage("Unsupported report format 'pdf'");
        }

        @Test
        void rejectsAMissingFormatSayingItIsRequired() {
            log("rf", Map.of("accuracy", 0.9));

            assertThatThrownBy(() -> service.report("churn", null))
                    .isInstanceOf(UnsupportedFormatException.class)
                    .hasMessage("Parameter 'format' is required");
        }

        @Test
        void reportsAnUnknownExperimentBeforeAMissingFormat() {
            assertThatThrownBy(() -> service.report("nope", null))
                    .isInstanceOf(ExperimentNotFoundException.class);
        }

        @Test
        void reportsAnUnknownExperimentBeforeAnUnsupportedFormat() {
            assertThatThrownBy(() -> service.report("nope", "pdf"))
                    .isInstanceOf(ExperimentNotFoundException.class);
        }
    }

    /** Renders one run name per line, so tests can see which runs were exported and in what order. */
    private static final class NamesExporter extends ReportExporter {

        private final String format;

        NamesExporter(String format) {
            this.format = format;
        }

        @Override
        public String format() {
            return format;
        }

        @Override
        public String contentType() {
            return "text/x-" + format;
        }

        @Override
        protected String header() {
            return format + ":";
        }

        @Override
        protected String row(ExperimentRun run) {
            return run.getRunName();
        }

        @Override
        protected String footer() {
            return "";
        }
    }

    /** List-backed repository for these tests. Returns runs oldest first, so sorting is visible. */
    private static final class TestRunRepository implements RunRepository {

        private final List<ExperimentRun> runs = new ArrayList<>();

        @Override
        public synchronized boolean saveIfAbsent(ExperimentRun run) {
            boolean duplicate = runs.stream().anyMatch(stored ->
                    stored.getExperiment().equals(run.getExperiment())
                            && stored.getRunName().equals(run.getRunName()));
            if (!duplicate) {
                runs.add(run);
            }
            return !duplicate;
        }

        @Override
        public synchronized List<ExperimentRun> findByExperiment(String experiment) {
            return runs.stream().filter(run -> run.getExperiment().equals(experiment)).toList();
        }
    }
}
