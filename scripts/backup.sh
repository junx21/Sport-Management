#!/usr/bin/env bash
# NFR-R2: encrypted dump of the database. Usage: DATABASE_URL=... BACKUP_PASSPHRASE=... scripts/backup.sh out.dump
set -euo pipefail
out="${1:-sportivo-$(date +%F).dump}"
pg_dump --format=custom --no-owner --no-privileges "$DATABASE_URL" --file "$out"
gpg --batch --yes --pinentry-mode loopback --passphrase "$BACKUP_PASSPHRASE" --symmetric --cipher-algo AES256 "$out"
rm -f "$out"
echo "Backup written to $out.gpg"
