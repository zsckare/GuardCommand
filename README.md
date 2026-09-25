# GuardCommand

GuardCommand is a scheduling and operations management platform designed for security guard companies.

GuardCommand es una plataforma de gestión de horarios y operaciones diseñada para compañías de guardias de seguridad.

---

## Development Environment / Entorno de Desarrollo

The recommended local development environment uses Docker Compose.

El entorno recomendado para desarrollo local utiliza Docker Compose.

The Docker environment includes:

| Service | Technology | Local Port |
|---|---|---:|
| Database | PostgreSQL 17 | `5432` |
| Backend | Kotlin / Ktor | `8080` |
| Web | React / Vite / Nginx | `5173` |

Architecture:

```text
Browser
   │
   ▼
http://localhost:5173
   │
   ▼
Nginx + React
   │
   │ /api/*
   ▼
Kotlin / Ktor
   │
   ▼
PostgreSQL
```

The mobile applications are not executed inside Docker. They connect to the backend through its exposed port.

Las aplicaciones móviles no se ejecutan dentro de Docker. Se conectan al backend mediante el puerto expuesto.

---

# 1. Requirements / Requisitos

Before starting, install:

Antes de comenzar, instala:

- Git
- Docker Desktop

Docker Compose is included with current versions of Docker Desktop.

Verify the installation:

```bash
docker --version
docker compose version
```

---

# 2. Clone the Repository / Clonar el Repositorio

```bash
git clone <repository-url>
cd GuardCommand
```

---

# 3. Environment Configuration / Configuración del Entorno

GuardCommand uses a `.env` file in the project root.

GuardCommand utiliza un archivo `.env` en la raíz del proyecto.

Create:

```text
GuardCommand/
├── .env
├── docker-compose.yml
├── backend/
├── web/
└── ...
```

Example:

```env
POSTGRES_DB=guardcommand
POSTGRES_USER=postgres
POSTGRES_PASSWORD=CHANGE_ME

JWT_SECRET=CHANGE_ME

EMPLOYEE_PII_ENCRYPTION_KEY=CHANGE_ME

DEV_BOOTSTRAP_ENABLED=true
DEV_ADMIN_TENANT_CODE=GUARD
DEV_ADMIN_EMPLOYEE_NUMBER=PLATFORM-001
DEV_ADMIN_PASSWORD=CHANGE_ME
```

> **Important / Importante**
>
> Never commit `.env` to Git.
>
> Nunca agregues `.env` al repositorio Git.

Make sure `.gitignore` contains:

```gitignore
.env
.env.*
```

If an existing GuardCommand database contains encrypted employee information, use the same `EMPLOYEE_PII_ENCRYPTION_KEY` that was originally used with that database.

Si una base de datos existente contiene información cifrada de empleados, utiliza el mismo `EMPLOYEE_PII_ENCRYPTION_KEY` utilizado originalmente con esa base.

---

# 4. Development Administrator / Administrador de Desarrollo

During local development, GuardCommand can automatically prepare the default development administrator.

Durante desarrollo local, GuardCommand puede preparar automáticamente el administrador predeterminado.

Configuration:

```env
DEV_BOOTSTRAP_ENABLED=true
DEV_ADMIN_TENANT_CODE=GUARD
DEV_ADMIN_EMPLOYEE_NUMBER=PLATFORM-001
DEV_ADMIN_PASSWORD=<development-password>
```

The default administrator created by the database bootstrap is:

```text
Tenant:          GUARD
Employee Number: PLATFORM-001
Email:           admin@guardcommand.local
```

When the backend starts with development bootstrap enabled, it:

1. Finds the default tenant.
2. Finds `PLATFORM-001`.
3. Creates credentials if they do not exist.
4. Does **not** reset an existing password.
5. Marks the administrator email as verified.
6. Ensures that access is `ACTIVE`.

This makes the bootstrap idempotent: restarting Docker does not recreate the administrator or continuously change its password.

Cuando el backend inicia con el bootstrap habilitado:

1. Busca el tenant predeterminado.
2. Busca `PLATFORM-001`.
3. Crea las credenciales si no existen.
4. **No** cambia una contraseña existente.
5. Marca el email del administrador como verificado.
6. Asegura que el acceso esté `ACTIVE`.

Esto permite reiniciar Docker sin recrear el administrador ni cambiar continuamente su contraseña.

---

# 5. Start GuardCommand / Iniciar GuardCommand

From the project root:

Desde la raíz del proyecto:

