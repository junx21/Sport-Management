# Runbook: database backup and restore (NFR-R2)

**Goal:** a daily backup that can be restored in under 30 minutes.

## How backups are made
- The workflow `.github/workflows/backup.yml` runs every day at 02:23 UTC.
- It runs `scripts/backup.sh`: `pg_dump --format=custom`, encrypted with AES-256 (GPG) using `BACKUP_PASSPHRASE`.
- The encrypted file is stored as a workflow artifact for 14 days.
- It only runs when the repository variable `BACKUP_ENABLED` is `true`.
- GitHub runs scheduled workflows **only from the default branch** (`main`). Until `backup.yml` is
  merged into `main` (on 17/12/2026 `main` had no `.github/workflows/` folder), the daily backup
  never runs and there is no artifact to download: use the local drill below.

Required secrets: `PROD_DATABASE_URL` (the *external* connection string of the Render database,
`postgresql://user:password@host:5432/sportivo`) and `BACKUP_PASSPHRASE`.

## Restore drill (do it once before the final delivery and write down the time)

`scripts/restore.sh` needs `gpg` and `pg_restore` on your machine. A Mac does not have them by
default, so the steps below use the PostgreSQL 16 tools of the `db` container (same major version
as the server). Run them from the root of the repository with `docker compose up -d` running.

1. Get a backup.
   - **Local drill** (no artifact yet): dump the local database.
     ```bash
     docker compose exec -T db pg_dump -U sportivo -d sportivo --format=custom --no-owner --no-privileges > sportivo.dump
     ```
   - **CI artifact**: download `sportivo-db-<run>` of the last successful run (Actions → Database
     backup), unzip it and decrypt it (needs `gpg` on your machine):
     ```bash
     gpg --batch --pinentry-mode loopback --passphrase "$BACKUP_PASSPHRASE" --decrypt backup.dump.gpg > sportivo.dump
     ```
2. Stop the API, so that nothing is connected to the database:
   ```bash
   docker compose stop backend
   ```
3. Drop the database and create an empty one (`docker compose up -d db` alone is **not** enough:
   the `postgres_data` volume keeps the old data):
   ```bash
   docker compose exec -T db psql -U sportivo -d postgres -v ON_ERROR_STOP=1 -c "DROP DATABASE sportivo" -c "CREATE DATABASE sportivo OWNER sportivo"
   ```
4. Restore it and time it:
   ```bash
   time docker compose exec -T db pg_restore -U sportivo -d sportivo --clean --if-exists --no-owner --no-privileges < sportivo.dump
   ```
5. Start the API (Flyway validates the restored schema) and check that `/actuator/health` is UP,
   that you can log in and that the calendar of a team shows the expected events:
   ```bash
   docker compose start backend
   curl -s http://localhost:8080/actuator/health
   ```
   Then log in at http://localhost:5173 (for example `coach@sportivo.com`) and open the calendar.
6. Delete `sportivo.dump` (it contains personal data) and write the result in the drill log at
   the end of this file.

With `gpg` and `pg_restore` 16 installed on the machine, steps 1 (CI artifact), 3 and 4 can also be
done with `DATABASE_URL=postgresql://sportivo:sportivo@localhost:5432/sportivo scripts/restore.sh backup.dump.gpg`.

## Restoring production
1. Put the API in maintenance (suspend the service in Render).
2. Restore into the production database with `scripts/restore.sh` (it uses `--clean --if-exists`).
3. Resume the service and check `/actuator/health`.

## Drill log

| Date | Backup used | Restore time | Checked by | Result |
|------|-------------|--------------|------------|--------|
| 17/12/2026 12:31 CET | Local `pg_dump` of the docker compose database (demo seed, 23 tables, 56,369 bytes); no CI artifact exists yet | `pg_restore` 0.25 s; API healthy 6.23 s after `docker compose start backend`; 6.78 s in total | Jaime Cañas (run with Claude Code) | OK |

Details of the 17/12/2026 drill (MacBook, Docker Desktop, PostgreSQL 16.16, steps 1–6 above):
- `pg_dump` took 0.20 s. After `DROP DATABASE` / `CREATE DATABASE` the database had 0 tables.
- Same rows before and after: 4 `app_user`, 3 `event`, 1 `availability`, 1 `call_up`,
  8 `notification`, 4 `flyway_schema_history`.
- Flyway accepted the restored schema, `/actuator/health` was `UP`, `POST /api/auth/login` as
  `coach@sportivo.com` returned 200, and the calendar (API and http://localhost:5173) showed the
  same 3 events as before the backup.
- Runbook fixed during the drill: the host had no `pg_dump`, `pg_restore` or `gpg`, so the steps
  now use the tools of the `db` container; added stopping the API before `DROP DATABASE`; and
  `docker compose up -d db` does not give an empty database.
- Not tested: decrypting a CI artifact with `gpg` (the daily workflow has never run, see above).
  The demo database is small, so a real one will take longer, but the 30-minute goal has a wide margin.
