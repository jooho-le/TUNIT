# 2026-12-01 실시간 외부 음악 검색·선택 확정 백엔드

## 요청·정본·시작 상태

노션 진행중 두 문서의12월1일 개정본을 정본으로 실시간 검색2개·resolve2개 API, 공급자/중복/캐시/제한/장애 대체/기존 취향 PUT·OpenAPI·LIVE/FALL을 구현한다. 프론트 화면/디자인은 범위 밖이다.

- [검색 정본](https://app.notion.com/p/427d062130a981e99051fe625efec90d): 수정2026-11-30T15:28:22.175Z.
- [장애 정본](https://app.notion.com/p/427d062130a981bbb1a7c9cf71a16be1): 수정2026-11-30T15:28:24.382Z. 두 본문 끝까지 읽었고 둘 다 상태 진행중이다.
- origin/dev=origin/backend=로컬backend **d4c5ae3**, 미커밋0. 해당 backend에서 작업했다. main/브랜치 전환/병합/커밋/푸시/worktree/Notion 수정 없음.
- 기존8080 java·5173 Vite와 실제 개발 DB/인증 파일/세션을 보존했다. 기존 서버 JAR를 덮지 않도록 모든 Gradle 산출물을 `.preview/live-search-2026-12-01/gradle-build/`로 분리했다.

## 구현 내용과 정책 대조

[정본과 기존 정책 충돌·해결](../live-search-design-review.md), [신규4개 API·프론트 연결/설정](../../backend/catalog/live-search.md), [37개 ID 검증 매핑](../live-search-test-matrix.md).

- 기존30개 작업 유지 + 신규 search2 GET/resolve2 POST. GET은 catalog/선호에 쓰기0, local-first·합산20·정규화2~100자·LIKE 파라미터/이스케이프.
- MusicBrainz Artist/Recording 검색·정확ID lookup, TheAudioDB 이름 검색/artist+track 조건부 대체/Artist 정확ID lookup. 관리자용 긴 backoff를 웹에 사용하지 않는다.
- 정상300초/실패30초·1000항목 cache, single-flight100개 상한, 사용자6회/슬라이딩분+burst2.32바이트 opaque token·hash key·사용자/종류 바인딩·600초·10000상한, 손실/만료/위조409.
- 공유 outbound file budget으로 같은 호스트/사용자의 CLI/웹이 MB1.1초·AudioDB2.1초 및 Retry-After를 공유한다. 웹 timeout3000ms/총6000ms, 재시도/sleep0,429날짜/숫자skip·3연속실패30초 circuit. 다중 호스트 같은NAT는 단일worker/공유디렉터리 조건이며 JVM만으로 전역보장하지 않는다.
- 외부 lookup은 DB transaction 밖, 확인된 정체성만 기존 CatalogWriter와 같은 advisory lock/unique 아래 짧은 원자적 등록. 동일 source/external_id는 같은 UUID. 관리자 Approval/creditsComplete를 위조하지 않는다. user_*는 기존 PUT만 변경한다.
- TheAudioDB 단일 idArtist는 전체 credits가 아니라 곡은 CREDITS_REVIEW_REQUIRED/selectable=false. MB Recording은 ID·제목·버전·release·artist-credit를 재검증한다. 권리 미승인 이미지/genre는 null/빈 배열, 기존 안전한 DB 이미지만 반환한다.
- public 상태 enum/Retry-After·4개 신규 표준 오류·OpenAPI34개·generated TS를 동기화했다. query/원문/UA/키/토큰/쿠키는 로그에 넣지 않는다.

## 실제 검증

| 실행 | 실제 결과 |
| --- | --- |
| 전체 임시 PostgreSQL·bootJar | **159 PASS/FAIL0/ERROR0/SKIP0**, 최종 build PASS |
| LIVE01~20/FALL01~17 | **37개 ID 검사**, 신규36개JUnit method(LIVE20/FALL17 실제HTTP 검사 공유) |
| 실제 HTTP 세션·CSRF·DB | **PASS**, 외부 transport만명시적fixture.5/10 resolve→기존PUT COMPLETE→조회유지→추천1.0 |
| 실제 공급자 smoke 1차 | MB Artist 검색/lookup/resolve200·UUID 재사용. Track은MB실패→AD후보·전체credit미확인 보류 |
| 2차 JAR 실 공급자 smoke | MB실패→AD Artist 검색/정확ID lookup/resolve200·UUID 재사용. Track은AD후보1·선택보류. **PARTIAL** |
| 실제 검색 무쓰기/resolve 선호 무쓰기 | **PASS**, 최종 smoke DB artists1/tracks0/user_artists0/user_tracks0 |
| API/생성타입·TypeScript build·공백 | **PASS**, 기존30+신규4, React 소스 diff0 |
| 운영/사용자 개발 DB·기존8080/5173 | **미수정/미재시작**, 임시 서비스/클러스터만 종료·삭제 |
| 실제 React/브라우저 연결 | **미구현·미실행(범위 밖)** |

실제 외부곡의 검색→등록은 이번 인터넷 실측에서 성공하지 못했다. 이를 fixture 성공으로 덮지 않았다. MusicBrainz의 실측 UNAVAILABLE 원인을503/TLS 등으로 단정하지 않았고,TheAudioDB creditsComplete를 거짓으로 채우지 않았다. 두 번의 smoke는 중간 보완 전/최종JAR 검증이며, 이후 성공을 유도하는 반복 요청은 하지 않았다.

초기 컴파일의 timeout 변수명 충돌을 수정했다. 첫 전체 검사의 롤백 fixture가 외부MBID와 내부UUID를 혼동해159개 전 단계에서1건 실패했고 조건을 바로잡았다. 이후 최종159개가 통과했다. 공유 Retry-After/정확1.1·2.1초 경계/DTO-OpenAPI property 검사를 보완한 최종 실행도159개 PASS다.

증거는 `.preview/live-search-2026-12-01/`의 backend-test.log·gradle-build/test-results/test·real-provider-smoke.json·real-provider-smoke-before-final-gate.json·scenario-coverage.json·frontend-type-build.log, 실제HTTP fixture보고는 `backend/build/reports/live-search-http.json`이다. 임시 자격증명은 생성한 클러스터와 함께 삭제했고 로그/Git에 출력하지 않았다.

## 미완료·배포 한계

- 실제 MusicBrainz 곡 등록 실측, TheAudioDB 곡의 전체 크레딧 검수, 새 이미지/커버·보조장르 이용권한은 미완료다. 기존6명 사진·50곡/표지0·실제개발DB GENRE/MOOD0을 자동 변경하지 않았다.
- 실제 HTTP COMPLETE 검사의 태그는 격리DB의 fixture만 사용했다. 사용자 개발DB에 임의 태그를 넣지 않았다.
- 상업/앱스토어 출시 조건은 별도 검수. 무료 키123/비상업 API 접근 성공은 이미지 권리 취득이 아니다.
- 기본 live OFF. 기존8080은 이전JAR를 계속 쓰며 새4개 API를 배포했다고 보고하지 않는다. 승인된 새 프로세스에서 가이드의 CATALOG_LIVE_*·실제 UA를 설정해야 한다.
- 프론트 화면/http.ts 검색adapter/addArtist/addTrack은 변경하지 않았다. 이후 단계에서 새 계약에 맞춰 LOCAL UUID와 EXTERNAL token을 구분해 연결한다.

그 후 명세대로 외부 요청 limit을 DB 부족분으로 제한하고, 해당 요청 크기(limit19) 검사까지 포함한 마지막159개 회귀를 확인했다. 실제 smoke 두 건은 로컬0인 상황이어서 요청 크기가 동일한 경로지만, 마지막의 이 작은 변경 후 인터넷 재호출은 하지 않았다.

## 변경 파일

아래 목록의 프론트 변경은 생성타입1개뿐이다. 기존Flyway·Entity·TasteService·추천·사진/수동 manifest·SecurityConfig는 무수정이다.

- `README.md`
- `backend/.env.example`
- `backend/README.md`
- `backend/catalog/resilience.md`
- `backend/src/main/java/com/tunit/common/error/ErrorCode.java`
- `backend/src/main/java/com/tunit/music/importing/MusicBrainzClient.java`
- `backend/src/main/java/com/tunit/music/importing/ProviderHttp.java`
- `backend/src/main/resources/application.yml`
- `contracts/README.md`
- `contracts/backend-foundation.openapi.json`
- `docs/README.md`
- `docs/api-spec.md`
- `docs/test-results.md`
- `docs/work-log/README.md`
- `frontend/src/api/generated.ts`
- `backend/catalog/live-search.md`
- `backend/src/main/java/com/tunit/music/importing/SharedProviderBudget.java`
- `backend/src/main/java/com/tunit/music/live/BoundedExpiryCache.java`
- `backend/src/main/java/com/tunit/music/live/CandidateTokenStore.java`
- `backend/src/main/java/com/tunit/music/live/CatalogRegistration.java`
- `backend/src/main/java/com/tunit/music/live/CatalogResolveService.java`
- `backend/src/main/java/com/tunit/music/live/ExternalCatalogSearchController.java`
- `backend/src/main/java/com/tunit/music/live/LiveCatalogProperties.java`
- `backend/src/main/java/com/tunit/music/live/LiveCatalogTypes.java`
- `backend/src/main/java/com/tunit/music/live/LiveProviderConfig.java`
- `backend/src/main/java/com/tunit/music/live/LiveProviderGateway.java`
- `backend/src/main/java/com/tunit/music/live/LiveProviderTransport.java`
- `backend/src/main/java/com/tunit/music/live/LiveQuery.java`
- `backend/src/main/java/com/tunit/music/live/LocalCatalogAccess.java`
- `backend/src/main/java/com/tunit/music/live/MusicProviderSearchAdapter.java`
- `backend/src/main/java/com/tunit/music/live/UnifiedCatalogSearchService.java`
- `backend/src/main/java/com/tunit/music/live/UserSearchBudget.java`
- `backend/src/test/java/com/tunit/foundation/LiveCatalogTest.java`
- `backend/src/test/java/com/tunit/foundation/LiveFallbackTest.java`
- `backend/src/test/java/com/tunit/foundation/LiveHttpTest.java`
- `backend/src/test/java/com/tunit/foundation/LiveSearchFixture.java`
- `docs/live-search-design-review.md`
- `docs/live-search-test-matrix.md`
- `docs/work-log/2026-12-01-live-search-backend.md`

## 한국어 커밋 메시지

`feat: 실시간 음악 검색과 후보 확정·장애 대체 백엔드 구현`

실제 commit/push/merge/deploy는 하지 않았다.
