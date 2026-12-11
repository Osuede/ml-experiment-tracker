package com.example.tracker.domain;

/** No exporter produces the requested report format (UNSUPPORTED_FORMAT). */
public class UnsupportedFormatException extends RuntimeException {

    public UnsupportedFormatException(String format) {
        super("Unsupported report format '" + format + "'");
    }
}
