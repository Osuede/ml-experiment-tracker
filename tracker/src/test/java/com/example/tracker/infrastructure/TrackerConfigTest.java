package com.example.tracker.infrastructure;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.example.tracker.domain.ExperimentRun;
import com.example.tracker.domain.InvalidRunException;
import com.example.tracker.domain.RunBuilder;
import com.example.tracker.domain.RunRanker;
import com.example.tracker.domain.RunRepository;
import com.example.tracker.domain.RunValidator;
import com.example.tracker.domain.UnknownMetricException;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Calls the bean methods directly, without starting Spring. */
class TrackerConfigTest {

    private final TrackerConfig config = new TrackerConfig();
    private final RunValidator chain = config.runValidator(config.metricRuleFactory());

    @Test
    void theFactoryKnowsTheSpecsMetrics() {
        assertThat(config.metricRuleFactory().forName("accuracy").name()).isEqualTo("accuracy");
    }

    @Test
    void theValidatorChainAcceptsAValidRun() {
        ExperimentRun valid = new RunBuilder().experiment("churn").runName("rf").metric("accuracy", 0.9).build();

        assertThatCode(() -> chain.validate(valid)).doesNotThrowAnyException();
    }

    @Test
    void theValidatorChainChecksNamesBeforeMetrics() {
        ExperimentRun blankNameNoMetrics = new RunBuilder().experiment("").runName("rf").build();

        assertThatThrownBy(() -> chain.validate(blankNameNoMetrics))
                .isInstanceOf(InvalidRunException.class)
                .hasMessage("Experiment name must not be blank");
    }

    @Test
    void theValidatorChainChecksMetricNamesBeforeRanges() {
        ExperimentRun outOfRangeThenUnknown = new RunBuilder().experiment("churn").runName("rf")
                .metric("accuracy", 1.4).metric("auc", 0.7).build();

        assertThatThrownBy(() -> chain.validate(outOfRangeThenUnknown))
                .isInstanceOf(UnknownMetricException.class);
    }

    @Test
    void theValidatorChainEndsWithTheRangeCheck() {
        ExperimentRun outOfRange = new RunBuilder().experiment("churn").runName("rf").metric("accuracy", 1.4).build();

        assertThatThrownBy(() -> chain.validate(outOfRange)).isInstanceOf(InvalidRunException.class);
    }

    @Test
    void theRankerComparesWithEachMetricsRule() {
        RunRanker ranker = config.runRanker(config.metricRuleFactory());
        ExperimentRun high = new RunBuilder().experiment("churn").runName("high").metric("rmse", 2.5).build();
        ExperimentRun low = new RunBuilder().experiment("churn").runName("low").metric("rmse", 1.9).build();

        assertThat(ranker.best(List.of(high, low), "rmse")).contains(low);
    }

    @Test
    void theRepositoryIsTheInMemoryStoreWrappedWithAuditing() {
        RunRepository repository = config.runRepository();
        ExperimentRun run = new RunBuilder().experiment("churn").runName("rf").metric("accuracy", 0.9).build();

        assertThat(repository).isInstanceOf(AuditingRunRepository.class);
        assertThat(repository.saveIfAbsent(run)).isTrue();
        assertThat(repository.findByExperiment("churn")).containsExactly(run);
    }
}
