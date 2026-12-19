# deploy/

Production image and pointers for running steakOS.

## Image

`Dockerfile` is a multi-stage build:

1. **frontend** — Node LTS, `npm ci` and `npm run build` in `frontend/`.
2. **backend** — Temurin 21 JDK, `./gradlew bootJar -x test`. The version string is read from `build.gradle`. Gradle’s dependency cache is a BuildKit mount.
3. **runtime** — Temurin 21 JRE, `curl`, and `postgresql-client` (`pg_dump` for backups). The jar is `/app/app.jar`. The Vite build is `/app/web`, which `SpaController` serves when `STEAKOS_HOME=/app`. The process runs as uid/gid **1000**.

Platforms: `linux/amd64` and `linux/arm64` (Umbrel and Raspberry Pi).

No ERiC library is installed or copied into the image.

### Build

From the repository root:

```bash
# This machine’s architecture, tagged steakos:<product stamp>
./scripts/docker-tag.sh --build

# Both architectures. The result stays in buildx unless you push it to a registry.
./scripts/docker-tag.sh --multiarch

# Same Dockerfile, fixed local tag
docker build -f deploy/Dockerfile -t steakos:local .
```

`docker-tag.sh` with no arguments only prints the tag. It refuses to run when `build.gradle` has no `version`.

### Run

The container listens on **9090**. Point it at PostgreSQL. These four values have no safe production default and must be set:

| Variable | Role |
|---|---|
| `STEAKOS_DB_PASSWORD` | Database password |
| `STEAKOS_FIELD_ENCRYPTION_PASSWORD` | Encrypts sensitive fields |
| `STEAKOS_FIELD_ENCRYPTION_SALT` | Salt for that encryption |
| `STEAKOS_REMEMBER_ME_KEY` | Remember-me cookie key |

The database user defaults to `steakos` (`STEAKOS_DB_USER`). The JDBC host defaults to `localhost`; set `STEAKOS_DB_HOST` when Postgres is another machine. Production uses database `steakos_prod`.

```bash
docker run --rm -p 9090:9090 \
  -e STEAKOS_DB_HOST=db.example \
  -e STEAKOS_DB_PASSWORD=... \
  -e STEAKOS_FIELD_ENCRYPTION_PASSWORD=... \
  -e STEAKOS_FIELD_ENCRYPTION_SALT=... \
  -e STEAKOS_REMEMBER_ME_KEY=... \
  steakos:local
```

Override the JVM with `JAVA_OPTS`. The image default is:

`-Xms256m -Xmx640m -XX:+ExitOnOutOfMemoryError -XX:MaxRAMPercentage=50`

Liveness: `GET /api/health` on port 9090 (also the image `HEALTHCHECK`).

## Relay self-install

Production does not download or compile a local Nostr relay. Set `STEAKOS_RELAY_SELF_INSTALL` to `true` or `1` to allow that. Any other value, including unset, keeps it off. Development and test default to on through `steakos.relay.selfInstall` and still honor the same variable when it is set.

## systemd

[`systemd/`](./systemd/) points at the packaged **systemd --user** units for a source tree (API `:6060` and Vite `:9001`). Those units are not the production image. Canonical files: `scripts/install/systemd/`.
