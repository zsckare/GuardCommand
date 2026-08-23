# Attendance Rules

AR-001: A Shift may have zero or one Attendance record.

AR-002: Clock In creates or initializes Attendance.

AR-003: A second Clock In for the same Shift is rejected or idempotently returns the existing result.

AR-004: Clock Out requires Clock In.

AR-005: Clock Out cannot occur before Clock In.

AR-006: A second Clock Out is rejected/idempotently handled without changing historical state.

AR-007: Clock In source is recorded.

AR-008: Clock Out source is recorded.

Allowed sources:

- MOBILE
- SCHEDULING_PANEL

AR-009: Attendance may contain multiple Breaks.

AR-010: Only one Break may remain open at a time.

AR-011: Break start requires active Attendance.

AR-012: Break end requires an open Break.

AR-013: Break end must be after Break start.

AR-014: Break creation and ending are mobile-only in V1.

AR-015: Clock Out is blocked while a Break remains open.

AR-016: Attendance corrections, if enabled, require explicit permission and Audit Log entries.
