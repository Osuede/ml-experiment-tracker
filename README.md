# ml-experiment-tracker

A small REST service that records machine learning training runs (parameters and metrics),
compares them, finds the best run for a metric, and exports reports as CSV, JSON or Markdown.
It is one Spring Boot application with in-memory storage: no database, no login, no web page.

## Requirements

- **JDK 21.** Check with `java -version`.
- **Maven 3.9 or later.** Check with `mvn -v`.
- **Git**, to clone the repository.

Maven downloads everything else (Spring Boot 3.5, JUnit and so on) the first time it runs.

## Setup

```bash
git clone https://github.com/Osuede/ml-experiment-tracker.git
cd ml-experiment-tracker/tracker
```

The Maven project lives in the `tracker` folder. Run every command below from there.

## Run the tests

```bash
mvn test
```

This runs the unit tests and the acceptance tests. The acceptance tests cover AC-1 to AC-12 in
[docs/spec.md](docs/spec.md) plus the error replies. The build should end with `BUILD SUCCESS`.

## Start the app

```bash
mvn spring-boot:run
```

The app is ready when the log shows `Started TrackerApplication`. It listens on
<http://localhost:8080>. Stop it with Ctrl+C.

The app has no web page: opening <http://localhost:8080> in a browser only shows a JSON error
(`ENDPOINT_NOT_FOUND`). Use the requests below instead.

Other ways to start it:

- **Another port:** `mvn spring-boot:run -Dspring-boot.run.arguments=--server.port=9090`
- **As a jar:** build it with `mvn package`, then run
  `java -jar target/tracker-0.0.1-SNAPSHOT.jar`.

All data is kept in memory, so it is gone when the app stops.

## Try it

### With requests.http (easiest)

[tracker/requests.http](tracker/requests.http) holds 33 ready-made requests: the normal flow
first, then error and edge cases.

- **VS Code:** install the **REST Client** extension (by Huachao Mao), open the file, and click
  **Send Request** above any request.
- **IntelliJ IDEA:** open the file and click the run icon next to a request.

Send them in order from a freshly started app. [tracker/responses.md](tracker/responses.md)
shows what each one should return.

### With curl

In Git Bash, macOS or Linux:

```bash
# Log a run (201)
curl -X POST http://localhost:8080/api/experiments/churn/runs \
  -H "Content-Type: application/json" \
  -d '{"runName": "rf-depth-8", "params": {"model": "random_forest"}, "metrics": {"accuracy": 0.91, "f1": 0.88}}'

# List runs, best f1 first
curl "http://localhost:8080/api/experiments/churn/runs?sortBy=f1"

# Best run for accuracy
curl "http://localhost:8080/api/experiments/churn/best?metric=accuracy"

# Report as csv, json or md
curl "http://localhost:8080/api/experiments/churn/report?format=csv"
```

### With PowerShell

In PowerShell, `curl` means something else, so use `Invoke-RestMethod`:

```powershell
$body = '{"runName": "rf-depth-8", "params": {"model": "random_forest"}, "metrics": {"accuracy": 0.91, "f1": 0.88}}'
Invoke-RestMethod -Method Post -Uri http://localhost:8080/api/experiments/churn/runs -ContentType application/json -Body $body

Invoke-RestMethod "http://localhost:8080/api/experiments/churn/best?metric=accuracy"
```

When a run becomes the new best for a metric, the app's log shows a line like
`New best in experiment 'churn': run 'rf-depth-8' is now best for accuracy=0.91, f1=0.88`.

## API

| Method | Path                                                        | Returns                       |
| ------ | ----------------------------------------------------------- | ----------------------------- |
| POST   | `/api/experiments/{experiment}/runs`                        | 201, the run and `newBestFor` |
| GET    | `/api/experiments/{experiment}/runs?sortBy={metric}`        | 200, the runs                 |
| GET    | `/api/experiments/{experiment}/best?metric={metric}`        | 200, the best run             |
| GET    | `/api/experiments/{experiment}/report?format={csv,json,md}` | 200, the report as text       |

