package com.example.tracker.application;

import java.util.Objects;

/**
 * What exporting a report returns (UC-6): the media type the exporter declares for its format,
 * for example {@code text/csv}, and the report text itself.
 */
public record ReportResult(String contentType, String content) {

    public ReportResult {
        Objects.requireNonNull(contentType, "contentType");
        Objects.requireNonNull(content, "content");
    }
}
