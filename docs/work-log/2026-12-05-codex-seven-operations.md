# Notion Codex 개발 7개 항목 구현·검증

- 날짜: 2026-12-05(KST)
- 요청: TUNIT 작업 트래커의 작업 구분이 Codex 개발인 항목 전체 개발.
- 기준: backend `210e9aad959e2db4d32ee18b6a9f2feb02f6735d`, 시작 시 최신 원격 dev와 동일·미커밋0. 브랜치 전환/커밋/푸시/병합 없음.
- 정본: 트래커37개 전체 행에서 확인한 7개 페이지의 2026-12-05 재검수 절. [문서별 링크와 판정](../operations-verification.md).

## 변경 내용

1. 서버 전용 Vite proxy target과 격리 PostgreSQL/Spring/Vite/Chrome 검증 환경. 실제 사용자 DB·기존 포트/세션 보존.
2. 400ms DB 검색·페이지·명시적 외부 제출·Abort/최신 응답·중복 방지·원본 resolve 후 UUID 선택. 서버 retry 시간/후보 만료/HTTP200 내부 장애 구분.
3. 안전한 오류 문구와 JSON/DTO 검사·GET 상태 재확인, 응답 유실 뒤 쓰기 자동 재전송 금지. 비밀번호 초기화·실제 render 예외 수정.
4. 슬라이딩 사용자 예산·공급자429 TTL·resolve503 Retry-After/OpenAPI 보완. 기존 UUID/크레딧/추천/관리자 수집 및 제한 유지.
5. prod env 안전 실패·metadata 로그 허용 목록·UTC rolling·공급자 WARN 억제·관리자 실행 집계. Nginx/systemd/private env/전용 로그 보관 템플릿·검사기와 운영 안내.
6. 실제 HTTP 성능 전후 1/5/10VU·pool 관측, live fixture 캐시/제한/timeout 분리 측정. 비밀값 없는 결과 JSON 보존.

CSS·색·폰트·라운드·레이아웃·이미지·기존 migration은 변경하지 않았다. CSS 빌드 해시는 기존 index-BJzr1yFe.css와 동일하다. IDE가 중간에 추가한 `.vscode/settings.json`의 Java 설정은 이 작업과 무관하며 그대로 보존했다. 실제 Notion 상태/본문은 수정하지 않았다.

## 검증 결과

| 명령/검사 | 실제 결과 |
| --- | --- |
| backend/scripts/test-postgres.sh | 191 PASS·FAIL0/ERROR0/SKIP0, bootJar PASS, 임시 PostgreSQL 정리 |
| npm test / npm run build | 115 PASS/15파일 / PASS |
| operations.py --browser | 실제 HTTP/PG/Chrome 10개 그룹·17개 캡처 PASS, JS오류0; 외부 transport fixture |
| operations.py --performance | 1/5/10VU 각10초 워밍업+60초 전후 PASS, 10VU 후 p95최대38.15ms·오류0 |
| operations.py --performance --performance-concurrency 10 | 45,430정상 요청·오류0, JDBC 연결 peak10/active3·57관측 |
| operations.py --live-metrics | 정상 miss/hit·제한/503 cache 각100표본 PASS; 독립timeout4표본 BLOCKED |
| prod_smoke.py / deploy_test.py | prod JAR 3검사그룹 PASS / 5 PASS, 실제0750/0640·안전 실패·쿠키 속성 |
| operations.py 최종 HTTP/비밀값 검사 | 실제 Vite 제공 모듈·production JS·Spring/Vite 로그의 임시 비밀값 노출0 |
| 계약/배포 경계 | 타입 생성 재실행 차이0, 운영JAR 검증fixture클래스0, git diff --check PASS |

기존 ErrorBoundary·관심 생성/연결 해제의 GET 복구는 재사용했다. 실제 쓰기를 서버에 전달한 뒤 브라우저 응답만 끊어 GET 정합성과 각 쓰기1회를 검증했다. 400/403/404/409/429/5xx·빈 값/잘못된 JSON·200 PARTIAL 응답은 명시적인 fault fixture이며 실제 공급자 성공과 구분했다. 첫 browser controlled switch 검사 타이밍, gateway UNAVAILABLE 캐시 변경, artist→track DTO 재사용 문제는 수정 후 관련 검사를 재실행했다. 실패한 예전 browser 실행을 최종 PASS 근거로 쓰지 않았다.

