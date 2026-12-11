package com.example.tracker.web;

import com.example.tracker.application.RunResult;
import com.example.tracker.application.TrackingService;
import com.example.tracker.domain.ExperimentRun;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST endpoints for runs: UC-1 log, UC-3 compare and UC-4 best. Each endpoint is one call to the
 * TrackingService (Pattern: Facade), so this class holds no logic. Failures become error
 * responses in {@link ApiExceptionHandler}.
 */
@RestController
@RequestMapping("/api/experiments/{experiment}")
public class RunController {

    private final TrackingService service;

    public RunController(TrackingService service) {
        this.service = service;
    }

    /** The POST body. The experiment comes from the path, not the body. */
    public record LogRunRequest(String runName, Map<String, String> params, Map<String, Double> metrics) {
    }

    @PostMapping("/runs")
    @ResponseStatus(HttpStatus.CREATED)
    public RunResult logRun(@PathVariable String experiment, @RequestBody LogRunRequest request) {
        return service.logRun(experiment, request.runName(), request.params(), request.metrics());
    }

    @GetMapping("/runs")
    public List<ExperimentRun> listRuns(@PathVariable String experiment,
                                        @RequestParam(required = false) String sortBy) {
        return service.listRuns(experiment, sortBy);
    }

    /** {@code metric} is optional here so that a missing one is reported as UNKNOWN_METRIC. */
    @GetMapping("/best")
    public ExperimentRun bestRun(@PathVariable String experiment,
                                 @RequestParam(required = false) String metric) {
        return service.bestRun(experiment, metric);
    }
}
