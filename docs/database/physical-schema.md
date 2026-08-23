# Physical Database Schema

Version: 1.0

## Conventions

- PostgreSQL.
- UUID primary keys.
- `timestamptz` for actual timestamps.
- `created_at` and `updated_at` on mutable business entities.
- `version bigint` on resources requiring optimistic locking.
- Status values stored as controlled `varchar` values in V1.

## companies

```text
id          uuid PK
name        varchar(200) NOT NULL
slug        varchar(120) NOT NULL UNIQUE
status      varchar(30) NOT NULL
created_at  timestamptz NOT NULL
updated_at  timestamptz NOT NULL
```

## employees

```text
id              uuid PK
company_id      uuid NOT NULL FK companies(id)
employee_number varchar(50) NOT NULL
first_name      varchar(100) NOT NULL
middle_name     varchar(100) NULL
last_name       varchar(100) NOT NULL
email           varchar(320) NULL
phone           varchar(50) NULL
auth_subject    varchar(255) NULL
access_status   varchar(30) NOT NULL
status          varchar(30) NOT NULL
hire_date       date NULL
version         bigint NOT NULL DEFAULT 0
created_at      timestamptz NOT NULL
updated_at      timestamptz NOT NULL
is_deleted      boolean NOT NULL DEFAULT false
deleted_at      timestamptz NULL
```

Unique: `(company_id, employee_number)`.

## roles

```text
id          uuid PK
company_id  uuid NOT NULL FK companies(id)
name        varchar(100) NOT NULL
description text NULL
status      varchar(30) NOT NULL
version     bigint NOT NULL DEFAULT 0
created_at  timestamptz NOT NULL
updated_at  timestamptz NOT NULL
```

Unique: `(company_id, name)`.

## permissions

```text
id          uuid PK
code        varchar(150) NOT NULL UNIQUE
name        varchar(150) NOT NULL
description text NULL
module      varchar(80) NOT NULL
created_at  timestamptz NOT NULL
```

## role_permissions

```text
role_id       uuid NOT NULL FK roles(id)
permission_id uuid NOT NULL FK permissions(id)
PRIMARY KEY (role_id, permission_id)
```

## employee_roles

```text
employee_id uuid NOT NULL FK employees(id)
role_id     uuid NOT NULL FK roles(id)
PRIMARY KEY (employee_id, role_id)
```

## employee_scopes

```text
id          uuid PK
employee_id uuid NOT NULL FK employees(id)
scope_type  varchar(30) NOT NULL
scope_id    uuid NOT NULL
created_at  timestamptz NOT NULL
```

Allowed `scope_type`: COMPANY, CLIENT, SITE, JOB.

Because `scope_id` is polymorphic, the application validates that the referenced resource exists inside the same Company. If stronger relational enforcement becomes necessary, split scopes into typed tables later.

## clients

```text
id          uuid PK
company_id  uuid NOT NULL FK companies(id)
name        varchar(200) NOT NULL
legal_name  varchar(250) NULL
phone       varchar(50) NULL
email       varchar(320) NULL
notes       text NULL
status      varchar(30) NOT NULL
version     bigint NOT NULL DEFAULT 0
created_at  timestamptz NOT NULL
updated_at  timestamptz NOT NULL
is_deleted  boolean NOT NULL DEFAULT false
deleted_at  timestamptz NULL
```

## sites

```text
id            uuid PK
client_id     uuid NOT NULL FK clients(id)
company_id    uuid NOT NULL FK companies(id)
name          varchar(200) NOT NULL
address_line1 varchar(255) NULL
address_line2 varchar(255) NULL
city          varchar(120) NULL
state         varchar(120) NULL
postal_code   varchar(30) NULL
country_code  varchar(2) NULL
timezone      varchar(80) NOT NULL
phone         varchar(50) NULL
notes         text NULL
status        varchar(30) NOT NULL
version       bigint NOT NULL DEFAULT 0
created_at    timestamptz NOT NULL
updated_at    timestamptz NOT NULL
is_deleted    boolean NOT NULL DEFAULT false
deleted_at    timestamptz NULL
```

## jobs

```text
id          uuid PK
site_id     uuid NOT NULL FK sites(id)
client_id   uuid NOT NULL FK clients(id)
company_id  uuid NOT NULL FK companies(id)
name        varchar(200) NOT NULL
description text NULL
status      varchar(30) NOT NULL
version     bigint NOT NULL DEFAULT 0
created_at  timestamptz NOT NULL
updated_at  timestamptz NOT NULL
is_deleted  boolean NOT NULL DEFAULT false
deleted_at  timestamptz NULL
```

