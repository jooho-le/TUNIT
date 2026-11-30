# LIVE/FALL 백엔드 검증 매핑 — 2026-12-01

실제 임시 PostgreSQL의 JUnit 총 **159 PASS / FAIL0 / ERROR0 / SKIP0**. 기존123+신규36개 method이며 LIVE-20과 FALL-17은 같은 실제 HTTP 세션 검사를 공유한다. 아래37개 명세 ID는 모두 검사했다.

**주의:** LIVE-20의 표기 PASS는 실제 loopback Spring HTTP·PostgreSQL·외부 transport fixture의 결과다. 실제 인터넷 공급자 smoke는 아티스트 성공/곡 선택 보류의 PARTIAL이며 별도 표를 따른다. 프론트/브라우저는 이번 범위 밖이다.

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

## 한계

- MusicBrainz 외부 곡 실등록은 현재 실측에서 완료되지 않았다. 코드 경로·정확한 크레딧·동시성·롤백·기존 취향 연동은 fixture+실제 PostgreSQL+실제 HTTP로 검증했다.
- TheAudioDB V1 곡은 전체 참여자를 증명하지 못해 선택을 보류한다. 아티스트 fallback 등록은 실측 성공했다.
- 기본 live OFF. 기존8080/5173 서버와 실제 개발 DB를 교체·재시작·수정하지 않았다. 새 기능은 새 JAR와 승인된 환경으로 시작해야 한다.
- 새 외부 사진/표지/장르 권리 승인은 하지 않았다. 기존6명 사진·50곡/승인 표지0은 유지한다. 상업/앱스토어/다중 호스트 같은 NAT는 별도 조건을 검토해야 한다.
- 프론트 화면/검색 adapter/브라우저 E2E는 이번 미구현·미실행. generated.ts만 계약을 동기화했다.

증거: `.preview/live-search-2026-12-01/`의 backend-test.log·gradle-build/test-results/test·scenario-coverage.json·real-provider-smoke.json·real-provider-smoke-before-final-gate.json·frontend-type-build.log. 실제HTTP보고는 backend/build/reports/live-search-http.json. 모든 실제 smoke의 credential은 임시 메모리/삭제된 private cluster에만 존재하며 로그·Git에 저장하지 않았다.
