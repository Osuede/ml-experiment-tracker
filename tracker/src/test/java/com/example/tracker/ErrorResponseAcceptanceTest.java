package com.example.tracker;

import static org.hamcrest.Matchers.allOf;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;

/**
 * Error replies for the edge-case requests in requests.http, sent through the full application
 * exactly as written there: a missing query parameter (18, 20) and the request errors Spring
 * detects before any controller runs (27 to 29). Each must get the same {code, message} body as
 * the domain errors (spec section 5). The test names give the request number. Each test starts
 * with an empty store.
 */
@SpringBootTest
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class ErrorResponseAcceptanceTest {

    @Autowired
    private MockMvc mvc;

    /** A "Given" step: churn has a run, so these requests reach the metric and format checks. */
    private void givenARunInChurn() throws Exception {
        mvc.perform(post("/api/experiments/churn/runs").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"runName\": \"rf-depth-8\", \"metrics\": {\"accuracy\": 0.91}}"))
                .andExpect(status().isCreated());
    }

    @Test
    void request18_bestRunWithNoMetricSaysTheMetricParameterIsRequired() throws Exception {
        givenARunInChurn();

        mvc.perform(get("/api/experiments/churn/best"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$.code").value("UNKNOWN_METRIC"))
                .andExpect(jsonPath("$.message").value("Parameter 'metric' is required"));
    }

    @Test
    void request20_aReportWithNoFormatSaysTheFormatParameterIsRequired() throws Exception {
        givenARunInChurn();

        mvc.perform(get("/api/experiments/churn/report"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$.code").value("UNSUPPORTED_FORMAT"))
                .andExpect(jsonPath("$.message").value("Parameter 'format' is required"));
    }

    @Test
    void request27_aBodyThatIsNotJsonIs415UnsupportedMediaType() throws Exception {
        mvc.perform(post("/api/experiments/churn/runs").contentType(MediaType.TEXT_PLAIN).content("not json"))
                .andExpect(status().isUnsupportedMediaType())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$.code").value("UNSUPPORTED_MEDIA_TYPE"))
                .andExpect(jsonPath("$.message")
                        .value("Content type 'text/plain' is not supported; send JSON (application/json)"));
    }

    @Test
    void request28_anUnknownUrlIs404EndpointNotFound() throws Exception {
        mvc.perform(get("/api/nothing-here"))
                .andExpect(status().isNotFound())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$.code").value("ENDPOINT_NOT_FOUND"))
                .andExpect(jsonPath("$.message").value("No endpoint GET /api/nothing-here"));
    }

    @Test
    void request29_aWrongHttpMethodIs405MethodNotAllowed() throws Exception {
        mvc.perform(delete("/api/experiments/churn/runs"))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(header().string("Allow", allOf(containsString("GET"), containsString("POST"))))
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$.code").value("METHOD_NOT_ALLOWED"))
                .andExpect(jsonPath("$.message").value("Method DELETE is not allowed here; allowed methods: GET, POST"));
    }
}
