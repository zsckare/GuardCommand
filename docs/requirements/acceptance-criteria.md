# Acceptance Criteria

## Tenant isolation

- [ ] A Company user cannot read another Company's Employees, Clients, Sites, Jobs, Shifts, Attendance, Reports, or configuration.
- [ ] A Company user cannot mutate another Company's resources.

## Roles and permissions

- [ ] Authorized administrators can create and update Roles.
- [ ] Permissions can be assigned to Roles.
- [ ] Roles can be assigned to Employees.
- [ ] Scope restrictions are enforced server-side.

## Hierarchy

- [ ] A Client can contain multiple Sites.
- [ ] A Site can contain multiple Jobs.
- [ ] A Job can contain multiple individual Shifts.

## Scheduling

- [ ] A Shift is stored as an individual record.
- [ ] No Shift Template is required.
- [ ] A Shift may be created without an Employee.
- [ ] A Shift may contain one assigned Employee.
- [ ] Assignment history is retained.
- [ ] Unauthorized assignment/update is rejected.
- [ ] Concurrent stale updates return conflict.
- [ ] Realtime events are emitted after successful mutations.

## Attendance

- [ ] A Shift has at most one Attendance record.
- [ ] Clock In works from mobile.
- [ ] Clock In works from Scheduling Panel when authorized.
- [ ] Clock Out works from mobile.
- [ ] Clock Out works from Scheduling Panel when authorized.
- [ ] Duplicate Clock In does not create another Attendance.
- [ ] Duplicate Clock Out does not create another Clock Out.

## Breaks

- [ ] Multiple completed Breaks may exist.
- [ ] Only one Break may be open at once.
- [ ] Breaks are created/ended from mobile only.
- [ ] Clock Out is rejected while a Break is open.

## Time Off

- [ ] Employees can submit Time Off.
- [ ] Authorized users can approve/deny/cancel requests.
- [ ] Existing Shifts are not automatically deleted by Time Off.

## Reports

- [ ] Mobile users can create Reports with permission.
- [ ] Attachments can be uploaded subject to validation.
- [ ] Reports respect tenant/scope restrictions.

## Realtime

- [ ] Connected authorized scheduling clients receive relevant Shift changes.
- [ ] Unauthorized clients do not receive protected events.
- [ ] Reconnecting clients reload current authoritative state.

## Database

- [ ] Schema is reproducible using Flyway migrations.
- [ ] Flyway validation passes in CI.
- [ ] Critical constraints exist in PostgreSQL.
