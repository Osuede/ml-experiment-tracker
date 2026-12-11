# ML Experiment Tracker (Part 1, monolith)

Spring Boot 3 app (Java 21, Maven), in-memory storage only, no database.
Design docs are the source of truth. Read them before writing any code:

- docs/spec.md: requirements, use cases, acceptance criteria, API, patterns, package layout
- docs/uml/: use case, class, and sequence diagrams (PlantUML)

Rules:

- Follow the class diagram and package layout exactly (web, application, domain, infrastructure).
- Domain code must not depend on Spring or storage.
- Every class gets unit tests. Every acceptance criterion (AC-1 to AC-12) gets one acceptance test.
- Work one package at a time and stop after each so I can review.
- Keep code simple and commented where a pattern is used, naming the pattern.
  Git: push to origin main after each completed package, once tests pass.
  Commit as the configured git user only. No Co-Authored-By or attribution lines.
