package com.example.tracker.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;

import org.junit.jupiter.api.Test;

class ReportResultTest {

    @Test
    void carriesTheContentTypeAndTheReportText() {
        ReportResult result = new ReportResult("text/csv", "id,experiment\n");

        assertThat(result.contentType()).isEqualTo("text/csv");
        assertThat(result.content()).isEqualTo("id,experiment\n");
    }

    @Test
    void requiresBoth() {
        assertThatNullPointerException().isThrownBy(() -> new ReportResult(null, "text"));
        assertThatNullPointerException().isThrownBy(() -> new ReportResult("text/csv", null));
    }
}
