# Refactoring

Five refactors of the ML Experiment Tracker, done one at a time with one commit each. All the
tests that existed before still pass after every refactor (254 tests at the start, 312 at the
end).

To check that nothing else changed, the replies to the 33 requests in
[tracker/requests.http](tracker/requests.http) were recorded before the first refactor, in
[docs/responses-before-refactor.md](docs/responses-before-refactor.md), and again after the last
one, in [tracker/responses.md](tracker/responses.md). Apart from ids and timestamps, only the
replies to requests 18, 20 and 27 to 29 differ, as refactors 3 and 4 intended.

| # | Refactor                                    | Commit    |
| - | ------------------------------------------- | --------- |
| 1 | Move run ranking into RunRanker             | `9e87f7c` |
| 2 | Move content types into the exporters       | `361f027` |
| 3 | Same `{code, message}` body for every error | `fae8bde` |
| 4 | Clear messages for a missing parameter      | `e4e819f` |
| 5 | Share the `keyValues` helper                | `452cfc0` |

## 1. Move run ranking out of TrackingService into RunRanker

**Before.** `TrackingService` is the Facade: one method per use case. But it also held two
pieces of domain logic:

- a private `bestFirst` comparator that orders runs by a metric's rule, with ties going to the
  earlier run;
- a private `newBestFor` method that loops over the run's metrics, asks `MetricRuleFactory` for
  each rule, and checks whether the new run beats every other run.

`listRuns`, `bestRun` and `logRun` each looked up rules themselves. Testing the ranking needed a
whole service: a repository, a validator chain, exporters and an event publisher.

**After.** A new domain class, `RunRanker`, owns the ranking. It has three methods:

- `bestFirst(metric)`: the comparator;
- `best(runs, metric)`: the best run, if any run has the metric;
- `newBestFor(run, experimentRuns)`: the metrics the run is now best for.

`TrackingService` no longer depends on `MetricRuleFactory`. It only coordinates: load the runs,
ask the ranker, then return the result or throw. `TrackerConfig` creates the `RunRanker` bean.
`RunRankerTest` (19 tests) builds runs with fixed timestamps and needs no Spring.

**Benefit.**

- Each class has one job: the facade coordinates the use cases, and the domain decides what
  "best" means.
- The ranking rules (ties, runs without the metric last, new-best checks) live in one place
  instead of three methods.
- That logic is now plain domain code with fast unit tests.
- A change to how runs are ranked no longer touches the facade.

## 2. Move the response content type into the exporters

**Before.** `ReportController` had a map from format name to media type (`csv` → `text/csv`,
`json` → `application/json`, `md` → `text/markdown`), plus a `text/plain` fallback for anything
else. The exporters knew their format name, but the web layer knew their content type. A new
format meant a new exporter class and an edit to the controller's map. Without that edit, the
new format would silently be sent as `text/plain`.

**After.** `ReportExporter` declares an abstract `contentType()`, and each exporter returns its own
media type. `TrackingService.report` now returns a small `ReportResult(contentType, content)`
record. The controller just uses that content type, adding `charset=UTF-8`. The map and the
fallback are gone, and the `Content-Type` headers sent are exactly the same as before.

**Benefit.**

- Everything about a format lives in its exporter class: its name, its content type and how it
  renders.
- A new report format is one new class, with no web change, which is the extensibility the spec's
  non-functional requirements ask for.
- The web layer no longer needs to know which formats exist.

## 3. Give every error the same {code, message} body

**Before.** `ApiExceptionHandler` turned the domain exceptions and an unreadable body into
`{code, message}`. Some errors are detected by Spring before any controller runs:

- an unknown URL (404);
- a wrong HTTP method (405);
- a body that is not JSON (415).

Those fell through to Spring's default reply, which has a different shape:
`{timestamp, status, error, path}`. So did any unexpected exception (500). A client had to
understand two error formats.

**After.** The handler also catches those Spring errors:

| Failure | Status | Code |
| ------- | ------ | ---- |
| Unknown URL (`NoResourceFoundException`, `NoHandlerFoundException`) | 404 | `ENDPOINT_NOT_FOUND` |
| Wrong HTTP method | 405 | `METHOD_NOT_ALLOWED` |
| Body that is not JSON | 415 | `UNSUPPORTED_MEDIA_TYPE` |
| Any other Spring request error, such as 406 | its own status | the status name, such as `NOT_ACCEPTABLE` |
| Anything else | 500 | `INTERNAL_ERROR`, message "Unexpected server error" |

Notes:

- The 405 reply keeps the `Allow` header and the 415 reply keeps the `Accept` header.
- For a 500, the details are logged on the server, never sent to the client.
- The new codes are in the error table in `docs/spec.md`.
- New acceptance tests cover requests 27 to 29.

**Benefit.**

- There is one error contract for the whole API: a client reads `code` and branches on it,
  whatever went wrong.
- The contract is complete and documented in one table.
- Internal details can no longer leak to the client through a 500 reply.

## 4. Fix the messages for a missing query parameter

**Before.** The `metric` parameter of `/best` and the `format` parameter of `/report` are
optional at the HTTP level. That way a missing one is reported with the API's own codes, and only
after the experiment is checked. The missing value arrived as `null`, and the exceptions put it
straight into their message template. Request 18 got "Unknown metric 'null'" and request 20 got
"Unsupported report format 'null'", as if a metric named "null" had been asked for.

**After.** `UnknownMetricException` and `UnsupportedFormatException` treat `null` as "nothing was
given". They say "Parameter 'metric' is required" and "Parameter 'format' is required". Two
things stay exactly the same:

- the status and code: 400 `UNKNOWN_METRIC` and 400 `UNSUPPORTED_FORMAT`;
- the order of checks: an unknown experiment is still reported first, as 404.

A run can never hold a null metric name (`RunBuilder` rejects it), so `null` only reaches these
exceptions from a missing parameter. New acceptance tests cover requests 18 and 20.

Making the parameters required in the controller was not chosen. Spring would then reject the
request before the experiment is checked, and an unknown experiment with no metric would change
from 404 to 400.

**Benefit.**

- The message names the real problem and tells the client what to add.
- Each message is decided where it is built, so every route to these errors gets the right
  wording without extra checks in the controllers or the service.

## 5. Share the keyValues helper through ReportExporter

**Before.** `CsvExporter` and `MarkdownExporter` each had an identical private `keyValues` method.
It writes a map (the params or the metrics) as `key=value` pairs separated by `;`. If one copy
changed and the other did not, the two reports would quietly disagree.

**After.** `keyValues` lives once in `ReportExporter`, as a `protected static` helper that every
exporter inherits. Both copies are gone. Each exporter still escapes the result in its own way:
quotes for CSV and `\|` for Markdown.

**Benefit.**

- There is one definition of the `key=value;key=value` cell format: change it once, and both
  reports follow.
- A new table-style format gets the helper for free.
- It fits the Template Method pattern already used here: the base class holds what all formats
  share (the steps of `export()`, the `rowSeparator()` hook, and now `keyValues`), and each
  subclass keeps only what differs.
