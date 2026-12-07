#!/usr/bin/env bash
# Manual assessment deployment only; never commits, pushes or touches the prod DB.
set -euo pipefail
TUNIT_REPO=$(git rev-parse --show-toplevel)
cd "$TUNIT_REPO"
TUNIT_COMMIT=$(git rev-parse HEAD)
TUNIT_REMOTE_COMMIT=$(git ls-remote origin refs/heads/dev | awk '{print $1}')
[[ "$TUNIT_COMMIT" == "$TUNIT_REMOTE_COMMIT" ]] || { echo '로컬 HEAD와 GitHub dev를 먼저 일치시켜 주세요.' >&2; exit 1; }
[[ -z "$(git status --porcelain -- frontend backend deploy scripts package.json package-lock.json)" ]] || { echo '배포할 코드/설정을 작업 브랜치에 커밋하고 dev에 통합해 주세요.' >&2; exit 1; }
: "${TUNIT_ASSESSMENT_EXPIRES_AT:?UTC 채점 종료 시각을 명시해 주세요(최대31일).}"
TUNIT_SSH_KEY=${TUNIT_SSH_KEY:-$HOME/.ssh/tunit-key.pem}
TUNIT_RELEASE=$(date -u +%Y%m%dT%H%M%S)-assessment-${TUNIT_COMMIT:0:7}
ssh -i "$TUNIT_SSH_KEY" -p 13107 -o BatchMode=yes -o StrictHostKeyChecking=yes ubuntu@s.jedutools.io bash -s -- "$TUNIT_COMMIT" "$TUNIT_RELEASE" "$TUNIT_ASSESSMENT_EXPIRES_AT" <<'REMOTE'
set -euo pipefail
commit=$1
release=$2
expires=$3
stage="$HOME/tunit-deploy/staging/$release/source"
mkdir -p "$(dirname "$stage")"
GIT_TERMINAL_PROMPT=0 git clone --depth 1 --single-branch --branch dev https://github.com/jooho-le/TUNIT.git "$stage"
[[ "$(git -C "$stage" rev-parse HEAD)" == "$commit" ]]
cd "$stage"
npm ci --no-audit --no-fund
VITE_API_MODE=http VITE_API_BASE_URL=/api/v1 VITE_ASSESSMENT_HTTP_ENABLED=true VITE_ASSESSMENT_HTTP_EXPIRES_AT="$expires" npm run build
python3 - "$expires" <<'PYBUILD'
import json,pathlib,sys
pathlib.Path('frontend/dist/assessment-build.json').write_text(json.dumps({'origin':'http://s.jedutools.io:23107','expiresAt':sys.argv[1],'mode':'assessment-http'}))
PYBUILD
cd backend
/opt/gradle-9.5.1/bin/gradle --no-daemon -Dorg.gradle.jvmargs='-Xmx768m -XX:MaxMetaspaceSize=384m -Dfile.encoding=UTF-8' bootJar
cd ..
sudo -n python3 deploy/jcloud/assessment/install.py --source "$stage" --release "$release" --expires-at "$expires"
sudo -n python3 deploy/jcloud/assessment/seed_accounts.py
REMOTE
printf '채점 배포 완료: http://s.jedutools.io:23107 (종료 UTC: %s)\n' "$TUNIT_ASSESSMENT_EXPIRES_AT"
