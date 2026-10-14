# =====================================================================
# GuardCommand Flutter Web Demo
# =====================================================================
#
# EN:
# Multi-stage image:
#   1. Build the Flutter Web application.
#   2. Serve the generated application using Nginx.
#
# ES:
# Imagen multi-stage:
#   1. Compila la aplicación Flutter Web.
#   2. Sirve la aplicación generada utilizando Nginx.
# =====================================================================


# ---------------------------------------------------------------------
# Stage 1 - Flutter build
# Etapa 1 - Compilación de Flutter
# ---------------------------------------------------------------------

FROM ghcr.io/cirruslabs/flutter:stable AS build

WORKDIR /app


# EN:
# Copy dependency files first so Docker can cache flutter pub get.
#
# ES:
# Copiamos primero las dependencias para que Docker pueda reutilizar
# el cache de flutter pub get.
COPY pubspec.yaml pubspec.lock ./

RUN flutter pub get


# EN:
# Copy the rest of the Flutter project.
#
# This includes:
#   web/sqlite3.wasm
#   web/drift_worker.dart.js
#
# which are required by Drift Web.
#
# ES:
# Copiamos el resto del proyecto Flutter.
#
# Esto incluye los archivos necesarios para Drift Web.
COPY . .


# EN:
# Flutter is served below /demo/, therefore its base href must match.
#
# API_BASE_URL is intentionally NOT hardcoded here.
# In Docker/production the application uses the browser origin and calls
# /api through the main Nginx reverse proxy.
#
# ES:
# Flutter será servido bajo /demo/, por eso el base href debe coincidir.
#
# No escribimos una IP del API dentro del build. Flutter utilizará el
# mismo origen del navegador y accederá al backend mediante /api.
RUN flutter build web \
    --release \
    --base-href /demo/


# ---------------------------------------------------------------------
# Stage 2 - Nginx
# Etapa 2 - Nginx
# ---------------------------------------------------------------------

FROM nginx:alpine

COPY nginx.conf /etc/nginx/conf.d/default.conf

COPY --from=build /app/build/web /usr/share/nginx/html

EXPOSE 80