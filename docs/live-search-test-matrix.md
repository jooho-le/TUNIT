# LIVE/FALL 백엔드 검증 매핑 — 2026-12-01

**2026-12-05 후속:** 실제 MusicBrainz 직접 Recording 검색→정확 조회→resolve/PG 저장·UUID 재사용이 PASS했다. MB/AudioDB 아티스트도 PASS, 실제 공급자7요청 모두200이다. AudioDB 단독 곡 크레딧은 보류 유지. [새 실제 증거/미검증 범위](work-log/2026-12-05-real-provider-connection.md). 아래169개 회귀/503 결과는 12월1일 당시 이력이다.

최신 임시 PostgreSQL의 JUnit 총 **169 PASS / FAIL0 / ERROR0 / SKIP0**. 최초159개에 Recording/fallback 회귀10개를 추가했다. 기존 LIVE-20과 FALL-17은 같은 실제 HTTP 세션 검사를 공유한다. 아래37개 명세 ID의 검사를 모두 유지했다.

**주의:** LIVE-20의 PASS는 실제 loopback Spring HTTP·PostgreSQL·외부 transport fixture의 결과다. 최신 실제 인터넷 검사는 **곡 교차 검증/등록 PASS, MusicBrainz 직접 Recording 검색은503으로 미완료**이며 전체 판정은 PARTIAL이다. 프론트/브라우저는 이번 범위 밖이다.

| 명세 ID | JUnit/검증 소스 | 결과 |
| --- | --- | --- |
| LIVE-01 | LiveCatalogTest.LIVE01ExistingCatalogGetIsUnchangedAndNeverCallsProvider() | PASS |
| LIVE-02 | LiveCatalogTest.LIVE02EnoughLocalArtistsReturnLocalOnly() | PASS |
| LIVE-03 | LiveCatalogTest.LIVE03ExternalCandidatesCarryRealProviderIdentityWithoutWrites() | PASS |
| LIVE-04 | LiveCatalogTest.LIVE04SameTitleDifferentRecordingsAndVersionsRemainSeparate() | PASS |
| LIVE-05 | LiveCatalogTest.LIVE05DuplicateProviderIdsPreferExistingLocalUuid() | PASS |
| LIVE-06 | LiveCatalogTest.LIVE06InvalidQueriesNeverCallProviderAndSqlMetacharactersAreBound() | PASS |
| LIVE-07 | LiveCatalogTest.LIVE07TokenForgeryOtherUserExpiryAndReplay() | PASS |
| LIVE-08 | LiveCatalogTest.LIVE08UnselectedArtistAndTrackSearchesNeverWriteAnyCatalogOrPreference() | PASS |
| LIVE-09 | LiveCatalogTest.LIVE09ArtistSelectionIsIdempotentAndDoesNotCreatePreferences() | PASS |
| LIVE-10 | LiveCatalogTest.LIVE10TrackSelectionPersistsExactCreditsWithoutInventedFeatured() | PASS |
| LIVE-11 | LiveCatalogTest.LIVE11DifferentProvidersAndSameNamesNeverMergeAndMismatchedIdRejects() | PASS |
| LIVE-12 | LiveCatalogTest.LIVE12ConcurrentSelectionsHaveOneRowAndOneUuid() | PASS |
| LIVE-13 | LiveCatalogTest.LIVE13ProviderFailureAndDatabaseFailureLeaveNoPartialRows() | PASS |
| LIVE-14 | LiveCatalogTest.LIVE14OnlyReviewedLocalMediaIsExposedAndExternalUrlsAreNeverTrusted() | PASS |
| LIVE-15 | LiveCatalogTest.LIVE15UnreviewedGenresMoodAndLinksAreNotImported() | PASS |
| LIVE-16 | LiveCatalogTest.LIVE16SessionAndCsrfPoliciesAndStrictBodyRemainEnforced() | PASS |
| LIVE-17 | LiveCatalogTest.LIVE17ResolvedUuidsWorkWithExistingTastePutAndRecommendations() | PASS |
| LIVE-18 | LiveCatalogTest.LIVE18NewFourApiPathsAndGeneratedSchemasAgree() | PASS |
| LIVE-19 | LiveCatalogTest.LIVE19ExistingFlywayTablesAndIdentitySurviveSearchAndResolve() | PASS |
| LIVE-20 | LiveHttpTest.LIVE20_FALL17RealHttpSessionResolveTasteAndRecommendationWithoutTouchingDevelopmentDb() | PASS |
| FALL-01 | LiveFallbackTest.FALL01LocalEnoughSkipsBothProviders() | PASS |
| FALL-02 | LiveFallbackTest.FALL02MusicBrainzPreservesKoreanCreditsAndVersions() | PASS |
| FALL-03 | LiveFallbackTest.FALL03Search503IsSeparateFromSuccessfulIdLookup() | PASS |
| FALL-04 | LiveFallbackTest.FALL04MusicBrainz503UsesAudioDbArtistWithPartialStatus() | PASS |
| FALL-05 | LiveFallbackTest.FALL05AudioDbTrackUsesOnlySuppliedArtistAndTitle() | PASS |
| FALL-06 | LiveFallbackTest.FALL06TitleOnlyNeverInventsAudioDbArtist() | PASS |
| FALL-07 | LiveFallbackTest.FALL07BothProvidersFailAndLocalDataSurvives() | PASS |
| FALL-08 | LiveFallbackTest.FALL08SuccessfulEmptyResponsesAreNotAnOutage() | PASS |
| FALL-09 | LiveFallbackTest.FALL09SharedFileBudgetCoordinatesInstancesAndRejectsUnsafeHosts() | PASS |
| FALL-10 | LiveFallbackTest.FALL10ConcurrentIdenticalQueriesCoalesceAndRapidDistinctQueriesAreLimited() | PASS |
| FALL-11 | LiveFallbackTest.FALL11PositiveAndNegativeTtlsExpireAndMemoryIsBounded() | PASS |
| FALL-12 | LiveFallbackTest.FALL12RetryAfter120OpensCircuitWithoutWaitingOnWebThread() | PASS |
| FALL-13 | LiveFallbackTest.FALL13TransportFaultsAndHttpErrorsReturnSafeLocalFallback() | PASS |
| FALL-14 | LiveFallbackTest.FALL14CacheLossExpiryOrLookupOutageCannotWrite() | PASS |
| FALL-15 | LiveFallbackTest.FALL15AudioDbSingleArtistDoesNotProveCompleteCredits() | PASS |
| FALL-16 | LiveFallbackTest.FALL16UnapprovedMediaIsNullAndSsrfRedirectsNeverFollowed() | PASS |
| FALL-17 | LiveHttpTest.LIVE20_FALL17RealHttpSessionResolveTasteAndRecommendationWithoutTouchingDevelopmentDb() | PASS |

