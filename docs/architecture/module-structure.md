# Backend Module Structure

Recommended package/module organization:

```text
authentication/
authorization/
employees/
roles/
clients/
sites/
jobs/
scheduling/
attendance/
timeoff/
reports/
notifications/
audit/
realtime/
storage/
shared/
```

Within a business module, prefer:

```text
domain/
application/
infrastructure/
api/
```

## Rules

- HTTP routes do not own business rules.
- Repositories do not own authorization decisions.
- Modules should not query unrelated module tables directly without an explicit domain/application boundary.
- Cross-module side effects may use application orchestration or domain events.
- Shared utilities should remain small and infrastructure-oriented; avoid a generic dumping-ground `utils` module.
