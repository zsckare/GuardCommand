# Local Development

## Required software

- JDK 21
- PostgreSQL 16+
- Node.js LTS
- Flutter stable
- Git

Docker is not required.

## Backend

1. Create local PostgreSQL database.
2. Configure environment variables.
3. Run Flyway migrations.
4. Start Ktor.

## Web

1. Install dependencies.
2. Configure local API/WebSocket endpoints.
3. Start Vite development server.

## Mobile

1. Run `flutter pub get`.
2. Configure local API/auth settings.
3. Start emulator/device.
4. Run application.

## Secrets

Local secrets remain outside Git and should use `.env` or IDE/system environment configuration according to project convention.
