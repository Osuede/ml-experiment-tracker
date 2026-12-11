package com.example.tracker.web;

import static java.nio.charset.StandardCharsets.UTF_8;

import com.example.tracker.application.ReportResult;
import com.example.tracker.application.TrackingService;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST endpoint for UC-6 export a report. One call to the TrackingService (Pattern: Facade).
 * The exporter for the format says which media type it produces, so this class knows no formats
 * and a new report format needs no change here.
 */
@RestController
public class ReportController {

    private final TrackingService service;

    public ReportController(TrackingService service) {
        this.service = service;
    }

    /** {@code format} is optional here so that a missing one is reported as UNSUPPORTED_FORMAT. */
    @GetMapping("/api/experiments/{experiment}/report")
    public ResponseEntity<String> report(@PathVariable String experiment,
                                         @RequestParam(required = false) String format) {
        ReportResult report = service.report(experiment, format);
        // The exporter names the media type; encoding text for HTTP (UTF-8) is this layer's job.
        MediaType contentType = new MediaType(MediaType.parseMediaType(report.contentType()), UTF_8);
        return ResponseEntity.ok().contentType(contentType).body(report.content());
    }
}
