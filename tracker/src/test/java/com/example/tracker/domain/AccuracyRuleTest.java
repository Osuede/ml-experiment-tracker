package com.example.tracker.domain;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class AccuracyRuleTest {

    private final MetricRule rule = new AccuracyRule();

    @Test
    void isNamedAccuracy() {
        assertThat(rule.name()).isEqualTo("accuracy");
    }

    @ParameterizedTest
    @ValueSource(doubles = {0.0, 0.5, 0.91, 1.0})
    void acceptsValuesFromZeroToOne(double value) {
        assertThat(rule.isValid(value)).isTrue();
    }

    @ParameterizedTest
    @ValueSource(doubles = {-0.01, 1.01, 1.4, Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY})
    void rejectsValuesOutsideTheRangeOrNotFinite(double value) {
        assertThat(rule.isValid(value)).isFalse();
    }

    @Test
    void higherIsBetter() {
        assertThat(rule.isBetter(0.91, 0.80)).isTrue();
        assertThat(rule.isBetter(0.70, 0.80)).isFalse();
    }

    @Test
    void aTieIsNotBetter() {
        assertThat(rule.isBetter(0.80, 0.80)).isFalse();
    }
}
