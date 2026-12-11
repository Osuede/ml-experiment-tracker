package com.example.tracker.domain;

/** No exporter produces the requested report format, or no format was given (UNSUPPORTED_FORMAT). */
public class UnsupportedFormatException extends RuntimeException {

    /** @param format the report format asked for, or null when none was given */
    public UnsupportedFormatException(String format) {
        super(format == null ? "Parameter 'format' is required" : "Unsupported report format '" + format + "'");
    }
}
