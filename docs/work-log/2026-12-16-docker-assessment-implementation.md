# Docker 전체 실행·이미지 제출 패키지 구현

## 요청과 기준

교수가 Docker 실행 실패를0점 기준으로 설명했다는 사용자 전달 뒤, “싹다 해 한번에” 승인으로 전체 실행 구성·빈 DB 초기화·실제 브라우저 검증·제출용 이미지 파일까지 준비했다. 교수의 특정 이미지명/태그·레지스트리·제출 명령은 제공되지 않았다. 그 환경의 통과나 점수를 보증하지 않는다.

작업 기준은 로컬 `dev`의 `e8e0ce6`이다. 작업 전 촬영 대본·로그아웃/추천/Docker 준비 진단 등의 미커밋 변경을 보존했다. 한 세션에서 직접 작업했고 서브에이전트·worktree·커밋·푸시·병합·JCloud 배포는 하지 않았다. 실제 작업 경로는 `/Users/leejooho/Developer/TUNIT`이다.

## 구현

- Java21/Gradle9.5.1 멀티 스테이지 Spring 이미지와 Node22/Vite 빌드 → 비관리자 Nginx 이미지를 추가했다. React는 기존 HTTP 어댑터와 동일 출처 `/api/v1`을 사용한다. 원본 화면·스타일·API·추천·인증 소스는 변경하지 않았다.
- Compose 시작 순서는 비밀값 단발 생성 → PostgreSQL16 → Flyway/카탈로그 단발 적재 → Spring → 가상 시연 계정 단발 생성 → Nginx다. 실패한 초기화 뒤 서비스가 먼저 열리지 않도록 완료/health 의존성을 사용했다.
- 웹만 `127.0.0.1:18080`에 공개한다. DB5432·Spring8080의 호스트 포트는 없다. local HTTP의 별도 쿠키 이름을 사용하고 BCrypt·세션·HttpOnly/Lax·CSRF·업무 권한·prod HTTPS/Secure=true를 보존했다.
- DB 관리자/앱/시연 비밀번호를 서로 다른 named volume에 처음만 생성한다. 앱 DB 역할은 비슈퍼유저다. 비밀값이 유실된 기존 DB에는 임의 비밀번호를 덮어쓰지 않고 중단한다. 이미지·Git·환경 설정 값·증거에 실제 비밀번호/세션/키를 넣지 않았다.
- 검수 음악7명·50곡·사진6명과 V4 초기 장르8/무드8을 적용한다. 외부 공급자 없이 초기화한다. 기존 UUID와 검수 기록을 유지하고 승인되지 않은 표지50곡은 기존 기본 아트다.
- 가상 시연 A/B는 처음만 COMPLETE·공개 취향을 만든다. 기존 계정의 비밀번호/취향을 덮어쓰지 않는다. 별도 검사 명령은 새로운 합성 계정으로만 동작한다.
- Linux AMD64 이미지4종을 `docker save`로 내보내는 도구, SHA-256 검증·`docker load`·`--no-build --pull never` 실행 스크립트, 수신자 README를 추가했다. 제출 패키지에는 소스 빌드 도구·DB 데이터·비밀번호가 필요하지 않다.

## 실제 결과

| 검사 | 결과 |
| --- | --- |
| Compose 설정·JS/셸 문법·OpenAPI 생성 타입 | PASS |
| 최종 문서 링크·diff 공백·공개 변경의 실제 비밀값 비포함 검사 | PASS |
| ARM64 소스 이미지 빌드·빈 PostgreSQL 초기화 | PASS |
| ARM64 실제 Nginx→Spring→DB HTTP | 10그룹 PASS |
| ARM64 실제 Chrome·독립 컨텍스트2개 | 6그룹 PASS, JS 오류0/예상 밖500응답0 |
| 정지/재시작/음악·사진·시연 계정 재적용 | 23테이블의 행 수/내용 지문 동일, UUID·비밀번호·취향 보존 |
| 재적재 | 삽입0·수정0·관계 삽입0, 기존 시연 계정 신규 생성0 |
| Linux AMD64 멀티 스테이지 빌드 | PASS |
| 독립 패키지 해제·체크섬·이미지 load·소스/다운로드 없는 기동 | PASS, 새로운 전용 DB |
| AMD64 이미지 실제 HTTP | 10그룹 PASS |
| AMD64 이미지 실제 Chrome | 6그룹 PASS, JS 오류0/예상 밖500응답0 |
| 기존 백엔드 회귀·임시 SCRAM PostgreSQL | 218 PASS / FAIL0 / ERROR0 / SKIP0, bootJar PASS |
| 기존 프론트 회귀 | 128 PASS / 17파일 |
| 두 Docker 환경의 DB | V1~V5·도메인22테이블·음악7명/50곡·사진6/표지0, BCrypt 확인 |

