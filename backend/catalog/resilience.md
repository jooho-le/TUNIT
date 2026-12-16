# 외부 음악 장애 대응·오프라인 적재

**2026-12-01:** 이 문서는 기존 관리자 경로의 실행 안내다. 사용자용 새 실시간검색/장애 대체는 [실시간 검색 계약](live-search.md)을 따른다. 기존GET는DB전용, 새searchGET만opt-in외부후보를조회한다. 수동시드가실시간미등록곡검색을대체한다는이전정책은폐기됐다.

[설계 대조](../../docs/external-music-resilience-review.md) · [Notion 명세](https://app.notion.com/p/427d062130a981bbb1a7c9cf71a16be1)

기존 `--manifest`는 MusicBrainz의 정확한 MBID 직접 조회를 계속 사용한다. 검색 장애가 발생해도 저장 중인 음악·사용자 API는 공급자를 호출하지 않는다. 다른 공급자/수동 경로로 자동 전환하지 않는다.

## 안전한 진단

실행 환경에 MUSICBRAINZ_ENABLED=true와 의미 있는 MUSICBRAINZ_USER_AGENT를 주입한 관리자가 한 번 실행한다. `.env`를 자동 로드하거나 설정을 영구 변경하지 않는다.

```sh
backend/scripts/import-music.sh --diagnose-musicbrainz
```

Artist 검색(BTS)·명세에 있는 The Beatles Artist MBID 직접 조회를 **각1회** 수행한다. 요청 사이 최소1.1초, timeout/HTTPS 검증/호스트 제한은 유지한다. 일반 수집의 최대3회 재시도를 진단에 반복 적용하지 않는다. 이 모드는 DB/웹 서버를 열지 않는다.

출력은 operation/httpStatus/diagnostic/attempts뿐이다. HTTP_429/502/503/504, DNS_FAILURE, TLS_FAILURE, TIMEOUT, CONNECT_FAILURE, IO_FAILURE 등을 구분하며 주소·본문·헤더/연락처·키·예외 메시지는 출력하지 않는다. 모두200일 때 종료0, 일부 실패는 종료2다. 검색503·직접 조회200은 검색 경로 문제의 가능성을 보여줄 뿐 IP 제한/서버 혼잡의 원인을 확정하지 않는다.

## 공급자 없는 수동 경로

DB 환경변수는 기존처럼 프로세스에 주입한다. 전용 개발 DB에 V1/V2/V3가 적용되어 있어야 기본 dry-run이 스키마를 validate할 수 있다. **수동 경로는 MusicBrainz/TheAudioDB 호출을 전혀 하지 않는다.**

```sh
backend/scripts/import-music.sh --manual-manifest backend/catalog/manual-manifest.example.json
backend/scripts/import-music.sh --manual-manifest backend/catalog/manual-seed-reviewed.json --dry-run
backend/scripts/import-music.sh --manual-manifest backend/catalog/manual-seed-reviewed.json --apply
```

빈 example은0건이다. 별도 `manual-seed-reviewed.json`은 [출처 대조](manual-seed-review.md)를 한 실제 소량 metadata다. 앱 시작에 실행하지 않으며 실제 개발 DB에는 자동 적용하지 않는다. apply 전 dry-run을 검토한다. CLI wrapper와 PostgreSQL 검사 스크립트는 번호 사본/과거 migration이 JAR에 섞이지 않도록 **생성물만 clean 후 빌드**한다. `backend/build/`의 이전 검사 보고가 필요하면 별도로 보관한다.

새 manifest 형식은 usage=`NON_COMMERCIAL_DEVELOPMENT`, provider=`MANUAL_REVIEWED` 또는 `THEAUDIODB`, artists(최대200), tracks(최대100)다. 기존 MusicBrainz manifest를 바꾸지 않는다. 수동 옵션에 THEAUDIODB manifest를 넘기는 등 경로/출처가 다르면 DB 접근 전에 거절한다.

| 항목 | 필수 검수와 의미 |
| --- | --- |
| Artist | externalId(관리한 안정된 로컬 키 또는 실제 공급자 ID), name, approval, 선택 internalId/genres/reuse/image |
| Track | externalId, title, version, albumId, creditsComplete=true, 전체 credits, approval, 선택 internalId/genres/artwork/externalLink/reuse |
| Credit | artistExternalId·expectedName·PRIMARY/FEATURED. 같은 manifest의 검수된 아티스트만 참조, PRIMARY 최소1명 |
| Approval | approved=true, 비어 있지 않은 reviewer/reference, 미래가 아닌 reviewedAt. 별도 승인 없이 임의로 true를 채우지 않음 |
| GENRE | 기존 활성 GENRE UUID와 수동/라이선스 검수. MOOD·미검수·새 장르 자동 생성 없음 |
| Artist image | provider/artistExternalId/url/approval. metadata 승인과 별도로 권리·동일 아티스트 ID·HTTPS exact host 검수. null이면 기존 사진을 삭제하지 않음 |
| Artwork | url/albumId/approval. 트랙과 같은 albumId·별도 권리 근거·허용 HTTPS 호스트. 불확실하면 null |
| ExternalLink | 기존 url/approval 구조와 서버 호스트 허용 목록. 없으면 React의 YouTube Music 검색 링크 사용 |

`internalId`는 TUNIT 내부 UUID다. manifest에서 생략하면 신규 행에 UUID를 생성하며 다음 실행에서는 source/externalId로 동일 행을 찾는다. 수동 externalId를 MusicBrainz MBID라고 저장하지 않는다. 앨범·번호를 포함한 키를 안정적으로 관리하고 다른 버전/라이브/리마스터를 같은 키로 덮어쓰지 않는다.

## 공급자를 바꿔도 기존 선호 보존

기본은 `(source,external_id)`가 같은 행만 재사용한다. 다른 출처/동명이곡을 이름으로 합치지 않는다. 이미 등록된 행을 **직접 검수해 같은 녹음임을 확정했을 때만** 각 입력의 reuse를 지정한다.

```json
{"source":"MUSICBRAINZ","externalId":"<실제로 저장된 원본 MBID>","internalId":"<기존 TUNIT UUID>","approval":{"approved":false,"reviewer":"","reference":"","reviewedAt":null}}
```

실제 기존 source/externalId/internalId와 승인 기록이 모두 맞아야 한다. 원래 행의 source/external_id·user_tracks/user_artists FK를 바꾸지 않는다. 추후 재적용에도 같은 매핑을 제공해야 하며 provider alias를 자동 저장하지 않는다. 별도 승인이 없거나 ID가 충돌하면 `CATALOG_IDENTITY_CONFLICT_NO_WRITES`로 중단한다. 아티스트/곡의 ID 충돌은 쓰기 전에 검사하며 DB 오류 시 전체 트랜잭션이 롤백된다. 기존 참여자/역할을 임의 삭제하지 않는다.

## TheAudioDB metadata 경로

표지용 THEAUDIODB_ENABLED와 별개로 **THEAUDIODB_METADATA_ENABLED=false**가 기본이다. 실제 용도·약관·전체 크레딧을 검토한 관리자가 이 플래그와 THEAUDIODB_USER_AGENT를 실행 환경에 주입한다. 키는 기존 서버 전용 THEAUDIODB_V1_KEY를 사용하며123은 공개 개발 키다.

```sh
backend/scripts/import-music.sh --audiodb-manifest backend/catalog/audiodb-manifest.example.json --dry-run
backend/scripts/import-music.sh --audiodb-manifest /absolute/path/reviewed-audiodb.json --apply
```

- provider=`THEAUDIODB`, 아티스트/곡 externalId와 albumId는 **실제 TheAudioDB 숫자 ID**다. artist.php/track.php의 응답 ID·원본 이름/곡명·앨범·대표 아티스트를 대조한다. MusicBrainz 호출/MBID 요구는 없다.
- `idArtist` 하나는 전체 참여자 목록이 아니다. 관리자가 별도 출처로 version·전체 크레딧을 검수해 creditsComplete/approval을 제공해야 하며 API에 없는 피처링을 자동 추정하지 않는다. 검토가 부족하면 REVIEW로 제외한다.
- 소량 조회가 성공했다는 이유로 일반 대체 공급자로 자동 채택하지 않는다. 기본OFF·최소2.1초 간격·429 대기·제한 재시도·공급자 실패 시 apply 중단을 유지한다.
- 장르/썸네일 필드를 자동 수입하지 않는다. 검수 이미지가 원본 응답의 썸네일과 같아도 별도 권리/album/호스트 승인이 필요하다. 이미지 파일/가사/오디오/YouTube 검색 결과는 적재하지 않는다.

진단·실제 공급자 표본, fixture, 임시 PostgreSQL, 전체 E2E는 [검증 기록](../../docs/test-results.md)에서 구분한다.

## 사진 컬럼(V3)과 dry-run 전제

현재 Artist Entity는 V3의 nullable `artists.image_url`을 사용한다. **V2까지만 적용한 DB는 새 코드의 dry-run에서도 validate에 실패**한다. dry-run이 자동으로 마이그레이션하도록 바꾸지 않는다.

전용 개발 DB에 환경변수를 이미 주입한 관리자는 기존 승인된 마이그레이션 절차를 사용한다. 웹 서버 없이 준비하려면, 실제로 비어 있는 `manual-manifest.example.json`에 명시적 `--apply`를 실행해 V1/V2/V3를 적용할 수 있다. 이는 **스키마 변경 승인 명령**이며 카탈로그 행은0건이다. 기존 DB를 초기화하거나 V1/V2를 수정하지 않는다. 아래는 안내일 뿐 사용자 DB에서 자동 실행하지 않았다.

```sh
backend/scripts/import-music.sh --manual-manifest backend/catalog/manual-manifest.example.json --apply
backend/scripts/import-music.sh --manual-manifest backend/catalog/manual-seed-reviewed.json --dry-run
backend/scripts/import-music.sh --manual-manifest backend/catalog/manual-seed-reviewed.json --apply
```

## 사진6명은 별도 opt-in

기존7명/50곡 metadata 시드에 이미지를 자동 추가하지 않는다. [사진 검수 기록](artist-photo-source-review.json)과 서비스 하단 출처 표시를 함께 유지한다. metadata 적용 후 별도 manifest를 사용한다.

```sh
export CATALOG_ARTWORK_HOSTS=upload.wikimedia.org
backend/scripts/import-music.sh --manual-manifest backend/catalog/artist-photos-reviewed.json --dry-run
backend/scripts/import-music.sh --manual-manifest backend/catalog/artist-photos-reviewed.json --apply
```

관리자 CLI와 사용자가 실행할 Spring 프로세스 모두 동일한 승인 host를 주입해야 한다. 기본 host/공급자 플래그는 비어 있거나 OFF다. TheAudioDB Artist `strArtistThumb` 파싱도 있지만 `THEAUDIODB` 이미지 승인·ID·후보 URL 일치를 별도로 검증한다. 공개 응답의 사진/썸네일 후보가 있다는 이유로 `r2.theaudiodb.com`을 허용 목록에 추가하지 않는다.

2026-11-30 두 명세 대조 결과: 실제 임시 PostgreSQL/non-web CLI에서7명/50곡·사진6건, photo dry-run의 변경 예정6/실제 변경0, apply6·재적용0·metadata 재적용 후 사진 유지·UUID/선호 FK 보존을 확인했다. MusicBrainz503을 가정한 자동 검사에서도 수동7명/50곡+사진6명 계획은 외부 호출0이다. 백엔드123개 PASS. 사진6/7·실제 승인 앨범 표지0/50이며 **실제 브라우저 표시 수는 미측정**이다. 사용자의 지속 개발 DB는 변경하지 않았다. 최신 실측/미완료는 [두 문서 대조 기록](../../docs/work-log/2026-11-30-resilience-photo-cross-check.md)을 따른다.
