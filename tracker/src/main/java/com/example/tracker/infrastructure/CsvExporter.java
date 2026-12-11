package com.example.tracker.infrastructure;

import com.example.tracker.domain.ExperimentRun;
import com.example.tracker.domain.ReportExporter;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.springframework.stereotype.Component;

/**
 * Pattern: Template Method (a concrete exporter). {@link ReportExporter#export} runs the steps;
 * this class formats them as CSV. Params and metrics each fill one cell, written as
 * {@code key=value} pairs separated by {@code ;}.
 */
@Component
public class CsvExporter extends ReportExporter {

    @Override
    public String format() {
        return "csv";
    }

    @Override
    public String contentType() {
        return "text/csv";
    }

    @Override
    protected String header() {
        return "id,experiment,runName,createdAt,params,metrics";
    }

    @Override
    protected String row(ExperimentRun run) {
        return Stream.of(run.getId(), run.getExperiment(), run.getRunName(), run.getCreatedAt().toString(),
                        keyValues(run.getParams()), keyValues(run.getMetrics()))
                .map(CsvExporter::cell)
                .collect(Collectors.joining(","));
    }

    /** CSV has no footer; ReportExporter leaves an empty one out. */
    @Override
    protected String footer() {
        return "";
    }

    private static String keyValues(Map<String, ?> values) {
        return values.entrySet().stream()
                .map(entry -> entry.getKey() + "=" + entry.getValue())
                .collect(Collectors.joining(";"));
    }

    /** Quotes a cell that holds a comma, quote or line break, doubling any quotes inside (RFC 4180). */
    private static String cell(String value) {
        if (value.contains(",") || value.contains("\"") || value.contains("\n") || value.contains("\r")) {
            return "\"" + value.replace("\"", "\"\"") + "\"";
        }
        return value;
    }
}
