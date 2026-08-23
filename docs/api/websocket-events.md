# WebSocket Events

Endpoint:

```text
/ws/v1
```

## Envelope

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

## Scheduling events

### SHIFT_CREATED

```json
{ "shiftId": "uuid" }
```

### SHIFT_UPDATED

```json
{ "shiftId": "uuid", "version": 4 }
```

### SHIFT_ASSIGNED

```json
{ "shiftId": "uuid", "employeeId": "uuid", "version": 5 }
```

### SHIFT_UNASSIGNED

```json
{ "shiftId": "uuid", "previousEmployeeId": "uuid", "version": 6 }
```

### SHIFT_CANCELLED

```json
{ "shiftId": "uuid", "version": 7 }
```

### SHIFT_STATUS_CHANGED

```json
{ "shiftId": "uuid", "status": "IN_PROGRESS", "version": 8 }
```

## Attendance events

### CLOCK_IN

```json
{ "shiftId": "uuid", "attendanceId": "uuid" }
```

### CLOCK_OUT

```json
{ "shiftId": "uuid", "attendanceId": "uuid" }
```

## Break events

### BREAK_STARTED

```json
{ "attendanceId": "uuid", "breakId": "uuid" }
```

### BREAK_ENDED

```json
{ "attendanceId": "uuid", "breakId": "uuid" }
```

## Other events

- TIMEOFF_CREATED
- TIMEOFF_APPROVED
- TIMEOFF_DENIED
- TIMEOFF_CANCELLED
- REPORT_CREATED
- NOTIFICATION_CREATED

## Client requirements

- Authenticate connection.
- Ignore unauthorized/unrecognized event types safely.
- Tolerate duplicate `eventId` values.
- Reload REST state after reconnect.
- Never assume realtime guarantees delivery of every change.
