package com.example.tracker;

import static org.assertj.core.api.Assertions.assertThat;

import com.example.tracker.application.TrackingService;
import com.example.tracker.domain.ReportExporter;
import com.example.tracker.domain.RunRepository;
import com.example.tracker.infrastructure.AuditingRunRepository;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;

/**
 * Starts the whole application context to check the wiring. The context is shared between
 * tests, so each test uses its own experiment name.
 */
@SpringBootTest
@ExtendWith(OutputCaptureExtension.class)
class TrackerApplicationTest {

    @Autowired
    private TrackingService service;

    @Autowired
    private RunRepository repository;

    @Autowired
    private List<ReportExporter> exporters;

    @Test
    void wiresTheAuditedRepositoryAndAllThreeExporters() {
        assertThat(repository).isInstanceOf(AuditingRunRepository.class);
        assertThat(exporters).extracting(ReportExporter::format).containsExactlyInAnyOrder("csv", "json", "md");
        assertThat(exporters).extracting(ReportExporter::contentType)
                .containsExactlyInAnyOrder("text/csv", "application/json", "text/markdown");
    }

    @Test
    void aNewBestRunReachesTheNotifierThroughSpringEvents(CapturedOutput output) {
        service.logRun("wiring", "rf", Map.of(), Map.of("accuracy", 0.9));

        assertThat(output)
                .contains("AUDIT saveIfAbsent experiment=wiring runName=rf")
                .contains("New best in experiment 'wiring': run 'rf' is now best for accuracy=0.9");
    }

    @Test
    void everyFormatCanExportARealExperiment() {
        service.logRun("formats", "rf", Map.of("model", "random_forest"), Map.of("f1", 0.8));

        assertThat(service.report("formats", "csv").content()).contains("model=random_forest", "f1=0.8");
        assertThat(service.report("formats", "json").content()).contains("\"model\":\"random_forest\"", "\"f1\":0.8");
        assertThat(service.report("formats", "md").content()).contains("| model=random_forest | f1=0.8 |");
    }
}
