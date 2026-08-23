# Guard Scheduling System — Specification

Version: 1.0  
Status: Draft Baseline

## 1. Purpose

The Guard Scheduling System is a multi-tenant workforce scheduling and field-operations platform for security companies. It provides a web scheduling/administration panel and a mobile application for guards and field personnel.

V1 focuses on scheduling, attendance, breaks, time off, mobile reporting, notifications, configurable roles/permissions, auditability, and realtime schedule visibility.

## 2. Core hierarchy

```text
Company
├── Employees
├── Clients
│   └── Sites
│       └── Jobs
│           └── Shifts
│               ├── Assigned Employee
│               ├── Attendance
│               │   └── Breaks
│               └── Reports
├── Roles & Permissions
├── Time Off
├── Notifications
└── Audit Logs
```

A Site may contain one or multiple Jobs. A Job may contain multiple Shifts.

## 3. Shift model

A Shift is an individual scheduling record. V1 does not use Shift Templates or recurring schedule templates.

Each Shift:

- Belongs to exactly one Job.
- Inherits Client/Site context through the Job hierarchy.
- May have zero or one assigned Employee.
- Stores the current `employee_id` directly.
- Contains one scheduled start and one scheduled end.
- May have at most one Attendance record.

Assignment history is retained separately for auditability.

## 4. Attendance model

Each Shift may have one Attendance record containing:

- One Clock In.
- Zero or one Clock Out.

Clock In and Clock Out may originate from:

- Mobile application.
- Scheduling Panel, when the acting Employee has permission.

Multiple Clock In/Clock Out sessions for the same Shift are not supported.

## 5. Break model

Attendance may contain multiple Break records.

Breaks are created and ended from the mobile application only. The Scheduling Panel may display Break information but does not normally create/end Breaks.

Only one Break may be active at a time for one Attendance record.

## 6. Employees and system access

Employees and system users are represented by the same Employee entity. There is no separate application `users` table in V1.

An Employee may:

- Have application access.
- Have no application access.
- Hold one or multiple Roles.
- Receive one or multiple Scopes.

Authentication is external; authorization is internal.

## 7. Roles and permissions

Roles & Permissions are a configurable module.

- Permissions are system-defined capabilities.
- Roles are configurable by authorized Company users.
- Roles receive Permissions.
- Employees receive Roles.
- Scope restricts where effective Permissions apply.

Business logic must check Permissions rather than hard-coded role names.

## 8. Scope

Supported V1 scope levels:

- COMPANY
- CLIENT
- SITE
- JOB

Authorization is evaluated server-side using Permission + Scope + tenant context.

## 9. Multi-tenancy

Company is the tenant boundary.

Cross-company access is forbidden. Tenant identity is derived from the authenticated Employee, never trusted from a request payload.

## 10. Clients, Sites, and Jobs

A Company manages Clients. Each Client may contain multiple Sites. Each Site may contain multiple Jobs.

A Site stores an IANA timezone identifier used for scheduling display and time calculations.

## 11. Scheduling Panel

Authorized web users can:

- View schedules.
- Filter schedules by date, Client, Site, Job, Employee, and status.
- Create Shifts.
- Edit Shifts.
- Assign/unassign Employees.
- Cancel Shifts.
- View Attendance state.
- Perform Clock In/Out when permission allows.

## 12. Realtime

The Scheduling Panel receives realtime updates through WebSockets.

Realtime events include scheduling and attendance changes. Realtime delivery is supplementary: PostgreSQL remains the source of truth.

After reconnecting, clients reload authoritative state before continuing to consume events.

## 13. Time Off

Employees may request Time Off. Authorized users may approve, deny, or cancel requests according to permissions.

Initial statuses:

- PENDING
- APPROVED
- DENIED
- CANCELLED

Approved Time Off may create scheduling conflicts, but it does not automatically delete or alter existing Shifts.

## 14. Reports

Operational reports are created from the mobile application.

Initial report types may include:

- INCIDENT
- ACTIVITY
- GENERAL

Reports may contain attachments stored in S3-compatible object storage.

## 15. Notifications

V1 supports persisted in-app notifications and push notification integration.

Email and SMS are future channels.

## 16. Audit

Important state changes are recorded in append-only Audit Logs.

Examples include:

- Shift creation/update/cancellation.
- Assignment/unassignment.
- Clock In/Out.
- Attendance adjustments.
- Role/permission changes.
- Time Off decisions.
- Report creation.

## 17. Rates, Payroll, and Billing

Payroll rates, billing rates, payroll processing, billing processing, and invoicing are explicitly outside the current V1 specification. Their hierarchy will be designed separately.

Scheduling must remain decoupled from rate calculation so these modules can be added later.

## 18. Technical stack

```text
Mobile        Flutter + Dart
Web           React + TypeScript
Backend       Kotlin + Ktor
Database      PostgreSQL
DB Access     Exposed
Migrations    Flyway
API           REST + JSON
Realtime      WebSockets
Auth          OIDC / OAuth 2.0
Storage       S3-compatible object storage
CI/CD         GitHub Actions
Observability OpenTelemetry-compatible instrumentation
```

Docker, Redis, Kafka, RabbitMQ, and microservices are intentionally excluded from V1.

## 19. Architecture style

V1 uses a modular monolith. Business modules have explicit boundaries while sharing one deployable Ktor application and PostgreSQL database.

## 20. V1 completion criteria

V1 is considered operationally complete when an authorized Company can:

1. Manage Employees.
2. Configure Roles and assign Permissions.
3. Assign Employee Scopes.
4. Manage Clients, Sites, and Jobs.
5. Create and manage individual Shifts.
6. Assign Employees to Shifts.
7. See schedule changes in realtime.
8. Clock In/Out from mobile and authorized Scheduling Panel flows.
9. Record multiple mobile Breaks within one Attendance record.
10. Manage Time Off requests.
11. Submit reports from mobile with attachments.
12. Receive notifications.
13. Maintain audit history.
14. Enforce tenant isolation, permissions, and scopes.
