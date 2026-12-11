# ML Experiment Tracker

Part 1 Monolith: Specification

Diagrams are in `docs/uml/`: use case, class, and the UC-1 sequence diagram, each as PlantUML source (`.puml`) with a rendered picture (`.png`). See `docs/uml/README.md`.

# 1. Project context

ML Experiment Tracker is a single Spring Boot application that records machine learning training runs (parameters plus evaluation metrics), lists and compares them, finds the best run for a chosen metric, and exports a report. It is a small, REST-only version of tools like MLflow.

Motivation: ML work has many runs with different settings, and comparing them by hand in notes or spreadsheets is slow and error-prone. The tracker keeps one validated record per run and answers "which run was best?" consistently.

# 2. Requirements

## Functional

- **FR-1** Log a run with an experiment name, run name, free-form parameters and one or more metrics.
- **FR-2** Reject invalid runs (see validation rules) and duplicate run names within an experiment.
- **FR-3** List an experiment's runs, newest first, or ranked by a chosen metric.
- **FR-4** Return the best run for a metric, using that metric's own rule (higher or lower is better).
- **FR-5** Announce when a newly logged run becomes the best for a metric.
- **FR-6** Export an experiment report as CSV, JSON or Markdown.

## Non-functional

- One deployable Spring Boot application (Java 21, Maven); everything is a method call inside it.
- In memory storage only (thread-safe); data is lost on restart. No database, no authentication, no UI.
- Layered packages: web, application, domain, infrastructure. Domain code does not depend on Spring or storage.
- Extensible: a new metric or a new report format is added as a new class without editing existing ones.
- Unit tests for each rule, validator, exporter and repository, plus one acceptance test per acceptance criterion.

# 3. Use cases

| **ID** | **Use case**            | **Primary actor** | **Relationship** |
| ------ | ----------------------- | ----------------- | ---------------- |
| UC-1   | Log a run               | User              |                  |
| UC-2   | Validate a run          | System            | Included by UC-1 |
| UC-3   | Compare runs            | User              |                  |
| UC-4   | Find the best run       | User              |                  |
| UC-5   | Announce a new best run | System            | Extends UC-1     |
| UC-6   | Export a report         | User              |                  |

## UC-1 Log a run

Actor: User. Precondition: none (an experiment exists once its first run is logged). Main flow:

1.  User submits a run: experiment name, run name, parameters, metrics.

2.  System assembles the run with a generated id and a timestamp.

3.  System validates the run (UC-2).

4.  System stores the run.

5.  System checks whether the run is a new best for any of its metrics (UC-5).

6.  System returns the stored run and the list of metrics it is now best for.

Alternate flows:

- 1a. The request body is missing or is not a run (not JSON, or a metric value that is not a number): reject with INVALID_RUN (400), store nothing.
- 1b. The body is not sent as `application/json`: reject with UNSUPPORTED_MEDIA_TYPE (415), store nothing.
- 3a. Run invalid: reject with INVALID_RUN (HTTP 400), store nothing. A missing run name, a metric with no value, and a parameter with no value are invalid too.
- 3b. A metric name is not known: reject with UNKNOWN_METRIC (400), store nothing.
- 4a. Same experiment and run name already exist: reject with DUPLICATE_RUN (409), store nothing.

Postcondition: every valid run is stored exactly once.

## UC-3 Compare runs

User asks for an experiment's runs, optionally with sortBy=\<metric\>. System returns the runs newest first, or best first for that metric. When two runs have the same value, the earlier run comes first. Runs that did not record the sortBy metric are listed last, in the order they were logged. Alternates: unknown experiment gives EXPERIMENT_NOT_FOUND (404); unknown metric gives UNKNOWN_METRIC (400).

## UC-4 Find the best run

User asks for the best run of an experiment for a metric. System looks up the metric's rule, compares only runs that have that metric, and returns the best one. On a tie the earlier run wins. Alternates: EXPERIMENT_NOT_FOUND (404), UNKNOWN_METRIC (400) for an unknown or missing metric, or NO_RUN_FOR_METRIC (404) when no run recorded that metric.

## UC-5 Announce a new best run

Triggered after a run is stored. For each metric on the run, if it is the first run with that metric or strictly better than the current best, the system raises a new-best event and a notification is logged. Ties do not count. The notification does not change the response status.

## UC-6 Export a report

