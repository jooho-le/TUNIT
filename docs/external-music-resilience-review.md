# 외부 음악 장애 대응 설계 대조

기준: [Notion 대응 명세](https://app.notion.com/p/427d062130a981bbb1a7c9cf71a16be1), 확인일 2026-11-30. 기존 public 30 API·V1/V2·내부 UUID·선호 FK·디자인은 유지한다. 현재 backend는 dev와 같은 `ac7569f`이며 미커밋 변경이 없는 상태에서 시작했다.

## 최신 추가 대조 — 2026-11-30 사진 범위

Notion 장애 대응 페이지의 최신 수정 시각은 **2026-11-29T23:09:57.917Z**, 구현 정본은 **22:53:41.191Z**다. 두 페이지를 다시 읽었고 내용은 충돌하지 않는다. 기존 장애 대응 코드를 재작성하지 않고 이미 추가한 V3·이미지 승인·DTO·React 경로를 재사용한다. 아래의116개/V1·V2/이미지0 결과는 앞선 장애 대응 작업 당시의 이력이다. **최신 결과는123개 PASS, 별도 사진 manifest6명, 승인된 앨범 표지0곡**이다.

| 최신 요구 | 구현/직접 확인 | 미완료 |
| --- | --- | --- |
| 기존 진단·수동/Audiodb adapter 재사용 | 새 공개 API/도구 없이 기존 CLI·공통 writer 사용 | 자동 공급자 전환 없음 |
| V3·Entity·이미지 승인/Writer·API/TS·React | 직전 사진 작업의 변경 재사용. V1/V2·14테이블·UUID·FK·30개 API 유지 | 실제 UI 표시 검증 별도 |
| MusicBrainz503에도 수동 metadata+사진 가능 | 신규503 fixture 검사: 진단2회 후7명/50곡+사진6명 계획 시 외부 호출0 | 실제 공급자 장애 원인 미확정 |
| 실제 non-web CLI dry/apply/repeat | 전용 임시 PostgreSQL에서 기존 시드7명/50곡+사진6건. photo dry6/무변경·apply6·재적용0, 선호/가중치 보존 | 사용자 지속 개발 DB 미적재 |
| 이미지 권리·양·화면 결과 분리 | 사진 승인6/7, 실제 앨범 표지 승인0/50, 출처/고지 유지 | 실 UI 표시/로드 오류/모바일 수치 미측정 |
| 대체 공급자 실제 후보 | TheAudioDB4요청200, 아티스트 후보2/2·곡 썸네일 후보1/2. 표시권 승인0 | 일반 국내곡 커버리지·앨범 front 식별/권리 미확정 |
| 실제 HTTP 브라우저 E2E | 격리 도구 준비. 기존 승인 요청은 대기 상태 | 서버 실행·실 브라우저→Spring→DB는 미실행 |

실제 MusicBrainz 기존 진단 CLI는 이번에 검색200/직접 조회503·각1회·종료2를 관측했다. 앞선 검색503/직접200 및 Java200/200과 다른 관측이며 정상 복구/정확한 원인을 단정하지 않는다. 원문 응답·개인 헤더·키는 출력하지 않았다.

실제 TheAudioDB 아티스트 조회는 BTS id145459(응답 이름 ‘방탄소년단’)와 Coldplay id111239의 strArtistThumb 후보를 반환했다. Dynamite id35813427은 곡 썸네일 없음, Yellow id32724184는 있음이다. 이 표본의 후보가 곧 정확한 앨범 front 표지 또는 TUNIT 표시권은 아니다. 한국 표본은 BTS1명/1곡이므로 전체 한국 음악의 커버리지로 확대하지 않는다. 이름이 다른 별칭은 자동 병합하지 않는다.

Git 읽기 확인에서 origin/dev=05004e5, origin/backend=d356a51이며 현재 backend HEAD는 d356a51이다. 기존 미커밋 사진 작업을 보존했다. fetch/브랜치 전환/커밋/푸시/병합은 하지 않았다. 자세한 파일/검증은 [후속 작업 기록](work-log/2026-11-30-resilience-photo-cross-check.md).


## 실제 진단과 결정

- 같은 로컬 환경의 curl에서 MusicBrainz Artist 검색503, 명세의 Artist MBID 직접 조회200을 관측했다. 검색 경로 문제 가능성이 있으며 전체 MusicBrainz 장애/차단으로 단정하지 않는다. 기존 정확한 MBID 직접 조회는 유지한다.
- 이후 완성한 Java 진단 CLI는 검색200/직접 조회200·각1회·종료0을 관측했다. 서로 다른 시각/클라이언트의 결과이므로 일시 복구/클라이언트 차이 중 원인을 확정하지 않는다. 이 진단은 HTTP 상태이며 실제50~100곡 적재 성공이나 영구 복구를 뜻하지 않는다.
- TheAudioDB 공개 개발 키123으로 BTS/Coldplay 아티스트와 Dynamite/Yellow 곡을 소량 조회했다. 표본 외 국내곡 커버리지는 미확정이며 자동 대체/기본 활성화하지 않는다. 단일 idArtist만으로 전체 피처링을 증명할 수 없어 별도 전체 크레딧/버전/앨범 검수를 요구한다.
- [TheAudioDB 공식 API](https://www.theaudiodb.com/free_music_api)와 [약관](https://www.theaudiodb.com/docs_terms_of_use.php)을 확인했다. 개발용 metadata 검토와 표지/제3자 콘텐츠 허가는 구분한다. 앱스토어 배포·상업 출시 조건은 별도 확인 사항이다. [MusicBrainz 호출 정책](https://musicbrainz.org/doc/MusicBrainz_API)을 유지한다.

## 코드 변경 전 호환성·구현 방안

1. ProviderHttp의 기존 실패 code는 보존하고 HTTP 상태/DNS/TLS/Timeout/연결 오류의 안전한 진단 필드를 추가한다. 진단은 검색/직접 조회 각1회만 하며 원문 응답·URL/개인 헤더/키/예외 메시지를 출력하지 않는다.
2. 기존 MusicBrainz manifest와 CLI는 호환 유지한다. 공급자별 검증 결과를 `CatalogData`로 정규화하고 공통 writer가 DB 저장을 맡는다.
3. 별도 `--manual-manifest`는 MANUAL_REVIEWED만 받아 네트워크 client를 호출하지 않는다. 검수 출처·버전·전체 크레딧·안정된 로컬 식별자를 요구한다. 내부 UUID는 외부 MBID로 위장하지 않는다.
4. `--audiodb-manifest`는 별도의 metadata opt-in을 요구한다. 기존 표지용 THEAUDIODB_ENABLED만 켜는 것으로 metadata 공급자를 켜지 않는다. 정확한 공급자 Artist/Track/Album ID를 검증하며 MBID로 저장하지 않는다.
5. 출처별 UNIQUE와 기존 트랜잭션 잠금을 재사용하므로 migration은 추가하지 않는다. 공급자 간 같은 이름/제목을 자동 병합하지 않는다. 기존 UUID를 재사용할 때에는 manifest의 별도 승인된 reuse 대상(source/externalId/internalId)을 모두 대조하고 원래 외부 식별자를 바꾸지 않는다. 별도 alias 테이블은 만들지 않으며 재수집 때 같은 명시적 매핑을 제공한다.
6. 사용권 불명확한 표지·미승인 GENRE는 null/빈 관계다. 실제 검수된 소량 수동 데이터부터 임시 DB에 적용하고 목표50~100곡 대비 실제 수와 누락률을 보고한다. 실제 개발 DB에 자동 적재하지 않는다.

서버 실행·Notion 수정·커밋/푸시는 이번 구현 요청에 포함하지 않는다. 검사 결과와 최종 파일은 작업 기록에 남긴다.

## 최종 실행 결과

- backend/scripts/test-postgres.sh: **116 PASS/FAIL0/ERROR0/SKIP0**, bootJar PASS. 기존100+안전 진단6+검수/오프라인 적재10개. 새 SCRAM 임시 PostgreSQL을 만들고 V1/V2·14개 테이블을 검사한 뒤 해당 클러스터를 종료/삭제했다.
- 실제 non-web CLI에서 수동 **50곡·7아티스트** 기본 dry-run·명시 apply·재적용을 확인했다. MusicBrainz/TheAudioDB 호출0, 재적용 신규 엔티티/관계0, 내부 UUID·선호 FK 보존·명시 reuse·동시성·롤백 검사를 포함한다. 실제 개발 DB는 사용하지 않았다.
- 수동 DB 제목 검색50/50. 표지 누락50/50·GENRE 누락50/50은 미승인 자료를 채우지 않은 결과다. 공급자의 국내곡 전체 검색률로 해석하지 않는다. 최소50곡 목표를 충족했다.
- 실제 TheAudioDB 개발 API 표본: BTS/Coldplay 아티스트2개·곡11개를13회에 걸쳐 반환했다(최초 Artist/Track4회+앨범1회+개별 곡8회). 국내곡 표본은1곡뿐이며 일반 커버리지는 미측정이다. metadata 대체 구현은 기본OFF를 유지했다.
- npm test **98 PASS**, npm run build·OpenAPI 생성 타입·shell 문법·git diff --check PASS. 프론트/계약/V1/V2 원본 diff 없음. 이번에는 디자인 보드/Playwright/전체 브라우저↔Spring↔DB E2E를 재실행하지 않았다.
- 첫 테스트 컴파일은 동시 실행 Callable 타입 추론을 명시해 해결했다. 다음 실행은 생성물에 남은 동일한 V1/V2 번호 사본으로116개 중89개가 실패했다. 사본 해시/패치를 보존하고 생성물 clean을 적용한 최종 실행에서116개가 통과했다. 원본 SQL/사용자 파일은 삭제하지 않았다. 파일 동기화 프로그램/사본 생성 원인은 특정하지 않았다.

근거: `.preview/music-resilience-2026-11-30/`의 curl/Java JSON과 검사 로그, `backend/build/test-results/test/`의12개 suite, `backend/build/reports/manual-seed-quality.json`, `postgres-verification.txt`. 실행법은 [장애 대응 안내](../backend/catalog/resilience.md), 실제 시드 범위는 [출처 대조](../backend/catalog/manual-seed-review.md)를 따른다.
