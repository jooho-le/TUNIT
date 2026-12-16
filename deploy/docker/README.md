# Docker로 TUNIT 전체 기능 실행

React/Nginx·Spring Boot·PostgreSQL을 같은 Compose 프로젝트에서 실행한다. 호스트에는 **Docker Engine/Desktop와 Compose V2 이상**만 필요하다. Java21·Node.js·PostgreSQL 설치나 외부 API 키는 필요하지 않다. 빌드 시에는 Docker Hub·npm·Maven 저장소 접속이 필요하다.

## 소스에서 실행

최신 제출 소스가 있는 저장소 루트에서 실행한다. `main`은 빈 기준선이므로 소스는 `dev`를 사용한다. Docker 파일을 포함한 최종 커밋을 제출해야 한다.

```sh
docker compose up --build -d --wait --wait-timeout 300
```

**http://localhost:18080**에 접속한다. HTTP 어댑터로 빌드하며 mock/Vite 개발 서버를 사용하지 않는다. 첫 빌드는 의존성을 다운로드하므로 몇 분 걸릴 수 있다.

포트가 사용 중일 때:

```sh
TUNIT_HTTP_PORT=18081 docker compose up --build -d --wait --wait-timeout 300
```

이후 명령에도 같은 포트 설정을 유지한다. 다른 TUNIT 프로젝트와 완전히 분리하려면 `docker compose -p tunit-grading ...`를 사용하고 이후 명령에도 같은 프로젝트 이름을 지정한다. 기본 프로젝트 이름은 `tunit-local`이다.

### 시작 순서

```text
init-secrets (단발 비밀값 생성/기존 값 보존)
  → db healthy (전용 PostgreSQL16, 비관리자 tunit 역할)
  → seed 완료 (Flyway V1~V5 → 검수 음악 → 사진 manifest)
  → backend healthy (익명 /auth/me가401인지 확인)
  → demo 완료 (처음에만 가상 계정2개·완료/공개 취향 생성)
  → web healthy (Nginx 정적 React + /api/v1 프록시)
```

초기 음악은 7명·50곡, 장르8개·무드8개다. 검수 manifest와 UUID를 그대로 사용한다. 사진6명은 `upload.wikimedia.org` 허용 후 별도 적용한다. 권리를 확인하지 못한 곡 표지50개는 기본 아트를 유지한다. 초기화에 외부 음악 공급자를 호출하지 않는다. 실제 장르 관계를 임의로 생성하지 않는다.

## 가상 계정과 사용 순서

직접 가입하거나 이 환경에서 생성된 시연 계정을 확인한다.

```sh
docker compose run --rm --no-deps demo cat /run/secrets/demo/accounts.json
```

위 명령만 가상 이메일·비밀번호를 출력한다. 결과를 GitHub·Notion·로그 파일에 복사하지 않는다. 계정은 `docker-demo-a@example.test`, `docker-demo-b@example.test`이며 **비밀번호는 첫 실행에 난수로 생성**된다. 재실행 시 기존 비밀번호와 취향을 덮어쓰지 않는다.

시연 계정은 이미 취향 COMPLETE·공개 상태다. 서로 다른 브라우저 프로필 또는 일반 창/시크릿 창에서 각각 로그인한다. 같은 일반 창의 탭은 세션을 공유하므로 두 계정 검증에 쓰지 않는다.

직접 가입한 계정은 별도 로그인 → 아티스트5명 → 곡10곡 → 장르/무드 각1~3개 → 취향 완성 → **공개 켜기** 순서다. 양쪽이 COMPLETE·공개라면 사람 찾기에 서로 표시된다. 관심 요청을 보낸 뒤 상대 계정이 수락하면 대화와 공동 목록을 사용할 수 있다. 기본 비공개 정책은 유지한다.

## 실제 통합 검사

실행 완료 후 다음 명령을 사용한다. `--no-deps`는 정상 동작 중인 DB/초기화 서비스를 다시 건드리지 않고 검사 도구만 실행한다.

```sh
docker compose --profile verify run --rm --no-deps verify
```

새로운 합성 계정2개를 생성하고 아래10그룹을 검사한다. 최종 `success: true`와 모든 그룹의 `PASS`를 확인한다. HTTP/API 검사를 실제 화면 검증과 구분한다.

| 그룹 | 실제 HTTP 검증 |
| --- | --- |
| D01~03 | 가입2·별도 로그인·다른 사용자/세션·7명/50곡·태그8/8·5/10/태그 저장·기본 비공개 |
| D04 | 비공개 제외·공개 변경·양방향 추천 |
| D05~06 | CSRF403·발신자 수락403·중복409·수신자 수락·양측 연결·재수락409 |
| D07~09 | 메시지 중복 방지·상대 조회·공동 목록·피드/좋아요/댓글·작성자 권한 |
| D10 | 취향 유지·로그아웃·보호 API401 |

결과와 검사 전용 계정 비밀번호는 프로젝트의 `verification_data` 볼륨에 보관한다. 자동 검사마다 새 계정을 만들며 기존 계정을 삭제하지 않는다. 공개 가능한 결과만 확인하려면:

```sh
docker compose --profile verify run --rm --no-deps verify cat /results/latest.json
```

### 실제 Chrome 검증 도구

저장소의 `scripts/verification/docker-browser.cjs`는 Playwright로 실제 UI 가입·음악 검색·5명/10곡 선택·공개·분석·새로고침 유지·양방향 추천·관심 수락·대화·공동 목록·모바일·로그아웃을 검사한다. 두 독립 컨텍스트를 사용하고 요청을 가로채거나 응답을 조작하지 않는다.

