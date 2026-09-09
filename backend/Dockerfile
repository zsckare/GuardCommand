# ============================================================
# GuardCommand Backend - Build stage
# ============================================================
FROM eclipse-temurin:21-jdk-jammy AS build

WORKDIR /app

# Copy Gradle wrapper and build metadata first so Docker can cache
# dependency resolution independently from source-code changes.
COPY gradlew gradlew
COPY gradle gradle
COPY build.gradle.kts build.gradle.kts
COPY settings.gradle.kts settings.gradle.kts
COPY gradle.properties gradle.properties

RUN chmod +x gradlew

# Copy application source and resources, including Flyway migrations.
COPY src src

# Ktor's application plugin creates a runnable distribution under
# build/install/guardcommand.
RUN ./gradlew installDist --no-daemon


# ============================================================
# GuardCommand Backend - Runtime stage
# ============================================================
FROM eclipse-temurin:21-jre-jammy

# JasperReports templates in GuardCommand use DejaVu Sans.
# curl is used by the container healthcheck.
RUN apt-get update \
    && apt-get install -y --no-install-recommends \
        curl \
        fontconfig \
        fonts-dejavu-core \
    && rm -rf /var/lib/apt/lists/*

WORKDIR /app

COPY --from=build /app/build/install/guardcommand/ /app/

# GuardCommand currently stores uploaded/generated files under ./data.
# docker-compose mounts a persistent volume at /app/data.
RUN mkdir -p /app/data

EXPOSE 8080

CMD ["./bin/guardcommand"]
