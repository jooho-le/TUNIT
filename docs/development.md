# 개발·검증 가이드

[루트 README](../README.md)에 Java21·Node20.19+·PostgreSQL16 설치 전제와 실제 실행 명령을 모았다. 현재 위치와 무관하게 저장소 루트를 기준으로 실행한다. 실제 비밀값은 환경변수/보호 파일에 주입한다.

## 모드와 계정

- 기본 `npm run dev`는 디자인용 mock. mock의 계정/선호는 브라우저 로컬 데이터다.
- 실제 기능은 `VITE_API_MODE=http`와 local Spring/전용 DB를 사용한다. 가입 후 별도 로그인이다.
- 가상 `@example.test` 이메일과 전용 비밀번호로 두 계정을 만든다. 각각5명·10곡·GENRE/MOOD1~3개를 저장하고 공개로 전환한다.
- 추천 → 관심 → 상대 수락 → 연결 → 채팅/공동 목록, 공개 프로필 팔로우 → 피드/좋아요/댓글 순서로 확인한다.
- 공개 JCloud는 별도 `assessment-http` 프로필과 테스트 계정이다. 최신 확장 코드도06ce60d 기준으로 반영했고 실제 외부13그룹을 검증했다.

## 자동 검사

```sh
bash backend/scripts/test-postgres.sh
npm test
npm run build
node contracts/generate-types.mjs --check
```

백엔드 스크립트는 기존 환경의 DB_URL을 사용하지 않고 자체 임시 SCRAM PostgreSQL을 생성한다. 테스트 fixture 초기화·실패 주입은 이 DB에서만 수행한다. 작업 끝에 자신이 시작한 클러스터만 제거한다.

검증 대상은 입력/권한/개인정보·상태 경합·FK/UNIQUE·트랜잭션 롤백·Flyway 재적용·API/타입 계약이다. 테스트 성공을 외부 공급자나 브라우저 성공으로 대신하지 않는다.

## 실제 브라우저 통합 검사

`scripts/verify-social-browser.py`는 **검증 전용** PostgreSQL·Spring·Vite를 임의 loopback 포트로 띄워 검수 카탈로그를 적재하고 Playwright로 화면과 API를 연결한다. 기존 개발 DB/5173/8080/JCloud를 재시작하지 않는다. 자신이 시작한 프로세스는 finally에서 종료한다. JDK21·PostgreSQL 개발 도구·빌드된 JAR·Chrome·Playwright가 필요하다.

```sh
# 선택: 설치된 Playwright 모듈 경로를 지정하거나 Node에 playwright를 준비
# export TUNIT_PLAYWRIGHT_MODULE=/absolute/path/to/playwright
# export TUNIT_CHROME_PATH=/absolute/path/to/chrome
python3 scripts/verify-social-browser.py
```

증거는 `docs/verification/2026-12-08/`와 `docs/report-assets/`의 설명된 캡처에 기록한다. 실제 사용자 데이터는 넣지 않는다. 프론트 오류가 보이거나 API와 DB 상태가 다르면 PASS로 기록하지 않는다.

## 수정과 배포

OpenAPI를 바꾸면 `node contracts/generate-types.mjs`로 타입을 생성한다. V1~V4를 고치지 않고 새 변경은 V5 이후 migration으로 더한다. 이번 V5는 기존 UUID·계정·선호를 수정하지 않는다.

커밋/푸시/병합/배포는 별도 승인 범위다. 채점 재배포 절차는 [운영 안내](../deploy/jcloud/assessment/README.md), 브랜치는 [Git 흐름](git-workflow.md)을 따른다.
