package com.example.tracker.domain;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class RmseRuleTest {

    private final MetricRule rule = new RmseRule();

    @Test
    void isNamedRmse() {
        assertThat(rule.name()).isEqualTo("rmse");
    }

    @ParameterizedTest
    @ValueSource(doubles = {0.0, 1.9, 2.5, 1e9})
    void acceptsZeroOrMore(double value) {
        assertThat(rule.isValid(value)).isTrue();
    }

    @ParameterizedTest
    @ValueSource(doubles = {-0.01, -1.0, Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY})
    void rejectsNegativeOrNonFiniteValues(double value) {
        assertThat(rule.isValid(value)).isFalse();
    }

    @Test
    void lowerIsBetter() {
        assertThat(rule.isBetter(1.9, 2.5)).isTrue();
        assertThat(rule.isBetter(2.5, 1.9)).isFalse();
    }

    @Test
    void aTieIsNotBetter() {
        assertThat(rule.isBetter(1.9, 1.9)).isFalse();
    }
}
