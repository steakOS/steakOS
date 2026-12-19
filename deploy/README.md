# deploy/

Packaging entrypoints for steakOS.

- `Dockerfile` — API image on Eclipse Temurin 21, running as user `steakos`. After `./gradlew bootJar`, build with `./scripts/docker-tag.sh --build`.
- [`systemd/`](./systemd/) — pointer to packaged **systemd --user** units for API `:6060` + Vite `:9001` (OI-V06); canonical files under `scripts/install/systemd/`

## Relay self-install

Production does not download or compile a local Nostr relay. Set `STEAKOS_RELAY_SELF_INSTALL` to `true` or `1` to allow that. Any other value, including unset, keeps it off. Development and test default to on through `steakos.relay.selfInstall` and still honor the same variable when it is set.
