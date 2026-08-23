# API Design

Version: 1.0

## Standards

- Base path: `/api/v1`
- HTTPS + JSON
- UUID resource IDs
- ISO-8601 timestamps
- UTC transport timestamps
- OIDC bearer authentication
- Backend tenant/permission/scope enforcement
- OpenAPI contract

## Core resources

```text
/employees
/roles
/permissions
/clients
/sites
/jobs
/shifts
/time-off
/reports
/notifications
```

## Employees

```text
GET    /employees
POST   /employees
GET    /employees/{employeeId}
PATCH  /employees/{employeeId}
DELETE /employees/{employeeId}

GET    /employees/{employeeId}/roles
PUT    /employees/{employeeId}/roles
GET    /employees/{employeeId}/scopes
PUT    /employees/{employeeId}/scopes
```

## Roles / Permissions

```text
GET    /roles
POST   /roles
GET    /roles/{roleId}
PATCH  /roles/{roleId}
DELETE /roles/{roleId}

GET    /roles/{roleId}/permissions
PUT    /roles/{roleId}/permissions

GET    /permissions
```

## Clients / Sites / Jobs

Standard list/create/get/update/archive endpoints.

## Shifts

```text
GET    /shifts
POST   /shifts
GET    /shifts/{shiftId}
PATCH  /shifts/{shiftId}
DELETE /shifts/{shiftId}

POST   /shifts/{shiftId}/assign
POST   /shifts/{shiftId}/unassign
GET    /shifts/{shiftId}/assignments
```

Schedule filters may include:

- from
- to
- clientId
- siteId
- jobId
- employeeId
- status

The backend always intersects client filters with tenant/scope authorization.

## Attendance

```text
GET  /shifts/{shiftId}/attendance
POST /shifts/{shiftId}/clock-in
POST /shifts/{shiftId}/clock-out
```

## Breaks

```text
GET  /attendance/{attendanceId}/breaks
POST /attendance/{attendanceId}/breaks
POST /breaks/{breakId}/end
```

Break mutation endpoints are intended for mobile workflows in V1.

## Time Off

```text
GET  /time-off
POST /time-off
GET  /time-off/{timeOffId}
PATCH /time-off/{timeOffId}
POST /time-off/{timeOffId}/approve
POST /time-off/{timeOffId}/deny
POST /time-off/{timeOffId}/cancel
```

## Reports

```text
GET  /reports
POST /reports
GET  /reports/{reportId}
PATCH /reports/{reportId}
POST /reports/{reportId}/attachments
GET  /reports/{reportId}/attachments
DELETE /reports/{reportId}/attachments/{attachmentId}
```

Report creation is a mobile workflow in V1.

## Notifications

```text
GET  /notifications
POST /notifications/{notificationId}/read
POST /notifications/read-all
```

## Pagination

Typical collection response:

```json
{
  "data": [],
  "pagination": {
    "page": 1,
    "pageSize": 50,
    "total": 0,
    "totalPages": 0
  }
}
```

Calendar Shift queries primarily use bounded date windows rather than unrestricted pagination.

## Optimistic concurrency

Mutable resources may expose `version`. A stale update returns HTTP 409 `VERSION_CONFLICT`.

## Idempotency

Retry-prone commands may accept:

```http
Idempotency-Key: <uuid>
```

Recommended for Clock In/Out, Report creation, and similar mobile commands.

## Transactions

Multi-record commands must be atomic. Realtime events/notifications are triggered after commit.
