# Functional Requirements

## FR-001 Company/Tenant

The system shall support multiple Companies as isolated tenants.

## FR-002 Employee Management

Authorized users shall be able to create, view, update, archive, search, enable access for, and disable access for Employees.

## FR-003 Role Management

Authorized users shall be able to create, view, update, and disable configurable Roles.

## FR-004 Permission Assignment

Authorized users shall be able to assign system-defined Permissions to Roles.

## FR-005 Employee Roles

Authorized users shall be able to assign one or more Roles to an Employee.

## FR-006 Scope Management

Authorized users shall be able to assign Scopes at Company, Client, Site, or Job level to Employees.

## FR-007 Client Management

Authorized users shall be able to create, view, update, archive, filter, and search Clients.

## FR-008 Site Management

Authorized users shall be able to create, view, update, archive, filter, and search Sites. Each Site shall belong to one Client and store a timezone.

## FR-009 Job Management

Authorized users shall be able to create, view, update, archive, filter, and search Jobs. Each Job shall belong to one Site.

## FR-010 Shift Creation

Authorized users shall be able to create an individual Shift under a Job with start/end timestamps and optional assigned Employee.

## FR-011 Shift Update

Authorized users shall be able to modify Shift scheduling data subject to state, scope, and concurrency rules.

## FR-012 Shift Assignment

Authorized users shall be able to assign or unassign one Employee from a Shift.

## FR-013 Assignment History

The system shall retain Shift assignment history including actor and timestamps.

## FR-014 Schedule Query

The Scheduling Panel shall allow filtering by date range, Client, Site, Job, Employee, and Shift status.

## FR-015 Schedule Realtime

Successful scheduling changes shall be delivered to authorized connected Scheduling Panel clients without manual refresh.

## FR-016 Clock In

Clock In shall be supported from mobile and from the Scheduling Panel for authorized users.

## FR-017 Clock Out

Clock Out shall be supported from mobile and from the Scheduling Panel for authorized users.

## FR-018 Single Attendance

Each Shift shall have at most one Attendance record.

## FR-019 Break Management

The mobile app shall allow an Employee to start and end multiple Breaks inside an active Attendance record.

## FR-020 Break Restrictions

The system shall prevent multiple simultaneous active Breaks for one Attendance record.

## FR-021 Time Off Request

Employees shall be able to create and view Time Off requests.

## FR-022 Time Off Review

Authorized users shall be able to approve, deny, or cancel Time Off requests.

## FR-023 Time Off Conflict Detection

The system shall identify existing Shifts that overlap approved/requested Time Off as applicable. The system shall not automatically delete existing Shifts.

## FR-024 Report Creation

Authorized mobile users shall be able to create operational Reports.

## FR-025 Report Attachments

Reports shall support attachment metadata and S3-compatible object storage.

## FR-026 Notification Inbox

Employees shall be able to view persisted notifications and mark them read.

## FR-027 Push Notifications

The mobile architecture shall support push notification integration.

## FR-028 Audit Logging

Important business mutations shall produce audit records.

## FR-029 API

The backend shall expose versioned REST APIs for all V1 modules.

## FR-030 WebSocket

The backend shall expose an authenticated WebSocket endpoint for realtime events.

## FR-031 Pagination

Potentially large list endpoints shall support server-side pagination.

## FR-032 Optimistic Concurrency

Mutable scheduling resources shall support version-based conflict detection.

## FR-033 Idempotency

Retry-prone commands such as mobile Clock In/Out and Report creation shall support deterministic duplicate protection where appropriate.
