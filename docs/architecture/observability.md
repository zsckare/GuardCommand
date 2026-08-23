# Observability

## Structured logging

Log fields should include:

- timestamp
- level
- requestId
- companyId when available
- employeeId when available
- operation/path
- status
- duration

Never log passwords, access tokens, refresh tokens, or unnecessary personal data.

## Health endpoints

```text
GET /health
GET /ready
```

`/health` indicates process health. `/ready` indicates whether required dependencies are ready to serve traffic.

## Metrics

Track at minimum:

- API latency/error rate
- database latency/errors
- active WebSocket connections
- WebSocket authentication failures
- realtime events published
- notification failures
- migration state

## Tracing

Use OpenTelemetry-compatible tracing so requests can be correlated across HTTP, database, storage, and future external services.
