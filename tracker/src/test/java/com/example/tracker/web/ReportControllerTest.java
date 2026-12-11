package com.example.tracker.web;

import static java.nio.charset.StandardCharsets.UTF_8;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.example.tracker.application.ReportResult;
import com.example.tracker.application.TrackingService;
import com.example.tracker.domain.ExperimentNotFoundException;
import com.example.tracker.domain.UnsupportedFormatException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

/** HTTP mapping only: the service is a mock. Error mapping goes through ApiExceptionHandler. */
@WebMvcTest(ReportController.class)
class ReportControllerTest {

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private TrackingService service;

    /** The last row is a format this controller has never heard of: it still needs no change here. */
    @ParameterizedTest
    @CsvSource({
            "csv,  text/csv",
            "json, application/json",
            "md,   text/markdown",
            "yaml, application/yaml"
    })
    void servesTheReportWithTheContentTypeItsExporterDeclaresInUtf8(String format, String mediaType) throws Exception {
        when(service.report("churn", format)).thenReturn(new ReportResult(mediaType, "the report"));

        mvc.perform(get("/api/experiments/churn/report").param("format", format))
                .andExpect(status().isOk())
                .andExpect(content().contentType(mediaType + ";charset=UTF-8"))
                .andExpect(content().string("the report"));
    }

    @Test
    void keepsNonAsciiTextIntact() throws Exception {
        when(service.report("churn", "csv")).thenReturn(new ReportResult("text/csv", "note=café"));

        mvc.perform(get("/api/experiments/churn/report").param("format", "csv"))
                .andExpect(content().encoding(UTF_8))
                .andExpect(content().string("note=café"));
    }

    @Test
    void anUnsupportedFormatIsA400() throws Exception {
        when(service.report("churn", "pdf")).thenThrow(new UnsupportedFormatException("pdf"));

        mvc.perform(get("/api/experiments/churn/report").param("format", "pdf"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("UNSUPPORTED_FORMAT"));
    }

    @Test
    void aMissingFormatIsPassedOnAsNull() throws Exception {
        when(service.report("churn", null)).thenThrow(new UnsupportedFormatException(null));

        mvc.perform(get("/api/experiments/churn/report"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("UNSUPPORTED_FORMAT"))
                .andExpect(jsonPath("$.message").value("Parameter 'format' is required"));
    }

    @Test
    void anUnknownExperimentIsA404() throws Exception {
        when(service.report("nope", "csv")).thenThrow(new ExperimentNotFoundException("nope"));

        mvc.perform(get("/api/experiments/nope/report").param("format", "csv"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("EXPERIMENT_NOT_FOUND"));
    }
}
