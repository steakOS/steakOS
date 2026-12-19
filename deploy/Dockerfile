# syntax=docker/dockerfile:1
# SPDX-License-Identifier: Apache-2.0
# Multi-stage production image (linux/amd64 and linux/arm64).
# Version is read from build.gradle during the backend stage.
#   docker build -f deploy/Dockerfile -t steakos:local .
#   ./scripts/docker-tag.sh --build
#   ./scripts/docker-tag.sh --multiarch

FROM node:lts-bookworm AS frontend
WORKDIR /src/frontend
COPY frontend/package.json frontend/package-lock.json ./
RUN npm ci
COPY frontend/ ./
RUN npm run build

FROM eclipse-temurin:21-jdk-jammy AS backend
WORKDIR /src
COPY . .
RUN --mount=type=cache,target=/root/.gradle \
    set -eu \
    && chmod +x ./gradlew \
    && V="$(sed -nE 's/^[[:space:]]*version[[:space:]]*=[[:space:]]*"([^"]+)".*/\1/p' build.gradle | head -1)" \
    && test -n "$V" \
    && printf '%s\n' "$V" > /tmp/steakos.version \
    && ./gradlew bootJar -x test --no-daemon \
    && cp "build/libs/steakOS-${V}.jar" /tmp/app.jar \
    && test -s /tmp/app.jar

FROM eclipse-temurin:21-jre-jammy AS runtime
RUN apt-get update \
    && DEBIAN_FRONTEND=noninteractive apt-get install -y --no-install-recommends \
        curl \
        postgresql-client \
    && rm -rf /var/lib/apt/lists/* \
    && groupadd --gid 1000 steakos \
    && useradd --uid 1000 --gid 1000 --no-create-home --home-dir /app --shell /usr/sbin/nologin steakos \
    && mkdir -p /app/web /app/var/backups/db \
    && chown -R 1000:1000 /app

COPY --from=backend --chown=1000:1000 /tmp/app.jar /app/app.jar
COPY --from=backend --chown=1000:1000 /tmp/steakos.version /etc/steakos-version
COPY --from=frontend --chown=1000:1000 /src/frontend/dist/ /app/web/

# SpaLocations serves STEAKOS_HOME/web. The jar lives in /app, so the home is /app.
ENV STEAKOS_HOME=/app \
    JAVA_OPTS="-Xms256m -Xmx640m -XX:+ExitOnOutOfMemoryError -XX:MaxRAMPercentage=50"

ARG STEAKOS_VERSION
LABEL org.opencontainers.image.title="steakOS" \
      org.opencontainers.image.description="steakOS" \
      org.opencontainers.image.version="${STEAKOS_VERSION}"

WORKDIR /app
USER 1000:1000
EXPOSE 9090

HEALTHCHECK --interval=30s --timeout=5s --start-period=120s --retries=3 \
    CMD curl -fsS http://127.0.0.1:9090/api/health

ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -Dgrails.env=production -jar /app/app.jar"]
