# 외부 음악 장애 진단·대체 공급자·오프라인 시드

날짜: 2026-11-30. 작업 브랜치 `backend`, 기준 `ac7569f`(로컬 dev와 동일). 작업 시작 시 미커밋 변경 없음. 실제 커밋·푸시·병합·Notion 수정 없음.

## 요청과 출처

[외부 음악 API 장애 대응·대체 공급자·수동 시드 계획](https://app.notion.com/p/427d062130a981bbb1a7c9cf71a16be1) 전체를 읽고 기존 MusicBrainz 전용 importer/표지 보완과 비교했다. Notion spec-to-implementation 스킬로 요구/검증 범위를 추적했다. [구현 전 설계 대조와 최종 결과](../external-music-resilience-review.md)를 작성했다.

## 변경 내용

- **안전한 진단:** 기존 PROVIDER_UNAVAILABLE 같은 실패 code를 유지하면서 HTTP 상태·DNS·TLS·Timeout·연결 오류/IO·시도 횟수를 분리했다. CLI 진단은 검색/Artist 직접 조회 각1회만 하며 키·헤더/개인 연락처·URL·응답 본문·예외 원문을 출력하지 않는다. TLS 검증·요청 시간·호스트/본문 크기 제한을 유지한다.
- **공통 저장:** MusicBrainz 검증 결과와 다른 공급자의 결과를 CatalogData로 정규화하고 CatalogWriter가 트랜잭션·기존 부분 UNIQUE·잠금·관계 보존을 담당한다. 기존 MusicBrainz manifest·정확한 MBID 직접 조회를 유지한다.
- **수동 별도 경로:** `--manual-manifest`는 MANUAL_REVIEWED만 받으며 MusicBrainz/TheAudioDB 호출0이다. version/album/전체 크레딧/검수 근거가 부족하면 REVIEW, 기본 dry-run은 Flyway/DML 쓰기 없음, 명시 apply만 저장한다. 잘못된 공급자를 수동 옵션으로 넘기면 DB 접근 전에 거절한다.
- **대체 metadata:** 표지용 flag와 분리한 TheAudioDB Artist/Track ID 조회 adapter 및 `--audiodb-manifest`를 추가했다. THEAUDIODB_METADATA_ENABLED=false가 기본이다. 실제 숫자 ID·원본 이름/제목·album/대표 아티스트와 별도의 전체 크레딧 검수를 요구한다. 기존 ArtworkResolver를 켠 것을 metadata 공급자 대체로 취급하지 않는다. 자동 전환하지 않는다.
- **기존 ID 보존:** 공급자/제목으로 자동 합치지 않는다. 검수된 reuse의 기존 source/externalId/internalId를 모두 확인해 기존 UUID·user_tracks/user_artists FK와 원래 외부 식별자를 유지한다. 충돌은 쓰기 전에 거절하며 기존 크레딧/역할을 임의 삭제하지 않는다. alias 테이블 없이 같은 명시 매핑을 재사용한다.
- **실제 소량 시드:** 공식 발매/트랙리스트 및 검증한 API metadata로7아티스트·50곡을 구성했다. Halsey/Sia FEATURED와 ON의 디지털 전용 버전을 구분했다. source는 MANUAL_REVIEWED, 내부 UUID는 로컬 식별자다. 표지/음원/가사·직접 음악 URL·GENRE를 임의 승인하지 않았다.
- **생성물 정리:** 기존 build/resources에 원본과 바이트가 같은 V1/V2 번호 사본이 남아 있어 실패했다. 해당 생성물을 보존하고 검사/적재 wrapper에 clean을 추가했다. 원본 SQL·사용자 파일·인증/환경 설정은 삭제하지 않았다. 동기화 프로그램/사본 생성 자체를 차단한 것은 아니다.

## 실제 외부 요청

| 실행 | 관측 | 해석 한계 |
| --- | --- | --- |
| curl Artist 검색·명세 Artist MBID 조회 각1회 | 2026-11-30 06:57 KST, 검색503/직접200. 직접 JSON의 실제 ID/The Beatles 이름 일치 | 검색 경로 문제 가능성. IP 제한/서버 부하/네트워크 원인은 확정하지 않음 |
| Java 새 진단 CLI | 07:11 KST, 검색200/직접200·각1회·종료0 | curl과 다른 시각/클라이언트. HTTP 상태만 검사하며 영구 복구나 실데이터 대량 적재 성공으로 확대하지 않음 |
| TheAudioDB 개발 API | 총13회, 모두200. Artist2개·Track11개 확인. BTS1곡/Coldplay10곡 | 국내 표본1곡. 앨범 조회는 무료 제한으로1곡만 반환. 전체 참여자는 별도 출처 검수, 전체 국내곡 커버리지 미측정 |

모두 한정된 공개 GET 요청이다. curl은 자동 재시도0, TheAudioDB 호출은 최소2.1초 간격으로 시행했다. 후보 숫자 ID는 실제 반환 ID·앨범·아티스트가 맞을 때만 시드 근거로 썼다. 응답/자료는 Git 제외 `.preview/music-resilience-2026-11-30/`에 보관하고 이미지 파일을 수집하지 않았다. 공식 [MusicBrainz API](https://musicbrainz.org/doc/MusicBrainz_API), [TheAudioDB API](https://www.theaudiodb.com/free_music_api), [약관](https://www.theaudiodb.com/docs_terms_of_use.php)을 확인했다. 상업/앱스토어 출시·제3자 이미지 권리를 임의 확정하지 않는다.

## 실제 생성·수정 파일

| 분류 | 경로 |
| --- | --- |
| 새 공통 저장/검수 | `backend/src/main/java/com/tunit/music/importing/CatalogData.java`, `CatalogWriter.java`, `ReviewedCatalogManifest.java`, `ReviewedCatalogAdapter.java` |
| 새 metadata 공급자 | 같은 패키지의 `AudioDbClient.java` |
| 기존 수집 수정 | 같은 패키지의 `ProviderHttp.java`, `MusicBrainzClient.java`, `CatalogImportCli.java`, `CatalogImportService.java`, `ProviderConfig.java` |
| 서버 설정/스크립트 | `backend/.env.example`, `backend/src/main/resources/application.yml`, `backend/scripts/import-music.sh`, `backend/scripts/test-postgres.sh` |
| 새 manifest/자료 | `backend/catalog/manual-manifest.example.json`, `audiodb-manifest.example.json`, `manual-seed-reviewed.json`, `manual-seed-review.md`, `resilience.md` |
| 기존 안내 | `backend/README.md`, `backend/catalog/README.md`, `backend/catalog/source-review.md` |
| 새 테스트 | `backend/src/test/java/com/tunit/foundation/ProviderDiagnosticsTest.java`, `ReviewedCatalogImportTest.java` |
| 문서 | `docs/external-music-resilience-review.md`, `docs/external-music-implementation-review.md`, `docs/README.md`, `docs/test-results.md`, 이 기록, `docs/work-log/README.md` |

표에서 축약한 파일명은 해당 행 첫 파일과 같은 폴더다. 프론트 소스/원본 디자인·public30 API·contracts/생성 타입·V1/V2·main과 실제 환경변수/인증 파일은 변경하지 않았다. 새 migration은 필요하지 않았다.

## 검증 결과

| 실제 실행 | 최종 결과 |
| --- | --- |
| `backend/scripts/test-postgres.sh` | **116 PASS / FAIL0 / ERROR0 / SKIP0**, bootJar PASS. 기존100+진단6+검수/수동 적재10 |
| 실제 임시 PostgreSQL | V1/V2·업무14테이블. 새 SCRAM 클러스터만 사용하고 검사 후 종료/삭제 |
| 실제 non-web CLI | 기본 dry-run 무쓰기 → 명시 apply → 동일 입력 재적용 신규 엔티티/관계0. 7아티스트·50곡·참여52관계/FEATURED 포함 검증 |
| 수동 DB 품질 | 제목 검색50/50, 표지 누락50/50(100%), GENRE 누락50/50(100%), 외부 호출0. 목표 최소50곡 충족 |
| 추가 저장 검사 | 실제 user_tracks/user_artists FK/가중치·명시 reuse·동명이곡 분리·UUID 충돌 거절·DB 오류 롤백·동시 apply PASS |
| `npm test` | **98 PASS**, 13파일. 빈 음악/표지 오류/YouTube Music/기존 흐름 회귀 |
| `npm run build` | **PASS**, TypeScript·Vite. 이번 프론트 diff 없음 |
| OpenAPI 생성 타입·shell 문법·`git diff --check` | **PASS** |

처음에는 새 동시성 테스트의 Callable 타입 추론을 명시해 컴파일 오류를 수정했다. 다음 실행은 생성물의 중복 migration으로116개 중89개가 실패했다. 원본/사본 해시 일치를 확인·생성물 사본을 보존하고 clean을 추가한 뒤116개가 통과했다. 이후 시드를17곡에서50곡으로 확장하고 관계/수량 검사를 강화해 **최종116개 전체를 다시 실행**했다. 실패를 숨기거나 fixture 결과를 실제 공급자 성공으로 간주하지 않았다.

근거: `backend/build/test-results/test/`의12개 suite, `backend/build/reports/postgres-verification.txt`, `manual-seed-quality.json`, `.preview/music-resilience-2026-11-30/`의 frontend/backend 로그·curl/Java JSON·생성물 사본 증거. 실행법은 [관리자 안내](../../backend/catalog/resilience.md), 실제 시드 출처는 [50곡 검수](../../backend/catalog/manual-seed-review.md)를 따른다.

## 미완료·다음 순서

- 실제 개발/운영 DB에 시드를 적재하지 않았다. 사용자가 연결 환경을 마련한 전용 개발 DB에서 dry-run을 검토하고 apply한다.
- 브라우저↔Spring↔PostgreSQL 전체 E2E는 서버 실행 승인이 없어 수행하지 않았다. 이번에는 디자인 보드/Playwright도 재실행하지 않았다. 기존 검증과 구분한다.
- 표지/GENRE는 미승인으로 누락을 유지했다. 실제 사용 근거와 기존 활성 GENRE UUID를 검토해 추가하고 누락률을 다시 측정한다.
- 국내 음악 전체 검색 품질·공급자 복구 안정성·실제 live/remaster 표본·MusicBrainz 대량 적재/덤프 ETL·상업 출시 조건은 별도 검토다. iTunes/YouTube 음악 수집·음원/가사 저장은 구현하지 않았다.
- TheAudioDB는 소량 metadata 검토 결과만 있으며 자동 기본 공급자로 채택하지 않았다. 기존 MusicBrainz 직접 조회를 유지하고 추가 전환은 명시적으로 검수한 manifest/환경에서만 진행한다.

## 한국어 커밋 메시지

```text
feat: 음악 API 장애 진단과 대체 공급자·오프라인 시드 구현
```