```bash
docker compose up -d
```

If this is the first execution, or Docker images need to be rebuilt:

Si es la primera ejecución o necesitas reconstruir las imágenes:

```bash
docker compose up -d --build
```

Docker starts:

```text
guardcommand-postgres
guardcommand-backend
guardcommand-web
```

---

# 6. Check Container Status / Revisar Estado

Run:

```bash
docker compose ps
```

Expected services:

```text
guardcommand-postgres
guardcommand-backend
guardcommand-web
```

PostgreSQL should eventually report:

```text
healthy
```

---

# 7. Open GuardCommand / Abrir GuardCommand

### Web

```text
http://localhost:5173
```

### Backend API

```text
http://localhost:8080
```

### Backend Health

```text
http://localhost:8080/health
```

A healthy backend should return a response indicating that the service is `UP`.

---

# 8. Development Login / Login de Desarrollo

With the development bootstrap enabled, use:

```text
Tenant:   GUARD
Email:    admin@guardcommand.local
Password: <DEV_ADMIN_PASSWORD from .env>
```

The web application uses the administrator's **email**, not `PLATFORM-001`, for login.

La aplicación web utiliza el **email** del administrador, no `PLATFORM-001`, para iniciar sesión.

---

# 9. View Logs / Ver Logs

## All services / Todos los servicios

```bash
docker compose logs
```

Follow logs continuously:

```bash
docker compose logs -f
```

## Backend

```bash
docker compose logs backend --tail=150
```

Or:

```bash
docker compose logs -f backend
```

## PostgreSQL

```bash
docker compose logs -f postgres
```

## Web / Nginx

```bash
docker compose logs -f web
```

---

# 10. Stop GuardCommand / Detener GuardCommand

```bash
docker compose down
```

This removes the containers and Docker network but preserves the PostgreSQL volume.

Esto elimina los contenedores y la red de Docker, pero conserva el volumen de PostgreSQL.

Start everything again with:

```bash
docker compose up -d
```

---

# 11. PostgreSQL Persistence / Persistencia de PostgreSQL

PostgreSQL uses the named Docker volume:

```text
guardcommand-postgres-data
```

This allows database information to survive container recreation.

Esto permite que la información de la base de datos sobreviva aunque los contenedores sean eliminados y recreados.

Normal:

```bash
docker compose down
```

Database preserved.

Base de datos conservada.

### ⚠️ Delete database volume

Be very careful with:

```bash
docker compose down -v
```

The `-v` option removes Docker volumes.

This can delete the local GuardCommand PostgreSQL database.

La opción `-v` elimina los volúmenes de Docker y puede borrar la base de datos local de GuardCommand.

---

# 12. Rebuild After Code Changes / Reconstruir Después de Cambios

Docker images contain a copy of the application at build time.

Las imágenes Docker contienen una copia de la aplicación al momento de compilarlas.

After changing backend or frontend code, rebuild:

```bash
docker compose up -d --build
```

To rebuild only the backend:

```bash
docker compose build backend
docker compose up -d backend
```

To rebuild only the web application:

```bash
docker compose build web
docker compose up -d web
```

---

# 13. Backend Compilation / Compilar Backend

The Kotlin backend can be checked before rebuilding Docker:

```bash
cd backend
./gradlew compileKotlin
```

Expected:

```text
BUILD SUCCESSFUL
```

Return to the root:

```bash
cd ..
```

Then rebuild:

```bash
docker compose up -d --build
```

---

# 14. Database Migrations / Migraciones

GuardCommand uses Flyway for PostgreSQL migrations.

When the backend starts:

```text
Ktor starts
    │
    ▼
Database connection
    │
    ▼
Flyway validates migrations
    │
    ▼
Pending migrations execute
    │
    ▼
Development bootstrap
    │
    ▼
Ktor API starts
```

You can verify migration execution in the backend logs:

```bash
docker compose logs backend --tail=150
```

Typical output:

```text
Successfully validated ... migrations
Schema "public" is up to date
Database initialized successfully
Development admin bootstrap completed
Application started
```

---

# 15. Docker Networking / Red de Docker

Docker Compose automatically creates an internal network.

Docker Compose crea automáticamente una red interna.

Containers communicate using their **service names**.

For example, the backend connects to PostgreSQL using:

```text
postgres:5432
```

not:

```text
localhost:5432
```

Inside the backend container:

```text
localhost
```

means **the backend container itself**.

Therefore:

