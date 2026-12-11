package com.example.tracker.domain;

/** The experiment already has a run with this run name (DUPLICATE_RUN). */
public class DuplicateRunException extends RuntimeException {

    public DuplicateRunException(String experiment, String runName) {
        super("Run '" + runName + "' already exists in experiment '" + experiment + "'");
    }
}
