# Scheduling Rules

## Shift ownership

SR-001: Every Shift belongs to exactly one Job.

SR-002: A Shift derives Site, Client, and Company context through its Job hierarchy; denormalized ownership columns may also be stored for query/tenant efficiency if consistently validated.

## Shift time

SR-003: `end_at` must be later than `start_at`.

SR-004: Overnight Shifts are valid as long as `end_at > start_at`.

## Assignment

SR-005: A Shift may be OPEN with no assigned Employee.

SR-006: A Shift may have at most one current assigned Employee.

SR-007: Assignment requires `shift.assign` and valid Scope.

SR-008: The assigned Employee must belong to the same Company.

SR-009: Inactive/archived Employees cannot receive new assignments.

SR-010: Assignment/unassignment creates history and audit records.

## Conflicts

SR-011: The system should reject overlapping active Shift assignments for the same Employee.

SR-012: Conflict detection applies across all Jobs and Sites in the Company.

## State

Recommended lifecycle:

```text
OPEN → ASSIGNED → IN_PROGRESS → COMPLETED
  \        \             \
   └──────────────→ CANCELLED
```

SR-013: Cancelled Shifts do not represent active coverage.

SR-014: Clock In may transition a Shift to IN_PROGRESS.

SR-015: Clock Out may transition a Shift to COMPLETED according to application workflow.

## Concurrency

SR-016: Concurrent Shift updates shall use optimistic version checking.

SR-017: A stale update returns a conflict rather than silently overwriting changes.

## Realtime

SR-018: Successful scheduling mutations publish realtime events after commit.

SR-019: Clients must tolerate duplicate/missed events and synchronize from REST after reconnect.
