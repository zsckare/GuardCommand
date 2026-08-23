# Authorization Architecture

## Model

```text
Employee
├── Roles
│   └── Permissions
└── Scopes
```

Authorization answers both:

- What can the Employee do? → Permission
- Where can the Employee do it? → Scope

## Evaluation pipeline

1. Validate authentication.
2. Resolve Employee.
3. Resolve Company.
4. Verify Employee access status.
5. Verify required Permission.
6. Load target resource.
7. Verify target belongs to Company.
8. Verify target is within effective Scope.
9. Apply business rules.

## Roles

Roles are configurable Company data. Backend business logic must never rely on names such as `ADMIN` or `SUPERVISOR`.

## Permissions

Permissions are system-defined stable codes documented in `requirements/permission-catalog.md`.

## Scopes

Supported levels:

- COMPANY
- CLIENT
- SITE
- JOB

A Company Scope grants access to descendant resources when the Permission also applies. Client/Site/Job Scopes grant access to their descendants.

## HTTP behavior

- Missing permission → 403 `PERMISSION_DENIED`.
- Missing scope → 403 `SCOPE_DENIED`.
- Wrong tenant → 403 `COMPANY_ACCESS_DENIED` or an intentionally obscured 404 according to endpoint security policy.

## Audit

Role, permission, and scope configuration changes are audited.
