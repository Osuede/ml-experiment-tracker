package com.example.tracker.domain;

/** The experiment exists but none of its runs recorded this metric (NO_RUN_FOR_METRIC). */
public class NoRunForMetricException extends RuntimeException {

    public NoRunForMetricException(String experiment, String metric) {
        super("No run in experiment '" + experiment + "' has metric '" + metric + "'");
    }
}
