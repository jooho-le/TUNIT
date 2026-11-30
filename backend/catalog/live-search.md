# 사용자 실시간 외부 음악 검색 — 2026-12-01 백엔드 계약

[정본 대조](../../docs/live-search-design-review.md). 기존 catalog GET은 DB 전용이고, 새 search GET은 DB 우선+부족분 외부 후보 조회다. 검색만으로 catalog/선호를 저장하지 않는다. 관리자의7명/50곡/사진6명 시드는 유지하며 사용자 검색을 대체하지 않는다.

## API 및 프론트 연결 순서

Base `/api/v1`, session 로그인 필수. 모든 POST에는 `/auth/csrf`의 headerName/token 필요. 반환/오류는 [OpenAPI](../../contracts/backend-foundation.openapi.json)와 생성 TS 타입을 따른다.

| 요청 | 응답/동작 |
| --- | --- |
| `GET /catalog/search/artists?q=...&limit=20` | UnifiedCatalogSearchResponse, DB+외부 아티스트 후보 |
| `GET /catalog/search/tracks?q=...&limit=20&artist=...` | 같은 DTO, artist는 선택 인자 |
| `POST /catalog/resolve/artists` | `{candidateToken}`만 허용,200 ArtistSummary |
| `POST /catalog/resolve/tracks` | `{candidateToken}`만 허용,200 TrackSummary |

입력은 NFKC/공백/소문자 정규화 후2~100글자, 제어/format 문자는 거부한다. limit1~20(설정된 최대를 넘으면400), q 생략/빈값/한 글자도400이다. 기본 목록은 원래 catalog GET을 사용한다.

LOCAL 아이템은 catalogId를 바로 사용한다. EXTERNAL은 selectable=true일 때 사용자에게 발급된 candidateToken을 종류에 맞는 resolve POST로 보낸다. 새 원본 ID/URL/곡명으로 직접 등록하는 body는 허용하지 않는다.409 CANDIDATE_EXPIRED이면 다시 검색한다.409 IDENTITY_REVIEW_REQUIRED/CREDITS_REVIEW_REQUIRED는 선택 보류,503 EXTERNAL_PROVIDER_UNAVAILABLE는 원본 재확인 실패다. 등록 성공 후 **반환된 내부 UUID로 기존 `PUT /me/taste`**를 사용한다. resolve는 user_artists/user_tracks를 바로 바꾸지 않는다.

미래 프론트는 input debounce300~500ms/이전 요청 취소를 적용하고 status/externalStatus/providerStatuses를 표시한다. React 화면·http.ts adapter/addArtist/addTrack은 이번에 구현하지 않았다. 생성 타입만 추가했다.

## 상태와 데이터

