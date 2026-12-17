#!/usr/bin/env bash
# Restores a backup made by backup.sh. Usage: DATABASE_URL=... BACKUP_PASSPHRASE=... scripts/restore.sh file.dump.gpg
set -euo pipefail
in="$1"
gpg --batch --yes --pinentry-mode loopback --passphrase "$BACKUP_PASSPHRASE" --decrypt "$in" > /tmp/restore.dump
pg_restore --clean --if-exists --no-owner --no-privileges --dbname "$DATABASE_URL" /tmp/restore.dump
rm -f /tmp/restore.dump
echo "Restore finished"
