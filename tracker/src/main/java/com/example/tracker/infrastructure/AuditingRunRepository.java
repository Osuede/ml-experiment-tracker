package com.example.tracker.infrastructure;

import com.example.tracker.domain.ExperimentRun;
import com.example.tracker.domain.RunRepository;
import java.util.List;
import java.util.Objects;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Pattern: Decorator. Wraps any {@link RunRepository}, passes every call through to it unchanged,
 * and writes an audit log line for each call. The wrapped store knows nothing about auditing.
 */
public class AuditingRunRepository implements RunRepository {

    private static final Logger log = LoggerFactory.getLogger(AuditingRunRepository.class);

    private final RunRepository delegate;

    public AuditingRunRepository(RunRepository delegate) {
        this.delegate = Objects.requireNonNull(delegate, "delegate");
    }

    @Override
    public boolean saveIfAbsent(ExperimentRun run) {
        boolean stored = delegate.saveIfAbsent(run);
        log.info("AUDIT saveIfAbsent experiment={} runName={} id={} stored={}",
                run.getExperiment(), run.getRunName(), run.getId(), stored);
        return stored;
    }

    @Override
    public List<ExperimentRun> findByExperiment(String experiment) {
        List<ExperimentRun> runs = delegate.findByExperiment(experiment);
        log.info("AUDIT findByExperiment experiment={} found={}", experiment, runs.size());
        return runs;
    }
}