- LOCAL_ONLY/NOT_QUERIED: DB 충분. LOCAL_ONLY/DISABLED: 전체 기능/공급자/유효한 연락처 설정 없음.
- COMPLETE/OK: 조회 정상(실제 외부0건도 포함). PARTIAL/OK: 일부 장애 후 다른 공급자 정상.
- EXTERNAL_UNAVAILABLE/UNAVAILABLE: 외부 장애, DB 결과는 유지. RATE_LIMITED/RATE_LIMITED: 추가 호출 안 함, Retry-After 초 제공(검색 HTTP는200).
- TheAudioDB title-only 곡 검색은 UNSUPPORTED_QUERY. 임의 가수를 만들지 않는다. MusicBrainz 실패와 함께면PARTIAL/UNAVAILABLE, AudioDB만 활성일 때는LOCAL_ONLY/NOT_QUERIED로 providerStatuses를 확인한다.
- MusicBrainz 후보가 있어도 **기존 LOCAL과 중복되지 않는 선택 가능한 후보**가 부족하면 TheAudioDB를 조회한다. 반환 순서는 LOCAL→선택 가능한 외부→검토 보류 후보이며, 보류 후보가 limit을 선점하지 않는다. 같은 MBID의 보류 후보를 추가 검증한 경우 검증된 후보를 사용한다. 이름으로 공급자 간 결과를 합치지 않는다.
- TheAudioDB V1의 idArtist는 전체 credits가 아니다. 원래 곡 후보는 CREDITS_REVIEW_REQUIRED/selectable=false/token=null로 유지한다. 다만 공식 응답의 `strMusicBrainzID`·`strMusicBrainzArtistID`·`strMusicBrainzAlbumID`가 모두 유효한 MBID이면 요청당 최대1건의 정확 Recording 조회로 교차 검증한다. Recording ID·제목·PRIMARY 아티스트 MBID·release-group 소속 release 및 **전체 artist-credit**가 확인된 경우에만 별도 **MUSICBRAINZ 후보**를 제공한다. release-group ID를 release ID로 저장하지 않는다. 원래 AudioDB 숫자 ID/참여자를 MBID로 바꾸거나 이름으로 병합하지 않는다. Artist는 기존 숫자 ID lookup/이름 대조 후 등록 가능하다.
- MusicBrainz 곡은 Recording MBID와 조회한 제목·버전·release ID·artist-credit를 대조한다. PRIMARY 최소1명, 명시적인 feat/featuring/ft joinphrase만 FEATURED로 처리한다. 다른 공급자/원본 ID를 이름으로 합치지 않는다.
- 새 외부 이미지/장르는 기본적으로 권리 미검수 상태다. 미승인 raw URL/genre를 내보내거나 저장하지 않는다. 로컬 `CATALOG_ARTWORK_MANIFEST`에서 exact provider/Recording/Release/제목/버전과 권리/호스트가 모두 승인된 곡만 검색 응답에 artworkUrl/imageStatus=APPROVED를 제공하고 resolve 시 같은 검수 정보로 저장한다. 추가 공급자 호출이나 GET DB 쓰기는 없다. 나머지 곡은 null/UNREVIEWED, 기존 LOCAL 이미지는 기존 Mapper를 사용한다. 현재 실제 승인은0/50이며 [P0 실측](../../docs/artwork-source-review.md)을 따른다.
- version/album은 후보 정체성 검증용이며 현재14테이블에 새 필드를 추가하지 않았다. 기존 LOCAL에는 해당 값이 없어 null이다. Recording ID로 버전 정체성을 보존한다.

## 설정 및 이용 조건

기본 OFF다. `.env.example`은 자동 로드되지 않는다. 개발/비상업 이용 조건을 검토한 뒤 새 프로세스 실행 환경에만 다음을 주입한다. 개인 키/연락처를 Git에 넣지 않는다.

```sh
export CATALOG_LIVE_SEARCH_ENABLED=true
export CATALOG_LIVE_MUSICBRAINZ_ENABLED=true
export MUSICBRAINZ_USER_AGENT='TUNIT/0.1 (https://github.com/jooho-le/TUNIT)'
export CATALOG_LIVE_THEAUDIODB_ENABLED=true
export THEAUDIODB_USER_AGENT='TUNIT/0.1 (https://github.com/jooho-le/TUNIT)'
export THEAUDIODB_V1_KEY=123
```

위 UA는 실제 프로젝트 URL 예시다. 운영하는 연락처로 검토해 사용한다. 무료123은 공개 개발 키다. 기존 MUSICBRAINZ_ENABLED/THEAUDIODB_ENABLED/THEAUDIODB_METADATA_ENABLED와 새 웹 플래그는 독립적이다. 예시를 작성했다고 사용자의 실제 env나 기존8080 서버를 바꾼 것은 아니다.

기본값: 최소2자/결과20·정상캐시300초/실패30초·후보600초·사용자6회/슬라이딩분+burst2·웹 provider timeout3000ms/총6000ms·cache1000/token10000. `backend/.env.example`의 CATALOG_LIVE_*는 실제 application.yml/검증된 ConfigurationProperties에 바인딩한다. timeout은최대5000ms·총budget최대8000ms, min q는2미만 불가, 결과limit은20초과 불가다.

같은 질의는 provider별 single-flight로 합친다. 캐시 key는 hash이고 query/kind/artist/limit/정책 버전을 구분한다. 토큰은32바이트 난수, 서버 hash cache·사용자ID/종류 바인딩, 만료/퇴출/재시작 시409다. 기존 UUID가 있으면 재조회/중복 INSERT하지 않는다. 미등록 원본은 외부 lookup을 완료한 뒤, 기존 CLI와 같은 catalog advisory lock 아래 짧은 트랜잭션에서만 등록한다.

