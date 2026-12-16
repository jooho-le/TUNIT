#!/bin/sh
# The distribution contains prebuilt images, not credentials or a PostgreSQL data directory.
set -eu
TUNIT_BUNDLE_ROOT=$(CDPATH= cd -- "$(dirname -- "$0")" && pwd)
cd "$TUNIT_BUNDLE_ROOT"
export TUNIT_IMAGE_TAG=linux-amd64
export TUNIT_HTTP_PORT=${TUNIT_HTTP_PORT:-18080}
if command -v shasum >/dev/null 2>&1; then
    shasum -a 256 -c SHA256SUMS
else
    sha256sum -c SHA256SUMS
fi
docker image load -i images.tar.gz
docker compose -f compose.yaml -f compose.amd64.yaml up --no-build --pull never -d --wait --wait-timeout 300
printf 'TUNIT: http://localhost:%s\n' "$TUNIT_HTTP_PORT"