User asks for an experiment's report in a format (csv, json, md). System loads the runs, renders header, one row per run, and footer in that format, and returns the text with that format's content type (`text/csv`, `application/json` or `text/markdown`, in UTF-8). Runs are listed newest first. Every row has the fields id, experiment, runName, createdAt, params and metrics; in CSV and Markdown, params and metrics each fill one cell as `key=value` pairs separated by `;`, and each format escapes its own special characters. Alternates: EXPERIMENT_NOT_FOUND (404); UNSUPPORTED_FORMAT (400) for an unknown or missing format.

# 4. Domain rules

## Metrics

| **Metric** | **Meaning**                  | **Valid range** | **Better when** |
| ---------- | ---------------------------- | --------------- | --------------- |
| accuracy   | Fraction predicted correctly | 0 to 1          | Higher          |
| f1         | F1 score                     | 0 to 1          | Higher          |
| rmse       | Root mean squared error      | 0 or more       | Lower           |

Ranges include their ends (0 and 1 are valid accuracy values). Metric names are case-sensitive: `Accuracy` is an unknown metric.

## Validation rules (applied in order)

1.  Experiment name and run name are not blank and use only ASCII letters, digits, dash and underscore.

2.  At least one metric is present.

3.  Every metric name is one of the known metrics (otherwise UNKNOWN_METRIC).

4.  Every metric value is a finite number inside the metric's valid range.

Parameters are a free-form map of text keys to text values and may be empty.

# 5. REST API

| **Method** | **Path**                                                    | **Success**                 | **Errors**                                                                         |
| ---------- | ----------------------------------------------------------- | --------------------------- | ---------------------------------------------------------------------------------- |
| POST       | /api/experiments/{experiment}/runs                          | 201 run and newBestFor list | 400 INVALID_RUN, 400 UNKNOWN_METRIC, 409 DUPLICATE_RUN, 415 UNSUPPORTED_MEDIA_TYPE |
| GET        | /api/experiments/{experiment}/runs?sortBy={metric}          | 200 list of runs            | 404 EXPERIMENT_NOT_FOUND, 400 UNKNOWN_METRIC                                       |
| GET        | /api/experiments/{experiment}/best?metric={metric}          | 200 run                     | 404 EXPERIMENT_NOT_FOUND, 400 UNKNOWN_METRIC, 404 NO_RUN_FOR_METRIC                |
| GET        | /api/experiments/{experiment}/report?format={csv\|json\|md} | 200 text                    | 404 EXPERIMENT_NOT_FOUND, 400 UNSUPPORTED_FORMAT                                   |
| any        | a path not listed above                                     | none                        | 404 ENDPOINT_NOT_FOUND                                                             |
| other      | a path listed above, with a method not listed for it        | none                        | 405 METHOD_NOT_ALLOWED                                                             |

Example request body for POST:

```json
{
  "runName": "rf-depth-8",
  "params": { "model": "random_forest", "maxDepth": "8" },
  "metrics": { "accuracy": 0.91, "f1": 0.88 }
}
```

Error body for every failure:

```json
{ "code": "INVALID_RUN", "message": "At least one metric is required" }
```

`sortBy` is optional. `metric` and `format` are required: leaving one out gives the same status and
code as an unknown value, with the message "Parameter 'metric' is required" or "Parameter 'format'
is required". When an error has more than one cause, an unknown experiment (404) is reported first.

415 UNSUPPORTED_MEDIA_TYPE means the POST body was not sent as `application/json`. A 405 reply
keeps the `Allow` header and a 415 reply keeps the `Accept` header, so a client can see what to
send instead. Any other request error that Spring detects (for example 406, when the `Accept`
header asks for a type the endpoint cannot send) keeps its status and uses the status name as the
code, such as `NOT_ACCEPTABLE`. An unexpected failure is 500 INTERNAL_ERROR with the message
"Unexpected server error"; the details go to the server log, never to the client.

# 6. Acceptance criteria