429 Retry-After(숫자/HTTP-date)는 요청 thread에서 기다리지 않고 해당 공급자를skip한다. 연속실패3회면30초OPEN. 정상/오류/캐시/호출수/지연/대체 여부만 로그로 기록하고 검색어·원문·UA·키·토큰·쿠키를 기록하지 않는다.

503의 Retry-After도 지키며 `retryAfterSeconds`로 전달한다. 이 시간 동안 교차 검증이 차단되면 보류 상태를 유지한다. 이후 사용자가 다시 요청하면 검색 캐시를 재사용하고, 아직 실행하지 못한 정확 조회만 호출할 수 있다. 서버의 자동 재시도·sleep은 없다. 정확 조회도 기존 shared budget·회로·timeout·전체6초 예산·캐시를 적용한다. 실제 HTTP 상태/예외 종류와 circuit skip을 민감정보 없이 로그에 기록한다.

MBID 누락/불일치, 제목 차이, 앨범 그룹이 정확 조회에 포함되지 않음, 전체 크레딧 누락, 원본 장애/요청 제한이면 계속 보류한다. Recording 조회에 포함되는 release 목록이 제한될 수 있어, 실제로 확인하지 못한 그룹을 임의 승인하거나 전체 release를 순회 수집하지 않는다. 이미지·장르 승인과는 별개이며 권리 상태를 변경하지 않는다.

## 실제 Recording 검증 실행

`backend/scripts/verify-live-recording.py`는 명시적인 opt-in이 있어야 실행된다. PostgreSQL 도구·Java21·빌드된 JAR가 필요하다. 기존 개발 DB/서버 대신 자체 임시 SCRAM PostgreSQL과 무작위포트 Spring을 사용하고 생성한 프로세스만 종료한다. 공개 표본2개와 최대1회 캐시 후속 GET만 사용한다. 인증·CSRF는 정상 경로로 처리한다.

```sh
python3 backend/scripts/verify-live-recording.py \
  --allow-live-requests \
  --jar backend/build/libs/tunit-backend-0.1.0-SNAPSHOT.jar \
  --report-dir .preview/recording-verification
```

실행 중인 개발 서버의 JAR를 덮어쓰지 않도록 이미 빌드한 별도 산출물 경로를 `--jar`에 지정할 수 있다. 종료0은 MusicBrainz 직접 Recording 검색부터 저장까지 확인,2는 공급자 장애/미검증을 포함한 PARTIAL,1은 검사 실패다. 보고서는 fixture/실제 공급자·직접 검색/교차 검증을 구분한다. [최신 실측과 남은 한계](../../docs/live-search-test-matrix.md)를 확인한다.

## IP 예산의 배포 범위

CLI와 웹은 동일 사용자/호스트의 private `TUNIT_PROVIDER_BUDGET_DIRECTORY`(미설정 시 java.io.tmpdir 아래 사용자별 디렉터리)를 공유한다. MB1.1초/AudioDB2.1초 슬롯 및Retry-After를파일 잠금으로 공유한다. 파일에는timestamp만 쓰고 실패 시 외부 호출을 차단한다. 디렉터리/파일 권한은700/600이며 symlink를 따르지 않는다.

**서로 다른 호스트/컨테이너에서 같은NAT를 쓰면 로컬 파일/JVM만으로 전체 IP 제한을 보장하지 않는다.** P0는 외부 호출worker1개만 활성화하거나 동일 budget 디렉터리를 안전하게 공유해야 한다. 그 조건을 충족하지 않고 모든 replica/관리자 CLI에서 live를 켜지 않는다. Redis/Kafka·추가 DB테이블은 넣지 않았다.

[MusicBrainz API](https://musicbrainz.org/doc/MusicBrainz_API)·[호출 제한](https://musicbrainz.org/doc/MusicBrainz_API/Rate_Limiting)·[TheAudioDB API](https://www.theaudiodb.com/free_music_api)·[약관](https://www.theaudiodb.com/docs_terms_of_use.php)을 검토했다. 무료개발/비상업과 상업·앱스토어 공개, 코어 메타데이터와 보조장르/개별 이미지 권리를 구분한다. 실제 출시 전 재검수가 필요하다.
