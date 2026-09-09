# ============================================================
# GuardCommand Web - Build stage
# ============================================================
FROM node:24-alpine AS build

WORKDIR /app

# Install exactly the dependencies from package-lock.json.
COPY package.json package-lock.json ./
RUN npm ci

COPY . .

# Vite replaces import.meta.env.VITE_API_BASE_URL at build time.
# In Docker, point it to the public URL serving the web application.
ARG VITE_API_BASE_URL
ENV VITE_API_BASE_URL=${VITE_API_BASE_URL}

RUN npm run build


# ============================================================
# GuardCommand Web - Runtime stage
# ============================================================
FROM nginx:1.29-alpine

COPY nginx.conf /etc/nginx/conf.d/default.conf
COPY --from=build /app/dist/ /usr/share/nginx/html/

EXPOSE 80

CMD ["nginx", "-g", "daemon off;"]
