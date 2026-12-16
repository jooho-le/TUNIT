#!/bin/sh
set -eu
if [ ! -s "${DB_PASSWORD_FILE:?DB_PASSWORD_FILE is required}" ]; then
  echo 'Database secret file is missing; existing credentials are never reset.' >&2
  exit 1
fi
DB_PASSWORD=$(cat "$DB_PASSWORD_FILE")
export DB_PASSWORD
case "${1:-serve}" in
  serve) exec java -jar /app/tunit.jar ;;
  seed)
    java -jar /app/tunit.jar --catalog-import --manifest /app/catalog/import-manifest.example.json --apply
    java -jar /app/tunit.jar --catalog-import --manual-manifest /app/catalog/manual-seed-reviewed.json --apply
    java -jar /app/tunit.jar --catalog-import --manual-manifest /app/catalog/artist-photos-reviewed.json --apply
    ;;
  *) exec "$@" ;;
esac