## 미검증·남은 사항

- Nginx 바이너리와 Docker 실행 환경이 없어 nginx -t/실제 proxy·SPA/upstream·native error 로그 테스트 BLOCKED. 예시/정적 검사만 수행.
- 실제 JCloud/도메인/TLS/운영 secret·systemd 설치·외부 접속은 BLOCKED. 임의 배포/서비스 활성화·전역 로그 설정 변경 없음.
- 독립 timeout 표본은100개 기준 미달4개다. 회로 차단/캐시 응답을 새 timeout으로 계산하거나 제한을 제거하지 않았다. 통계 PASS 아님.
- 이번 작업은 실공급자 호출/추가 이미지 확보/AI/회원탈퇴/초대 철회를 하지 않았다. 기존 지속 개발 DB의 표지/태그 문제는 해결됐다고 보고하지 않는다.
- 사용한 임시 PostgreSQL과 Spring/Vite/Chrome 프로세스는 각 검증 finally에서 종료. 운영 검증 전체 완료로 Notion 상태를 바꾸지 않았다.

## 관련 파일

- [.gitignore](../../.gitignore)
- [README.md](../../README.md)
- [backend/.env.example](../../backend/.env.example)
- [backend/README.md](../../backend/README.md)
- [backend/build.gradle](../../backend/build.gradle)
- [backend/src/main/java/com/tunit/TunitApplication.java](../../backend/src/main/java/com/tunit/TunitApplication.java)
- [backend/src/main/java/com/tunit/common/api/ApiRequestLogFilter.java](../../backend/src/main/java/com/tunit/common/api/ApiRequestLogFilter.java)
- [backend/src/main/java/com/tunit/common/error/ApiErrorResponse.java](../../backend/src/main/java/com/tunit/common/error/ApiErrorResponse.java)
- [backend/src/main/java/com/tunit/common/error/ApiExceptionHandler.java](../../backend/src/main/java/com/tunit/common/error/ApiExceptionHandler.java)
- [backend/src/main/java/com/tunit/common/error/BusinessException.java](../../backend/src/main/java/com/tunit/common/error/BusinessException.java)
- [backend/src/main/java/com/tunit/common/logging/LifecycleLog.java](../../backend/src/main/java/com/tunit/common/logging/LifecycleLog.java)
- [backend/src/main/java/com/tunit/common/logging/OperationalLogFilter.java](../../backend/src/main/java/com/tunit/common/logging/OperationalLogFilter.java)
- [backend/src/main/java/com/tunit/config/ProductionEnvironment.java](../../backend/src/main/java/com/tunit/config/ProductionEnvironment.java)
- [backend/src/main/java/com/tunit/music/importing/CatalogImportCli.java](../../backend/src/main/java/com/tunit/music/importing/CatalogImportCli.java)
- [backend/src/main/java/com/tunit/music/live/CatalogResolveService.java](../../backend/src/main/java/com/tunit/music/live/CatalogResolveService.java)
- [backend/src/main/java/com/tunit/music/live/LiveProviderGateway.java](../../backend/src/main/java/com/tunit/music/live/LiveProviderGateway.java)
- [backend/src/main/java/com/tunit/music/live/UnifiedCatalogSearchService.java](../../backend/src/main/java/com/tunit/music/live/UnifiedCatalogSearchService.java)
- [backend/src/main/java/com/tunit/music/live/UserSearchBudget.java](../../backend/src/main/java/com/tunit/music/live/UserSearchBudget.java)
- [backend/src/main/resources/application-prod.yml](../../backend/src/main/resources/application-prod.yml)
- [backend/src/main/resources/logback-spring.xml](../../backend/src/main/resources/logback-spring.xml)
- [backend/src/test/java/com/tunit/foundation/OperationalLoggingTest.java](../../backend/src/test/java/com/tunit/foundation/OperationalLoggingTest.java)
- [backend/src/test/java/com/tunit/foundation/OperationsPolicyTest.java](../../backend/src/test/java/com/tunit/foundation/OperationsPolicyTest.java)
- [backend/src/test/java/com/tunit/foundation/ResolveRetryContractTest.java](../../backend/src/test/java/com/tunit/foundation/ResolveRetryContractTest.java)
- [backend/src/test/java/com/tunit/verification/VerificationApplication.java](../../backend/src/test/java/com/tunit/verification/VerificationApplication.java)
- [contracts/backend-foundation.openapi.json](../../contracts/backend-foundation.openapi.json)
- [deploy/README.md](../../deploy/README.md)
- [deploy/env/tunit.env.example](../../deploy/env/tunit.env.example)
- [deploy/log_maintenance.py](../../deploy/log_maintenance.py)
- [deploy/logrotate/tunit.example](../../deploy/logrotate/tunit.example)
- [deploy/nginx/tunit.conf.example](../../deploy/nginx/tunit.conf.example)
- [deploy/systemd/tunit-log-maintenance.service.example](../../deploy/systemd/tunit-log-maintenance.service.example)
- [deploy/systemd/tunit-log-maintenance.timer.example](../../deploy/systemd/tunit-log-maintenance.timer.example)
- [deploy/systemd/tunit.service.example](../../deploy/systemd/tunit.service.example)
- [deploy/validate_env.py](../../deploy/validate_env.py)
- [docs/README.md](../../docs/README.md)
- [docs/operations-verification.md](../../docs/operations-verification.md)
- [docs/test-results.md](../../docs/test-results.md)
- [docs/verification/2026-12-05/browser.json](../../docs/verification/2026-12-05/browser.json)
- [docs/verification/2026-12-05/environment.json](../../docs/verification/2026-12-05/environment.json)
- [docs/verification/2026-12-05/http-smoke.json](../../docs/verification/2026-12-05/http-smoke.json)
- [docs/verification/2026-12-05/live-fixture.json](../../docs/verification/2026-12-05/live-fixture.json)
- [docs/verification/2026-12-05/performance-after.json](../../docs/verification/2026-12-05/performance-after.json)
- [docs/verification/2026-12-05/performance-before.json](../../docs/verification/2026-12-05/performance-before.json)
- [docs/verification/2026-12-05/pool-followup.json](../../docs/verification/2026-12-05/pool-followup.json)
- [docs/verification/2026-12-05/prod.json](../../docs/verification/2026-12-05/prod.json)
- [frontend/.env.example](../../frontend/.env.example)
- [frontend/src/api/client-errors.test.ts](../../frontend/src/api/client-errors.test.ts)
- [frontend/src/api/client.ts](../../frontend/src/api/client.ts)
- [frontend/src/api/http.test.ts](../../frontend/src/api/http.test.ts)
- [frontend/src/api/http.ts](../../frontend/src/api/http.ts)
- [frontend/src/api/types.ts](../../frontend/src/api/types.ts)
- [frontend/src/components/CatalogSearchFeedback.tsx](../../frontend/src/components/CatalogSearchFeedback.tsx)
- [frontend/src/features/auth/Auth.tsx](../../frontend/src/features/auth/Auth.tsx)
- [frontend/src/features/taste/Onboarding.tsx](../../frontend/src/features/taste/Onboarding.tsx)
- [frontend/src/hooks/useCatalogSearch.test.tsx](../../frontend/src/hooks/useCatalogSearch.test.tsx)
- [frontend/src/hooks/useCatalogSearch.ts](../../frontend/src/hooks/useCatalogSearch.ts)
- [frontend/vite.config.ts](../../frontend/vite.config.ts)
- [scripts/verification/browser.mjs](../../scripts/verification/browser.mjs)
- [scripts/verification/deploy_test.py](../../scripts/verification/deploy_test.py)
- [scripts/verification/operations.py](../../scripts/verification/operations.py)
- [scripts/verification/prod_smoke.py](../../scripts/verification/prod_smoke.py)

## 한국어 커밋 메시지

```text
노션 개발 항목의 검색·오류 복구와 운영 검증 기반 구축
```

실제 커밋/업로드는 하지 않았다. 후속 순서: Nginx 격리 실행 검증→독립timeout 통계 보완→운영자의 실제 인프라/secret 준비→명시 승인 후 배포/외부 브라우저 검증.
