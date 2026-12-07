# TUNIT

음악 취향으로 사람을 발견하고 연결하는 **1인 웹서비스 프로젝트**. React + TypeScript + Vite, Java 21 + Spring Boot + Spring Security + JPA, PostgreSQL + Flyway를 사용합니다.

**2026-12-08 코드 상태:** 인증·취향·추천·초대·관심·연결과 팔로우·음악 대화·공동 플레이리스트·피드/좋아요/댓글. 서버 55개 HTTP 작업, Flyway V1~V5·22개 테이블입니다. 확장 기능은 실제 HTTP 모드를 사용하며 브라우저 mock에는 서버 저장을 흉내 내지 않습니다. 최신 결과와 환경 구분은 [검증 기록](docs/test-results.md)을 확인합니다.

## 공개 채점 환경

- **접속:** http://s.jedutools.io:23107/ (별도 `assessment-http` 프로필·DB)
- **공개된 버전:** `f7f7363`에 대응하는 기존 핵심 기능. 이번 12/8 확장 변경은 아직 배포하지 않았습니다.
- **계정:** `grader-a@example.test`, `grader-b@example.test`. 비밀번호는 GitHub/보고서에 싣지 않고 별도 채점 전달 경로를 사용합니다. 서버의 보호 파일은 `/etc/tunit/assessment-accounts.json`입니다.
- 가입은 `@example.test` 가상 이메일만 허용합니다. 실제 개인정보·재사용 비밀번호를 입력하지 않습니다.
- 확인 순서: 가입/로그인 → 아티스트5·곡10·장르/무드 각1~3 → 취향 완료·공개 → 추천/상대 프로필 → 관심 요청 → 다른 계정의 수락 → 내 연결. 두 계정은 별도 브라우저 컨텍스트로 확인합니다.
- 종료: **2026-12-21 23:59:59 KST**. 채점 일정 변경 시 명시적으로 연장해야 합니다.
- HTTP는 암호화되지 않습니다. 이 환경에서만 Secure=false이며 BCrypt·세션·접근 권한·CSRF는 유지합니다. prod DB와 HTTPS/Secure 정책은 분리·보존합니다.
- [실행·재배포·복구](deploy/jcloud/assessment/README.md) / [HTTPS 전환](deploy/jcloud/README.md)

## 소스와 준비 도구

개발 통합은 `dev`, `main`은 빈 기준선입니다. 저장소 첫 화면이 비어 있다면 **dev를 선택**합니다. 브랜치/최종 SHA 변경·푸시는 사용자가 별도로 결정합니다.

```sh
git clone --branch dev https://github.com/jooho-le/TUNIT.git
cd TUNIT
npm ci
```

Node.js 20.19 이상, npm, Java 21, PostgreSQL 16의 `psql`/`pg_config`/`initdb`/`pg_ctl`, Bash·Python3·OpenSSL이 필요합니다. macOS Homebrew JDK는 필요할 때 `JAVA_HOME=$(/usr/libexec/java_home -v 21)`을 지정합니다. 실제 프로젝트 위치에서 아래 상대 경로를 사용합니다.

## 실제 DB 초기화와 서버 실행

**새 전용 개발 DB**를 준비합니다. 다음 두 명령은 로컬 PostgreSQL 관리자 권한으로 실행하며 이미 존재하는 DB/사용자를 삭제하지 않습니다. 기존 DB를 쓸 때는 이 생성 단계를 건너뜁니다.

```sh
createuser --login --pwprompt tunit_dev
createdb --owner=tunit_dev tunit
```

환경 예시는 [backend/.env.example](backend/.env.example), [frontend/.env.example](frontend/.env.example)이며 자동 로드되지 않습니다. 비밀번호는 프로세스 환경에 안전하게 주입합니다. DB 호스트/포트는 자신의 전용 DB에 맞춥니다. 아래 터미널 코드는 Bash 기준입니다.

