# Deployment Architecture

## V1

Docker is intentionally not required.

Components:

- React static web application
- Ktor application artifact
- PostgreSQL service
- S3-compatible storage
- OIDC identity provider
- Mobile apps distributed through normal platform channels

## Backend deployment sequence

```text
Checkout
→ Build
→ Automated Tests
→ Flyway Validate/Migrate
→ Deploy Ktor Artifact
→ Readiness Check
```

## Environments

At minimum:

- Development
- Staging
- Production

Each environment has separate database, storage, identity configuration, and secrets.

## Configuration

Use environment variables/secret-management facilities. Secrets are never committed.

## Future

Containerization and multiple Ktor instances may be introduced later without changing domain behavior.
