# 실시간 Recording 검토·크레딧 교차 검증·fallback 보완

날짜: 2026-12-01. 요청: 최신 dev의 기존 실시간 검색 구현을 유지하고 실제 Recording 검색/선택/정확 조회/resolve/DB 흐름, TheAudioDB 전체 크레딧 검증 가능성, 선택 가능 후보 부족 시 fallback을 보완한다. 백엔드만 작업한다.

## 기준·보존 범위

- 시작 브랜치 backend, 미커밋0. `git ls-remote`로 확인한 최신 GitHub dev와 HEAD/origin/dev/origin/backend는 모두 `e345429d4b92bdee52f48a4ef538fcc62d9ebfc5`였다. 브랜치 전환·커밋·푸시·병합은 수행하지 않았다.
- 실제 개발 PostgreSQL15432·Spring8080·Vite5173 및 세션/환경변수 파일을 변경하지 않았다. 기존 PostgreSQL66255/Spring90834/Vite90847 PID 유지. 테스트는 임시 SCRAM DB·무작위포트 Spring, 별도 `.preview/recording-review-2026-12-01/gradle-build`에서만 수행했다.
- frontend/·contracts/·Flyway·인증·추천·기존 취향/관리자 수집 기능 변경0. 공개 DTO 구조/UUID 계약은 그대로다. Notion은 수정하지 않았다.

## 확인한 원인과 변경

1. 기존 `!mb.candidates().isEmpty()` 조건은 선택불가 후보만 있어도 fallback을 막았다. 기존 LOCAL 중복을 제외한 선택 가능 후보 수로 판단하도록 고쳤다. 캐시 판정도 같은 조건을 사용하며 결과 순서는 LOCAL→선택 가능→보류다. 같은 MBID가 추가 검증되면 보류 결과 대신 검증 결과를 사용한다.
2. TheAudioDB의 단일 idArtist는 전체 참여자 증거가 아니므로 원래 AudioDB 곡은 계속 보류한다. 공식 응답에 있는 Recording/Artist/Album MBID를 서버 내부 교차 검증 링크로만 보관한다. 정확 Recording에서 제목·PRIMARY 아티스트 ID·release-group 소속 release·전체 artist-credit를 확인하면 별도의 MUSICBRAINZ 후보를 제공한다. 원래 공급자 ID를 변조하거나 이름으로 기존 UUID를 병합하지 않는다.
3. 교차 검증은 요청당 최대1개 Recording만 조회한다. 기존 timeout/총budget/공유 호출 슬롯/회로/캐시를 그대로 사용한다. 정확 조회에 그룹이나 크레딧이 없으면 보류하고 무한 release 순회/추정 FEATURED/가짜 승인값을 만들지 않는다.
4. 실제503 Retry-After1초 후 AudioDB 응답까지 약0.7초여서 첫 교차 검증이 정상적으로 차단됐다. 503 Retry-After도 응답으로 안내하고 원본 HTTP 상태·예외 종류·circuit skip을 민감정보 없이 로그에 남긴다. 사용자가 제한 이후 다시 요청하면 검색 캐시를 사용해 아직 실행하지 못한 검증만 수행한다. 서버 자동 재시도/sleep은 없다.
5. 명시적인 opt-in 실제 Recording smoke 스크립트를 추가했다. 자체 DB/서버 생성·정상 회원가입/로그인/CSRF·최대2개 공개 질의와 캐시 후속1회·선택POST·DB 식별자/크레딧/멱등 확인·정리를 수행한다. 직접 검색 성공과 대체 경로 성공을 별도로 판정한다.

## 실제 생성·수정 파일

| 파일 | 변경 |
| --- | --- |
| `backend/src/main/java/com/tunit/music/live/LiveCatalogTypes.java` | 내부 RecordingLink, 기존 Candidate 생성자 호환 유지 |
| `backend/src/main/java/com/tunit/music/live/MusicProviderSearchAdapter.java` | 명시적 MBID3종 교차 검증·캐시 판정·추가조회 상한 |
| `backend/src/main/java/com/tunit/music/live/UnifiedCatalogSearchService.java` | 선택 가능 부족분 fallback·LOCAL 중복 제외·검증 후보 우선 |
| `backend/src/main/java/com/tunit/music/live/LiveProviderGateway.java` | 실제 상태 진단·circuit skip 기록·503 Retry-After 안내 |
| `backend/src/test/java/com/tunit/foundation/LiveRecordingReviewTest.java` | 신규 PostgreSQL/컨트롤러 fixture 회귀10개 |
| `backend/src/test/java/com/tunit/foundation/LiveFallbackTest.java` | TTL/single-flight 검사의 충분한 결과 조건을 limit1로 명시; 별도 부족분 검사 추가 |
| `backend/scripts/verify-live-recording.py` | opt-in 실제 공급자·정상 HTTP·임시 PostgreSQL 검사 |
| `backend/catalog/live-search.md` | 교차 검증 조건·보류 사유·재현/제한 정책 |
| `README.md`, `backend/README.md` | 최신 결과·실제 미완료 구분 |
| `docs/live-search-test-matrix.md`, `docs/test-results.md` | 169개·실측 단계·한계 구분 |
| 이 문서, `docs/work-log/README.md` | 작업 기록·인덱스 |

