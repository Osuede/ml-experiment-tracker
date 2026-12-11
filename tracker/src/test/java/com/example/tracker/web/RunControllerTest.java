package com.example.tracker.web;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.example.tracker.application.RunResult;
import com.example.tracker.application.TrackingService;
import com.example.tracker.domain.ExperimentNotFoundException;
import com.example.tracker.domain.ExperimentRun;
import com.example.tracker.domain.InvalidRunException;
import com.example.tracker.domain.RunBuilder;
import com.example.tracker.domain.UnknownMetricException;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

/** HTTP mapping only: the service is a mock. Error mapping goes through ApiExceptionHandler. */
@WebMvcTest(RunController.class)
class RunControllerTest {

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private TrackingService service;

    private final ExperimentRun run = new RunBuilder().experiment("churn").runName("rf-depth-8")
            .param("model", "random_forest").metric("accuracy", 0.91).build();

    @Test
    void logRunPassesThePathAndBodyToTheServiceAndReturns201() throws Exception {
        when(service.logRun("churn", "rf-depth-8", Map.of("model", "random_forest"), Map.of("accuracy", 0.91)))
                .thenReturn(new RunResult(run, List.of("accuracy")));

        mvc.perform(post("/api/experiments/churn/runs").contentType(APPLICATION_JSON).content("""
                        {"runName": "rf-depth-8", "params": {"model": "random_forest"}, "metrics": {"accuracy": 0.91}}
                        """))
                .andExpect(status().isCreated())
                .andExpect(content().contentTypeCompatibleWith(APPLICATION_JSON))
                .andExpect(jsonPath("$.run.id").value(run.getId()))
                .andExpect(jsonPath("$.run.runName").value("rf-depth-8"))
                .andExpect(jsonPath("$.newBestFor[0]").value("accuracy"));
    }

    @Test
    void logRunPassesMissingParamsAndMetricsOnAsNull() throws Exception {
        when(service.logRun("churn", "rf", null, null))
                .thenThrow(new InvalidRunException("At least one metric is required"));

        mvc.perform(post("/api/experiments/churn/runs").contentType(APPLICATION_JSON).content("{\"runName\": \"rf\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_RUN"))
                .andExpect(jsonPath("$.message").value("At least one metric is required"));
        verify(service).logRun("churn", "rf", null, null);
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "not json", "{\"runName\": \"rf\", \"metrics\": {\"accuracy\": \"high\"}}"})
    void logRunRejectsABodyThatIsNotARunAsInvalid(String body) throws Exception {
        mvc.perform(post("/api/experiments/churn/runs").contentType(APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_RUN"));
        verifyNoInteractions(service);
    }

    @Test
    void listRunsPassesSortByAndReturnsEveryFieldOfEachRun() throws Exception {
        when(service.listRuns("churn", "f1")).thenReturn(List.of(run));

        mvc.perform(get("/api/experiments/churn/runs").param("sortBy", "f1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(run.getId()))
                .andExpect(jsonPath("$[0].experiment").value("churn"))
                .andExpect(jsonPath("$[0].runName").value("rf-depth-8"))
                .andExpect(jsonPath("$[0].params.model").value("random_forest"))
                .andExpect(jsonPath("$[0].metrics.accuracy").value(0.91))
                .andExpect(jsonPath("$[0].createdAt").value(run.getCreatedAt().toString()));
    }

    @Test
    void listRunsPassesNullWhenThereIsNoSortBy() throws Exception {
        when(service.listRuns("churn", null)).thenReturn(List.of(run));

        mvc.perform(get("/api/experiments/churn/runs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(run.getId()));
    }

    @Test
    void bestRunPassesTheMetricAndReturnsTheRun() throws Exception {
        when(service.bestRun("churn", "accuracy")).thenReturn(run);

        mvc.perform(get("/api/experiments/churn/best").param("metric", "accuracy"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(run.getId()));
    }

    @Test
    void aMissingMetricIsPassedOnAsNull() throws Exception {
        when(service.bestRun("churn", null)).thenThrow(new UnknownMetricException(null));

        mvc.perform(get("/api/experiments/churn/best"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("UNKNOWN_METRIC"))
                .andExpect(jsonPath("$.message").value("Parameter 'metric' is required"));
    }

    @Test
    void serviceErrorsBecomeErrorResponses() throws Exception {
        when(service.bestRun("nope", "accuracy")).thenThrow(new ExperimentNotFoundException("nope"));

        mvc.perform(get("/api/experiments/nope/best").param("metric", "accuracy"))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(APPLICATION_JSON))
                .andExpect(jsonPath("$.code").value("EXPERIMENT_NOT_FOUND"))
                .andExpect(jsonPath("$.message").value("Experiment 'nope' not found"));
    }

    @Test
    void aBodyThatIsNotJsonIs415WithTheErrorBody() throws Exception {
        mvc.perform(post("/api/experiments/churn/runs").contentType(MediaType.TEXT_PLAIN).content("not json"))
                .andExpect(status().isUnsupportedMediaType())
                .andExpect(content().contentType(APPLICATION_JSON))
                .andExpect(jsonPath("$.code").value("UNSUPPORTED_MEDIA_TYPE"));
        verifyNoInteractions(service);
    }

    @Test
    void aWrongMethodIs405WithTheErrorBodyAndTheAllowHeader() throws Exception {
        mvc.perform(delete("/api/experiments/churn/best"))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(header().string("Allow", "GET"))
                .andExpect(content().contentType(APPLICATION_JSON))
                .andExpect(jsonPath("$.code").value("METHOD_NOT_ALLOWED"))
                .andExpect(jsonPath("$.message").value("Method DELETE is not allowed here; allowed methods: GET"));
    }

    @Test
    void askingForAResponseTypeTheApiCannotSendIs406WithTheErrorBody() throws Exception {
        when(service.listRuns("churn", null)).thenReturn(List.of(run));

        mvc.perform(get("/api/experiments/churn/runs").accept(MediaType.parseMediaType("text/csv")))
                .andExpect(status().isNotAcceptable())
                .andExpect(content().contentType(APPLICATION_JSON))
                .andExpect(jsonPath("$.code").value("NOT_ACCEPTABLE"))
                .andExpect(jsonPath("$.message").isNotEmpty());
    }

    @Test
    void anUnexpectedServiceFailureIs500WithoutItsDetails() throws Exception {
        when(service.listRuns("churn", null)).thenThrow(new IllegalStateException("secret internals"));

        mvc.perform(get("/api/experiments/churn/runs"))
                .andExpect(status().isInternalServerError())
                .andExpect(content().contentType(APPLICATION_JSON))
                .andExpect(jsonPath("$.code").value("INTERNAL_ERROR"))
                .andExpect(jsonPath("$.message").value("Unexpected server error"));
    }
}
