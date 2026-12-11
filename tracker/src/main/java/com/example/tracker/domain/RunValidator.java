package com.example.tracker.domain;

/**
 * Pattern: Chain of Responsibility (the base handler).
 *
 * <p>Validates runs one rule at a time. Each validator checks one rule and either throws
 * or hands the run to the next validator. Whoever links the chain decides the order.
 *
 * <p>A subclass overrides {@link #validate(ExperimentRun)}, does its check (throwing on
 * failure), and then calls {@code super.validate(run)} to pass the run along.
 */
public abstract class RunValidator {

    private RunValidator next;

    /**
     * Links {@code next} after this validator.
     *
     * @return {@code next}, so a chain can be written {@code a.setNext(b).setNext(c)}
     */
    public RunValidator setNext(RunValidator next) {
        this.next = next;
        return next;
    }

    /**
     * Hands the run to the next validator, if there is one.
     *
     * @throws InvalidRunException    if a validator rejects the run
     * @throws UnknownMetricException if a validator finds a metric name that is not known
     */
    public void validate(ExperimentRun run) {
        if (next != null) {
            next.validate(run);
        }
    }
}
