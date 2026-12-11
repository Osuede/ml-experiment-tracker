package com.example.tracker.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class RunLoggedEventTest {

    private final ExperimentRun run =
            new RunBuilder().experiment("churn").runName("rf").metric("accuracy", 0.91).build();

    @Test
    void carriesTheRunAndTheMetricsItIsNowBestFor() {
        RunLoggedEvent event = new RunLoggedEvent(run, List.of("accuracy"));

        assertThat(event.run()).isSameAs(run);
        assertThat(event.newBestFor()).containsExactly("accuracy");
    }

    @Test
    void anEmptyListMeansNoNewBest() {
        assertThat(new RunLoggedEvent(run, List.of()).newBestFor()).isEmpty();
    }

    @Test
    void copiesTheListSoItCannotChangeAfterwards() {
        List<String> source = new ArrayList<>(List.of("accuracy"));
        RunLoggedEvent event = new RunLoggedEvent(run, source);

        source.add("f1");

        assertThat(event.newBestFor()).containsExactly("accuracy");
        assertThatThrownBy(() -> event.newBestFor().add("rmse"))
                .isInstanceOf(UnsupportedOperationException.class);
    }

    @Test
    void requiresARunAndAList() {
        assertThatNullPointerException().isThrownBy(() -> new RunLoggedEvent(null, List.of()));
        assertThatNullPointerException().isThrownBy(() -> new RunLoggedEvent(run, null));
    }
}
