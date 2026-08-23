# Reporting Rules

RR-001: Reports are created from the mobile application in V1.

RR-002: Report creation requires `report.create`.

RR-003: Reports belong to the authenticated Employee and Company context.

RR-004: A Report may reference a Shift and operational hierarchy information.

RR-005: Initial types include INCIDENT, ACTIVITY, and GENERAL.

RR-006: Attachments are stored in object storage; PostgreSQL stores metadata.

RR-007: Attachment upload and deletion require authorization.

RR-008: Reports and attachments cannot expose cross-tenant resources.

RR-009: Report creation/update and attachment changes are auditable.

RR-010: Future review/escalation workflows may be added without changing Report ownership semantics.
