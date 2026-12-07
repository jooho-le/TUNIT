# TUNIT

음악 취향으로 나를 발견하고 사람을 연결하는 웹 프론트. React + TypeScript + Vite + React Router를 사용한다.

프론트는 기본 **브라우저 로컬 데모**와 **Spring HTTP 어댑터**를 제공한다. Spring Boot·PostgreSQL에는 인증·취향 관리·검색·프로필·추천·친구 초대·관심·연결 해제의 34개 API를 구현했다. [Notion 26문서 대조](docs/notion-p0-implementation-review.md)와 [검증 기록](docs/test-results.md)에 확인 범위를 정리했다. 실제 개발 DB↔Spring↔HTTP 브라우저에서 사진6명 표시·검색·5명/10곡 저장·새로고침을 검증했다. 승인 곡 표지0/50과 GENRE/MOOD0으로 전체 취향 완성 E2E는 미완료이며 JCloud도 미검증이다. [실제 이미지 검증](docs/live-http-media-verification.md)을 확인한다.

개발 흐름은 **작업 브랜치 → dev → main**이다. 현재 코드는 `dev`에 통합하고, `main`은 개발 완료 후 반영한다. 자세한 기준은 [브랜치 운영](docs/git-workflow.md)에 있다.

2026-12-05 Codex 개발7개 항목의 서버 검색·오류 복구·운영 로그/환경변수와 실제 HTTP·브라우저·성능 결과는 [운영 검증](docs/operations-verification.md)에 있다. 격리 DB/별도 proxy target 실행·종료와 prod private env/systemd/Nginx·로그 조회는 [실행·배포 안내](deploy/README.md)를 따른다. 당시 미완료였던 JCloud/Nginx는 2026-12-07 아래 구성으로 적용했다. 공개 HTTPS는 인증서 준비 후 별도 진행한다.

## JCloud 접속

