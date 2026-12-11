package com.example.tracker.infrastructure;

import static org.assertj.core.api.Assertions.assertThat;

import com.example.tracker.domain.ExperimentRun;
import com.example.tracker.domain.RunBuilder;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.List;
import org.junit.jupiter.api.Test;

class JsonExporterTest {

    private static final ObjectMapper JSON = new ObjectMapper();

    private final JsonExporter exporter = new JsonExporter();

    private static ExperimentRun run(String runName) {
        return new RunBuilder().experiment("churn").runName(runName)
                .param("model", "random_forest")
                .metric("accuracy", 0.91).metric("f1", 0.88)
                .build();
    }

    @Test
    void isTheJsonFormat() {
        assertThat(exporter.format()).isEqualTo("json");
    }

    @Test
    void isServedAsApplicationJson() {
        assertThat(exporter.contentType()).isEqualTo("application/json");
    }

    @Test
    void writesAJsonArrayWithOneEntryPerRunInOrder() throws Exception {
        JsonNode report = JSON.readTree(exporter.export(List.of(run("a"), run("b"), run("c"))));

        assertThat(report.isArray()).isTrue();
        assertThat(report.size()).isEqualTo(3);
        assertThat(List.of(report.get(0), report.get(1), report.get(2)))
                .extracting(entry -> entry.get("runName").asText())
                .containsExactly("a", "b", "c");
    }

    @Test
    void writesEveryFieldOfARun() throws Exception {
        ExperimentRun run = run("rf-depth-8");

        JsonNode entry = JSON.readTree(exporter.export(List.of(run))).get(0);

        assertThat(entry.get("id").asText()).isEqualTo(run.getId());
        assertThat(entry.get("experiment").asText()).isEqualTo("churn");
        assertThat(entry.get("runName").asText()).isEqualTo("rf-depth-8");
        assertThat(entry.get("createdAt").asText()).isEqualTo(run.getCreatedAt().toString());
        assertThat(entry.get("params").get("model").asText()).isEqualTo("random_forest");
        assertThat(entry.get("metrics").get("accuracy").isNumber()).isTrue();
        assertThat(entry.get("metrics").get("accuracy").asDouble()).isEqualTo(0.91);
        assertThat(entry.get("metrics").get("f1").asDouble()).isEqualTo(0.88);
    }

    @Test
    void putsOneRunPerLine() {
        assertThat(exporter.export(List.of(run("a"), run("b"))).lines()).hasSize(4);
    }

    @Test
    void writesAnEmptyArrayWhenThereAreNoRuns() throws Exception {
        JsonNode report = JSON.readTree(exporter.export(List.of()));

        assertThat(report.isArray()).isTrue();
        assertThat(report.size()).isZero();
    }

    @Test
    void escapesSpecialCharacters() throws Exception {
        String note = "say \"hi\"\nthen \\ leave";
        ExperimentRun run = new RunBuilder().experiment("churn").runName("rf")
                .param("note", note).metric("rmse", 1.9).build();

        JsonNode entry = JSON.readTree(exporter.export(List.of(run))).get(0);

        assertThat(entry.get("params").get("note").asText()).isEqualTo(note);
    }
}
