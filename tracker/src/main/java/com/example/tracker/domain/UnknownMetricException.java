package com.example.tracker.domain;

/** A metric name is not one of the known metrics, or no metric was given (UNKNOWN_METRIC). */
public class UnknownMetricException extends RuntimeException {

    /**
     * @param metric the metric name asked for, or null when none was given (a run can never hold
     *               a null metric name, so null only comes from a missing metric parameter)
     */
    public UnknownMetricException(String metric) {
        super(metric == null ? "Parameter 'metric' is required" : "Unknown metric '" + metric + "'");
    }
}
