package com.example.tracker.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class MetricRuleFactoryTest {

    private final MetricRuleFactory factory = new MetricRuleFactory();

    @Test
    void returnsTheRuleForEachKnownMetric() {
        assertThat(factory.forName("accuracy")).isInstanceOf(AccuracyRule.class);
        assertThat(factory.forName("f1")).isInstanceOf(F1Rule.class);
        assertThat(factory.forName("rmse")).isInstanceOf(RmseRule.class);
    }

    @ParameterizedTest
    @ValueSource(strings = {"accuracy", "f1", "rmse"})
    void returnsTheSameSharedRuleEachTime(String name) {
        assertThat(factory.forName(name).name()).isEqualTo(name);
        assertThat(factory.forName(name)).isSameAs(factory.forName(name));
    }

    @ParameterizedTest
    @ValueSource(strings = {"auc", "", "Accuracy", "F1", " rmse"})
    void rejectsUnknownNames(String name) {
        assertThatThrownBy(() -> factory.forName(name))
                .isInstanceOf(UnknownMetricException.class)
                .hasMessage("Unknown metric '" + name + "'");
    }

    @Test
    void rejectsANullName() {
        assertThatThrownBy(() -> factory.forName(null)).isInstanceOf(UnknownMetricException.class)
                .hasMessage("Parameter 'metric' is required");
    }
}
