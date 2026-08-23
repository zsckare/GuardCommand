# Migration Strategy

Tool: Flyway  
Database: PostgreSQL

## Rules

1. Every schema change is a migration.
2. Applied migrations are immutable.
3. Migration versions are never reused.
4. Production migrations are forward-only.
5. Breaking/destructive changes use expand/contract.
6. Migrations are tested on clean and existing databases.
7. `flyway validate` runs in CI.
8. Flyway history is never manually modified.
9. Docker is not required for V1.

## Directory

```text
backend/src/main/resources/db/migration/
```

## Naming

```text
V{version}__{description}.sql
```

Example:

```text
V11__create_shifts.sql
```

## Suggested initial order

```text
V1__create_companies.sql
V2__create_employees.sql
V3__create_roles.sql
V4__create_permissions.sql
V5__create_role_permissions.sql
V6__create_employee_roles.sql
V7__create_employee_scopes.sql
V8__create_clients.sql
V9__create_sites.sql
V10__create_jobs.sql
V11__create_shifts.sql
V12__create_shift_assignments.sql
V13__create_attendance.sql
V14__create_breaks.sql
V15__create_time_off.sql
V16__create_reports.sql
V17__create_attachments.sql
V18__create_notifications.sql
V19__create_audit_logs.sql
V20__create_initial_indexes.sql
V21__seed_permission_catalog.sql
```

## CI sequence

```text
Build
→ Unit Tests
→ Create Test Database
→ Flyway Migrate
→ Flyway Validate
→ Integration Tests
```

## Production

High-risk migrations require backup, staging verification, expected execution-time review, and an explicit roll-forward plan.

## Expand/contract

For breaking changes:

1. Add new compatible structure.
2. Deploy code capable of using both old/new structure if necessary.
3. Migrate data.
4. Stop using old structure.
5. Remove old structure in a later migration.

## Seed data

Only system-owned reference data belongs in migrations. The Permission catalog may be seeded through Flyway. Real Employees, Clients, Sites, Shifts, Attendance, and Reports must not be seeded in production migrations.
