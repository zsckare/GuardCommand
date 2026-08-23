# Business Rules

BR-001: Company is the tenant boundary.

BR-002: Client belongs to one Company.

BR-003: Site belongs to one Client.

BR-004: Site may contain one or multiple Jobs.

BR-005: Job belongs to one Site.

BR-006: Job may contain multiple Shifts.

BR-007: Every Shift is an individual record.

BR-008: V1 has no Shift Templates.

BR-009: A Shift directly stores its current assigned Employee.

BR-010: A Shift may have zero or one assigned Employee.

BR-011: Assignment history is retained independently from current assignment.

BR-012: Shift end must occur after Shift start.

BR-013: Inactive/archived Employees cannot receive new Shift assignments.

BR-014: A Shift has at most one Attendance record.

BR-015: Attendance has one Clock In and zero or one Clock Out.

BR-016: Multiple Clock In/Out pairs are not supported for one Shift.

BR-017: Attendance may have multiple Breaks.

BR-018: Only one Break may be active at a time.

BR-019: Break operations are mobile-only in V1.

BR-020: Clock Out is not permitted while a Break is open.

BR-021: Clock In/Out may originate from mobile or an authorized Scheduling Panel flow.

BR-022: Employees and application users share the same Employee entity.

BR-023: Authentication is external; authorization is application-owned.

BR-024: Roles are configurable by authorized users.

BR-025: Permissions are system-defined.

BR-026: Authorization evaluates Permission + Scope + tenant ownership.

BR-027: Cross-tenant access is forbidden.

BR-028: Time Off does not automatically delete or modify existing Shifts.

BR-029: Reports are created from mobile in V1.

BR-030: Important mutations create Audit Logs.

BR-031: Audit Logs are append-only through normal application operations.

BR-032: WebSocket events are published only after the related database transaction succeeds.

BR-033: Realtime events are not the source of truth.

BR-034: Payroll, Billing, Rates, and Invoicing are outside V1.