## shifts

```text
id          uuid PK
company_id  uuid NOT NULL FK companies(id)
client_id   uuid NOT NULL FK clients(id)
site_id     uuid NOT NULL FK sites(id)
job_id      uuid NOT NULL FK jobs(id)
employee_id uuid NULL FK employees(id)
start_at    timestamptz NOT NULL
end_at      timestamptz NOT NULL
status      varchar(30) NOT NULL
notes       text NULL
version     bigint NOT NULL DEFAULT 0
created_at  timestamptz NOT NULL
updated_at  timestamptz NOT NULL
is_deleted  boolean NOT NULL DEFAULT false
deleted_at  timestamptz NULL
```

Check: `end_at > start_at`.

## shift_assignments

```text
id            uuid PK
shift_id      uuid NOT NULL FK shifts(id)
employee_id   uuid NOT NULL FK employees(id)
assigned_at   timestamptz NOT NULL
assigned_by   uuid NOT NULL FK employees(id)
unassigned_at timestamptz NULL
unassigned_by uuid NULL FK employees(id)
```

This table is historical. `shifts.employee_id` is the current assignment.

## attendance

```text
id               uuid PK
shift_id         uuid NOT NULL UNIQUE FK shifts(id)
employee_id      uuid NOT NULL FK employees(id)
clock_in_at      timestamptz NOT NULL
clock_out_at     timestamptz NULL
clock_in_source  varchar(30) NOT NULL
clock_out_source varchar(30) NULL
version          bigint NOT NULL DEFAULT 0
created_at       timestamptz NOT NULL
updated_at       timestamptz NOT NULL
```

Checks:

- `clock_out_at IS NULL OR clock_out_at >= clock_in_at`.

## breaks

```text
id            uuid PK
attendance_id uuid NOT NULL FK attendance(id)
start_at      timestamptz NOT NULL
end_at        timestamptz NULL
created_at    timestamptz NOT NULL
updated_at    timestamptz NOT NULL
```

Check: `end_at IS NULL OR end_at > start_at`.

A partial unique index enforces one open Break per Attendance.

## time_off

```text
id          uuid PK
company_id  uuid NOT NULL FK companies(id)
employee_id uuid NOT NULL FK employees(id)
type_code   varchar(50) NOT NULL
start_at    timestamptz NOT NULL
end_at      timestamptz NOT NULL
status      varchar(30) NOT NULL
reason      text NULL
created_by  uuid NOT NULL FK employees(id)
reviewed_by uuid NULL FK employees(id)
reviewed_at timestamptz NULL
version     bigint NOT NULL DEFAULT 0
created_at  timestamptz NOT NULL
updated_at  timestamptz NOT NULL
```

Check: `end_at > start_at`.

## reports

```text
id          uuid PK
company_id  uuid NOT NULL FK companies(id)
employee_id uuid NOT NULL FK employees(id)
shift_id    uuid NULL FK shifts(id)
site_id     uuid NULL FK sites(id)
job_id      uuid NULL FK jobs(id)
type        varchar(40) NOT NULL
title       varchar(200) NOT NULL
description text NULL
status      varchar(30) NOT NULL
version     bigint NOT NULL DEFAULT 0
created_at  timestamptz NOT NULL
updated_at  timestamptz NOT NULL
```

## attachments

```text
id          uuid PK
report_id   uuid NOT NULL FK reports(id)
storage_key varchar(500) NOT NULL
file_name   varchar(255) NOT NULL
mime_type   varchar(150) NOT NULL
file_size   bigint NOT NULL
created_at  timestamptz NOT NULL
```

## notifications

```text
id          uuid PK
company_id  uuid NOT NULL FK companies(id)
employee_id uuid NOT NULL FK employees(id)
type        varchar(80) NOT NULL
title       varchar(200) NOT NULL
body        text NOT NULL
data        jsonb NULL
read_at     timestamptz NULL
created_at  timestamptz NOT NULL
```

## audit_logs

```text
id          uuid PK
company_id  uuid NOT NULL FK companies(id)
employee_id uuid NULL FK employees(id)
action      varchar(100) NOT NULL
entity_type varchar(80) NOT NULL
entity_id   uuid NULL
metadata    jsonb NULL
created_at  timestamptz NOT NULL
```

Audit Logs are append-only through normal application operations.
