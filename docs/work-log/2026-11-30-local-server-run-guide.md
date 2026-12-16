# 로컬 서버 실행 안내

날짜: 2026-11-30. 요청: 현재 TUNIT 서버 실행 방법 안내. 현재 backend의 `7329624`를 기준으로 npm/Vite·Spring local 프로필·DB/시드 설정을 확인했다. 이번 작업은 안내 문서만 작성했으며 서버 실행·환경파일 수정·커밋/푸시는 하지 않았다.

## 프론트 화면만 확인

프로젝트 루트의 터미널에서 실행한다. 이 명령은 실제 API/DB 대신 기존 mock 데이터를 사용한다.

```sh
cd /Users/leejooho/Desktop/TUNIT
VITE_API_MODE=mock npm run dev
```

터미널의 `Local:` 주소를 연다. 기본은 http://127.0.0.1:5173 이지만 사용 중이면 달라질 수 있다. 의존성 누락 때만 먼저 `npm ci`를 실행한다. 공용 계정은 없으므로 화면에서 테스트 계정으로 가입한다.

## 실제 Spring·PostgreSQL 연결

실행 중인 **전용 개발 PostgreSQL**과 DB_URL/DB_USERNAME/DB_PASSWORD가 필요하다. 이전 검증용 임시 DB는 검사 후 종료/삭제했으므로 개발 서버용 DB가 아니다. Spring은 `.env.example`이나 `.env`를 자동으로 읽지 않는다. 아래 주소/계정은 실제 준비한 개발 DB로 바꾼다.

**2026-11-30 실행 오류 확인:** `SPRING_PROFILES_ACTIVE=local ./gradlew clean bootRun`만 복사하면 DB 환경변수가 설정되지 않은 터미널에서는 실행되지 않는다. `'url' must start with "jdbc"`는 URL 형식/전달 문제다. DB_URL은 `jdbc:postgresql://호스트:포트/DB이름`이어야 하며, 아래 DB 설정과 기동을 같은 터미널에서 수행한다. 실제 PostgreSQL과 해당 DB/계정이 준비되어 있어야 한다. 접속 문자열에 비밀번호를 넣거나 실제 설정값 전체를 채팅에 출력하지 않는다. [원인 확인 기록](2026-11-30-backend-db-startup-diagnosis.md).

터미널1 — zsh에서 비밀번호를 화면/명령 이력에 남기지 않고 입력하고, 백엔드를 실행한다.

```sh
cd /Users/leejooho/Desktop/TUNIT/backend
export JAVA_HOME=/opt/homebrew/opt/openjdk@21/libexec/openjdk.jdk/Contents/Home
export DB_URL='jdbc:postgresql://127.0.0.1:5432/tunit'
export DB_USERNAME='본인의_개발_DB_계정'
read -s 'DB_PASSWORD?개발 DB 비밀번호: '
echo
export DB_PASSWORD
SPRING_PROFILES_ACTIVE=local SERVER_PORT=8080 APP_PUBLIC_URL=http://127.0.0.1:5173 ./gradlew clean bootRun
```

JAVA_HOME은 현재 머신에서 확인한 JDK21 경로다. 다른 환경에서는 설치한 JDK21 경로를 사용한다. `clean`은 이전 생성물/번호 사본이 섞이지 않게 build 폴더를 정리하며 이전 build 테스트 보고서도 지운다. 원본 SQL/DB를 초기화하는 명령은 아니다. Flyway는 지정한 DB에 V1/V2를 적용하고 JPA는 validate한다. 시작 로그와8080포트를 확인한다.

터미널2 — 프론트를 실제 API 모드로 실행한다.

```sh
cd /Users/leejooho/Desktop/TUNIT
VITE_API_MODE=http VITE_API_BASE_URL=/api/v1 npm run dev --workspace tunit -- --port 5173 --strictPort
```

브라우저에서 http://127.0.0.1:5173 을 연다. Vite가 `/api`를127.0.0.1:8080의 Spring으로 전달한다.5173이 사용 중이면 이 명령은 종료하므로 해당 터미널/앱을 확인한다. 다른 프로젝트의 서버를 임의로 종료하지 않는다.

HTTP 모드는 가입 후 별도 로그인한다. 기존 mock 계정/음악은 서버 DB와 공유하지 않는다. 실제 가입·로그인·저장 흐름의 전체 브라우저 E2E는 아직 검증하지 않았다.

## 음악/태그 데이터

서버를 켠다고50곡 시드가 자동 저장되지 않는다. 전용 개발 DB에 V1/V2가 적용된 뒤 같은 DB 환경변수가 있는 **별도 터미널**에서 dry-run을 검토하고 apply한다. 환경변수는 새 터미널에 자동 복사되지 않는다.

```sh
cd /Users/leejooho/Desktop/TUNIT
backend/scripts/import-music.sh --manual-manifest backend/catalog/manual-seed-reviewed.json --dry-run
backend/scripts/import-music.sh --manual-manifest backend/catalog/manual-seed-reviewed.json --apply
```

수동 시드는 외부 음악 API 없이 동작한다. GENRE/MOOD 기본 태그를 만들거나 승인하지는 않는다. DB에 태그가 없으면 취향 입력을 완료할 수 없으므로 태그 데이터는 별도로 검수·준비해야 한다. [적재 안내](../../backend/catalog/resilience.md)·[시드 출처](../../backend/catalog/manual-seed-review.md)를 따른다.

## 종료·문제 구분

- 실행한 각 프론트/백엔드 터미널에서 Ctrl+C로 종료한다. 별도 실행한 PostgreSQL의 종료는 그 실행 방식에 따른다.
- 프론트 mock은 Spring/DB가 없어도 실행된다. HTTP에서 연결 오류면 먼저 Spring 시작/8080과 DB 접속 설정을 확인한다.
- 실행이 성공하면 Flyway 기존 버전 적용은 재실행하지 않는다. migration 중복이면 source/resources의 번호 사본과 build 생성물을 구분해 확인한다.
- 실제 비밀값을 채팅·Git·VITE_ 변수에 넣지 않는다. `.env.example`은 설정 이름 예시다.

## 확인한 파일·검증 한계

`package.json`, `frontend/package.json`, `frontend/.env.example`, `frontend/vite.config.ts`, `backend/src/main/resources/application.yml`, `application-local.yml`, `backend/README.md`, `backend/catalog/resilience.md`, `docs/development.md`를 대조했다. 변경 파일은 이 문서와 `docs/work-log/README.md`뿐이다.

명령/프록시/환경변수/프로필/CLI 안내를 소스에서 확인했다. zsh 비밀번호 입력 문법은 `zsh -n`으로 확인한다. 실제 DB 연결·서버 시작·포트 점유·브라우저 통합 성공은 이번에 검증하지 않았다. 앞선 backend116 PASS/frontend98 PASS를 이번 서버 실행 성공으로 보고하지 않는다.

한국어 커밋 메시지:

```text
docs: 프론트와 Spring 로컬 서버 실행 방법 정리
```
