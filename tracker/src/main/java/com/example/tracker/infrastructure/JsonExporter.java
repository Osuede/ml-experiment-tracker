package com.example.tracker.infrastructure;

import com.example.tracker.domain.ExperimentRun;
import com.example.tracker.domain.ReportExporter;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.stereotype.Component;

/**
 * Pattern: Template Method (a concrete exporter). {@link ReportExporter#export} runs the steps;
 * this class formats them as a JSON array with one object per run, one run per line.
 */
@Component
public class JsonExporter extends ReportExporter {

    private static final ObjectMapper MAPPER = new ObjectMapper();

    @Override
    public String format() {
        return "json";
    }

    @Override
    public String contentType() {
        return "application/json";
    }

    @Override
    protected String header() {
        return "[";
    }

    @Override
    protected String row(ExperimentRun run) {
        Map<String, Object> fields = new LinkedHashMap<>();
        fields.put("id", run.getId());
        fields.put("experiment", run.getExperiment());
        fields.put("runName", run.getRunName());
        fields.put("createdAt", run.getCreatedAt().toString());
        fields.put("params", run.getParams());
        fields.put("metrics", run.getMetrics());
        try {
            return "  " + MAPPER.writeValueAsString(fields);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Could not write run " + run.getId() + " as JSON", e);
        }
    }

    @Override
    protected String footer() {
        return "]";
    }

    /** Array entries need a comma between them. */
    @Override
    protected String rowSeparator() {
        return ",\n";
    }
}