## 실제 외부 공급자 + 실제 HTTP smoke (fixture 아님)

별도 임시 PostgreSQL/무작위포트 Spring에서 실제 session·CSRF로 실행했다. GET 이후 catalog 행수 무변경, 선택 POST의 providerId/UUID 저장, 재선택 동일UUID, resolve가 user_*를 건드리지 않음을 DB 조회로 확인했다. 각 실행이 만든 서버/클러스터만 종료·삭제했다.

| 실행 | Artist | Track | 판정 |
| --- | --- | --- |
| 최초 smoke | MusicBrainz 검색200/원본IDcc197bad-dc9c-440d-a5b5-d52ba2e14234→resolve200·같은UUID 재사용 | MusicBrainz UNAVAILABLE→TheAudioDB 후보1, CREDITS_REVIEW_REQUIRED·선택불가 | **PARTIAL**, 실제 외부 곡 등록 미검증 |
| 2차 smoke(Retry-After 보완본) | MusicBrainz UNAVAILABLE→TheAudioDB id111239 검색/정확ID lookup→resolve200·재선택 UUID 동일 | MusicBrainz UNAVAILABLE→TheAudioDB 후보1, 전체크레딧 미확인으로선택보류 | **PARTIAL**, 실제 외부 곡 등록 미검증 |

두 실행 모두 검색 GET DB 쓰기0. 최종 임시DB는 아티스트1·곡0·user_artists/user_tracks0. 실패한 MusicBrainz의 실제 원인을 HTTP503/TLS 등으로 단정하지 않았고 provider status만 기록했다. TheAudioDB의 idArtist를 전체 creditsComplete=true로 위장하지 않았다. 더 많은 호출을 반복해 성공을 유도하지 않았다.

실제 HTTP fixture 검사는5아티스트/10곡 resolve→기존PUT COMPLETE→다시GET 유지→다른 공개사용자의 추천점수1.0을 확인했다. 해당 GENRE/MOOD는 **격리 DB의 명시적인 fixture 태그**이며 실제 개발 DB에 넣지 않았다.

## 후속 Recording 검토 — 최신 실제 공급자 결과

GitHub dev `e345429`와 동일한 backend에서 시작했다. 기존159개+`LiveRecordingReviewTest`10개가 PASS다. 추가 검사는 선택불가/부족분 fallback·LOCAL 중복·검증 후보 우선·전체 FEATURED 크레딧/멱등 저장·캐시 재사용·ID/제목/PRIMARY/그룹/크레딧 불일치·링크 누락·장애/공유 예산·429·503 Retry-After 후 캐시 재검증·추가 lookup1건 상한을 포함한다.

