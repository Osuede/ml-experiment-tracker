package com.example.tracker.infrastructure;

import static org.assertj.core.api.Assertions.assertThat;

import com.example.tracker.domain.ExperimentRun;
import com.example.tracker.domain.RunBuilder;
import java.util.List;
import org.junit.jupiter.api.Test;

class MarkdownExporterTest {

    private static final String HEADER = "| id | experiment | runName | createdAt | params | metrics |\n"
            + "|---|---|---|---|---|---|";

    private final MarkdownExporter exporter = new MarkdownExporter();

    private static ExperimentRun run(String runName) {
        return new RunBuilder().experiment("churn").runName(runName)
                .param("model", "random_forest").param("maxDepth", "8")
                .metric("accuracy", 0.91).metric("f1", 0.88)
                .build();
    }

    @Test
    void isTheMarkdownFormat() {
        assertThat(exporter.format()).isEqualTo("md");
    }

    @Test
    void isServedAsTextMarkdown() {
        assertThat(exporter.contentType()).isEqualTo("text/markdown");
    }

    @Test
    void writesATableHeaderThenOneRowPerRun() {
        List<String> lines = exporter.export(List.of(run("a"), run("b"), run("c"))).lines().toList();

        assertThat(lines).hasSize(5);
        assertThat(String.join("\n", lines.subList(0, 2))).isEqualTo(HEADER);
        assertThat(lines.subList(2, 5)).allMatch(line -> line.startsWith("| ") && line.endsWith(" |"));
    }

    @Test
    void putsParamsAndMetricsInOneCellEach() {
        ExperimentRun run = run("rf-depth-8");

        assertThat(exporter.export(List.of(run))).isEqualTo(HEADER + "\n"
                + "| " + run.getId() + " | churn | rf-depth-8 | " + run.getCreatedAt()
                + " | model=random_forest;maxDepth=8 | accuracy=0.91;f1=0.88 |\n");
    }

    @Test
    void escapesPipesAndFlattensLineBreaks() {
        ExperimentRun run = new RunBuilder().experiment("churn").runName("rf")
                .param("note", "a|b\nc").metric("rmse", 1.9).build();

        assertThat(exporter.export(List.of(run))).contains("| note=a\\|b c | rmse=1.9 |\n");
    }

    @Test
    void writesOnlyTheHeaderWhenThereAreNoRuns() {
        assertThat(exporter.export(List.of())).isEqualTo(HEADER + "\n");
    }
}
