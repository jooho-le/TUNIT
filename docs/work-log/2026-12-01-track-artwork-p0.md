# P0 곡 앨범 표지 검수·안전 백필·실제 브라우저 확인

날짜: 2026-12-01. **최종 제품 결과는 미완료: 승인 앨범0/7·곡0/50·실표시0.** 이미지 코드 테스트 성공과 실제 표지 표시를 구별한다.

## 요청·정본·시작 상태

진행중인 [외부 음악 구현 명세](https://app.notion.com/p/427d062130a981e99051fe625efec90d)와 [장애 대응/대체 공급자 계획](https://app.notion.com/p/427d062130a981bbb1a7c9cf71a16be1)을 다시 읽었다. 맨 위2026-12-01 P0/ART-01~12와 FALL-18~24가 이번 기준이다. 연결된 [이용권 검수 정책](https://app.notion.com/p/427d062130a9817589e9ec81cca52662)도 확인했다. 필요한 최소 프론트 변경은 허용되지만 기존 이미지 연결이 정상이므로 재작성하지 않았다. `notion-spec-to-implementation` 스킬을 적용했으며 Notion 내용·상태는 수정하지 않았다.

시작 브랜치 backend/`13ccaca`. 원격 dev는 `e345429`, 원격 backend는 `13ccaca`로 실제 ls-remote 확인했다. 최신 dev 위에 직전 Recording 보완이 있는 현재 코드를 유지했다. main/브랜치/커밋/푸시/병합은 변경하지 않았다. 이전 미커밋 `docs/work-log/README.md`, 서버 진단 기록, 기본 아트 기록은 보존했다.

## 실제 조사·미완료 사유

- 수동 시드50곡은 artwork=null. 실제 개발 DB도 artists7·tracks50·사진6·곡 표지0이었다.
- 앨범별 TheAudioDB7회, BTS 목록1회, MOTS7 정확 표기1회, MB release-group1회, CAA1회를 소량 조회했다. 후보는6그룹·서로 다른URL7개다. 콜론 앞 공백 때문에 누락됐던 MOTS7은 공식 표기로 확인했다. IU는 해당 질의0건이다.
- CAA Parachutes front/release는 실제200으로 확인했다. 이 응답의 moderation approved=true를 개별 사용권으로 승인하지 않았다. 다른 그룹에는 정확 판본/디지털 추가곡/발매 연도 차이도 남아 있다.
- TheAudioDB의 개발용 API 조건과 제3자 콘텐츠 허가 조건, MusicBrainz의 권리 정보 한계, 공식 발매 페이지를 확인했다. 어느 표지도 사용자 요구 수준의 개별 표시 허가를 확보하지 못했다. 로고/다른 앨범/AI 이미지로 채우지 않았다.
- 상세 출처·ID·정확 판본·저작자 표시 조건·권리 판단과 ART/FALL 결과는 [앨범별 검수](../artwork-source-review.md)에 기록했다. 승인자는 없으며 모든 approval은 null이다. 실행용 manifest에는 미승인 URL을 넣지 않았다.

## 구현 변경

1. 별도 `ReviewedArtworkManifest`와 기존50곡의 UUID/source/externalId/title 바인딩을 만들었다. 내부 albumId를 Recording UUID로 오인하지 않고, front·판본·권리·표시 의무·exact HTTPS host를 별도로 검토한다.
2. 기존 관리자 CLI에 `--artwork-manifest`를 추가했다. 기본 dry-run, 전체 identity 사전 검증, 공통 catalog advisory lock, 기존 행의 **artwork_url만** UPDATE한다. INSERT/제목 변경/관계 추가/선호 삭제가 없으며 기존 non-null 표지는 보존한다. apply2회째 변경0과 충돌 시 전체 무쓰기를 검증했다.
3. `ReviewedArtworkCatalog`는 명시적인 `CATALOG_ARTWORK_MANIFEST` 로컬 파일을 시작 시 한 번 읽는다. 검수된 provider/Recording/Release/제목/버전이 정확히 일치할 때만 검색 응답의 URL/APPROVED와 resolve 저장에 사용한다. 파일 손상/모호한 중복/다른 버전은 null로 처리하며 외부 추가 조회/주기적 갱신/GET DB 쓰기는 없다.
4. 권리/이미지 검증 실패로 기존 메타데이터 등록·검색을 막지 않는다. 크레딧·후보 토큰·CSRF·UUID/중복/추천·관리자 기존 수집 경로는 유지한다.
5. `TrackSummary→http.ts→SongRow→Art`는 정상 연결돼 있어 프론트 디자인/기능/계약 필드를 바꾸지 않았다. 저작자 표시가 필수인데 현재 UI 조건을 충족하지 못하는 이미지도 명시적으로 보류한다.

## 변경 파일

| 파일 | 내용 |
| --- | --- |
| `backend/catalog/artwork-enrichment-reviewed.json` | 7그룹/50곡 기존 ID 전용 입력. 현재 승인0·url 모두null |
| `backend/src/main/java/com/tunit/music/importing/ReviewedArtworkManifest.java` | 한도/중복/권리/identity/host 검증 |
| `backend/src/main/java/com/tunit/music/importing/ArtworkEnrichmentService.java` | 관리자 전용 기존행 artwork만 갱신 |
| `backend/src/main/java/com/tunit/music/importing/CatalogImportCli.java` | 새 명시 옵션·JSON 보고 |
| `backend/src/main/java/com/tunit/music/ReviewedArtworkCatalog.java` | 로컬 승인 registry·정확 외부 후보 조회 |
| `backend/src/main/java/com/tunit/music/live/UnifiedCatalogSearchService.java` | 승인된 외부 후보 artwork만 응답 |
| `backend/src/main/java/com/tunit/music/live/CatalogRegistration.java` | 검증된 신규곡 등록 시 승인 artwork 저장 |
| `backend/src/main/resources/application.yml`, `backend/.env.example` | 선택적 파일 경로 설정, 기본 미사용 |
| `backend/scripts/import-music.sh` | 새 옵션의 상대 파일 경로 유지 |
| `backend/src/test/java/com/tunit/foundation/ArtworkEnrichmentTest.java` | 백필/CLI/권리/identity/회귀12개 |
| `backend/src/test/java/com/tunit/foundation/LiveArtworkTest.java` | 검색/resolve/보안/장애 이미지 보존4개 |
| `README.md`, `backend/README.md`, `backend/catalog/README.md`, `backend/catalog/live-search.md` | 최신 한계·안전 명령·동작 설명 |
| `docs/README.md`, `docs/test-results.md`, `docs/artwork-source-review.md` | 실제 결과·판정·출처 |
| 이 문서와 `docs/work-log/README.md` | 기록·인덱스 |

## 검증 결과·범위

| 검증 | 실제 결과 |
| --- | --- |
| 전체 백엔드/bootJar | **185 PASS / FAIL0 / ERROR0 / SKIP0**, 기존169+신규16. 실제 임시PG, 외부 자료/허가는 fixture |
| 기존 LIVE/FALL·새4 API·취향PUT·추천 | 기존 회귀 유지 PASS. 실제HTTP fixture 검사도 포함 |
| 실제 개발 DB dry-run | UPDATE0·INSERT0·SKIP50·그룹7·승인0·applied=false |
| 실제 개발 데이터 보존 | artists/tracks/track_artists/user_artists/user_tracks/user_taste_tags 지문 전후 동일 |
| 실제 DB apply | 미실행. 승인0으로 UPDATE/백업을 불필요하게 수행하지 않음 |
| 실제 Spring/Vite | 기존5173 http·8080·15432, 카탈로그 응답 일치50곡/표지URL0 |
| 실제 Chrome1440/390 | 각각50곡·기본아트50·실표지0·넘침0. 스크린샷 직접 확인 |
| 실제 곡 이미지 요청 |0·로딩 실패0. 표시 성공으로 해석하지 않음 |
| 실제 기존 UI | 검색·5명/10곡 선택/해제/상한·YouTube링크·새로고침·UUID 보존8검사 PASS, DB에 선택을 저장/변경하지 않음 |
| 실제 추천/태그 |409, GENRE/MOOD 각각0. 전체 실제 추천 완료 미검증 |
| 실제 표지 표시 | **미완료(승인0/7·표지0/50·실표시0)** |

최초 신규 자동검사1건의 Mockito answer 재설정 오류를 수정했다. 최초 브라우저 검사도 동적 선택자 때문에 복원할 카드가 바뀌는 검사 코드 오류를 고정 인덱스로 수정했다. 최초 실패 기록을 보존했고 최종 검사로 대체 성공을 꾸미지 않았다. 임시 검증 이미지를 실제 개발 DB에 넣거나 승인 없는 이미지를 브라우저에 강제로 주입하지 않았다.

실제 검증은 이미 실행 중인 개발 서버를 사용했다. 현재8080/5173/15432와 세션은 유지하며 기존 실행 JAR를 덮어쓰거나 재시작하지 않았다. 새 코드는 별도 빌드/임시 DB에서 검증했고 실제 CLI dry-run에서도 실행했다. 실제 승인 이미지가 없으므로 새로운 registry의 양의 표시 경로는 fixture로만 검증됐다.

## 실행·증거

```sh
TUNIT_GRADLE_BIN="$PWD/.preview/artwork-p0-2026-12-01/gradle-wrapper.sh" \
  backend/scripts/test-postgres.sh
python3 .preview/artwork-p0-2026-12-01/dry-run-development.py
node .preview/artwork-p0-2026-12-01/browser-check.mjs
```

`.preview`의 wrapper는 빌드 경로를 별도로 지정하며 실제 DB 비밀번호는 기존 private 로컬 파일에서 환경으로만 읽었다. 위 도구/보고/스크린샷은 ignored 로컬 증거다. 실제 인증값/원본 비밀번호/개인 키는 출력·커밋하지 않았다. 재현 가능한 관리자 명령/전제는 [카탈로그 안내](../../backend/catalog/README.md#곡-표지-전용-안전-백필)를 따른다.

## 남은 작업

먼저 정확한 발매판의 개별 표시 허가/자유 이용 근거와 표시 의무를 확보해야 한다. 확인된 항목만 검수 manifest에 승인 URL을 넣고, 격리DB 검사→실제DB 백업/dry-run→명시apply→Spring 호스트/검수파일 설정→실제 img 요청200/디코딩/가림/모바일을 다시 확인한다. 권한이 없는 상태에서50/50을 채우지 않는다. 실제5/10의 COMPLETE/추천 검증은 별도로 검수된 GENRE/MOOD도 필요하다.

## 한국어 커밋 메시지

```text
feat: 검수 표지 전용 안전 백필과 검색·선택 이미지 연결 경로 추가
```

실제 커밋·푸시·병합은 하지 않았다.