## 검증 결과

| 검사 | 실제 결과 |
| --- | --- |
| 임시 PostgreSQL 전체 JUnit + bootJar | **169 PASS / failures0/errors0/skips0**, V1/V2/V3·14테이블 유지 |
| 신규4 API·기존 PUT 통합 | **PASS**, 기존 LIVE01~20/FALL01~17 유지. 외부 transport는 fixture임을 명시 |
| 실제 직접 MB Recording 검색 | **미완료**, 가수+제목/제목만2개 모두503, Retry-After1초 |
| 실제 교차 검증/선택/저장 | **PASS**, AudioDB검색200→MB 정확조회200→resolve200(별도 정확조회200)→DB 저장 |
| 실제 재선택 | **PASS**, 같은 UUID 반환·중복 없음 |
| 실제 GET/선호 보존 | **PASS**, 각GET catalog쓰기0, resolve 후 user_artists/user_tracks0 |
| 실제 전체 목표 | **PARTIAL**, smoke 종료2. 직접 MB 검색부터 시작하는 전체 경로 성공으로 보고하지 않음 |
| 정적 검사 | Python AST·`git diff --check` PASS, frontend/contracts diff0 |

마지막 실제 외부 호출은5회: MB검색503×2·AudioDB검색200×1·MB 정확조회200×2다. HTTP 검색 GET3회 중 후속1회는 두 검색 공급자의 캐시를 사용했다. 실제 저장한 Recording은 `729cf505-94eb-4fbe-bc76-cbae44cff091`(Yellow), 내부 UUID `4b3d8df9-8eac-432e-bd02-b099dd136fe7`, 전체 artist-credit1개다. 최종 임시 DB는 아티스트1/곡1/선호0이며 생성한 DB와 서버만 종료·삭제했다.

첫 자동검사168개 중 새 검사1개가 공유된 circuit 실패 횟수를 이어받아 실패했다. 새 검사들의 시작 상태를 성공 응답으로 분리한 뒤168개 PASS, 실제 Retry-After 회귀 추가 후 최종169개 PASS다. 최초 실제 smoke에서 보류0곡 저장이었던 결과를 숨기지 않고 `real-recording-before-retry-hint.json`으로 보존했다.

## 재현·증거

실제로 실행한 명령(격리 Gradle init/wrapper는 `.preview`의 로컬 산출물):

```sh
TUNIT_GRADLE_BIN="$PWD/.preview/recording-review-2026-12-01/gradle-test-wrapper.sh" \
  backend/scripts/test-postgres.sh

python3 backend/scripts/verify-live-recording.py \
  --allow-live-requests \
  --jar .preview/recording-review-2026-12-01/gradle-build/libs/tunit-backend-0.1.0-SNAPSHOT.jar \
  --report-dir .preview/recording-review-2026-12-01
```

JUnit XML/로그/JAR/실제 HTTP 보고서는 `.preview/recording-review-2026-12-01/`에 있다. 실제 HTTP fixture의 PUT/추천 보고서는 기존 `backend/build/reports/live-search-http.json`이며 공급자가 fixture임을 표시한다. 증거에 인증 token/cookie/password/provider 원문은 저장하지 않았다.

## 미완료·이용 조건·다음 순서

- 직접 MusicBrainz Recording 검색이 회복된 환경에서 소량의 직접 검색→resolve 검증을 다시 해야 한다. 이번503을 영구 장애나 코드 오류로 단정하지 않는다. 더 많은 실제 요청을 반복하지 않았다.
- TheAudioDB 단독 자료나 MBID/전체 크레딧/앨범 그룹을 확인하지 못하는 곡은 등록하지 않는다. MB 정확 조회까지 장애이면 선택 가능한 새 곡을 보장하지 않는다. release 목록 제한 때문에 유효한 그룹이라도 응답에서 확인하지 못하면 계속 보류한다.
- 실제 FEATURED 곡과 실제 외부5명/10곡의 PUT 완료는 이번 소량 검증에 포함하지 않았다. 해당 다중 참여자/PUT/추천 흐름은 fixture+실제 PostgreSQL+HTTP 검사 결과와 구분한다.
- 이미지/장르 권리 승인·외부5/10 프론트 연결·브라우저 검증은 수행하지 않았다. 프론트는 그대로다.
- 공식 API만 사용했다. [TheAudioDB JSON 예시](https://www.theaudiodb.com/docs_json)의 MBID 필드를 바탕으로 확인하고, [이용약관](https://www.theaudiodb.com/docs_terms_of_use.php)의 개발 용도 API 이용 범위에서 검증했다. 웹사이트 스크래핑·유료 기능 우회·개별 이미지 승인·상업 배포 승인은 하지 않았다. [MusicBrainz 데이터 라이선스](https://musicbrainz.org/doc/About/Data_License)는 core CC0와 supplementary의 비상업 조건을 구분한다. 이번 경로는 Recording/Artist/Release의 식별 정보와 artist-credit만 사용한다.

## 한국어 커밋 메시지

```text
fix: 선택 가능 음악 후보 대체 검색과 Recording 크레딧 교차 검증 보완
```

실제 커밋·푸시는 하지 않았다.
