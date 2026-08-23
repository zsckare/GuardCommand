# Release Process

## Environments

Development → Staging → Production

## Release checks

- Build succeeds.
- Tests succeed.
- OpenAPI validation succeeds.
- Flyway validation succeeds.
- Migrations tested on staging.
- High-risk migration backup/roll-forward plan exists.
- Production configuration/secrets verified.

## Deployment

Run migrations as a controlled deployment step, then deploy/start the compatible Ktor artifact and verify readiness.

## Rollback

Application rollback must account for database compatibility. Database schema rollback is normally performed via a new forward migration rather than rewriting migration history.
