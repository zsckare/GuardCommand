# Entity Relationship Diagram

```text
COMPANIES
  │
  ├──────────────< EMPLOYEES
  │                   │
  │                   ├────< EMPLOYEE_ROLES >──── ROLES
  │                   │                            │
  │                   │                            └──< ROLE_PERMISSIONS >── PERMISSIONS
  │                   │
  │                   └────< EMPLOYEE_SCOPES
  │
  ├──────────────< CLIENTS
  │                   │
  │                   └────< SITES
  │                            │
  │                            └────< JOBS
  │                                     │
  │                                     └────< SHIFTS >──── EMPLOYEES
  │                                               │
  │                                               ├────< SHIFT_ASSIGNMENTS
  │                                               │
  │                                               ├──── 0..1 ATTENDANCE
  │                                               │           │
  │                                               │           └────< BREAKS
  │                                               │
  │                                               └────< REPORTS
  │                                                           │
  │                                                           └────< ATTACHMENTS
  │
  ├──────────────< TIME_OFF >──── EMPLOYEES
  │
  ├──────────────< NOTIFICATIONS >──── EMPLOYEES
  │
  └──────────────< AUDIT_LOGS
```

## Cardinalities

- Company 1:N Employee
- Company 1:N Role
- Company 1:N Client
- Client 1:N Site
- Site 1:N Job
- Job 1:N Shift
- Employee 1:N currently assigned Shift
- Shift 1:N Assignment History
- Shift 1:0..1 Attendance
- Attendance 1:N Break
- Employee N:M Role
- Role N:M Permission
- Employee 1:N Time Off
- Shift 1:N Report
- Report 1:N Attachment
- Employee 1:N Notification
