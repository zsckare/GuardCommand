# =====================================================================
# GuardCommand Backend
# Kotlin + Ktor + Java 21
# =====================================================================
#
# EN:
# This Dockerfile creates the image used to run the GuardCommand API.
#
# It uses a "multi-stage build":
#
#   Stage 1 -> Compile the Kotlin application using the JDK.
#   Stage 2 -> Run the compiled application using the smaller JRE.
#
# This keeps the final Docker image smaller because Gradle and the
# complete JDK are not needed when the application is running.
#
# ES:
# Este Dockerfile crea la imagen utilizada para ejecutar la API de
# GuardCommand.
#
# Utiliza un "multi-stage build":
#
#   Etapa 1 -> Compila Kotlin utilizando el JDK.
#   Etapa 2 -> Ejecuta la aplicación compilada utilizando solamente JRE.
#
# Esto reduce el tamaño de la imagen final porque Gradle y el JDK
# completo no son necesarios para ejecutar la aplicación.
# =====================================================================


# ---------------------------------------------------------------------
# Stage 1: Build
# Etapa 1: Compilación
# ---------------------------------------------------------------------

# EN:
# Java 21 JDK contains the Java compiler and tools required by Gradle.
#
# ES:
# Java 21 JDK contiene el compilador y las herramientas que Gradle
# necesita para compilar nuestro backend.
FROM eclipse-temurin:21-jdk AS builder


# EN:
# Sets /app as the current working directory inside the container.
#
# Commands such as COPY and RUN will work relative to this directory.
#
# ES:
# Establece /app como el directorio de trabajo dentro del contenedor.
#
# Comandos como COPY y RUN trabajarán a partir de este directorio.
WORKDIR /app


# ---------------------------------------------------------------------
# Gradle configuration
# Configuración de Gradle
# ---------------------------------------------------------------------

# EN:
# Copy Gradle configuration before copying the source code.
#
# Docker builds images in layers. If these files do not change,
# Docker may reuse the cached dependency/build layers.
#
# This can make future builds considerably faster.
#
# ES:
# Copiamos la configuración de Gradle antes del código fuente.
#
# Docker construye imágenes utilizando capas. Si estos archivos no
# cambian, Docker puede reutilizar capas previamente generadas.
#
# Esto puede hacer que las siguientes compilaciones sean más rápidas.
COPY gradlew .
COPY gradle ./gradle
COPY build.gradle.kts .
COPY settings.gradle.kts .
COPY gradle.properties .


# EN:
# Makes the Gradle wrapper executable inside Linux.
#
# ES:
# Da permiso de ejecución al Gradle Wrapper dentro de Linux.
RUN chmod +x gradlew


# ---------------------------------------------------------------------
# Application source code
# Código fuente de la aplicación
# ---------------------------------------------------------------------

# EN:
# Copy the Kotlin source code and application resources.
#
# ES:
# Copia el código Kotlin y los recursos de la aplicación.
COPY src ./src


# EN:
# Compile GuardCommand and generate an executable distribution.
#
# installDist creates something similar to:
#
#   build/install/<project-name>/
#       bin/
#       lib/
#
# --no-daemon:
#   Avoid keeping a Gradle daemon alive during the Docker build.
#
# --max-workers=2:
#   Limits parallel Gradle workers to reduce memory consumption.
#
# ES:
# Compila GuardCommand y genera una distribución ejecutable.
#
# installDist genera algo similar a:
#
#   build/install/<nombre-proyecto>/
#       bin/
#       lib/
#
# --no-daemon:
#   Evita mantener un proceso Gradle adicional durante el build.
#
# --max-workers=2:
#   Limita los procesos paralelos para reducir el consumo de memoria.
RUN ./gradlew installDist \
    --no-daemon \
    --max-workers=2


# EN:
# Gradle puts the generated distribution inside build/install using
# the project name as the directory name.
#
# We copy its contents to /app/dist so the next Docker stage does not
# need to know the actual Gradle project name.
#
# ES:
# Gradle coloca la distribución dentro de build/install utilizando
# el nombre del proyecto como nombre de carpeta.
#
# Copiamos su contenido a /app/dist para que la siguiente etapa no
# necesite conocer el nombre exacto del proyecto Gradle.
RUN mkdir -p /app/dist \
    && cp -R /app/build/install/*/. /app/dist/


# ---------------------------------------------------------------------
# Stage 2: Runtime
# Etapa 2: Ejecución
# ---------------------------------------------------------------------

# EN:
# Start a NEW Docker image containing only Java Runtime Environment.
#
# The build tools from the previous stage are NOT included here.
#
# ES:
# Aquí comienza una NUEVA imagen Docker que contiene solamente el
# entorno necesario para ejecutar Java.
#
# Las herramientas utilizadas para compilar no se incluyen.
FROM eclipse-temurin:21-jre


# EN: Application directory inside the final container.
# ES: Directorio de la aplicación dentro del contenedor final.
WORKDIR /app


# EN:
# Copy ONLY the compiled application from the builder stage.
#
# ES:
# Copia SOLAMENTE la aplicación compilada desde la etapa anterior.
COPY --from=builder /app/dist/ ./


# EN:
# GuardCommand stores local files under /app/data.
#
# docker-compose.yml maps backend/data on the Mac to this directory,
# allowing those files to survive container recreation.
#
# ES:
# GuardCommand utiliza /app/data para almacenamiento local.
#
# docker-compose.yml conecta backend/data de nuestra Mac con este
# directorio para conservar los archivos aunque recreemos el contenedor.
RUN mkdir -p /app/data


# EN:
# Documents that the application listens on port 8080.
#
# EXPOSE does NOT publish the port to the Mac by itself.
# That happens through "ports" in docker-compose.yml.
#
# ES:
# Documenta que la aplicación utiliza el puerto 8080.
#
# EXPOSE por sí mismo NO publica el puerto en nuestra Mac.
# Eso lo hace "ports" dentro de docker-compose.yml.
EXPOSE 8080


# EN:
# Starts the executable script generated by Gradle.
#
# "exec" replaces the shell process with the Java application so
# Docker can correctly send shutdown signals to Ktor.
#
# ES:
# Ejecuta el script generado por Gradle.
#
# "exec" reemplaza el proceso shell con la aplicación Java, permitiendo
# que Docker envíe correctamente señales de apagado a Ktor.
CMD ["sh", "-c", "exec ./bin/$(ls ./bin | head -n 1)"]