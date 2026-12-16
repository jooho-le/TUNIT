#!/usr/bin/env bash
# Explicit manual deployment. This script never commits, pushes, or restores a DB.
set -euo pipefail
TUNIT_REPO=$(git rev-parse --show-toplevel)
cd "$TUNIT_REPO"
TUNIT_SSH_KEY=${TUNIT_SSH_KEY:-$HOME/.ssh/tunit-key.pem}
TUNIT_SSH_HOST=${TUNIT_SSH_HOST:-ubuntu@s.jedutools.io}
TUNIT_SSH_PORT=${TUNIT_SSH_PORT:-13107}
TUNIT_COMMIT=$(git rev-parse HEAD)
TUNIT_REMOTE_COMMIT=$(git ls-remote origin refs/heads/dev | awk '{print $1}')
[[ "$TUNIT_COMMIT" == "$TUNIT_REMOTE_COMMIT" ]] || { echo '로컬 HEAD와 GitHub dev를 먼저 일치시켜 주세요.' >&2; exit 1; }
[[ -z "$(git status --porcelain -- frontend backend deploy scripts package.json package-lock.json)" ]] || { echo '배포할 코드/설정을 먼저 커밋하고 dev에 통합해 주세요. 이 스크립트는 커밋하지 않습니다.' >&2; exit 1; }
TUNIT_RELEASE=$(date -u +%Y%m%dT%H%M%S)-${TUNIT_COMMIT:0:7}
ssh -i "$TUNIT_SSH_KEY" -p "$TUNIT_SSH_PORT" -o BatchMode=yes -o StrictHostKeyChecking=yes "$TUNIT_SSH_HOST" bash -s -- "$TUNIT_COMMIT" "$TUNIT_RELEASE" <<'REMOTE'
set -euo pipefail
commit=$1
release=$2
stage="$HOME/tunit-deploy/staging/$release"
mkdir -p "$stage"
chmod 700 "$stage"
GIT_TERMINAL_PROMPT=0 git clone --depth 1 --single-branch --branch dev https://github.com/jooho-le/TUNIT.git "$stage/source"
[[ "$(git -C "$stage/source" rev-parse HEAD)" == "$commit" ]]
cd "$stage/source"
npm ci --no-audit --no-fund
VITE_API_MODE=http VITE_API_BASE_URL=/api/v1 npm run build
cd backend
# Official Gradle 9.5.1 was installed after the wrapper URL timed out.
/opt/gradle-9.5.1/bin/gradle --no-daemon -Dorg.gradle.jvmargs='-Xmx768m -XX:MaxMetaspaceSize=384m -Dfile.encoding=UTF-8' bootJar
cd ..
sudo -n python3 deploy/jcloud/install_release.py --source "$stage/source" --release "$release"
REMOTE
printf '배포 완료: %s (HTTP 화면 전용, 인증 API는 SSH 내부 HTTPS)\n' "$TUNIT_RELEASE"