이 도구를 별도로 재실행하려면 로컬 Node.js와 Playwright/Chromium이 필요하다. 서비스 실행 자체에는 이 도구가 필요하지 않다.

```sh
npm install --prefix .preview/docker-browser-tools --no-save --package-lock=false playwright@1.62.1
.preview/docker-browser-tools/node_modules/.bin/playwright install chromium
TUNIT_PLAYWRIGHT_MODULE="$PWD/.preview/docker-browser-tools/node_modules/playwright" node scripts/verification/docker-browser.cjs
```

환경변수: `TUNIT_DOCKER_URL`(기본 http://localhost:18080), `TUNIT_PLAYWRIGHT_MODULE`, `TUNIT_CHROME_PATH`. 원격 JCloud 주소는 도구가 거부한다. 결과·스크린샷·보호된 가상 계정 파일은 Git에서 제외한 `.preview/docker-assessment-2026-12-16/` 아래에 저장한다.

## 상태·종료·재시작·재빌드

```sh
docker compose ps -a
docker compose logs --tail 80 backend seed demo
docker compose stop
docker compose up -d --wait --wait-timeout 300
# 코드를 수정했다면:
docker compose up --build -d --wait --wait-timeout 300
```

`init-secrets`, `seed`, `demo`의 `Exited (0)`은 단발 초기화의 정상 종료다. `db`, `backend`, `web`은 healthy여야 한다. 실패한 초기화 뒤 웹만 억지로 실행하지 말고 해당 로그를 확인한다.

DB(`db_data`)·DB 비밀번호(`postgres_secret`, `app_secret`)·시연 계정(`demo_secret`)은 **같은 프로젝트의 named volume으로 함께 보존**한다. 종료에 `down -v`를 사용하면 데이터와 비밀번호가 삭제된다. 일부 비밀값만 유실된 기존 DB는 임의 비밀번호 재발급 대신 시작을 중단한다. DB 이전/복구 시에는 데이터와 대응하는 비밀값을 함께 복구해야 한다. 이 구성은 기존 개발 DB·JCloud DB에 연결하지 않는다.

## Linux AMD64 이미지 파일로 제출

소스 빌드 외에 실행 가능한 이미지 패키지가 필요할 때 저장소 루트에서 생성한다. 이전 결과를 덮어쓰지 않으므로 새 출력 경로를 사용한다.

```sh
sh deploy/docker/export-assessment.sh .preview/docker-submission
```

생성 파일: `.preview/docker-submission/tunit-docker-linux-amd64.tar`. React/Nginx·Spring·도구·PostgreSQL의 **Linux AMD64 이미지**와 Compose/DB 초기화/실행 안내가 들어 있다. DB 볼륨·사용자·비밀번호·세션·개인키는 포함하지 않는다. 출력은 Git에서 제외한다.

받은 컴퓨터에서:

```sh
tar -xf tunit-docker-linux-amd64.tar
cd tunit-docker-linux-amd64
sh start.sh
```

`start.sh`는 SHA-256 검사·`docker load`·`up --no-build --pull never`를 수행한다. 소스/개발 도구/이미지 다운로드 없이 새 DB에서 기동한다. 자세한 수신자 안내는 [패키지 README](BUNDLE-README.md)에 있다. 이미지 파일 크기는 제출 시스템 제한과 대조한다. 지정 이미지명·레지스트리·압축 형식이 따로 요구되면 해당 조건은 별도로 맞춰야 한다.

AMD64 소스 빌드/검증은 다음처럼 분리할 수 있다. Apple Silicon에서는 런타임 에뮬레이션을 사용한다.

```sh
TUNIT_IMAGE_TAG=linux-amd64 TUNIT_HTTP_PORT=18081 docker compose -p tunit-check-amd64 -f compose.yaml -f compose.amd64.yaml up --build -d --wait --wait-timeout 300
TUNIT_IMAGE_TAG=linux-amd64 TUNIT_HTTP_PORT=18081 docker compose -p tunit-check-amd64 -f compose.yaml -f compose.amd64.yaml --profile verify run --rm --no-deps verify
```

## 보안과 공개 환경 구분

- 웹 포트만 **127.0.0.1:18080**에 공개한다. PostgreSQL5432·Spring8080의 호스트 포트를 만들지 않는다.
- `local` 프로필에서만 HTTP용 Secure=false를 사용한다. 쿠키는 별도 이름 `TUNIT_DOCKER_SESSION`, HttpOnly/Lax다. BCrypt·세션·CSRF·권한 검사를 유지한다.
- 기존 `prod` HTTPS/Secure=true와 `assessment-http`의 별도 정책·만료 시각은 변경하지 않는다. 이 로컬 구성을 공용 서버에 그대로 공개하지 않는다.
- 비밀번호는 최초 실행 시 전용 볼륨에 생성한다. 이미지·Compose 환경변수 값·Git에 실제 비밀번호를 넣지 않는다. Spring 시작 직전에 파일에서 읽는다.
- Spring/Nginx는 비관리자 사용자, 읽기 전용 루트와 임시 디렉터리로 실행한다. 앱 DB 역할은 슈퍼유저가 아니다. 도구는 초기화/명시적 검사 때만 실행한다.
- 외부 검색·AI는 기본 OFF다. 사진은 공급자 네트워크·권리 검수 범위의 영향을 받으며 표지0/50을 실제 표지 성공으로 표시하지 않는다.

실제 실행 근거: [Docker 검증](../../docs/verification/2026-12-16/docker-summary.json) · [검증 기록](../../docs/test-results.md).
