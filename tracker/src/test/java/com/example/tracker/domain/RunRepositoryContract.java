package com.example.tracker.domain;

import static java.util.concurrent.TimeUnit.SECONDS;
import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * What every {@link RunRepository} adapter must do. An adapter's test extends this class and
 * supplies a new, empty repository.
 */
abstract class RunRepositoryContract {

    private RunRepository repository;

    protected abstract RunRepository newRepository();

    @BeforeEach
    void createRepository() {
        repository = newRepository();
    }

    private static ExperimentRun run(String experiment, String runName) {
        return new RunBuilder().experiment(experiment).runName(runName).metric("accuracy", 0.9).build();
    }

    @Test
    void storesANewRunAndFindsItByExperiment() {
        ExperimentRun run = run("churn", "rf-depth-8");

        assertThat(repository.saveIfAbsent(run)).isTrue();
        assertThat(repository.findByExperiment("churn")).containsExactly(run);
    }

    @Test
    void refusesASecondRunWithTheSameNameInTheSameExperiment() {
        ExperimentRun original = run("churn", "rf-depth-8");
        repository.saveIfAbsent(original);

        assertThat(repository.saveIfAbsent(run("churn", "rf-depth-8"))).isFalse();
        assertThat(repository.findByExperiment("churn")).containsExactly(original);
    }

    @Test
    void allowsTheSameRunNameInDifferentExperiments() {
        assertThat(repository.saveIfAbsent(run("churn", "rf-depth-8"))).isTrue();
        assertThat(repository.saveIfAbsent(run("fraud", "rf-depth-8"))).isTrue();
    }

    @Test
    void treatsNamesAsCaseSensitive() {
        assertThat(repository.saveIfAbsent(run("churn", "rf"))).isTrue();
        assertThat(repository.saveIfAbsent(run("churn", "RF"))).isTrue();
        assertThat(repository.saveIfAbsent(run("Churn", "rf"))).isTrue();

        assertThat(repository.findByExperiment("churn")).hasSize(2);
    }

    @Test
    void findsOnlyTheRequestedExperimentsRuns() {
        ExperimentRun a = run("churn", "a");
        ExperimentRun b = run("churn", "b");
        repository.saveIfAbsent(a);
        repository.saveIfAbsent(b);
        repository.saveIfAbsent(run("fraud", "c"));

        assertThat(repository.findByExperiment("churn")).containsExactlyInAnyOrder(a, b);
    }

    @Test
    void findsNothingForAnUnknownExperiment() {
        assertThat(repository.findByExperiment("nope")).isEmpty();
    }

    @Test
    void changingTheReturnedListDoesNotChangeWhatIsStored() {
        repository.saveIfAbsent(run("churn", "rf"));

        List<ExperimentRun> found = repository.findByExperiment("churn");
        try {
            found.clear();
        } catch (UnsupportedOperationException readOnlyListIsAlsoFine) {
            // nothing to do
        }

        assertThat(repository.findByExperiment("churn")).hasSize(1);
    }

    @Test
    void storesExactlyOneOfManyConcurrentDuplicates() throws Exception {
        int threads = 16;
        CountDownLatch start = new CountDownLatch(1);
        List<Future<Boolean>> results = new ArrayList<>();

        try (ExecutorService pool = Executors.newFixedThreadPool(threads)) {
            for (int i = 0; i < threads; i++) {
                ExperimentRun candidate = run("churn", "rf-depth-8");
                results.add(pool.submit(() -> {
                    start.await();
                    return repository.saveIfAbsent(candidate);
                }));
            }
            start.countDown();

            int stored = 0;
            for (Future<Boolean> result : results) {
                if (result.get(5, SECONDS)) {
                    stored++;
                }
            }
            assertThat(stored).isEqualTo(1);
        }
        assertThat(repository.findByExperiment("churn")).hasSize(1);
    }
}
