Read CLAUDE.md, docs/spec.md, and everything in docs/uml/. Then set up the
Maven project (Spring Boot 3, Java 21) and build ONLY the domain package,
following the class diagram exactly: ExperimentRun, RunBuilder, the
MetricRule strategies and MetricRuleFactory, the RunValidator chain, the
RunRepository interface, RunLoggedEvent, ReportExporter, and the exceptions.
Write unit tests for each class. Run the tests. Then stop and summarize what
you built, which pattern each class implements, and anything in the docs you
found unclear or inconsistent.

refactor prompt:
Read CLAUDE.md, docs/spec.md, docs/uml/, requests.http, and responses.md.
requests.http now has 33 requests, and responses.md holds what the app returns
today. That is the BEFORE state. First copy responses.md to
docs/responses-before-refactor.md and commit it, before changing any code.

Now refactor the application, ONE refactor at a time, in this order:

1. Move the "is this a new best?" logic and the best-first ranking
   comparator out of TrackingService into a new domain class (for example
   RunRanker). TrackingService should only coordinate. Add unit tests for the
   new class that do not need Spring.
2. Move the response content type into the exporters: add a contentType()
   method to ReportExporter and implement it in each exporter. Remove the
   format-to-media-type map from ReportController, so a new report format
   needs no web change.
3. Give every error the same {code, message} body. Make ApiExceptionHandler
   also handle the Spring errors that currently return the default body:
   unknown URL (404), wrong HTTP method (405), wrong content type (415), and
   unexpected failures (500). Use clear error codes, and add them to the error
   table in docs/spec.md.
4. Fix the awkward messages for a missing query parameter. Requests 18 and 20
   currently say "Unknown metric 'null'" and "Unsupported report format 'null'".
   Keep the same HTTP statuses and error codes, but make the message say the
   parameter is required.
5. The keyValues helper is copied into CsvExporter and MarkdownExporter. Move
   it into ReportExporter as one shared protected helper.

Rules:

- Behavior must not change except where listed above. All 254 existing tests
  must still pass after each refactor; run mvn test every time.
- Add or update tests for each change, including new acceptance tests for the
  new error bodies from requests 27 to 29 and the new messages from 18 and 20.
- One commit per refactor with a clear message, pushed to origin main after
  its tests pass. Commit as my configured git user only. No Co-Authored-By or
  attribution lines.
- STOP after each refactor and explain in plain language: what the code looked
  like before, what it looks like now, and why it is better. Wait for me to
  say continue.

After all five are done:

- Regenerate responses.md by sending requests 1 to 33 to the running app.
  Requests 1 to 17 and 19 and 21 to 26 and 30 to 33 should be unchanged
  except for ids and timestamps. Tell me about any other difference.
- Update docs/spec.md with the gaps you filled on your own (earlier run wins
  ties, runs without the sortBy metric are listed last, reports list newest
  first and include an experiment column, names are case-sensitive, a missing
  or malformed body gives INVALID_RUN) and the new error codes.
- Update docs/uml/02-class-diagram.puml to match the final code (the new
  ranking class, contentType(), rowSeparator(), the shared helper).
- Write REFACTORING.md with one section per refactor: Before, After, and the
  design or maintainability benefit.