```text
backend container
       │
       │ jdbc:postgresql://postgres:5432/guardcommand
       ▼
postgres container
```

From your Mac, however, PostgreSQL is available through:

```text
localhost:5432
```

because Docker publishes that port.

---

# 16. Nginx and React / Nginx y React

The web container uses Nginx.

Nginx performs two important jobs:

1. Serves the compiled React application.
2. Proxies `/api/*` requests to Ktor.

```text
Browser
   │
   ▼
Nginx
   │
   ├── /           → React
   │
   └── /api/*      → backend:8080
```

WebSocket headers are also forwarded so GuardCommand realtime functionality can communicate with Ktor.

Nginx también envía los headers necesarios para que las conexiones WebSocket/realtime puedan comunicarse correctamente con Ktor.

---

# 17. Local Files / Archivos Locales

The backend uses:

```text
backend/data
```

for local application files.

Docker maps it to:

```text
Mac
./backend/data
       │
       ▼
Docker
/app/data
```

Because this is a bind mount, these files remain available even when the backend container is recreated.

Debido a que es un volumen enlazado al filesystem local, estos archivos permanecen disponibles aunque el contenedor sea recreado.

---

# 18. Mobile Applications / Aplicaciones Móviles

Flutter, iOS, and Android applications are **not** executed inside Docker.

They communicate with the Ktor backend.

When using a physical device, do not use:

```text
localhost:8080
```

because `localhost` would refer to the phone itself.

Instead, use an address that the device can reach, such as the development computer's LAN hostname/IP or the configured development network address.

---

# 19. Useful Docker Commands / Comandos Útiles

Start:

```bash
docker compose up -d
```

Start and rebuild:

```bash
docker compose up -d --build
```

Stop:

```bash
docker compose down
```

Status:

```bash
docker compose ps
```

Backend logs:

```bash
docker compose logs -f backend
```

Web logs:

```bash
docker compose logs -f web
```

PostgreSQL logs:

```bash
docker compose logs -f postgres
```

Restart backend:

```bash
docker compose restart backend
```

Restart everything:

```bash
docker compose restart
```

List Docker volumes:

```bash
docker volume ls
```

---

# 20. Troubleshooting / Solución de Problemas

## Backend does not start

Check:

```bash
docker compose logs backend --tail=200
```

Common causes include:

- PostgreSQL connection problems.
- Missing environment variables.
- Invalid encryption key.
- Flyway migration errors.
- Kotlin application startup errors.

---

## PostgreSQL does not become healthy

Check:

```bash
docker compose logs postgres --tail=200
```

Also verify:

```env
POSTGRES_DB=
POSTGRES_USER=
POSTGRES_PASSWORD=
```

in `.env`.

---

## React loads but API requests fail

Check both:

```bash
docker compose logs web --tail=100
docker compose logs backend --tail=100
```

Nginx should proxy:

```text
/api/*
```

to:

```text
backend:8080
```

---

## Development administrator cannot sign in

Verify:

```env
DEV_BOOTSTRAP_ENABLED=true
```

Then check:

```bash
docker compose logs backend --tail=150
```

Look for:

```text
Development admin bootstrap completed for tenant=GUARD employee=PLATFORM-001
```

The web login uses:

```text
Tenant: GUARD
Email: admin@guardcommand.local
```

and the password configured in:

```env
DEV_ADMIN_PASSWORD=
```

---

# 21. Important Files / Archivos Importantes

```text
GuardCommand/
│
├── .env
│   └── Local secrets and environment configuration
│
├── docker-compose.yml
│   └── Defines PostgreSQL, backend and web containers
│
├── backend/
│   ├── Dockerfile
│   │   └── Builds the Kotlin/Ktor container
│   │
│   └── data/
│       └── Persistent local backend files
│
└── web/
    ├── Dockerfile
    │   └── Builds React and the Nginx container
    │
    └── nginx.conf
        └── React routing + Ktor API/WebSocket proxy
```

---

# Quick Start / Inicio Rápido

For an already configured development machine:

Para una máquina de desarrollo que ya está configurada:

```bash
git pull
docker compose up -d --build
docker compose ps
```

Then open:

```text
http://localhost:5173
```

For troubleshooting:

```bash
docker compose logs backend --tail=150
```

---

## Security Note / Nota de Seguridad

The Docker configuration described here is intended for **local development**.

La configuración Docker descrita aquí está pensada para **desarrollo local**.

Development credentials, local passwords, exposed database ports, and development bootstrap functionality should be reviewed before using this configuration in a production environment.