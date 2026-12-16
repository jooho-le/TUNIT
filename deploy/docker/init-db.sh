#!/bin/sh
set -eu
app_password=$(cat /run/secrets/app/password)
psql -v ON_ERROR_STOP=1 --username "$POSTGRES_USER" --dbname "$POSTGRES_DB" \
  --set=app_password="$app_password" <<'SQL'
CREATE ROLE tunit LOGIN NOSUPERUSER NOCREATEDB NOCREATEROLE NOREPLICATION PASSWORD :'app_password';
ALTER DATABASE tunit OWNER TO tunit;
REVOKE ALL ON DATABASE tunit FROM PUBLIC;
GRANT USAGE, CREATE ON SCHEMA public TO tunit;
REVOKE CREATE ON SCHEMA public FROM PUBLIC;
SQL
