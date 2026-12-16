#!/bin/sh
# Export image files only; never includes volumes, accounts or credentials.
set -eu
TUNIT_ROOT=$(CDPATH= cd -- "$(dirname -- "$0")/../.." && pwd)
cd "$TUNIT_ROOT"
TUNIT_OUTPUT=${1:-.preview/docker-submission}
if [ -e "$TUNIT_OUTPUT" ]; then
    printf '%s\n' 'Output already exists. Choose a new path to preserve the previous bundle.' >&2
    exit 1
fi
mkdir -p "$TUNIT_OUTPUT/tunit-docker-linux-amd64/deploy/docker"
TUNIT_BUNDLE=$(CDPATH= cd -- "$TUNIT_OUTPUT/tunit-docker-linux-amd64" && pwd)
export TUNIT_IMAGE_TAG=linux-amd64
docker compose -f compose.yaml -f compose.amd64.yaml build
docker pull --platform linux/amd64 postgres:16-alpine
docker image save --platform linux/amd64 -o "$TUNIT_BUNDLE/images.tar" \
    tunit-backend:linux-amd64 tunit-web:linux-amd64 tunit-tools:linux-amd64 postgres:16-alpine
gzip "$TUNIT_BUNDLE/images.tar"
cp compose.yaml compose.amd64.yaml "$TUNIT_BUNDLE/"
cp deploy/docker/init-db.sh "$TUNIT_BUNDLE/deploy/docker/"
cp deploy/docker/BUNDLE-README.md "$TUNIT_BUNDLE/README.md"
cp deploy/docker/bundle-start.sh "$TUNIT_BUNDLE/start.sh"
chmod 755 "$TUNIT_BUNDLE/start.sh"
printf '%s\n' 'linux/amd64 image archive; app source corresponds to the accompanying submission.' > "$TUNIT_BUNDLE/BUILD.txt"
if command -v shasum >/dev/null 2>&1; then
    (cd "$TUNIT_BUNDLE" && shasum -a 256 images.tar.gz > SHA256SUMS)
else
    (cd "$TUNIT_BUNDLE" && sha256sum images.tar.gz > SHA256SUMS)
fi
tar -cf "$TUNIT_OUTPUT/tunit-docker-linux-amd64.tar" -C "$TUNIT_OUTPUT" tunit-docker-linux-amd64
printf 'Bundle: %s/tunit-docker-linux-amd64.tar\n' "$TUNIT_OUTPUT"
