package com.example.tracker.web;

import static java.nio.charset.StandardCharsets.UTF_8;

import com.example.tracker.application.TrackingService;
import java.util.Map;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST endpoint for UC-6 export a report. One call to the TrackingService (Pattern: Facade);
 * this class only picks the response's content type.
 */
@RestController
public class ReportController {

    private static final Map<String, MediaType> MEDIA_TYPES = Map.of(
            "csv", new MediaType("text", "csv", UTF_8),
            "json", new MediaType("application", "json", UTF_8),
            "md", new MediaType("text", "markdown", UTF_8));

    /** Used for any format added later, so a new exporter needs no change here. */
    private static final MediaType PLAIN_TEXT = new MediaType("text", "plain", UTF_8);

    private final TrackingService service;

    public ReportController(TrackingService service) {
        this.service = service;
    }

    /** {@code format} is optional here so that a missing one is reported as UNSUPPORTED_FORMAT. */
    @GetMapping("/api/experiments/{experiment}/report")
    public ResponseEntity<String> report(@PathVariable String experiment,
                                         @RequestParam(required = false) String format) {
        String report = service.report(experiment, format); // throws for a missing or unknown format
        return ResponseEntity.ok()
                .contentType(MEDIA_TYPES.getOrDefault(format, PLAIN_TEXT))
                .body(report);
    }
}
