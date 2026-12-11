package com.example.tracker.domain;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.StringJoiner;
import java.util.stream.Collectors;

/**
 * Pattern: Template Method ({@link #export(List)} is the template method).
 *
 * <p>Renders reports. {@link #export(List)} fixes the steps (header, one row per run,
 * footer) and subclasses supply the formatting for each step.
 */
public abstract class ReportExporter {

    private static final String LINE_BREAK = "\n";

    /** The format this exporter produces, as named in requests, for example {@code "csv"}. */
    public abstract String format();

    /**
     * The media type of this format, for example {@code "text/csv"}, without a charset: the web
     * layer decides how text is encoded. Keeping it here means a new format needs no web change.
     */
    public abstract String contentType();

    /**
     * Renders the report: the header, one row per run in the order given, then the footer.
     * Each part goes on its own line and the report ends with a line break. An empty header
     * or footer is left out.
     */
    public final String export(List<ExperimentRun> runs) {
        Objects.requireNonNull(runs, "runs");
        StringJoiner report = new StringJoiner(LINE_BREAK, "", LINE_BREAK).setEmptyValue("");
        addIfNotEmpty(report, header());
        if (!runs.isEmpty()) {
            report.add(runs.stream().map(this::row).collect(Collectors.joining(rowSeparator())));
        }
        addIfNotEmpty(report, footer());
        return report.toString();
    }

    protected abstract String header();

    protected abstract String row(ExperimentRun run);

    protected abstract String footer();

    /**
     * Text placed between two rows. Defaults to a line break. A format whose rows need a
     * separator, such as JSON, overrides it.
     */
    protected String rowSeparator() {
        return LINE_BREAK;
    }

    /**
     * A shared helper for formats that put a whole map in one cell: writes each entry as
     * {@code key=value}, separated by {@code ;}, in the map's order, for example
     * {@code maxDepth=8;model=random_forest}. An empty map gives an empty string. Escaping
     * the result is left to the format.
     */
    protected static String keyValues(Map<String, ?> values) {
        return values.entrySet().stream()
                .map(entry -> entry.getKey() + "=" + entry.getValue())
                .collect(Collectors.joining(";"));
    }

    private static void addIfNotEmpty(StringJoiner report, String part) {
        if (part != null && !part.isEmpty()) {
            report.add(part);
        }
    }
}
