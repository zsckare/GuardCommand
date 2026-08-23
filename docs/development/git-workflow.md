# Git Workflow

## Branching

Use short-lived feature/fix branches from the primary integration branch according to team convention.

Examples:

```text
feature/scheduling-create-shift
feature/attendance-clock-in
fix/realtime-reconnect
```

## Pull requests

A PR affecting schema must include its Flyway migration.

A PR affecting public API must update OpenAPI/documentation.

A PR affecting Permissions must update the Permission catalog and seed migration.

Required checks should include build, tests, Flyway migrate/validate, and relevant lint/static analysis.
