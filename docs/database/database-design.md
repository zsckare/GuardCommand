# Database Design

Database: PostgreSQL

## Design principles

- UUID primary keys.
- `timestamptz` for real timestamps.
- Explicit foreign keys.
- Tenant ownership must be queryable efficiently.
- Critical invariants use database constraints where practical.
- Historical/audit records are not physically deleted through normal flows.
- Flyway owns schema evolution.

## Main domains

### Identity and access

- companies
- employees
- roles
- permissions
- role_permissions
- employee_roles
- employee_scopes

### Customer hierarchy

- clients
- sites
- jobs

### Scheduling

- shifts
- shift_assignments

### Attendance

- attendance
- breaks

### Time management

- time_off

### Reporting

- reports
- attachments

### Communication/system

- notifications
- audit_logs

## Ownership hierarchy

```text
companies
├── employees
├── roles
├── clients
│   └── sites
│       └── jobs
│           └── shifts
└── audit_logs
```

## Important constraints

- Employee number unique per Company.
- Role name unique per Company.
- Permission code globally unique.
- Shift end > Shift start.
- One Attendance per Shift.
- Break end > Break start when closed.
- At most one open Break per Attendance.
- Time Off end > start.

## Denormalization policy

The canonical hierarchy remains Job → Site → Client → Company. Frequently queried tenant/context IDs may be duplicated on operational tables (such as Shifts) when doing so materially improves authorization or schedule queries. Any duplicated ownership fields must be validated in the application and migrations to prevent inconsistent ancestry.