실제 UI에서는 두 계정 모두 가입·별도 로그인·아티스트 검색/5명 선택·곡 검색/10곡 선택·장르/무드·공개·분석·새로고침 유지·양방향 추천·관심 전송/수락·대화·공동 목록·모바일·로그아웃을 수행했다. HTTP 검사는 비공개 제외·CSRF403·발신자403·중복409·재수락409·메시지 중복 방지·피드/반응/작성자 권한까지 확인했다.

Docker Desktop 엔진이 처음에는 꺼져 있었고 Compose/Buildx 링크가 끊겨 있었다. 사용자가 승인한 실행 검증을 위해 Docker Desktop을 시작한 뒤 엔진29.9.3·Compose5.7.0·Buildx0.38.1이 정상화됐다. 기존 컨테이너는0개였다. 사용자 Docker 인증/설정 파일을 직접 고치지 않았다.

첫 DB 지문 수집용 임시 SQL에서 `;`와 `\gexec`를 함께 써 결과 파싱이 실패했다. 수집기를 수정한 뒤 기준 지문을 새로 수집하고 정지/재시작·재적재·전체 지문 비교를 끝까지 재실행했다. 앱 실패가 아니며 실패한 첫 수집을 보존 성공으로 계산하지 않았다.

## 산출물과 실행 상태

- **실행 주소:** http://localhost:18080 — ARM64 로컬 스택은 확인용으로 실행 중이다.
- AMD64 검사 스택(`tunit-check-amd64`,18081)은 검증 후 정지했고 전용 볼륨은 보존했다. 다른 서버/DB/배포에는 연결하거나 종료 명령을 내리지 않았다.
- **실제 생성된 제출 파일:** `.preview/docker-assessment-2026-12-16/submission/tunit-docker-linux-amd64.tar`
- 크기 **354,591,744바이트(약338MiB)**. 정확한 SHA-256은 [요약](../verification/2026-12-16/docker-summary.json)에 있다. Git에서 제외한 파일이다.
- 압축 해제 후 `sh start.sh`로 실행한다. 포트 충돌 시 `TUNIT_HTTP_PORT=18081 sh start.sh`를 사용한다. 새 계정 비밀번호는 수신자 환경에서 생성한다.
- 종료: 저장소 루트에서 `docker compose stop`. 데이터 보존 재실행: `docker compose up -d --wait --wait-timeout 300`.

## 생성·수정 파일

- `.dockerignore`, `compose.yaml`, `compose.amd64.yaml`
- `deploy/docker/backend.Dockerfile`, `web.Dockerfile`, `tools.Dockerfile`
- `deploy/docker/backend-entrypoint.sh`, `init-db.sh`, `init-secrets.cjs`, `Healthcheck.java`, `nginx.conf`
- `deploy/docker/check-source-copies.cjs`, `check.cjs`, `export-assessment.sh`, `bundle-start.sh`
- `deploy/docker/README.md`, `BUNDLE-README.md`
- `scripts/verification/docker-browser.cjs`
- `README.md`, `docs/submission/README.md`, `docs/README.md`, `docs/test-results.md`, `docs/ai-usage.md`
- `docs/superpowers/plans/2026-12-16-docker-assessment.md`
- `docs/verification/2026-12-16/docker-*.json`, `docker-*.png`
- 이번 기록, `docs/work-log/README.md`

## 근거와 한계

[종합 결과](../verification/2026-12-16/docker-summary.json) · [아키텍처/DB/포트](../verification/2026-12-16/docker-runtime.json) · [ARM HTTP](../verification/2026-12-16/docker-http-arm64.json) · [ARM Chrome](../verification/2026-12-16/docker-browser-arm64.json) · [AMD64 HTTP](../verification/2026-12-16/docker-http-amd64.json) · [AMD64 Chrome](../verification/2026-12-16/docker-browser-amd64.json).

- AMD64는 ARM 맥의 Docker 에뮬레이션에서 실행했다. 별도 물리 AMD64 호스트/교수 PC에서의 검사는 미실행이다.
- 교수의 특정 이미지·레지스트리·LMS 파일 크기/전달 형식은 미확인이다. 338MiB 파일 전달 가능 여부와 최종 Git 게시·영상·LMS 제출이 남아 있다.
- 승인 표지0/50·외부 실시간 검색/AI 기본OFF 정책을 보존했다. 외부 음악 공급자를 새로 검증하지 않았다.
- 비밀번호 파일은 private 볼륨/`.preview`에만 있고 공개 증거에는 없다. 실제 서비스 계정과 기존 개발/운영 DB는 사용하지 않았다.

## 한국어 커밋 메시지

```text
Docker 전체 실행 환경과 채점용 이미지 패키지 구축 및 실제 기능 검증
```
