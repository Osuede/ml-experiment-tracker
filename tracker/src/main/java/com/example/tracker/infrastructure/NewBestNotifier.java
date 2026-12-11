package com.example.tracker.infrastructure;

import com.example.tracker.domain.ExperimentRun;
import com.example.tracker.domain.RunLoggedEvent;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/**
 * Pattern: Observer (the listener). Receives every {@link RunLoggedEvent} that TrackingService
 * publishes and logs a notification when the run set a new best (UC-5). TrackingService does not
 * know this class exists.
 */
@Component
public class NewBestNotifier {

    private static final Logger log = LoggerFactory.getLogger(NewBestNotifier.class);

    @EventListener
    public void onRunLogged(RunLoggedEvent event) {
        if (event.newBestFor().isEmpty()) {
            return;
        }
        ExperimentRun run = event.run();
        String newBests = event.newBestFor().stream()
                .map(metric -> metric + "=" + run.getMetrics().get(metric))
                .collect(Collectors.joining(", "));
        log.info("New best in experiment '{}': run '{}' is now best for {}",
                run.getExperiment(), run.getRunName(), newBests);
    }
}
