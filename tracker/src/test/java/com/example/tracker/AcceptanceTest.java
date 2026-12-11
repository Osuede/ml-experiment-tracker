package com.example.tracker;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.empty;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.http.MediaType;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

/**
 * One test per acceptance criterion in spec section 6, through the full application: real
 * controllers, service, validators, store, exporters and notifier. Each test starts with an
 * empty store, so the "Given" of every criterion is set up from nothing.
 */
@SpringBootTest
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
@ExtendWith(OutputCaptureExtension.class)
class AcceptanceTest {

    @Autowired
    private MockMvc mvc;

    private ResultActions logRun(String experiment, String body) throws Exception {
        return mvc.perform(post("/api/experiments/{experiment}/runs", experiment)
                .contentType(MediaType.APPLICATION_JSON)
                .content(body));
    }

    /** A "Given" step: logs a run in churn that must be accepted, and returns its id. */
    private String givenRun(String runName, String metricsJson) throws Exception {
        String response = logRun("churn", "{\"runName\": \"" + runName + "\", \"metrics\": " + metricsJson + "}")
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(response, "$.run.id");
    }

    private void givenThreeRunsInChurn() throws Exception {
        givenRun("run-a", "{\"accuracy\": 0.80}");
        givenRun("run-b", "{\"accuracy\": 0.85, \"f1\": 0.70}");
        givenRun("run-c", "{\"rmse\": 1.9}");
    }

    /** Only stored runs create an experiment, so an unknown experiment means nothing was stored. */
    private void assertNothingStoredInChurn() throws Exception {
        mvc.perform(get("/api/experiments/churn/runs"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("EXPERIMENT_NOT_FOUND"));
    }

    @Test
    void ac1_aLoggedRunGetsAnIdAndAppearsWhenListing() throws Exception {
        String response = logRun("churn", """
                        {"runName": "rf-depth-8",
                         "params": {"model": "random_forest", "maxDepth": "8"},
                         "metrics": {"accuracy": 0.91, "f1": 0.88}}
                        """)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.run.id").isNotEmpty())
                .andExpect(jsonPath("$.run.experiment").value("churn"))
                .andExpect(jsonPath("$.run.runName").value("rf-depth-8"))
                .andExpect(jsonPath("$.run.params.maxDepth").value("8"))
                .andExpect(jsonPath("$.newBestFor", containsInAnyOrder("accuracy", "f1")))
                .andReturn().getResponse().getContentAsString();
        String id = JsonPath.read(response, "$.run.id");

        mvc.perform(get("/api/experiments/churn/runs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(id));
    }

    @Test
    void ac2_aRunWithNoMetricsIsRejectedAsInvalid() throws Exception {
        logRun("churn", "{\"runName\": \"rf-depth-8\", \"metrics\": {}}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_RUN"))
                .andExpect(jsonPath("$.message").value("At least one metric is required"));

        assertNothingStoredInChurn();
    }

    @Test
    void ac3_aRunWithAnUnknownMetricIsRejected() throws Exception {
        logRun("churn", "{\"runName\": \"rf-depth-8\", \"metrics\": {\"auc\": 0.75}}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("UNKNOWN_METRIC"))
                .andExpect(jsonPath("$.message").value("Unknown metric 'auc'"));

        assertNothingStoredInChurn();
    }

    @Test
    void ac4_aRunWithAnOutOfRangeValueIsRejectedAsInvalid() throws Exception {
        logRun("churn", "{\"runName\": \"rf-depth-8\", \"metrics\": {\"accuracy\": 1.4}}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_RUN"));

        assertNothingStoredInChurn();
    }

    @Test
    void ac5_aDuplicateRunNameIsRejectedAndTheOriginalKept() throws Exception {
        String originalId = givenRun("rf-depth-8", "{\"accuracy\": 0.91}");

        logRun("churn", "{\"runName\": \"rf-depth-8\", \"metrics\": {\"accuracy\": 0.95}}")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("DUPLICATE_RUN"));

        mvc.perform(get("/api/experiments/churn/runs"))
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(originalId));
    }

    @Test
    void ac6_theBestAccuracyRunIsTheHighest() throws Exception {
        givenRun("acc-080", "{\"accuracy\": 0.80}");
        String bestId = givenRun("acc-091", "{\"accuracy\": 0.91}");

        mvc.perform(get("/api/experiments/churn/best").param("metric", "accuracy"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(bestId))
                .andExpect(jsonPath("$.metrics.accuracy").value(0.91));
    }

    @Test
    void ac7_theBestRmseRunIsTheLowest() throws Exception {
        givenRun("rmse-25", "{\"rmse\": 2.5}");
        String bestId = givenRun("rmse-19", "{\"rmse\": 1.9}");

        mvc.perform(get("/api/experiments/churn/best").param("metric", "rmse"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(bestId))
                .andExpect(jsonPath("$.metrics.rmse").value(1.9));
    }

    @Test
    void ac8_onlyABetterRunIsAnnouncedAsANewBest(CapturedOutput output) throws Exception {
        givenRun("baseline", "{\"accuracy\": 0.80}");

        logRun("churn", "{\"runName\": \"better\", \"metrics\": {\"accuracy\": 0.91}}")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.newBestFor", contains("accuracy")));
        assertThat(output).contains("New best in experiment 'churn': run 'better' is now best for accuracy=0.91");

        logRun("churn", "{\"runName\": \"worse\", \"metrics\": {\"accuracy\": 0.70}}")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.newBestFor", empty()));
        assertThat(output).doesNotContain("run 'worse' is now best");
    }

    @Test
    void ac9_bestRunOfAnExperimentWithNoRunsIsNotFound() throws Exception {
        mvc.perform(get("/api/experiments/nope/best").param("metric", "accuracy"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("EXPERIMENT_NOT_FOUND"));
    }

    @Test
    void ac10_theReportExportsAsCsvJsonAndMarkdown() throws Exception {
        givenThreeRunsInChurn();

        String csv = mvc.perform(get("/api/experiments/churn/report").param("format", "csv"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith("text/csv"))
                .andReturn().getResponse().getContentAsString();
        assertThat(csv).startsWith("id,experiment,runName,createdAt,params,metrics\n");
        assertThat(csv.lines()).hasSize(1 + 3);

        mvc.perform(get("/api/experiments/churn/report").param("format", "json"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.length()").value(3));

        String md = mvc.perform(get("/api/experiments/churn/report").param("format", "md"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith("text/markdown"))
                .andReturn().getResponse().getContentAsString();
        assertThat(md).startsWith("| id | experiment | runName | createdAt | params | metrics |\n|---|");
        assertThat(md.lines()).hasSize(2 + 3); // a Markdown table header is two lines
    }

    @Test
    void ac11_aPdfReportIsAnUnsupportedFormat() throws Exception {
        givenThreeRunsInChurn();

        mvc.perform(get("/api/experiments/churn/report").param("format", "pdf"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("UNSUPPORTED_FORMAT"));
    }

    @Test
    void ac12_listingSortedByF1PutsTheBestFirst() throws Exception {
        givenRun("f1-070", "{\"f1\": 0.70}");
        givenRun("f1-088", "{\"f1\": 0.88}");
        givenRun("f1-080", "{\"f1\": 0.80}");

        mvc.perform(get("/api/experiments/churn/runs").param("sortBy", "f1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].metrics.f1", contains(0.88, 0.80, 0.70)));
    }
}