```bash
# 저장소 루트, 터미널 1
export DB_URL='jdbc:postgresql://127.0.0.1:5432/tunit'
export DB_USERNAME='tunit_dev'
read -r -s -p '개발 DB 비밀번호: ' DB_PASSWORD
printf '\n'
export DB_PASSWORD
export CATALOG_ARTWORK_HOSTS=upload.wikimedia.org
export SPRING_PROFILES_ACTIVE=local
export APP_PUBLIC_URL=http://127.0.0.1:5173
cd backend
./gradlew --no-daemon clean bootJar
TUNIT_APP_JAR=build/libs/tunit-backend-0.1.0-SNAPSHOT.jar
# 빈 manifest로 Flyway만 적용 → 검수 음악 → 아티스트 사진 순서
java -jar "$TUNIT_APP_JAR" --catalog-import --manifest catalog/import-manifest.example.json --apply
java -jar "$TUNIT_APP_JAR" --catalog-import --manual-manifest catalog/manual-seed-reviewed.json --dry-run
java -jar "$TUNIT_APP_JAR" --catalog-import --manual-manifest catalog/manual-seed-reviewed.json --apply
java -jar "$TUNIT_APP_JAR" --catalog-import --manual-manifest catalog/artist-photos-reviewed.json --dry-run
java -jar "$TUNIT_APP_JAR" --catalog-import --manual-manifest catalog/artist-photos-reviewed.json --apply
SERVER_PORT=8080 java -jar "$TUNIT_APP_JAR"
```

```sh
# 저장소 루트, 터미널 2
VITE_API_MODE=http VITE_API_BASE_URL=/api/v1 npm run dev --workspace tunit -- --port 5173 --strictPort
```

http://127.0.0.1:5173 접속. Vite가 `/api`를 loopback8080으로 전달합니다. 같은5173에서 mock이 실행 중이면 그 터미널에서 종료한 뒤 모드를 바꿉니다. 모드 변경은 새로고침만으로 적용되지 않습니다. 서버는 각 실행 터미널에서 Ctrl+C로 종료하며 기존 PostgreSQL 서비스는 임의로 끄지 않습니다.

음악7명/50곡과 사진6명은 별도 관리자 manifest 적재입니다. 재적재는 기존 외부 ID/UUID를 재사용합니다. **사진 import와 Spring 실행 양쪽의 `CATALOG_ARTWORK_HOSTS`가 필요**하며 The Beatles는 기본 아트입니다. Flyway V4는 승인된 장르8/무드8을 중복 없이 준비합니다. 실제 음악의 장르 관계는 근거 없이 생성하지 않습니다. V5는 기존14개 테이블/UUID/선호를 바꾸지 않고 확장 테이블8개만 추가합니다.

표지50곡은 이미지 이용권 미확보로 여전히 기본 아트입니다. 실제 아티스트 사진을 곡 표지로 재사용하지 않습니다. 외부 실시간 검색은 기본 OFF이며 [공급자 설정·조건](backend/catalog/live-search.md)을 충족할 때만 켭니다. API 키를 코드에 넣지 않습니다.

## 검사

```sh
bash backend/scripts/test-postgres.sh
npm test
npm run build
node contracts/generate-types.mjs --check
```

DB 검사는 **자체 임시 PostgreSQL**만 생성/초기화/종료합니다. 개발·운영 DB를 테스트 환경변수에 연결하지 않습니다. JUnit HTML: `backend/build/reports/tests/test/index.html`, DB 요약: `backend/build/reports/postgres-verification.txt`. 실제 브라우저 검사는 [개발 가이드](docs/development.md)를 따르며 fixture/공급자/JCloud 결과를 구분합니다.

디자인만 볼 때는 `npm run dev`(기본 mock)를 사용합니다. mock 계정은 해당 브라우저에만 저장되고 실제 DB와 공유하지 않습니다. 팔로우·채팅·공동 목록·피드는 HTTP 서버 모드에서 확인합니다.

## 문서와 제출물

| 목적 | 문서 |
| --- | --- |
| 최종 보고서와 수정 원본 | [PDF](docs/report.pdf) · [HTML 원본](docs/report.html) |
| 설계·검증 추적 | [요구사항-검증 관리](docs/report-verification.md) · [아키텍처](docs/architecture.md) · [ERD](docs/erd.md) · [상태전이](docs/state-transitions.md) |
| AI·외부 자료 | [AI 활용 기록](docs/ai-usage.md) |
| 전체 문서 | [문서 안내](docs/README.md) · [화면 지도](docs/screens.md) · [API 계약](docs/api-spec.md) |
| 디자인·관리자 적재 | [Figma 반영](docs/design/figma-implementation-review.md) · [카탈로그](backend/catalog/README.md) |
| 개발·변경 | [개발 가이드](docs/development.md) · [작업 기록](docs/work-log/README.md) · [브랜치 운영](docs/git-workflow.md) |

보고서 재생성은 [보고서 관리](docs/report-verification.md)를 따릅니다. 단독 수행이라 개인별 기여율 표는 없습니다. 1~3분 시연 영상·LMS 제출·최종 Git 게시·채점 기간 연장은 이번 작업 이후 사용자가 진행할 항목입니다.
