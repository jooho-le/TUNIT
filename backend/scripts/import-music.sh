#!/usr/bin/env bash
# Short-lived administrator tool; no server, scheduler, or automatic .env loading.
set -euo pipefail
TUNIT_IMPORT_BACKEND="$(cd "$(dirname "$0")/.." && pwd)"
TUNIT_IMPORT_ARGS=()
TUNIT_IMPORT_MANIFEST_NEXT=0
for TUNIT_IMPORT_ARG in "$@"; do
  if [ "$TUNIT_IMPORT_MANIFEST_NEXT" = 1 ] && [[ "$TUNIT_IMPORT_ARG" != /* ]]; then
    TUNIT_IMPORT_ARGS+=("$PWD/$TUNIT_IMPORT_ARG")
  else
    TUNIT_IMPORT_ARGS+=("$TUNIT_IMPORT_ARG")
  fi
  case "$TUNIT_IMPORT_ARG" in
    --manifest|--manual-manifest|--audiodb-manifest|--artwork-manifest) TUNIT_IMPORT_MANIFEST_NEXT=1 ;;
    *) TUNIT_IMPORT_MANIFEST_NEXT=0 ;;
  esac
done
if [ -n "${TUNIT_JAVA_HOME:-}" ]; then
  export JAVA_HOME="$TUNIT_JAVA_HOME"
elif [ -x /opt/homebrew/opt/openjdk@21/libexec/openjdk.jdk/Contents/Home/bin/java ]; then
  export JAVA_HOME=/opt/homebrew/opt/openjdk@21/libexec/openjdk.jdk/Contents/Home
fi
cd "$TUNIT_IMPORT_BACKEND"
./gradlew --no-daemon --console=plain clean bootJar
TUNIT_IMPORT_JAVA="${JAVA_HOME:+$JAVA_HOME/bin/}java"
exec "$TUNIT_IMPORT_JAVA" -jar build/libs/tunit-backend-0.1.0-SNAPSHOT.jar --catalog-import "${TUNIT_IMPORT_ARGS[@]}"