2026-12-07 후속 승인으로 [과제 채점 환경](http://s.jedutools.io:23107/)을 별도 `assessment-http` 프로필·DB로 공개했다. `@example.test` 가상 이메일로 가입·로그인하며 실제 개인정보/재사용 비밀번호는 입력하지 않는다. 채점 환경만 Secure=false이며 BCrypt·세션·권한·CSRF를 유지한다. 기존 prod/운영 DB/Secure=true는 보존했다. 종료 시각은 **2026-12-21 23:59:59 KST**다. [채점 계정·실행·재배포 안내](deploy/jcloud/assessment/README.md)를 따른다. [이전 운영·HTTPS 전환 기록](deploy/jcloud/README.md)도 보존한다.

## 시작

Node 20.19 이상과 npm workspaces를 사용한다. 저장소 루트에서 실행한다.

```sh
npm ci
npm test
npm run build
```

개발 서버는 사용자가 화면을 실행하기로 할 때만 직접 시작한다.

```sh
npm run dev
```

- 랜딩: `/#/landing` — 루트 접속도 이 화면으로 연결
- 개인 Home: `/#/home` — 로그인·취향 입력 후 사용
- 빌드 결과: `frontend/dist/`
- 환경변수 예시: [frontend/.env.example](frontend/.env.example)

기본 mock의 계정은 브라우저에만 저장되므로 실제 서비스 비밀번호를 사용하지 않는다. HTTP 모드는 별도 개발 DB·Spring과 검토한 음악/태그 데이터가 필요하다. 두 테스트 계정으로 체험하는 방법은 [개발 가이드](docs/development.md)에 있다.

현재 화면은 `DESIGN3.md`의 큰 이탤릭 워드마크·얇은 선·각진 구성·하단 필름 릴을 반영한다. 주요 색상은 기존 노랑·차콜·보라를 유지한다.

## 문서

| 목적                          | 문서                                 |
| ----------------------------- | ------------------------------------ |
| 현재 구현 상태·문서 전체 탐색 | [문서 안내](docs/README.md)          |
| 작업 브랜치·통합·최종 반영    | [브랜치 운영](docs/git-workflow.md)  |
| 색상·화면 구성·모션 기준      | [현재 디자인 기준](DESIGN.md)        |
| 화면별 경로·랜딩 동작         | [화면 지도](docs/screens.md)         |
| 코드 구조·데이터·백엔드 경계  | [아키텍처](docs/architecture.md)     |
| 현재 Spring API 요청·응답     | [API 계약](docs/api-spec.md)         |
| 백엔드 기반·PostgreSQL 테스트 | [백엔드 안내](backend/README.md)     |
| 최신 Notion과 코드의 차이     | [백엔드 설계 비교](docs/backend-design-review.md) |
| 실행했던 검사와 미검증 범위   | [검증 기록](docs/test-results.md)    |
| 변경 이력·한국어 커밋 메시지  | [작업 기록](docs/work-log/README.md) |
| 작업 시 지켜야 할 사용자 지침 | [AGENTS.md](AGENTS.md)               |

## 저장소 구조

```text
frontend/    React 앱·테스트·정적 자산
backend/     Spring Boot·14개 JPA/Repository·Flyway·세션 인증·통합 테스트
contracts/   OpenAPI 정본·타입 생성기·초기 계약 보존본
deploy/      JCloud env·systemd·Nginx·로그 보관 템플릿/검사기
docs/        개발·명세·디자인 참고·검증·작업 기록
```

## 로컬 서버 실행 터미널 코드

Mac의 zsh 기준이다. 처음 설치한 환경은 루트에서 `npm ci`가 필요하다. 아래 코드는 셸 주석 없이 복사할 수 있으며, 개발 DB 비밀번호는 입력할 때 표시되지 않는다.

### 프론트 화면만 확인: mock 모드

```zsh
cd /Users/leejooho/Desktop/TUNIT
VITE_API_MODE=mock npm run dev --workspace tunit -- --port 5173 --strictPort
```

접속 주소는 http://127.0.0.1:5173 이다. mock은 브라우저 로컬 계정·예시 카탈로그를 사용한다. 아티스트의 노랑/보라 도형과 이름 첫 글자는 현재 기본 아트다. **아티스트 `imageUrl`과 곡 `artworkUrl` 표시 코드가 구현돼 있다.** 기본 mock은 사진 없는 예시12명이며 실제 DB 사진과 별개다. 별도 검수한 사진 manifest는6명, 앨범 표지는0/50곡이다. HTTP 사진 적재·한계는 [사진 구현 대조](docs/artist-photo-implementation-review.md), [관리자 실행법](backend/catalog/README.md)을 따른다.

### 실제 DB 연결: 터미널 1에서 PostgreSQL·백엔드 실행

전용 로컬 DB는 `.preview/local-postgres/`, 포트15432, 계정 `tunit_dev`, DB `tunit`을 사용한다. 기존 개발 DB를 쓰는 경우 해당 DB의 JDBC URL·계정으로 환경변수를 설정하고 기존 [실행 안내](docs/work-log/2026-11-30-local-server-run-guide.md)를 따른다.

처음에는 새 비밀번호를 입력하고, 재실행 때는 같은 비밀번호를 입력한다. PostgreSQL16 개발 도구와 현재 Mac에 설치된 JDK21 경로를 사용한다. 코드는 빈 example의 명시 apply로 Flyway V1/V2/V3를 적용한 뒤, 메타데이터7명/50곡→별도 사진6명 순서로 적재하고 Spring을 시작한다. dry-run 보고에서 예상하지 못한 변경/검토 사유가 나오면 apply 전에 중단해 확인한다. 기존 UUID와 선호를 유지하며 기존 데이터를 삭제하거나 재생성하지 않는다. `clean`은 `backend/build/` 생성물과 이전 테스트 보고를 정리한다.

```zsh
(
  set -e
  cd /Users/leejooho/Desktop/TUNIT

  export JAVA_HOME=/opt/homebrew/opt/openjdk@21/libexec/openjdk.jdk/Contents/Home
  export DB_URL='jdbc:postgresql://127.0.0.1:15432/tunit'
  export DB_USERNAME='tunit_dev'
  export CATALOG_ARTWORK_HOSTS=upload.wikimedia.org

  read -s 'DB_PASSWORD?로컬 DB 비밀번호 입력(재실행 시 같은 값): '
  echo
  export DB_PASSWORD

  TUNIT_PG_BIN="$(pg_config --bindir)"
  TUNIT_PG_DIR="$PWD/.preview/local-postgres"
  mkdir -p "$TUNIT_PG_DIR"
  chmod 700 "$TUNIT_PG_DIR"

  if [ ! -s "$TUNIT_PG_DIR/data/PG_VERSION" ]; then
    "$TUNIT_PG_BIN/initdb" \
      -D "$TUNIT_PG_DIR/data" \
      -U "$DB_USERNAME" \
      --encoding=UTF8 --locale=C \
      --auth-local=scram-sha-256 \
      --auth-host=scram-sha-256 \
      --pwfile=<(printf '%s\n' "$DB_PASSWORD")
  fi

  if ! "$TUNIT_PG_BIN/pg_ctl" -D "$TUNIT_PG_DIR/data" status >/dev/null 2>&1; then
    "$TUNIT_PG_BIN/pg_ctl" \
      -D "$TUNIT_PG_DIR/data" \
      -l "$TUNIT_PG_DIR/postgres.log" \
      -o "-h 127.0.0.1 -p 15432 -k '$TUNIT_PG_DIR'" \
      -w start
  fi

  PGPASSWORD="$DB_PASSWORD" "$TUNIT_PG_BIN/psql" \
    -h 127.0.0.1 -p 15432 -U "$DB_USERNAME" -d postgres \
    -v ON_ERROR_STOP=1 <<'SQL'
SELECT 'CREATE DATABASE tunit'
WHERE NOT EXISTS (SELECT 1 FROM pg_database WHERE datname = 'tunit')
\gexec
SQL

  cd backend
  ./gradlew clean bootJar
  TUNIT_APP_JAR=build/libs/tunit-backend-0.1.0-SNAPSHOT.jar
  TUNIT_APP_JAVA="$JAVA_HOME/bin/java"

  "$TUNIT_APP_JAVA" -jar "$TUNIT_APP_JAR" --catalog-import \
    --manual-manifest catalog/manual-manifest.example.json --apply
  "$TUNIT_APP_JAVA" -jar "$TUNIT_APP_JAR" --catalog-import \
    --manual-manifest catalog/manual-seed-reviewed.json --dry-run
  "$TUNIT_APP_JAVA" -jar "$TUNIT_APP_JAR" --catalog-import \
    --manual-manifest catalog/manual-seed-reviewed.json --apply
  "$TUNIT_APP_JAVA" -jar "$TUNIT_APP_JAR" --catalog-import \
    --manual-manifest catalog/artist-photos-reviewed.json --dry-run
  "$TUNIT_APP_JAVA" -jar "$TUNIT_APP_JAR" --catalog-import \
    --manual-manifest catalog/artist-photos-reviewed.json --apply

  SPRING_PROFILES_ACTIVE=local SERVER_PORT=8080 \
    APP_PUBLIC_URL=http://127.0.0.1:5173 \
    "$TUNIT_APP_JAVA" -jar "$TUNIT_APP_JAR"
)
```

### 실제 DB 연결: 터미널 2에서 프론트 실행

이미 mock 프론트가5173에서 실행 중이면 해당 터미널에서 Ctrl+C로 종료한 뒤 아래 명령으로 시작한다. 다른 프로젝트의 서버는 종료하지 않는다.

```zsh
cd /Users/leejooho/Desktop/TUNIT
VITE_API_MODE=http VITE_API_BASE_URL=/api/v1 \
  npm run dev --workspace tunit -- --port 5173 --strictPort
```

접속 주소는 http://127.0.0.1:5173 이다. Vite는 `/api` 요청을127.0.0.1:8080으로 전달한다. mock 계정·카탈로그는 실제 DB와 공유되지 않으며 HTTP에서는 회원가입 후 별도로 로그인한다. 실행 모드는 프로세스 시작 시 결정되므로 브라우저 새로고침만으로 전환되지 않는다.

앱은 시작할 때 카탈로그를 자동 생성하지 않는다. 위 코드는 사용자가 명시한 관리자 적재를 Spring 시작 전에 실행한다. 기존 JAR를 직접 재사용하므로 실행 중인 서버의 생성물을 clean하지 않는다. [수동 시드](backend/catalog/manual-seed-reviewed.json)→[사진 manifest](backend/catalog/artist-photos-reviewed.json) 순서이며, import와 Spring **양쪽에 `CATALOG_ARTWORK_HOSTS=upload.wikimedia.org`**가 필요하다. 비어 있으면 DB에 사진이 있어도 API는 null을 반환한다. 현재6명은 사진을 표시하고 The Beatles는 기본 아트다. 사진 로드 실패 시에도 기본 아트로 돌아간다.

실제 승인 앨범 표지는0/50곡이므로 곡 카드의 기본 아트는 별도 데이터/권리 미확보 상태다. 아티스트 사진으로 표지를 대체하지 않는다. GENRE/MOOD 기본 태그도 시드에 없어 취향 완성 단계가 막힐 수 있다. 검수된 태그가 준비될 때까지 임의 태그를 개발 DB에 추가하지 않는다. 자세한 내용은 [적재 안내](backend/catalog/resilience.md)를 따른다.

### 종료

프론트와 백엔드는 실행한 각 터미널에서 Ctrl+C로 종료한다. 위 명령으로 시작한 전용 PostgreSQL은 따로 종료한다.

```zsh
"$(pg_config --bindir)/pg_ctl" \
  -D /Users/leejooho/Desktop/TUNIT/.preview/local-postgres/data \
  -m fast -w stop
```

## 사용자 실시간 음악 검색 백엔드 (2026-12-01)

DB 우선 검색2 GET·후보 resolve2 POST를 추가했다. 기존 catalog GET·취향 PUT·UUID·관리자 CLI는 유지한다. 기본 OFF이며 [API/플래그/제한/프론트 연결 안내](backend/catalog/live-search.md)를 따른다. 새 UI·React API 연결은 별도 작업이며 이번에는 생성 타입만 추가했다. 기존8080/5173과 실제 개발DB를 재시작/변경하지 않았다. [정본 대조](docs/live-search-design-review.md)와 최신 [검증 기록](docs/test-results.md)에서 fixture/실제HTTP/실제공급자 결과를 구분한다.

후속 검토에서는 선택 가능 후보 기준 fallback과 TheAudioDB의 명시적 MBID 교차 검증을 보완했다. **169개 회귀 PASS**, 실제 곡1건의 교차 검증→resolve→임시 PostgreSQL 저장·UUID 재사용을 확인했다. MusicBrainz 직접 Recording 검색은503으로 미완료다. [작업 내역·실측 한계](docs/work-log/2026-12-01-recording-review.md). 이번 후속 작업에는 프론트 변경이 없다.

## 곡 앨범 표지 P0 검수 (2026-12-01)

기존50곡의 artwork_url만 갱신하는 관리자 안전 백필과 검수된 정확한 외부 후보의 이미지 연결 경로를 추가했다. 백엔드185개 PASS, 실제5173 HTTP·Chrome1440/390px 확인. **후보6앨범/7개 URL 중 사용권 승인0건으로 실제 앨범 표지 표시는 여전히0/50·미완료**다. 승인 없는 이미지는 DB에 넣지 않았고 기존 세션/서버/선호를 유지했다. [앨범별 출처·미완료 사유·ART/FALL 결과](docs/artwork-source-review.md), [관리자 dry-run](backend/catalog/README.md#곡-표지-전용-안전-백필).
