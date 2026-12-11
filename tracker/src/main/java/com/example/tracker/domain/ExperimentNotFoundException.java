package com.example.tracker.domain;

/** No run has been logged for this experiment (EXPERIMENT_NOT_FOUND). */
public class ExperimentNotFoundException extends RuntimeException {

    public ExperimentNotFoundException(String experiment) {
        super("Experiment '" + experiment + "' not found");
    }
}
