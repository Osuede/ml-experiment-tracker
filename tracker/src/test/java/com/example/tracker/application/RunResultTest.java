package com.example.tracker.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.example.tracker.domain.ExperimentRun;
import com.example.tracker.domain.RunBuilder;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class RunResultTest {

    private final ExperimentRun run =
            new RunBuilder().experiment("churn").runName("rf").metric("accuracy", 0.91).build();

    @Test
    void carriesTheRunAndTheMetricsItIsNowBestFor() {
        RunResult result = new RunResult(run, List.of("accuracy"));

        assertThat(result.run()).isSameAs(run);
        assertThat(result.newBestFor()).containsExactly("accuracy");
    }

    @Test
    void copiesTheListSoItCannotChangeAfterwards() {
        List<String> source = new ArrayList<>(List.of("accuracy"));
        RunResult result = new RunResult(run, source);

        source.add("f1");

        assertThat(result.newBestFor()).containsExactly("accuracy");
        assertThatThrownBy(() -> result.newBestFor().add("rmse"))
                .isInstanceOf(UnsupportedOperationException.class);
    }

    @Test
    void requiresARunAndAList() {
        assertThatNullPointerException().isThrownBy(() -> new RunResult(null, List.of()));
        assertThatNullPointerException().isThrownBy(() -> new RunResult(run, null));
    }
}
