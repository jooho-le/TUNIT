# 2026-11-30 장애 대응·사진 구현 명세 함께 대조

## 요청과 읽은 문서

사용자: ‘외부 음악 API 장애 대응·대체 공급자·수동 시드 계획 이것도 같이봐’. 직전 사진 구현에 대한 추가 문서로 읽고 누락 검증을 보완했다.

- [장애 대응 명세](https://app.notion.com/p/427d062130a981bbb1a7c9cf71a16be1), 최종 수정2026-11-29T23:09:57.917Z.
- [사진/카탈로그 구현 정본](https://app.notion.com/p/427d062130a981e99051fe625efec90d), 최종 수정2026-11-29T22:53:41.191Z.
- 두 페이지 본문 끝까지 읽었다. 최신 추가 범위는 공통으로 실사진/앨범 표지·DB/API/React·실제 HTTP 결과를 독립 판정하라고 요구한다. 이전 ‘사진 미구현’ 표는 d356a51 원격 코드 기준이며 직전 미커밋 사진 구현을 부정하는 충돌이 아니다.

## 판단과 실제 보완

기존 진단 CLI·MANUAL_REVIEWED·THEAUDIODB adapter·CatalogWriter를 재개발할 필요는 없다. 직전 V3/imageUrl/React 작업이 두 명세의 필수 코드 범위를 함께 충족한다. 기존 미커밋 변경은 보존했다.

이번에는 기존 테스트를 실제 관리용 사진 manifest까지 확장했다. 실제 MusicBrainz 503 상황을 가정한 fixture 진단 뒤, 공급자를 켜 둔 상태에서도 수동7명/50곡+사진6명 계획이 외부 호출0으로 생성되는 신규 검사를 추가했다. fixture503과 실제 공급자 실측을 혼용하지 않는다.

V3 추가 이후에도 안내에 ‘V1/V2만 있으면 dry-run 가능’·‘새 migration 불필요’가 남아 있어 수정했다. dry-run은 계속 DDL/DML을 쓰지 않고 validate만 한다. V2 DB는 먼저 명시 승인한 migration을 완료해야 하며, 웹 서버 없이 빈 example에 --apply를 실행하는 선택 절차를 안내했다. 사용자 DB에서는 이 명령을 실행하지 않았다.

## 관련 파일

- `backend/src/test/java/com/tunit/foundation/ArtistImageTest.java`: 신규503→오프라인7명/50곡·사진6명 계획 검사. 실제 공급자에 요청하지 않는 자동 검사.
- `backend/src/test/java/com/tunit/foundation/ReviewedCatalogImportTest.java`: 기존 real non-web CLI 검사에 사진 dry-run/apply/repeat·metadata 재적용·source/externalId/UUID·user_artists 가중치/user_tracks FK 보존·사진6건 검증 추가. 실제 임시 PostgreSQL 사용.
- `backend/catalog/{README.md,resilience.md}`: V3/dry-run 전제·빈 apply·사진 별도 적재·TheAudioDB 후보/승인 구분.
- `docs/{external-music-resilience-review.md,artist-photo-implementation-review.md,test-results.md,README.md}`: 두 명세 대조표, 최신 검사 수치, 실제 공급자 결과, 미완료 구분.
- `docs/work-log/{2026-11-30-resilience-photo-cross-check.md,README.md}`: 이번 후속 기록/목록. 직전 사진 작업은 [별도 기록](2026-11-30-artist-photos.md)으로 보존.

새 공개 API·추가 provider·모델/설정·일반 사용자 기능·스케줄러는 추가하지 않았다. 프론트/계약/마이그레이션/시드/이미지 권리 승인 내역은 이번 후속 작업에서 다시 변경하지 않았다.

## 실제 실행 결과

| 실행 | 결과 | 의미/한계 |
| --- | --- | --- |
| `backend/scripts/test-postgres.sh` | **123 PASS / FAIL0 / ERROR0 / SKIP0**, bootJar PASS | 직전122+신규503 수동계획1. SCRAM 임시 DB 종료·삭제 |
| 실제 non-web CLI metadata dry/apply/repeat | **PASS**,7명/50곡·제목 DB검색50/50 | 개발용 실제 시드이지만 검증 장소는 임시 DB이며 사용자 지속 개발 DB가 아님 |
| 실제 non-web CLI 사진 dry/apply/repeat | **PASS**, dry 예정6·실제변경0, apply6, repeat 신규/갱신/관계0 | metadata 재적용 뒤 사진 유지, UUID·출처·user_artists 가중치4·user_tracks FK 보존 |
| 실제 DB 집계(시드 UUID 범위) | 아티스트7·곡50·사진6·곡 표지0·미승인 장르50 | 임시 테스트 DB 결과. 전체 서비스의 이용자/곡 수나 UI 표시 수가 아님 |
| V1/V2/V3/도메인 테이블 | **1/2/3,14개** | 기존 SQL·UUID 초기화 없음 |
| 기존 MusicBrainz 진단 CLI | 검색**200**,직접 조회**503**·각1회·종료2 | 외부 공급자 완전 성공 아님. 현재 장애 원인/영구 복구 미확정 |
| 실제 TheAudioDB 소량4요청 | **200×4**, 아티스트 사진 후보2/2·곡 썸네일 후보1/2 | 이미지 표시권 승인0. 원본 이미지 파일은 내려받지 않고 URL 존재만 확인 |
| OpenAPI 타입·공백 검사 | **PASS** | API30개·ArtistSummary 계약 유지 |
| 프론트101·보드3·빌드 | **직전 작업 PASS, 이번 미재실행** | 이번 TSX/CSS/API 계약 변경 없음 |
| 실제 브라우저→HTTP Spring→DB | **미실행/승인 대기** | 기존 서버 시작 승인 질문에 답변이 없으며 이번 ‘같이봐’를 실행 승인으로 해석하지 않음 |

TheAudioDB 표본은 BTS id145459/Coldplay id111239·Dynamite id35813427/Yellow id32724184다. BTS 응답 이름은 ‘방탄소년단’이며 ID와 이름/별칭을 자동 병합하지 않는다. 아티스트2건 모두 strArtistThumb가 존재했고 곡은 Yellow만 strTrackThumb가 있었다. 한국 표본은1명/1곡이므로 전체 한국 음악의 품질로 일반화하지 않는다. 후보 호스트 r2.theaudiodb.com을 기본 allowlist에 추가하지 않았다.

근거: `.preview/music-resilience-photo-2026-11-30/{backend-test.log,musicbrainz-diagnostic.json,provider-image-smoke.json}`, `backend/build/reports/{manual-seed-quality.json,postgres-verification.txt}`, `backend/build/test-results/test/`. live probe는 공개 개발 키123만 사용했으며 개인 키·쿠키·원문 헤더/본문은 보고/로그에 남기지 않았다.

## 남은 범위와 다음 순서

1. 별도 격리 HTTP 서버 실행 승인을 받으면 준비된 실제 브라우저→Spring→DB 검사 수행. 현재 **사진 UI 실제 성공 수/실제 로드 오류 수는 미측정**이다.
2. 승인된 아티스트 사진6/7명(미확보1), 앨범 front 표지0/50곡(미확보50). 표지 확보/정확한 릴리스 매칭과 이용권한 검수를 완료해야 한다. fallback은 확보 성공이 아니다.
3. 실제 서비스의 GENRE/MOOD 및 지속 개발 DB 적재는 별도 검수/환경 확인 필요. E2E 테스트 태그와 서비스 장르를 혼동하지 않는다.

읽기 전용 원격 확인: origin/dev=05004e5, origin/backend=d356a51. 로컬 backend/d356a51에 dev가 포함됨을 확인했다. fetch/브랜치 전환/커밋/푸시/병합·Notion 수정·개발/프리뷰/백엔드 웹 서버 실행은 하지 않았다.

## 한국어 커밋 메시지

`test: 음악 API 장애 시 사진 포함 수동 적재와 선호 보존 검증`
