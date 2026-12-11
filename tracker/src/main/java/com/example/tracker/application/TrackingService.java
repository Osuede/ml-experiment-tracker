package com.example.tracker.application;

import com.example.tracker.domain.DuplicateRunException;
import com.example.tracker.domain.ExperimentNotFoundException;
import com.example.tracker.domain.ExperimentRun;
import com.example.tracker.domain.InvalidRunException;
import com.example.tracker.domain.NoRunForMetricException;
import com.example.tracker.domain.ReportExporter;
import com.example.tracker.domain.RunBuilder;
import com.example.tracker.domain.RunLoggedEvent;
import com.example.tracker.domain.RunRanker;
import com.example.tracker.domain.RunRepository;
import com.example.tracker.domain.RunValidator;
import com.example.tracker.domain.UnknownMetricException;
import com.example.tracker.domain.UnsupportedFormatException;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;

/**
 * Pattern: Facade. One public method per use case, so controllers stay thin and never deal
 * with the builder, validator chain, repository, ranker, exporters or events behind it.
 *
 * <p>This class only coordinates: it decides the order of the steps and leaves each decision to
 * the domain object that owns it. Comparing runs, for example, is {@link RunRanker}'s job.
 *
 * <p>When a request has several problems, the error for the experiment is reported first, then
 * the one for the metric or format.
 */
@Service
public class TrackingService {

    private static final Comparator<ExperimentRun> NEWEST_FIRST =
            Comparator.comparing(ExperimentRun::getCreatedAt).reversed();

    private final RunValidator validator;
    private final RunRepository repository;
    private final RunRanker ranker;
    private final Map<String, ReportExporter> exportersByFormat;
    private final ApplicationEventPublisher events;

    public TrackingService(RunValidator validator, RunRepository repository, RunRanker ranker,
                           List<ReportExporter> exporters, ApplicationEventPublisher events) {
        this.validator = validator;
        this.repository = repository;
        this.ranker = ranker;
        this.exportersByFormat = exporters.stream()
                .collect(Collectors.toUnmodifiableMap(ReportExporter::format, Function.identity()));
        this.events = events;
    }

    /**
     * UC-1 Log a run: assemble, validate (UC-2), store, then announce any new best (UC-5).
     *
     * @throws InvalidRunException    if the run breaks a validation rule
     * @throws UnknownMetricException if a metric name is not known
     * @throws DuplicateRunException  if the experiment already has a run with this name
     */
    public RunResult logRun(String experiment, String runName,
                            Map<String, String> params, Map<String, Double> metrics) {
        ExperimentRun run = assemble(experiment, runName, params, metrics);
        validator.validate(run);
        if (!repository.saveIfAbsent(run)) {
            throw new DuplicateRunException(experiment, runName);
        }
        List<String> newBestFor = ranker.newBestFor(run, repository.findByExperiment(run.getExperiment()));
        // Pattern: Observer. Listeners such as NewBestNotifier react without this method knowing them.
        events.publishEvent(new RunLoggedEvent(run, newBestFor));
        return new RunResult(run, newBestFor);
    }

    /**
     * UC-3 Compare runs: newest first, or best first for the metric {@code sortBy}.
     * Runs that did not record that metric come last.
     *
     * @throws ExperimentNotFoundException if the experiment has no runs
     * @throws UnknownMetricException      if {@code sortBy} is not a known metric
     */
    public List<ExperimentRun> listRuns(String experiment, String sortBy) {
        List<ExperimentRun> runs = runsOf(experiment);
        if (sortBy == null || sortBy.isBlank()) {
            return runs.stream().sorted(NEWEST_FIRST).toList();
        }
        return runs.stream().sorted(ranker.bestFirst(sortBy)).toList();
    }

    /**
     * UC-4 Find the best run for {@code metric}, using that metric's rule. On a tie the earlier
     * run wins.
     *
     * @throws ExperimentNotFoundException if the experiment has no runs
     * @throws UnknownMetricException      if {@code metric} is null or not a known metric
     * @throws NoRunForMetricException     if no run recorded {@code metric}
     */
    public ExperimentRun bestRun(String experiment, String metric) {
        List<ExperimentRun> runs = runsOf(experiment);
        return ranker.best(runs, metric)
                .orElseThrow(() -> new NoRunForMetricException(experiment, metric));
    }

    /**
     * UC-6 Export a report of the experiment's runs, newest first, with the media type that the
     * format's exporter declares.
     *
     * @throws ExperimentNotFoundException if the experiment has no runs
     * @throws UnsupportedFormatException  if {@code format} is null or no exporter produces it
     */
    public ReportResult report(String experiment, String format) {
        List<ExperimentRun> runs = runsOf(experiment);
        ReportExporter exporter = format == null ? null : exportersByFormat.get(format);
        if (exporter == null) {
            throw new UnsupportedFormatException(format);
        }
        return new ReportResult(exporter.contentType(), exporter.export(runs.stream().sorted(NEWEST_FIRST).toList()));
    }

    /** Pattern: Builder. Turns the request's maps into a run with a generated id and timestamp. */
    private static ExperimentRun assemble(String experiment, String runName,
                                          Map<String, String> params, Map<String, Double> metrics) {
        RunBuilder builder = new RunBuilder().experiment(experiment).runName(runName);
        if (params != null) {
            params.forEach((key, value) -> {
                if (key == null || value == null) {
                    throw new InvalidRunException("Every parameter needs a name and a value");
                }
                builder.param(key, value);
            });
        }
        if (metrics != null) {
            // A missing value becomes NaN, which the validator chain rejects as not finite (rule 4).
            metrics.forEach((name, value) -> builder.metric(name, value == null ? Double.NaN : value));
        }
        return builder.build();
    }

    private List<ExperimentRun> runsOf(String experiment) {
        List<ExperimentRun> runs = repository.findByExperiment(experiment);
        if (runs.isEmpty()) {
            throw new ExperimentNotFoundException(experiment);
        }
        return runs;
    }
}
