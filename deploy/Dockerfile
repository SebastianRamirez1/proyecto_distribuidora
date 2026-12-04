# syntax=docker/dockerfile:1
# Imagen de producción. Se construye en el propio servidor (ARM64 en Oracle Ampere o x86
# en Google Cloud): docker compose -f deploy/docker-compose.yml build

# ── 1. Frontend: React + Vite con pnpm (mismo lockfile que el CI) ───────────
FROM node:24-alpine AS frontend
WORKDIR /build/frontend
RUN npm install -g pnpm@8.15.9 --ignore-scripts
COPY frontend/package.json frontend/pnpm-lock.yaml frontend/.npmrc ./
RUN pnpm install --frozen-lockfile
COPY frontend/ ./
# vite.config.js escribe en ../src/main/resources/static
RUN pnpm run build

# ── 2. Backend: Spring Boot con Maven, con el frontend dentro del jar ───────
FROM maven:3.10.0-eclipse-temurin-27 AS backend
# Tope de memoria para que compile también en servidores de 1 GB (con swap)
ENV MAVEN_OPTS="-Xmx512m"
WORKDIR /build
COPY pom.xml ./
RUN mvn -B -q dependency:go-offline
COPY src/ ./src/
COPY --from=frontend /build/src/main/resources/static ./src/main/resources/static/
RUN mvn -B -q package -DskipTests \
    && cp target/huevos-*.jar /build/app.jar

# ── 3. Ejecución: solo el JRE, usuario sin privilegios ──────────────────────
FROM eclipse-temurin:21-jre-noble
RUN groupadd --system app && useradd --system --gid app --no-create-home app
WORKDIR /app
COPY --from=backend /build/app.jar app.jar
USER app
EXPOSE 8080
ENV SPRING_PROFILES_ACTIVE=prod
ENTRYPOINT ["java", "-XX:+UseContainerSupport", "-XX:MaxRAMPercentage=75.0", "-jar", "app.jar"]
