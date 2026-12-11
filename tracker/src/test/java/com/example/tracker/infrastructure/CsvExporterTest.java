package com.example.tracker.infrastructure;

import static org.assertj.core.api.Assertions.assertThat;

import com.example.tracker.domain.ExperimentRun;
import com.example.tracker.domain.RunBuilder;
import java.util.List;
import org.junit.jupiter.api.Test;

class CsvExporterTest {

    private static final String HEADER = "id,experiment,runName,createdAt,params,metrics";

    private final CsvExporter exporter = new CsvExporter();

    private static ExperimentRun run(String runName) {
        return new RunBuilder().experiment("churn").runName(runName)
                .param("model", "random_forest").param("maxDepth", "8")
                .metric("accuracy", 0.91).metric("f1", 0.88)
                .build();
    }

    @Test
    void isTheCsvFormat() {
        assertThat(exporter.format()).isEqualTo("csv");
    }

    @Test
    void isServedAsTextCsv() {
        assertThat(exporter.contentType()).isEqualTo("text/csv");
    }

    @Test
    void writesAHeaderThenOneRowPerRun() {
        List<String> lines = exporter.export(List.of(run("a"), run("b"), run("c"))).lines().toList();

        assertThat(lines).hasSize(4);
        assertThat(lines.get(0)).isEqualTo(HEADER);
    }

    @Test
    void putsParamsAndMetricsInOneCellEach() {
        ExperimentRun run = run("rf-depth-8");

        assertThat(exporter.export(List.of(run))).isEqualTo(HEADER + "\n"
                + run.getId() + ",churn,rf-depth-8," + run.getCreatedAt()
                + ",model=random_forest;maxDepth=8,accuracy=0.91;f1=0.88\n");
    }

    @Test
    void leavesTheParamsCellEmptyWhenThereAreNone() {
        ExperimentRun run = new RunBuilder().experiment("churn").runName("rf").metric("rmse", 1.9).build();

        assertThat(exporter.export(List.of(run))).endsWith("," + run.getCreatedAt() + ",,rmse=1.9\n");
    }

    @Test
    void quotesCellsWithCommasQuotesOrLineBreaks() {
        ExperimentRun run = new RunBuilder().experiment("churn").runName("rf")
                .param("note", "say \"hi\", then\nleave").metric("rmse", 1.9).build();

        assertThat(exporter.export(List.of(run))).endsWith(",\"note=say \"\"hi\"\", then\nleave\",rmse=1.9\n");
    }

    @Test
    void writesOnlyTheHeaderWhenThereAreNoRuns() {
        assertThat(exporter.export(List.of())).isEqualTo(HEADER + "\n");
    }
}
