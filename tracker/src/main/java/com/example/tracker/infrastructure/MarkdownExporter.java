package com.example.tracker.infrastructure;

import com.example.tracker.domain.ExperimentRun;
import com.example.tracker.domain.ReportExporter;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.springframework.stereotype.Component;

/**
 * Pattern: Template Method (a concrete exporter). {@link ReportExporter#export} runs the steps;
 * this class formats them as a Markdown table. Params and metrics each fill one cell, written as
 * {@code key=value} pairs separated by {@code ;}.
 */
@Component
public class MarkdownExporter extends ReportExporter {

    @Override
    public String format() {
        return "md";
    }

    @Override
    public String contentType() {
        return "text/markdown";
    }

    @Override
    protected String header() {
        return "| id | experiment | runName | createdAt | params | metrics |\n"
                + "|---|---|---|---|---|---|";
    }

    @Override
    protected String row(ExperimentRun run) {
        return Stream.of(run.getId(), run.getExperiment(), run.getRunName(), run.getCreatedAt().toString(),
                        keyValues(run.getParams()), keyValues(run.getMetrics()))
                .map(MarkdownExporter::cell)
                .collect(Collectors.joining(" | ", "| ", " |"));
    }

    /** The table needs no footer; ReportExporter leaves an empty one out. */
    @Override
    protected String footer() {
        return "";
    }

    private static String keyValues(Map<String, ?> values) {
        return values.entrySet().stream()
                .map(entry -> entry.getKey() + "=" + entry.getValue())
                .collect(Collectors.joining(";"));
    }

    /** Escapes pipes and flattens line breaks, either of which would break the table. */
    private static String cell(String value) {
        return value.replace("|", "\\|").replaceAll("\\R", " ");
    }
}
