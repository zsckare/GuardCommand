# Testing Strategy

## Priorities

Highest-risk areas:

1. Tenant isolation.
2. Authorization (Permission + Scope).
3. Scheduling conflict/state rules.
4. Attendance single-session rules.
5. Break concurrency.
6. Realtime authorization/synchronization.
7. Flyway migration compatibility.

## Backend unit tests

Test domain/application rules without HTTP/database when possible.

Examples:

- Shift time validation.
- Shift state transitions.
- Effective Permission calculation.
- Scope resolution.
- Attendance Clock In/Out rules.

## Repository/integration tests

Run against PostgreSQL.

Validate:

- constraints
- indexes/query behavior where necessary
- tenant-aware queries
- transaction rollback
- optimistic locking

## API tests

Validate:

- authentication requirements
- permissions
- scopes
- validation/error codes
- idempotency
- pagination/filtering

## Realtime tests

Validate:

- authorized connection receives event
- unauthorized scope does not receive event
- events are not published before failed transactions
- reconnect/refetch strategy works

## Migration tests

CI runs all Flyway migrations on a clean database and validates upgrade from the previous schema baseline where practical.

## Web tests

- Unit/component tests for scheduling components.
- Integration tests for query/cache behavior.
- E2E for create/assign/update/realtime workflows.

## Flutter tests

- Unit tests for client/domain logic.
- Widget tests for key screens.
- Integration tests for Clock In/Break/Clock Out/Report workflows.
