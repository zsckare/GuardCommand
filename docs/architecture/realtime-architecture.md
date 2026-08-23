# Realtime Architecture

## Purpose

Keep the Scheduling Panel synchronized with committed scheduling and Attendance changes.

## Transport

WebSocket over TLS (`wss`).

Conceptual endpoint:

```text
/ws/v1
```

## Connection lifecycle

```text
Connect
→ Authenticate
→ Resolve Employee/Company/Scopes
→ Register Connection
→ Receive Authorized Events
```

## Mutation lifecycle

```text
REST Command
→ Application Use Case
→ PostgreSQL Transaction
→ Commit
→ Domain Event
→ EventPublisher
→ WebSocket Gateway
→ Authorized Clients
```

Events are never published before the database transaction succeeds.

## Event envelope

```json
{
  "eventId": "uuid",
  "eventType": "SHIFT_UPDATED",
  "timestamp": "2026-08-22T18:30:00Z",
  "companyId": "uuid",
  "entityType": "SHIFT",
  "entityId": "uuid",
  "data": {}
}
```

## Event types

Scheduling:

- SHIFT_CREATED
- SHIFT_UPDATED
- SHIFT_ASSIGNED
- SHIFT_UNASSIGNED
- SHIFT_CANCELLED
- SHIFT_STATUS_CHANGED

Attendance:

- CLOCK_IN
- CLOCK_OUT
- BREAK_STARTED
- BREAK_ENDED

Other:

- TIMEOFF_CREATED
- TIMEOFF_APPROVED
- TIMEOFF_DENIED
- TIMEOFF_CANCELLED
- REPORT_CREATED
- NOTIFICATION_CREATED

## Authorization

Before delivery, each event must be compatible with the connection's Company, Permission, and Scope.

## Client behavior

Clients treat events as change notifications. They may update a normalized cache from the payload or refetch the affected resource.

## Reconnection

```text
Disconnect
→ Reconnect
→ Reauthenticate
→ Reload current REST state
→ Resume events
```

Missed events do not require replay in V1.

## Duplicate events

Clients must tolerate duplicate event IDs and idempotently update UI/cache.

## V1 implementation

One Ktor instance may use an in-memory EventPublisher/WebSocket registry.

## Future scaling

When multiple backend instances are introduced, replace the internal publisher with Redis Pub/Sub, Kafka, or another distributed bus behind the same `EventPublisher` abstraction.
