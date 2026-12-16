# 관리자 음악 카탈로그 적재

[구현 명세](https://app.notion.com/p/427d062130a981e99051fe625efec90d) · [설계 대조](../../docs/external-music-implementation-review.md)

음악 검색은 기존 DB를 읽는다. 이 도구는 관리자가 직접 실행하는 일회성 프로세스이며 서버나 사용자용 등록 API를 열지 않는다. **MusicBrainz/표지 연동은 기본 OFF**다. 파일은 기본 시드가 아니며, 앱 시작 시 적재하지 않는다.

2026-11-30 추가: [장애 진단·수동/TheAudioDB metadata 적재](resilience.md). 기존 MusicBrainz `--manifest`와 별도로 외부 호출 없는 `--manual-manifest`, opt-in `--audiodb-manifest`, 요청2회 한도의 `--diagnose-musicbrainz`를 제공한다. [검수한 소량 수동 시드](manual-seed-review.md)는 자동 적재하지 않는다.

## 실행

JDK21·프로젝트 의존성과 마이그레이션된 전용 개발 PostgreSQL이 필요하다. 기존 `DB_URL`(JDBC URL)·`DB_USERNAME`·`DB_PASSWORD`를 실행 환경에 주입한다. `.env.example`은 자동으로 읽지 않으며 실제 자격증명을 파일/명령 이력/커밋에 넣지 않는다.

저장소 루트에서:

```sh
backend/scripts/import-music.sh --help
backend/scripts/import-music.sh --manifest backend/catalog/import-manifest.example.json
backend/scripts/import-music.sh --manifest /absolute/path/reviewed-catalog.json --dry-run
backend/scripts/import-music.sh --manifest /absolute/path/reviewed-catalog.json --apply
```

기본은 dry-run이다. dry-run은 Flyway까지 비활성화해 DDL/DML을 쓰지 않으며 기존 스키마를 validate한다. apply만 기존 Flyway 이력을 확인하고 단일 트랜잭션으로 카탈로그를 저장한다. 기존 V1/V2는 변경하지 않았으며, 아티스트 사진 추가에 필요한 V3(image_url)를 적용해야 한다. dry-run은 스키마를 변경하지 않으므로 V2까지만 적용된 DB에서는 먼저 별도 승인한 마이그레이션 절차를 완료한다. [웹 서버 없는 준비 방법](resilience.md#사진-컬럼v3과-dry-run-전제). 상대 manifest 경로는 호출한 디렉터리 기준이다. 예시 JSON은 빈 배열이라 실제 곡을 만들지 않는다.

공급자 사용을 검토한 비상업 개발 환경에서만 `MUSICBRAINZ_ENABLED=true`와 `MUSICBRAINZ_USER_AGENT`를 환경으로 설정한다. User-Agent는 `TUNIT/0.1 (실제 연락 가능한 이메일 또는 HTTPS URL)` 형식이다. 템플릿/가짜 연락처는 거절한다. 명세의 코어 시험 수집 범위만 지원하며 다른 이용 범위는 별도 검토가 필요하다.

```sh
backend/scripts/import-music.sh --search-artist 'BTS'
backend/scripts/import-music.sh --search-recording 'recording:"Dynamite" AND artist:"BTS"'
```

검색은 최대20개 검토 후보만 출력하며 DB에 연결하거나 적재하지 않는다. 후보 MBID·실제 이름·참여자·녹음 버전을 검토한 뒤 manifest를 작성한다. 이름만 같은 라이브/리마스터/다른 녹음 ID는 합치지 않는다.

## Manifest

최상위 필드는 `usage="NON_COMMERCIAL_DEVELOPMENT"`, `artists`(최대200개), `recordings`(최대100개)다. 검토자·참고 기록·시각을 채우지 않은 승인 항목은 검수 완료로 취급하지 않는다. 아래는 **필드 설명용**이며 `<...>`를 실제로 검토한 값으로 바꿔야 한다.

```json
{
  "usage": "NON_COMMERCIAL_DEVELOPMENT",
  "artists": [{"mbid":"<Artist MBID>","expectedName":"<원본 이름>","genres":[]}],
  "recordings": [{
    "mbid":"<Recording MBID>",
    "expectedTitle":"<원본 제목/버전>",
    "credits":[{"mbid":"<Artist MBID>","expectedName":"<원본 아티스트 이름>","role":"PRIMARY"}],
    "creditsApproval":{"approved":false,"reviewer":"","reference":"","reviewedAt":null},
    "genres":[],
    "artwork":null,
    "externalLink":null
  }]
}
```

`credits`는 원본의 전체 참여자와 일치해야 한다. 역할은 검토한 `PRIMARY`/`FEATURED`만 지정하며 PRIMARY가 최소1명 필요하다. 이름·제목·MBID가 다르거나 참여자가 불명확하면 REVIEW로 제외한다. 확정되지 않은 곡을 추정해서 생성하지 않는다.

승인 구조는 `approved`, `reviewer`, `reference`, `reviewedAt`(ISO8601 Instant)다. `approved=true`와 비어 있지 않은 검토자/근거, 미래가 아닌 검토 시각이 필요하다. **이는 관리자가 제공한 검수 기록이며 소프트웨어가 권리를 취득/증명하는 것이 아니다.** 실제 검토 근거와 manifest를 보존해야 한다.

## 장르

`genres`의 항목:

```json
{"tagId":"<기존 활성 GENRE 내부 UUID>","source":"MANUAL_REVIEW","license":null,"attribution":null,"shareAlikeAcknowledged":false,"approval":{"approved":false,"reviewer":"","reference":"","reviewedAt":null}}
```

GENRE만 연결하며 MOOD/비활성/없는 태그는 거절한다. 새 태그를 자동 생성하지 않는다. MusicBrainz genre/tag를 API에서 자동 수입하지 않는다. 별도 검수한 보조 데이터 연결을 선언할 때는 `source="MUSICBRAINZ_SUPPLEMENTARY"`, `license="CC-BY-NC-SA-3.0"`, attribution·동일조건 확인·승인 기록이 모두 필요하다. 장르가 없으면 빈 관계다. 사용자 온보딩의 GENRE/MOOD 기본 목록 마련은 별도 카탈로그 관리 사항이다.

## 표지와 직접 음악 링크

`artwork` 항목:

```json
{"provider":"COVER_ART_ARCHIVE","releaseMbid":"<Recording과 실제 연결된 Release MBID>","releaseGroupMbid":null,"approvedUrl":"https://<승인된 정확한 CDN 호스트>/<검수한 250px 표지>","approval":{"approved":false,"reviewer":"","reference":"","reviewedAt":null}}
```

- Recording ID를 Release ID로 쓰지 않는다. 그룹을 지정하면 해당 release와 그 그룹의 연결까지 확인한다.
- CAA의 JSON front/250px 후보와 검수한 URL이 정확히 같고 `CATALOG_ARTWORK_HOSTS`가 허용한 HTTPS 호스트여야 한다. HTTP/임의 리다이렉트/미확인 권리/없는 이미지/장애는 null+기존 추상 아트다. CAA의 community `approved`는 저작권 허가로 해석하지 않는다.
- 이미지 파일은 다운로드·프록시하지 않는다. JSON 메타데이터와 최종 CDN 후보 URL만 검사한다. CAA의 `/front-250` 리다이렉트를 무조건 신뢰하지 않는다.
- TheAudioDB는 `provider="THEAUDIODB"`로 지정하고 release/group/artist MBID가 정확히 일치해야 한다. `THEAUDIODB_ENABLED=false`가 기본이며 승인한 샘플만 true로 켠다. 공개 개발 키 `123` 또는 서버 환경의 `THEAUDIODB_V1_KEY`를 사용한다. 유료 키를 프론트에 넣지 않는다.
- `externalLink`는 `{"url":"https://<허용 음악 호스트>/<직접 검수한 곡>","approval":{...}}`이다. `CATALOG_EXTERNAL_HOSTS`와 별도 검토가 필요하다.
- 두 서버 allowlist는 기본 빈 값이며 정확한 HTTPS 호스트만 쉼표로 지정한다. 새 공급자를 켠다고 호스트/저작권을 자동 승인하지 않는다. 프론트의 기본 음악 호스트(YouTube·Spotify·Apple Music·SoundCloud) 외 승인 서비스는 공개 설정 `VITE_CATALOG_EXTERNAL_HOSTS`에도 정확한 호스트를 명시한다.
- 새 검수 URL이 없는 재수집은 이미 저장된 URL을 임의로 지우지 않는다. 기존 자료의 권리 철회/정리는 자동 처리하지 않으므로 별도 검수한다.

## 중복·실패·보고

V1의 부분 UNIQUE `(source,external_id)`와 트랜잭션 advisory lock을 사용한다. 같은 MBID는 기존 TUNIT UUID를 재사용하고 user_tracks/user_artists를 보존한다. 동명이곡의 다른 Recording MBID는 별도 곡이다. 기존 참여자/역할과 충돌하면 해당 곡을 REVIEW로 제외하며 기존 관계를 삭제하지 않는다.

공급자 조회는 쓰기 트랜잭션 밖에서 끝낸다. 코어 공급자 장애가 있으면 apply를 막고 코드/검토 목록을 출력한다. 알려진 부재/검토 불가 항목은 REVIEW로 제외한다. 선택 이미지/장르 문제는 기본 아트/빈 관계로 처리한다. DB 오류는 해당 apply 전체를 롤백한다.

JSON 보고의 `inserts/updates/skips`는 아티스트·곡 원본 수, `relationshipInserts`는 참여자/장르 관계 수, `reviewCount`는 검토 사유 수(같은 항목의 여러 사유 포함)다. `applied=false`인 dry-run 수치는 예정치다. 비정상 종료코드는2이며 실제 키·응답 본문·예외 원문을 출력하지 않는다.

MusicBrainz는 최소1.1초, TheAudioDB는 최소2.1초 간격이다. 통신/503은 최대3회, 429는 최대3회·60초 단위 대기, 긴 Retry-After는 중단한다. 응답은 최대1MiB/요청10초다. CLI는 같은 OS 계정의 동시 실행을 잠그고 종료 전에 마지막 호출 간격을 채운다. **같은 출발 IP를 공유하는 다른 계정/서버의 작업까지 조율하지는 않으므로 별도 병렬 실행을 피한다.** DB 잠금 대기는10초, 트랜잭션 제한은30초다. 자동 재실행/스케줄은 없다.

기존 중복이 의심되면 연결 환경을 지정한 psql로 읽기 전용 점검을 한다. JDBC URL을 psql에 그대로 넘기지 않는다.

```sh
psql -X -v ON_ERROR_STOP=1 -f backend/catalog/audit-duplicates.sql
```

초기50~100곡의 국내/영문·동명이곡·라이브/리마스터·피처링·복수 장르·커버 없음 사례, 실제 사용권과 출시 조건은 별도 검토 목록에 기록한다. 현재 빈 샘플은 이 검수 완료를 의미하지 않는다.

## 곡 표지 전용 안전 백필

[2026-12-01 검수 결과와 ART/FALL 판정](../../docs/artwork-source-review.md)을 먼저 확인한다. `artwork-enrichment-reviewed.json`은 기존7그룹/50곡 UUID만 바인딩한 별도 입력이며, 현재 **승인0·모든 url=null**이다. 미승인 CDN URL은 실행용 manifest에 넣지 않는다.

`--artwork-manifest`는 기본 dry-run이다. UUID/source/externalId/title 전체를 확인하고 승인된 identity/front/사용권/HTTPS exact host가 모두 있을 때만 기존 `tracks.artwork_url`을 갱신한다. INSERT/제목 변경/참여자 추가/선호 변경은 없고 기존 non-null 표지도 보존한다. 보고의 albumGroups/approvedGroups는 그룹 수, updates/skips는 곡 수다.

DB 환경변수와 Java21을 준비한 관리자는 **실행 중인 서버 JAR를 덮어쓰지 않고 따로 빌드한 산출물**을 지정한다. 아래는 dry-run만 수행한다.

```sh
TUNIT_ARTWORK_JAR=/absolute/path/to/tunit-backend-0.1.0-SNAPSHOT.jar
"$JAVA_HOME/bin/java" -jar "$TUNIT_ARTWORK_JAR" --catalog-import \
  --artwork-manifest "$PWD/backend/catalog/artwork-enrichment-reviewed.json" --dry-run
```

현재는 승인0이므로 apply하지 않는다. 이후 권리 증거·판본·표시 조건을 확정한 경우에만 대상DB/백업/격리DB 검사·dry-run을 마친 뒤 `--apply`를 명시한다. `import-music.sh`도 새 옵션을 지원하지만 clean 빌드를 하므로 실행 중인 개발 JAR와 병행하지 않는다.

외부 검색/resolve에서 승인 정보를 사용하려면 Spring 시작 환경의 `CATALOG_ARTWORK_MANIFEST`에 검수 파일 경로를 지정한다. 기본은 빈 값이며 파일은 시작할 때만 읽는다. 승인 호스트는 import와 Spring의 `CATALOG_ARTWORK_HOSTS` 양쪽에 정확히 설정한다. 현재는 승인 호스트 추가나 서버 재시작을 하지 않았다. 저작자 표시 필수 자료는 UI 조건을 충족하기 전 `ARTWORK_ATTRIBUTION_UI_REQUIRED`로 보류한다.

## 아티스트 사진 별도 적재

`artist-photos-reviewed.json`은 기존 `manual-seed-reviewed.json`의 동일 UUID/외부 키를 사용하는 사진6명 전용 입력이다. 앨범 표지는 포함하지 않는다. [검수 기록](artist-photo-source-review.json)에 저작자·라이선스·원본·ID·이용 범위가 있고 서비스 하단에서 같은 출처를 공개한다. The Beatles는 null, 앨범 표지는0/50이다. 원본 파일 바이너리는 레포에 없다.

DB_URL/DB_USERNAME/DB_PASSWORD를 이미 전용 개발 환경에 설정한 관리자만 아래를 실행한다. 기존7명/50곡 메타데이터 시드를 먼저 적용한다. 기본은 dry-run이며 `--apply`를 명시해야 갱신된다. import와 별도로, 사용자 본인이 Spring을 실행할 때에도 같은 검수 host 환경변수를 주입해야 API가 URL을 노출한다. `.env.example`은 자동 로드되지 않는다. 실행 중인 Spring이 있다면 clean 빌드 도구를 동시에 사용하지 않는다.

```sh
export CATALOG_ARTWORK_HOSTS=upload.wikimedia.org
backend/scripts/import-music.sh --manual-manifest backend/catalog/artist-photos-reviewed.json --dry-run
backend/scripts/import-music.sh --manual-manifest backend/catalog/artist-photos-reviewed.json --apply
```

V3는 기존 V1/V2를 수정하지 않고 nullable `artists.image_url`만 추가한다. 사진의 `provider=REVIEWED_EXTERNAL`, `artistExternalId` 일치, 별도 approval, HTTPS exact host가 모두 필요하다. MusicBrainz manifest의 ArtistInput에도 optional image를 지원한다. TheAudioDB 경로는 `strArtistThumb` 후보가 있어도 자동 승인하지 않으며 `provider=THEAUDIODB` 별도 이미지 승인과 정확한 후보 URL 일치가 필요하다. 이름/장르/곡/선호 정책은 그대로다. manifest에 image가 없거나 null이면 기존 사진을 삭제하지 않는다.

실제 서비스 GENRE/MOOD 시드는 아직 별도 검수 대상이다. 사진 적재는 태그를 만들거나 임의 아티스트 장르를 넣지 않는다. 이6건은 비상업 개발 검수 범위이며 상업 출시·초상권 검수를 포괄 승인한 것이 아니다.
