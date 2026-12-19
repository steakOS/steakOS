# Database layout

Flyway and the packaged installer use different files. Do not edit a migration that has already been applied. Flyway stores a checksum for each version.

## Flyway (running application)

`grails-app/conf/application.yml` sets:

- `spring.flyway.locations`: `classpath:db/migration`
- `spring.flyway.baseline-version`: `16`
- `spring.flyway.baseline-on-migrate`: `true`

The only folder Flyway reads is `src/main/resources/db/migration/`. New scripts go there as `V17__…sql`, `V18__…sql`, and so on, with no skipped version number. A database that already has tables and no Flyway history is baselined at 16. Flyway then applies only versions greater than 16.

## Historical scripts (V1–V16)

`db/migration/` keeps V1 through V16. Those scripts describe the older steps. They are not on the classpath, and the installer does not run them. Versions at or below the baseline stay here so a later edit cannot change a checksum Flyway already recorded.

## Packaged installs

`scripts/release/pack-dist.sh` copies `db/schema/steakOS-*.sql` and `db/schema/upgrade-*.sql` into the zip. It does not copy `db/migration/`.

The installer applies the newest `steakOS-*.sql` pack once, then runs `upgrade-from-0.2.6.sql` on every start. That upgrade script is idempotent. This path is how an existing installation moves forward. It does not depend on the historical V1–V16 files.