실제 마지막 실행은 fixture를 쓰지 않은 별도 Spring/임시 PostgreSQL이다. **외부 요청5건**, 검색 GET3회(서로 다른 공개 질의2개+같은 질의의 캐시 후속1회), resolve POST2회(두 번째는 동일 UUID 반환)였다.

| 단계 | 실제 결과 | 판정 |
| --- | --- | --- |
| 가수+제목 Recording 검색 | MB503 Retry-After1초, AudioDB200 | 직접 MB 검색 미완료 |
| 최초 교차 검증 | Retry-After 동안 circuit skip·외부 추가 호출0·토큰 없음 | 정상 차단 |
| 2.2초 후 같은 GET | MB검색/AudioDB검색 모두 cache HIT, 정확 Recording200 | 교차 검증 PASS |
| 검증한 MusicBrainz 후보 선택 | `POST /catalog/resolve/tracks`200, 별도 정확 Recording 조회200 | PASS |
| DB 원본 확인 | MUSICBRAINZ/Recording `729cf505-94eb-4fbe-bc76-cbae44cff091`, UUID `4b3d8df9-8eac-432e-bd02-b099dd136fe7`, 전체 artist-credit1건 저장·DTO 일치 | PASS |
| 같은 token 재선택 | 같은 UUID·중복 등록 없음 | PASS |
| 별도 제목만 Recording 검색 | MB503, AudioDB UNSUPPORTED_QUERY·임의 가수 없음 | 직접 MB 검색 미완료 |

각 검색 GET catalog 쓰기0. 최종 격리 DB는 artists1/tracks1, user_artists0/user_tracks0, Flyway1/2/3. 생성한 Spring/PG만 종료하고 임시 credential을 삭제했다. 실제 개발8080/5173/15432는 기존 PID를 유지한다. 직접 MB 검색과 성공한 교차 검증 경로를 합쳐 전체 PASS로 표시하지 않는다. 마지막 opt-in script 종료코드2(PARTIAL).

TheAudioDB 원래 곡은 여전히 CREDITS_REVIEW_REQUIRED다. 검증된 후보는 전체 credits를 MusicBrainz에서 받아 별도의 MUSICBRAINZ 원본으로 저장하며, AudioDB 숫자 ID나 단일 참여자를 MBID/전체 크레딧으로 위장하지 않는다. 실제 표본의 featured0명을 임의 생성하지 않았으며 다중 FEATURED는 fixture 회귀로만 확인했다.

## 한계

- MusicBrainz **직접 Recording 검색→선택→등록**은503으로 미완료다. 정확 Recording 조회와 교차 검증 후보 실등록만 성공했다. 반복 요청으로 성공을 유도하지 않았다.
- TheAudioDB V1 단독 곡 등록, MBID가 없거나 틀린 곡, 정확 조회가 실패하거나 해당 release-group이 조회 목록에 없는 곡은 계속 보류한다. MusicBrainz까지 모두 장애일 때 선택 가능한 새 곡을 보장할 수 없다.
- 실제 다중 FEATURED 곡과 실제 외부5명/10곡의 취향 완료는 이번 소량 실측에서 수행하지 않았다. 전체크레딧·동시성·롤백·기존 PUT/추천 연동은 fixture+실제 PostgreSQL+실제 HTTP로 구분 검증했다.
- 기본 live OFF. 기존8080/5173 서버와 실제 개발 DB를 교체·재시작·수정하지 않았다. 새 기능은 새 JAR와 승인된 환경으로 시작해야 한다.
- 새 외부 사진/표지/장르 권리 승인은 하지 않았다. 기존6명 사진·50곡/승인 표지0은 유지한다. 상업/앱스토어/다중 호스트 같은 NAT는 별도 조건을 검토해야 한다.
- 프론트 화면/검색 adapter/브라우저 E2E는 이번 미구현·미실행. generated.ts만 계약을 동기화했다.

후속 검토에서는 frontend/와 contracts/ 변경0이다. API의 공개 필드/타입이 바뀌지 않아 기존 계약 통합 검사를 유지했다. 신규 증거는 `.preview/recording-review-2026-12-01/backend-test.log`, `gradle-build/test-results/test/`, `real-recording-smoke.json`, `real-spring.log`. 최초 실제 실행(후속 요청 전)의 보류 결과는 `real-recording-before-retry-hint.json`으로 보존했다. 실행 스크립트는 `backend/scripts/verify-live-recording.py`다.

증거: `.preview/live-search-2026-12-01/`의 backend-test.log·gradle-build/test-results/test·scenario-coverage.json·real-provider-smoke.json·real-provider-smoke-before-final-gate.json·frontend-type-build.log. 실제HTTP보고는 backend/build/reports/live-search-http.json. 모든 실제 smoke의 credential은 임시 메모리/삭제된 private cluster에만 존재하며 로그·Git에 저장하지 않았다.
