package com.example.tracker.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class RunValidatorTest {

    private final ExperimentRun run =
            new RunBuilder().experiment("churn").runName("rf").metric("accuracy", 0.9).build();
    private final List<String> visited = new ArrayList<>();

    /** Records that it saw the run, then passes it on. */
    private final class Recording extends RunValidator {
        private final String label;

        Recording(String label) {
            this.label = label;
        }

        @Override
        public void validate(ExperimentRun run) {
            visited.add(label);
            super.validate(run);
        }
    }

    private static final class Rejecting extends RunValidator {
        @Override
        public void validate(ExperimentRun run) {
            throw new InvalidRunException("rejected");
        }
    }

    @Test
    void setNextReturnsTheNextValidatorSoAChainCanBeWrittenFluently() {
        RunValidator first = new Recording("first");
        RunValidator second = new Recording("second");

        assertThat(first.setNext(second)).isSameAs(second);
    }

    @Test
    void passesTheRunAlongTheChainInOrder() {
        RunValidator first = new Recording("first");
        first.setNext(new Recording("second")).setNext(new Recording("third"));

        first.validate(run);

        assertThat(visited).containsExactly("first", "second", "third");
    }

    @Test
    void aValidatorWithNoNextEndsTheChain() {
        assertThatCode(() -> new Recording("only").validate(run)).doesNotThrowAnyException();
        assertThat(visited).containsExactly("only");
    }

    @Test
    void aRejectionStopsTheChain() {
        RunValidator first = new Recording("first");
        first.setNext(new Rejecting()).setNext(new Recording("after"));

        assertThatThrownBy(() -> first.validate(run)).isInstanceOf(InvalidRunException.class);
        assertThat(visited).containsExactly("first");
    }

    /** The four validators linked in the order of spec section 4, as TrackerConfig will link them. */
    @Nested
    class SpecOrder {

        private final RunValidator chain = new NameValidator();

        @BeforeEach
        void linkChain() {
            MetricRuleFactory rules = new MetricRuleFactory();
            chain.setNext(new MetricPresenceValidator())
                    .setNext(new MetricNameValidator(rules))
                    .setNext(new MetricRangeValidator(rules));
        }

        @Test
        void acceptsAValidRun() {
            ExperimentRun valid = new RunBuilder().experiment("churn").runName("rf-depth-8")
                    .param("model", "random_forest").metric("accuracy", 0.91).metric("f1", 0.88).build();

            assertThatCode(() -> chain.validate(valid)).doesNotThrowAnyException();
        }

        @Test
        void rejectsARunWithNoMetrics() { // AC-2
            ExperimentRun noMetrics = new RunBuilder().experiment("churn").runName("rf").build();

            assertThatThrownBy(() -> chain.validate(noMetrics))
                    .isInstanceOf(InvalidRunException.class)
                    .hasMessage("At least one metric is required");
        }

        @Test
        void rejectsAnUnknownMetric() { // AC-3
            ExperimentRun unknown = new RunBuilder().experiment("churn").runName("rf").metric("auc", 0.7).build();

            assertThatThrownBy(() -> chain.validate(unknown)).isInstanceOf(UnknownMetricException.class);
        }

        @Test
        void rejectsAnOutOfRangeValue() { // AC-4
            ExperimentRun outOfRange = new RunBuilder().experiment("churn").runName("rf").metric("accuracy", 1.4).build();

            assertThatThrownBy(() -> chain.validate(outOfRange)).isInstanceOf(InvalidRunException.class);
        }

        @Test
        void checksNamesBeforeMetricPresence() {
            ExperimentRun blankNameNoMetrics = new RunBuilder().experiment(" ").runName("rf").build();

            assertThatThrownBy(() -> chain.validate(blankNameNoMetrics))
                    .isInstanceOf(InvalidRunException.class)
                    .hasMessage("Experiment name must not be blank");
        }

        @Test
        void checksEveryMetricNameBeforeAnyRange() {
            ExperimentRun outOfRangeThenUnknown = new RunBuilder().experiment("churn").runName("rf")
                    .metric("accuracy", 1.4).metric("auc", 0.7).build();

            assertThatThrownBy(() -> chain.validate(outOfRangeThenUnknown))
                    .isInstanceOf(UnknownMetricException.class);
        }
    }
}
