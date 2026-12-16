# 외부 음악 연동 설계 대조

기준: [Codex 구현 명세](https://app.notion.com/p/427d062130a981e99051fe625efec90d), [이용권한 검수](https://app.notion.com/p/427d062130a9817589e9ec81cca52662). 확인일 2026-11-30. Notion은 읽기만 한다.

이 문서는 최초 연동 당시 기록이다. 이후 별도 명세의 진단·수동 적재·TheAudioDB metadata와 최신116개 검사/실제 HTTP 결과는 [장애 대응 대조](external-music-resilience-review.md)를 따른다.

## 구현 전 차이와 해결

1. 시작한 `backend`는 `dev`보다 20커밋 뒤로 V1·11개 API만 있었다. 사용자의 “dev 위에 개발” 지시에 따라 `dev`(`1cc1192`)로 전환했다. 기존 V1/V2·30개 HTTP 작업·생성 타입·최신 디자인을 재사용하며 기존 backend 브랜치는 변경하지 않는다.
2. `TrackSummary.artworkUrl`은 이미 있으나 React 변환에서 버린다. view type/공통 Art에 연결한다. 아티스트 이미지는 계약이 없어 추가하지 않는다.
3. `musicUrl()`은 null을 대체하지 못한다. 허용한 HTTPS 직접 음악 호스트만 사용하고 그 외에는 YouTube Music 검색으로 보낸다. 선택 버튼과 외부 링크는 형제로 분리한다.
4. **V1 145~148행에 이미** NULL이 아닌 `(source,external_id)`의 부분 UNIQUE 인덱스 `uq_artist_external`/`uq_track_external`이 있다. 초기 대조에서 이를 놓쳐 중복 V3를 작성했으나 첫 테스트가 기존 제약을 확인해 불필요한 V3를 제거했다. 기존 인덱스와 트랜잭션 advisory lock을 재사용하며 새 마이그레이션은 추가하지 않는다. 읽기 전용 `backend/catalog/audit-duplicates.sql`을 제공하고 중복은 삭제하지 않는다. V1/V2는 수정하지 않는다.
5. 기존 DB URL allowlist는 기본 빈 값이다. 새 공급자 사용만으로 이미지/링크 호스트를 자동 승인하지 않는다. 표지의 권리 기록·정확한 release 연결·허용 HTTPS 호스트가 모두 맞을 때만 저장한다. 원격 이미지를 다운로드/프록시하지 않는다.

## 구현 경계

- 관리자가 로컬 CLI를 실행하며 기본 dry-run은 DB/DDL 쓰기가 없다. 네트워크 수집과 검수는 DB 쓰기 트랜잭션 밖에서 수행하고, apply만 단일 트랜잭션으로 저장한다. 수집 실패가 있으면 apply하지 않는다.
- MBID가 확정되지 않은 검색 결과는 검토 후보일 뿐 적재하지 않는다. 제목만 같다고 서로 다른 recording을 합치지 않는다. 크레딧의 PRIMARY/FEATURED는 검토한 manifest에서 지정한다.
- MusicBrainz 코어만 요청한다. genre/tag 응답의 자동 연결은 하지 않으며 manifest의 기존 활성 GENRE UUID와 출처/권리 확인만 받아들인다. MOOD는 연결하지 않는다.
- MusicBrainz 호출은 순차·최소1초 간격·제한된 재시도, TheAudioDB는 기본 OFF·30회/분 이하·429 후 제한 대기다. 서버 사용자 API는 공급자를 호출하지 않는다.
- 실제 이용 목적, 유효한 연락처 User-Agent, 검토한 50~100곡 목록, 개별 표지/장르의 사용 권한은 코드가 대신 확정하지 않는다. 미제공 상태에서는 fixture 검사와 비활성 설정만 제공하고 실제 수집/표시 성공으로 보고하지 않는다.
- 세션/CSRF/추천·초대·관심·프론트 색상과 배치를 유지한다. 새 사용자 쓰기 API·Spotify/Last.fm/YouTube Data API·AI·자동 동기화는 추가하지 않는다.

공식 기술 근거: [MusicBrainz API](https://musicbrainz.org/doc/MusicBrainz_API), [호출 제한](https://musicbrainz.org/doc/MusicBrainz_API/Rate_Limiting), [데이터 라이선스](https://musicbrainz.org/doc/MusicBrainz_Database), [CAA API](https://musicbrainz.org/doc/Cover_Art_Archive/API), [TheAudioDB API](https://www.theaudiodb.com/free_music_api), [이용 조건](https://www.theaudiodb.com/docs_terms_of_use.php). 권리 확인은 이 링크를 수집했다는 사실만으로 대체되지 않는다.

## 실제 구현과 EXT 검증 — 2026-11-30

관리자 실행법·manifest·환경변수·실패 코드는 [카탈로그 안내](../backend/catalog/README.md), 실제 권리/데이터 확보 상태는 [출처 검수](../backend/catalog/source-review.md)를 따른다. 아래 PASS는 명시한 환경에서의 결과다. 실제 공급자 통신이나 전체 브라우저↔Spring E2E 성공으로 확대하지 않는다.

| ID | 결과 | 실행 근거 |
| --- | --- | --- |
| EXT-01 | PASS | Artist/Recording JSON fixture의 MBID·한글 이름·제목·전체 참여자 매핑 |
| EXT-02 | PASS, fixture/DB | 동명이곡 다른 Recording MBID 분리, 제목/버전·참여자 충돌 REVIEW; 검색 순위로 적재하지 않음 |
| EXT-03 | PASS, fixture | User-Agent·호스트 제한·1.1초 간격·503/IO/429의 제한 재시도·종료 대기 검사; 실제 검색은 별도 FAIL |
| EXT-04 | PASS, 실제 임시 PostgreSQL | 실제 non-web CLI 기본 dry-run, 스키마/데이터 변화 없음·검토 수치 보고 |
| EXT-05 | PASS, 실제 임시 PostgreSQL | 동일 manifest 재적용·동시 apply, 내부 UUID·user_tracks/user_artists FK·가중치 유지 |
| EXT-06 | PASS | 누락 MBID·없는/충돌하는 원본 REVIEW, 실패 시 0쓰기 보고·입력 오류의 예외 원문 비노출 |
| EXT-07 | PASS | 기존 활성 GENRE만 연결, MOOD·미승인·보조 데이터 라이선스 미완료 제외, 누락 관계 허용 |
| EXT-08 | PASS, fixture/브라우저 | release/group/권리/호스트 확인, CAA 404/503·미승인 null, 실제 img 오류의 기본 아트 복귀 |
| EXT-09 | PASS, fixture | TheAudioDB OFF·429/빈 응답·2.1초 호출 간격·정확한 그룹/참여 아티스트 검수 |
| EXT-10 | PASS, MockMvc+실제 임시 PostgreSQL | 기존72개 회귀 포함 백엔드100개, 30개 HTTP 작업·DTO·세션/CSRF·페이지·GENRE·V1/V2 보존 |
| EXT-11 | PASS, DOM/브라우저 | HTTP artworkUrl 매핑, img/null/onError/변경 URL 재시도·250px 테스트 이미지 로드 |
| EXT-12 | PASS, DOM/브라우저 | 허용 HTTPS 직접 URL 우선, null/undefined/빈 값/위험 URL→YouTube Music 검색 |
| EXT-13 | PASS, DOM/브라우저 | 한글/특수문자 URLSearchParams, target/rel·새 탭 opener=null |
| EXT-14 | PASS, DOM/HTTP 모의 브라우저 | 선택/해제·10곡 상한·독립 듣기 링크·CSRF PUT의 실제 내부 UUID 배열·새로고침 유지 |
| EXT-15 | PASS, DOM/HTTP 모의 브라우저 | 검색 0건 외부 링크만, 선택/등록 요청 없음, HTTP 직접 추가 UI 없음 |
| EXT-16 | 부분 검증, 전체 E2E 미실행 | 실제 PostgreSQL와 브라우저를 각각 검사. 브라우저 API는 Playwright 모의 응답이며 Spring HTTP 서버 연결 아님 |

백엔드: 기존72개+적재16개+공급자12개=**100 PASS/FAIL0/ERROR0/SKIP0**. 실제 임시 DB에 Flyway1/2·업무14테이블을 확인하고 테스트 종료 후 해당 클러스터를 정리했다. 프론트 **98 PASS/13파일**, TypeScript/Vite 빌드·OpenAPI 생성 타입 검사 PASS. 디자인 보드 **3 PASS/49상태**. 최종 HTTP 빌드의 Playwright는 표지/외부 탭, 10곡 저장/복귀, 빈 검색/반응형 **3묶음 PASS·런타임 오류0**, 1440/390/320px에서 가로 넘침 없음. 테스트 이미지는 검증용으로 생성한 SVG이며 실제 음반 표지가 아니다.

### 실제 외부 통신과 미완료

실제 MusicBrainz CLI `--search-artist BTS`를 서버 이름/프로젝트 HTTPS 연락처 User-Agent와 함께 한 번 실행했다. 내부 최대3회 재시도 후 **종료2·PROVIDER_UNAVAILABLE**, 유효 JSON/후보·DB 쓰기 없음. 응답 미확보 원인이 네트워크/TLS/공급자 중 무엇인지는 확정하지 않는다. 추가 반복은 중단했다.

- 실제50~100곡의 검수 manifest·국내 음악 검색 성공률·표지 부족률은 아직 없다. 빈 샘플/합성 fixture를 실데이터로 적재하지 않았다.
- 실제 승인 표지0건. CAA/TheAudioDB 실제 이미지/권리 검증·실제 YouTube Music 검색/재생 결과는 미확인이다. Playwright 외부 탭은 목적지/보안을 확인하기 위한 모의 응답이다.
- 서버 공급자 기본 OFF·호스트 기본 빈 값·프론트 기본 mock은 유지했다. 실제 키·기존 개발 DB·Notion 문서는 변경하지 않았다.
- 다음 순서: 공급자 통신 원인 확인 → 실제 검수 MBID/장르·권리 자료 준비 → 전용 개발 DB dry-run 검토 → 명시 apply/재적용 → 허가받은 서버 실행 환경에서 EXT-16 수행.
