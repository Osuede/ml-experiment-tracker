package com.example.tracker.infrastructure;

import static org.assertj.core.api.Assertions.assertThat;

import com.example.tracker.domain.ExperimentRun;
import com.example.tracker.domain.RunBuilder;
import com.example.tracker.domain.RunLoggedEvent;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;

@ExtendWith(OutputCaptureExtension.class)
class NewBestNotifierTest {

    private final NewBestNotifier notifier = new NewBestNotifier();
    private final ExperimentRun run = new RunBuilder().experiment("churn").runName("rf-depth-8")
            .metric("accuracy", 0.91).metric("f1", 0.88).build();

    @Test
    void logsANotificationNamingEachNewBest(CapturedOutput output) {
        notifier.onRunLogged(new RunLoggedEvent(run, List.of("accuracy", "f1")));

        assertThat(output).contains(
                "New best in experiment 'churn': run 'rf-depth-8' is now best for accuracy=0.91, f1=0.88");
    }

    @Test
    void logsNothingWhenTheRunSetNoNewBest(CapturedOutput output) {
        notifier.onRunLogged(new RunLoggedEvent(run, List.of()));

        assertThat(output).doesNotContain("New best");
    }
}
