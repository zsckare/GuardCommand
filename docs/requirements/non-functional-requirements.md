# Non-Functional Requirements

## NFR-001 Security

All protected requests require valid authentication. Authorization and tenant isolation are enforced server-side.

## NFR-002 Tenant Isolation

No Company shall read or modify data belonging to another Company.

## NFR-003 Availability

The system should target reliable daily operational availability and be designed for future horizontal backend scaling.

## NFR-004 API Performance

Typical interactive API operations should target sub-second server response under normal expected load.

## NFR-005 Realtime Latency

Committed scheduling mutations should normally become visible to connected authorized clients within approximately 1–2 seconds.

## NFR-006 Data Integrity

Critical invariants shall be enforced using application validation and PostgreSQL constraints where practical.

## NFR-007 Timezone Correctness

The system shall not depend on server-local time. Actual timestamps use `timestamptz`; Site timezone uses IANA identifiers.

## NFR-008 Maintainability

The backend shall use domain-oriented modules and avoid embedding business logic directly in HTTP routes.

## NFR-009 Migration Safety

Schema changes shall use versioned Flyway SQL migrations. Applied migrations are immutable.

## NFR-010 Auditability

Important operational and access-control changes shall be traceable to an actor, timestamp, and entity.

## NFR-011 Observability

The system shall support structured logs, request IDs, health/readiness checks, metrics, and error tracking.

## NFR-012 File Security

File uploads shall validate size, MIME type, ownership, and access authorization.

## NFR-013 Resilience

Mobile retry behavior shall not produce duplicate Clock In/Out or duplicate command side effects.

## NFR-014 Testing

Authorization, multi-tenancy, Scheduling, Attendance, and realtime workflows shall have automated test coverage.

## NFR-015 Scalability

The initial modular monolith shall permit later adoption of a distributed realtime/event mechanism without changing client protocol.
