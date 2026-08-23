# Permission Catalog

Permissions are system-defined capabilities. Roles are Company-configurable collections of Permissions.

## Employee

- employee.view
- employee.create
- employee.update
- employee.archive
- employee.manage_access
- employee.role.assign
- employee.role.remove
- employee.scope.assign
- employee.scope.remove

## Client

- client.view
- client.create
- client.update
- client.archive

## Site

- site.view
- site.create
- site.update
- site.archive

## Job

- job.view
- job.create
- job.update
- job.archive

## Scheduling / Shift

- schedule.view
- shift.view
- shift.create
- shift.update
- shift.assign
- shift.unassign
- shift.cancel
- shift.assignment_history.view

## Attendance

- attendance.view
- attendance.clock_in
- attendance.clock_out
- attendance.adjust

## Breaks

- break.view
- break.create
- break.end
- break.adjust

Note: V1 UI exposes Break create/end only from mobile even when permission exists.

## Time Off

- timeoff.view
- timeoff.create
- timeoff.update
- timeoff.approve
- timeoff.deny
- timeoff.cancel

## Reports

- report.view
- report.create
- report.update
- report.delete
- report.attachment.upload
- report.attachment.delete

## Notifications

- notification.view
- notification.send

## Roles

- role.view
- role.create
- role.update
- role.delete
- role.permission.manage

## Permissions

- permission.view

## Audit

- audit.view

## Company/System

- company.settings.view
- company.settings.update

## Scope levels

- COMPANY
- CLIENT
- SITE
- JOB

The backend must not authorize actions by role name. It must evaluate effective Permission + Scope.
