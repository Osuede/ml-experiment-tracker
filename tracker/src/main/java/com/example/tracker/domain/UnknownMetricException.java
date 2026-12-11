package com.example.tracker.domain;

/** A metric name is not one of the known metrics (UNKNOWN_METRIC). */
public class UnknownMetricException extends RuntimeException {

    public UnknownMetricException(String metric) {
        super("Unknown metric '" + metric + "'");
    }
}