Known metrics:

- `accuracy` and `f1`: from 0 to 1, higher is better.
- `rmse`: 0 or more, lower is better.

Every error returns `{"code": ..., "message": ...}`. The full list of error codes and the
validation rules are in section 5 of [docs/spec.md](docs/spec.md).

## Design patterns

The project uses nine design patterns. Each one is also named in a comment in the code where it
is used.

| Pattern                 | Where it appears                                                                                                                          | Why it fits                                                                                                              |
| ----------------------- | ----------------------------------------------------------------------------------------------------------------------------------------- | ------------------------------------------------------------------------------------------------------------------------ |
| Builder                 | `RunBuilder` builds `ExperimentRun`; `TrackingService` uses it                                                                            | A run has several parts, some optional, and one builder puts them together and adds the id and timestamp.                |
| Strategy                | `MetricRule` with `AccuracyRule`, `F1Rule`, `RmseRule`; `RunRanker` and the validators use these rules                                    | Each metric decides its own valid range and whether higher or lower is better, so a new metric is just one new class.    |
| Factory                 | `MetricRuleFactory` gives the `MetricRule` for a metric name                                                                              | Rules are created in one place, so callers ask for a rule by name instead of creating it themselves.                     |
| Observer                | `TrackingService` publishes `RunLoggedEvent`; `NewBestNotifier` listens for it                                                            | Announcing a new best run was added without the code that logs runs knowing who reacts to it.                            |
| Facade                  | `TrackingService`, called by `RunController` and `ReportController`                                                                       | Each use case is one method call, so the controllers stay thin and hold no logic.                                        |
| Port and Adapter        | `RunRepository` (port) with `InMemoryRunRepository` (adapter)                                                                             | The domain only knows the interface, so the in-memory store could be replaced by a database without touching the domain. |
| Decorator               | `AuditingRunRepository` wraps `InMemoryRunRepository` (wired in `TrackerConfig`)                                                          | Audit logging is added around the store without changing the store itself.                                               |
| Template Method         | `ReportExporter.export()` with `CsvExporter`, `JsonExporter`, `MarkdownExporter`                                                          | Every report follows the same steps (header, rows, footer), and each format only fills in its own formatting.            |
| Chain of Responsibility | `RunValidator` with `NameValidator`, `MetricPresenceValidator`, `MetricNameValidator`, `MetricRangeValidator` (linked in `TrackerConfig`) | Each validation rule is its own small class, and the order of the checks is set in one place.                            |

The original pattern plan, with the design reason for each pattern, is in section 7 of
[docs/spec.md](docs/spec.md).

## How this was built

The spec, use cases and UML diagrams were drafted with Claude (chat) and reviewed by me: see
[docs/spec.md](docs/spec.md) and [docs/uml/](docs/uml/). The code was then generated with Claude
Code from those documents, and afterwards refactored in five steps, described in
[REFACTORING.md](REFACTORING.md). Every prompt used is in [Prompts.md](Prompts.md).

## Project layout

```
docs/
  spec.md                        requirements, use cases, API, acceptance criteria
  uml/                           diagrams: PlantUML source and rendered PNGs (see uml/README.md)
  responses-before-refactor.md   API replies before the refactoring
tracker/                         the Maven project
  pom.xml
  requests.http                  sample requests
  responses.md                   what the app returns for them
  src/main/java/com/example/tracker/
    web/             REST controllers and the error handler
    application/     TrackingService, the facade with one method per use case
    domain/          runs, metric rules, validators, ranking, exporter base (no Spring)
    infrastructure/  in-memory storage, exporters, notifier, Spring wiring
  src/test/java/...  unit tests per class, plus acceptance tests
REFACTORING.md                   the five refactors: before, after, and why
```
