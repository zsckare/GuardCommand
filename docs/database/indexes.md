# Database Indexes

## Principles

- Index real query patterns.
- Avoid redundant indexes.
- Keep write-heavy Shift/Attendance indexing conservative.
- Validate with `EXPLAIN` / `EXPLAIN ANALYZE`.

## Employees

```sql
CREATE UNIQUE INDEX ux_employees_company_number
ON employees(company_id, employee_number);

CREATE INDEX ix_employees_company_status
ON employees(company_id, status);

CREATE INDEX ix_employees_company_last_name
ON employees(company_id, last_name);

CREATE UNIQUE INDEX ux_employees_auth_subject
ON employees(auth_subject)
WHERE auth_subject IS NOT NULL;
```

## Roles / Permissions

```sql
CREATE UNIQUE INDEX ux_roles_company_name
ON roles(company_id, name);

CREATE UNIQUE INDEX ux_permissions_code
ON permissions(code);

CREATE INDEX ix_role_permissions_permission
ON role_permissions(permission_id, role_id);

CREATE INDEX ix_employee_roles_role
ON employee_roles(role_id, employee_id);

CREATE INDEX ix_employee_scopes_employee
ON employee_scopes(employee_id, scope_type, scope_id);
```

## Clients / Sites / Jobs

```sql
CREATE INDEX ix_clients_company_status
ON clients(company_id, status);

CREATE INDEX ix_sites_client_status
ON sites(client_id, status);

CREATE INDEX ix_sites_company_status
ON sites(company_id, status);

CREATE INDEX ix_jobs_site_status
ON jobs(site_id, status);

CREATE INDEX ix_jobs_company_status
ON jobs(company_id, status);
```

## Shifts

```sql
CREATE INDEX ix_shifts_company_start
ON shifts(company_id, start_at)
WHERE is_deleted = false;

CREATE INDEX ix_shifts_site_start
ON shifts(site_id, start_at)
WHERE is_deleted = false;

CREATE INDEX ix_shifts_job_start
ON shifts(job_id, start_at)
WHERE is_deleted = false;

CREATE INDEX ix_shifts_employee_start
ON shifts(employee_id, start_at)
WHERE employee_id IS NOT NULL AND is_deleted = false;
```

The primary scheduling query is Company + bounded date range. Site/Job/Employee indexes support common optional filters.

## Assignment history

```sql
CREATE INDEX ix_shift_assignments_shift
ON shift_assignments(shift_id, assigned_at);

CREATE INDEX ix_shift_assignments_employee
ON shift_assignments(employee_id, assigned_at);
```

## Attendance

```sql
CREATE UNIQUE INDEX ux_attendance_shift
ON attendance(shift_id);

CREATE INDEX ix_attendance_employee_clock_in
ON attendance(employee_id, clock_in_at);

CREATE INDEX ix_attendance_open_employee
ON attendance(employee_id)
WHERE clock_out_at IS NULL;
```

## Breaks

```sql
CREATE INDEX ix_breaks_attendance_start
ON breaks(attendance_id, start_at);

CREATE UNIQUE INDEX ux_breaks_one_open
ON breaks(attendance_id)
WHERE end_at IS NULL;
```

## Time Off

```sql
CREATE INDEX ix_timeoff_employee_start
ON time_off(employee_id, start_at);

CREATE INDEX ix_timeoff_company_status_start
ON time_off(company_id, status, start_at);
```

## Reports / Attachments

```sql
CREATE INDEX ix_reports_company_created
ON reports(company_id, created_at DESC);

CREATE INDEX ix_reports_employee_created
ON reports(employee_id, created_at DESC);

CREATE INDEX ix_reports_site_created
ON reports(site_id, created_at DESC)
WHERE site_id IS NOT NULL;

CREATE INDEX ix_attachments_report
ON attachments(report_id);
```

## Notifications

```sql
CREATE INDEX ix_notifications_employee_created
ON notifications(employee_id, created_at DESC);

CREATE INDEX ix_notifications_unread
ON notifications(employee_id, created_at DESC)
WHERE read_at IS NULL;
```

## Audit

```sql
CREATE INDEX ix_audit_company_created
ON audit_logs(company_id, created_at DESC);

CREATE INDEX ix_audit_employee_created
ON audit_logs(employee_id, created_at DESC)
WHERE employee_id IS NOT NULL;

CREATE INDEX ix_audit_entity
ON audit_logs(entity_type, entity_id, created_at DESC);
```

## Future optimization

Do not introduce partitioning, PostGIS, trigram search, or specialized analytics indexes until measured query/data volume demonstrates a need.
