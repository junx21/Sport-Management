# Runbook: database backup and restore (NFR-R2)

**Goal:** a daily backup that can be restored in under 30 minutes.

## How backups are made
- The workflow `.github/workflows/backup.yml` runs every day at 02:23 UTC.
- It runs `scripts/backup.sh`: `pg_dump --format=custom`, encrypted with AES-256 (GPG) using `BACKUP_PASSPHRASE`.
- The encrypted file is stored as a workflow artifact for 14 days.
- It only runs when the repository variable `BACKUP_ENABLED` is `true`.

Required secrets: `PROD_DATABASE_URL` (the *external* connection string of the Render database,
`postgresql://user:password@host:5432/sportivo`) and `BACKUP_PASSPHRASE`.

## Restore drill (do it once before the final delivery and write down the time)
1. Download the artifact `sportivo-db-<run>` of the last successful run (Actions → Database backup).
2. Create an empty PostgreSQL 16 database (locally: `docker compose up -d db`).
3. Run:
   ```bash
   export DATABASE_URL=postgresql://sportivo:sportivo@localhost:5432/sportivo
   export BACKUP_PASSPHRASE=...   # same as the secret
   scripts/restore.sh backup.dump.gpg
   ```
4. Start the API against that database and check that `/actuator/health` is UP and that the
   calendar of a team shows the expected events.
5. Write the result in the table below.

| Date | Backup used | Restore time | Checked by | Result |
|------|-------------|--------------|------------|--------|
|      |             |              |            |        |

## Restoring production
1. Put the API in maintenance (suspend the service in Render).
2. Restore into the production database with `scripts/restore.sh` (it uses `--clean --if-exists`).
3. Resume the service and check `/actuator/health`.
