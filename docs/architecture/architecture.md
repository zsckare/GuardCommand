# System Architecture

Version: 1.0

## High-level architecture

```text
Flutter Mobile ───────┐
                      │ REST / WebSocket
React Web ────────────┼──────────────► Ktor Backend
                      │                    │
                      │                    ├── PostgreSQL
                      │                    ├── S3-compatible Storage
                      │                    └── OIDC Provider
                      │
                      └──────────────────── realtime events
```

## Architecture style

V1 is a modular monolith.

Reasons:

- Lower operational complexity.
- Simple transactions.
- Easier realtime implementation.
- Faster initial delivery.
- Clear path to future module extraction.

## Backend stack

- Kotlin
- Ktor
- JDK 21
- Exposed
- PostgreSQL
- Flyway

## Web stack

- React
- TypeScript
- Vite
- A server-state/query library such as TanStack Query is recommended.

## Mobile stack

- Flutter
- Dart
- State management may use Riverpod or equivalent approved project convention.

## API

REST + JSON under `/api/v1`.

OpenAPI documents the public contract.

## Realtime

WebSockets deliver schedule/attendance events.

REST and PostgreSQL remain authoritative.

## Authentication

External OIDC/OAuth 2.0 provider.

The application does not store passwords.

## Authorization

Permission + Scope + Tenant.

## Storage

S3-compatible object storage for Report attachments.

## Deployment

Docker is not required for V1.

Typical deployment:

```text
GitHub Actions
→ Build/Test
→ Flyway Migration
→ Deploy Ktor artifact
```

## Future scaling

```text
Load Balancer
├── Ktor A
├── Ktor B
└── Ktor C
      │
      └── Distributed Event Bus (future)
```
