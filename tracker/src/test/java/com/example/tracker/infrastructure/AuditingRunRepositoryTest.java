package com.example.tracker.infrastructure;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;

import com.example.tracker.domain.ExperimentRun;
import com.example.tracker.domain.RunBuilder;
import com.example.tracker.domain.RunRepository;
import com.example.tracker.domain.RunRepositoryContract;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;

/**
 * The decorator must still meet the full {@link RunRepositoryContract} when wrapping the
 * in-memory store, and must add an audit line for every call.
 */
@ExtendWith(OutputCaptureExtension.class)
class AuditingRunRepositoryTest extends RunRepositoryContract {

    @Override
    protected RunRepository newRepository() {
        return new AuditingRunRepository(new InMemoryRunRepository());
    }

    private static ExperimentRun run(String runName) {
        return new RunBuilder().experiment("churn").runName(runName).metric("accuracy", 0.9).build();
    }

    @Test
    void logsEverySaveWithItsOutcome(CapturedOutput output) {
        RunRepository repository = newRepository();
        ExperimentRun original = run("rf-depth-8");
        ExperimentRun duplicate = run("rf-depth-8");

        repository.saveIfAbsent(original);
        repository.saveIfAbsent(duplicate);

        assertThat(output)
                .contains("AUDIT saveIfAbsent experiment=churn runName=rf-depth-8 id=" + original.getId() + " stored=true")
                .contains("AUDIT saveIfAbsent experiment=churn runName=rf-depth-8 id=" + duplicate.getId() + " stored=false");
    }

    @Test
    void logsEveryLookupWithTheNumberFound(CapturedOutput output) {
        RunRepository repository = newRepository();
        repository.saveIfAbsent(run("a"));
        repository.saveIfAbsent(run("b"));

        repository.findByExperiment("churn");
        repository.findByExperiment("nope");

        assertThat(output)
                .contains("AUDIT findByExperiment experiment=churn found=2")
                .contains("AUDIT findByExperiment experiment=nope found=0");
    }

    @Test
    void returnsExactlyWhatTheWrappedRepositoryReturns() {
        List<ExperimentRun> canned = List.of(run("canned"));
        RunRepository alwaysFull = new RunRepository() {
            @Override
            public boolean saveIfAbsent(ExperimentRun run) {
                return false;
            }

            @Override
            public List<ExperimentRun> findByExperiment(String experiment) {
                return canned;
            }
        };
        RunRepository audited = new AuditingRunRepository(alwaysFull);

        assertThat(audited.saveIfAbsent(run("new"))).isFalse();
        assertThat(audited.findByExperiment("anything")).isSameAs(canned);
    }

    @Test
    void requiresARepositoryToWrap() {
        assertThatNullPointerException().isThrownBy(() -> new AuditingRunRepository(null));
    }
}