| **ID** | **Given**                                  | **When**                                                   | **Then**                                                                                      |
| ------ | ------------------------------------------ | ---------------------------------------------------------- | --------------------------------------------------------------------------------------------- |
| AC-1   | Experiment churn has no runs               | User logs rf-depth-8 with accuracy 0.91 and f1 0.88        | 201; the run has an id and appears when listing churn                                         |
| AC-2   | Any experiment                             | User logs a run with no metrics                            | 400 INVALID_RUN; nothing stored                                                               |
| AC-3   | Any experiment                             | User logs a run with metric auc                            | 400 UNKNOWN_METRIC; nothing stored                                                            |
| AC-4   | Any experiment                             | User logs a run with accuracy 1.4                          | 400 INVALID_RUN; nothing stored                                                               |
| AC-5   | churn already has run rf-depth-8           | User logs another run named rf-depth-8                     | 409 DUPLICATE_RUN; still one such run                                                         |
| AC-6   | churn has runs with accuracy 0.80 and 0.91 | User asks best run for accuracy                            | The 0.91 run                                                                                  |
| AC-7   | churn has runs with rmse 2.5 and 1.9       | User asks best run for rmse                                | The 1.9 run (lower is better)                                                                 |
| AC-8   | churn's best accuracy is 0.80              | User logs a run with accuracy 0.91, then another with 0.70 | First response lists accuracy in newBestFor and a notification is logged; second does neither |
| AC-9   | Experiment nope has no runs                | User asks best run for accuracy                            | 404 EXPERIMENT_NOT_FOUND                                                                      |
| AC-10  | churn has 3 runs                           | User asks report as csv, json, md                          | 200 each; csv and md have a header and 3 rows; json has 3 entries                             |
| AC-11  | churn has 3 runs                           | User asks report as pdf                                    | 400 UNSUPPORTED_FORMAT                                                                        |
| AC-12  | churn has runs with f1 0.70, 0.88, 0.80    | User lists runs with sortBy=f1                             | Order 0.88, 0.80, 0.70                                                                        |

# 7. Design pattern plan

Nine patterns (the assignment requires at least seven). These are suggestions: be ready to explain, in your own words, why each one fits and what would change without it.

| **Pattern**             | **Where it appears**                                                              | **Design reason**                                                                      |
| ----------------------- | --------------------------------------------------------------------------------- | -------------------------------------------------------------------------------------- |
| Builder                 | RunBuilder creates ExperimentRun                                                  | A run has many fields, some optional; one place assembles it                           |
| Strategy                | MetricRule with AccuracyRule, F1Rule, RmseRule                                    | Each metric knows its range and which direction is better; a new metric is a new class |
| Factory                 | MetricRuleFactory                                                                 | Builds the rules in one place so callers never use new on a rule                       |
| Observer                | RunLoggedEvent and NewBestNotifier                                                | UC-5 is added without editing UC-1                                                     |
| Facade                  | TrackingService                                                                   | One method per use case; controllers stay thin                                         |
| Port and Adapter        | RunRepository port, InMemoryRunRepository                                         | Storage is a map today; a database could replace it without touching the domain        |
| Decorator               | AuditingRunRepository wraps a RunRepository                                       | Audit logging is added without changing the store                                      |
| Template Method         | ReportExporter with CsvExporter, JsonExporter, MarkdownExporter                   | Same steps (header, rows, footer), different formatting                                |
| Chain of Responsibility | NameValidator, MetricPresenceValidator, MetricNameValidator, MetricRangeValidator | Each check is separate and the order is configurable                                   |

# 8. Package layout

Use this as context when asking an LLM to generate code.

```
tracker/src/main/java/com/example/tracker/
  web/            RunController, ReportController, ApiExceptionHandler
  application/    TrackingService, RunResult, ReportResult
  domain/         ExperimentRun, RunBuilder, MetricRule, AccuracyRule,
                  F1Rule, RmseRule, MetricRuleFactory, RunRanker, RunValidator,
                  NameValidator, MetricPresenceValidator,
                  MetricNameValidator, MetricRangeValidator,
                  RunRepository, RunLoggedEvent, ReportExporter,
                  InvalidRunException, UnknownMetricException,
                  DuplicateRunException, ExperimentNotFoundException,
                  NoRunForMetricException, UnsupportedFormatException
  infrastructure/ InMemoryRunRepository, AuditingRunRepository,
                  NewBestNotifier, CsvExporter, JsonExporter,
                  MarkdownExporter, TrackerConfig
```

# 9. Assumptions

- Java 21, Spring Boot 3, Maven; one running instance.
- Timestamps are UTC. Run ids are generated UUIDs.
- Experiment, run and metric names and report formats are case-sensitive.
