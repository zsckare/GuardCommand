# Coding Standards

## General

- Prefer clarity over cleverness.
- Keep business rules out of transport/UI layers.
- Use explicit names matching the domain terminology in these documents.
- Avoid hard-coded role names in authorization logic.
- Do not bypass module boundaries for convenience.

## Kotlin/Ktor

- Use coroutines for asynchronous I/O.
- Prefer constructor injection.
- Keep Ktor routes thin.
- Application services/use cases own orchestration.
- Repositories own persistence concerns, not authorization policy.
- Map database models to domain/API representations deliberately.

## PostgreSQL/Exposed

- Flyway owns schema creation/evolution.
- Exposed must not auto-create production schema.
- Use transactions around multi-record commands.
- Explicitly handle optimistic locking.

## React/TypeScript

- Strict TypeScript configuration.
- Functional components.
- Server data lives in server-state/query tooling rather than duplicated ad-hoc global state.
- Realtime events update/refetch the same normalized schedule state used by REST.

## Flutter

- Keep widgets focused on presentation.
- Separate API/repository/state logic.
- Mobile retryable commands should carry idempotency identifiers where required.

## Errors

Use stable API error codes. Do not make client logic depend on human-readable messages.
