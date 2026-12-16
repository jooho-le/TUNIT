# 7개 앨범 표지 출처·권리 검수 — 2026-12-01

**실제 표지 표시 작업은 미완료다. 승인 앨범0/7·승인 곡0/50·DB 표지0·실제 Chrome 표지0.** 제공자 응답200·front=true·CAA approved=true를 표시권 허가로 바꾸지 않았다.

정본: [외부 음악 구현 P0](https://app.notion.com/p/427d062130a981e99051fe625efec90d), [장애/백필 P0](https://app.notion.com/p/427d062130a981bbb1a7c9cf71a16be1). 두 페이지 모두 진행중이며 맨 위2026-12-01 내용을 다시 읽었다. 참고 [권리 검수 정책](https://app.notion.com/p/427d062130a9817589e9ec81cca52662)은 설계 완료이지만 개별 표지 승인이 아니다.

## 실제 조사 결과

공식 TheAudioDB API의 앨범 조회7회, BTS 앨범 목록1회, 정확 표기 보완1회, MusicBrainz release-group1회, CAA release-group1회를 호출했다. 관리자 조사로만 실행했고 사용자 GET에 이미지 조회를 추가하지 않았다. 요청 간 최소2.2초를 두고 각 요청은5초 timeout·반복 재시도 없이 실행했다. 추가 정확 표기는 첫 검색의 `Map of the Soul: 7`을 공식 표기 `MAP OF THE SOUL : 7`로 바로잡은 것이다.

**TheAudioDB 후보6개(6그룹) + CAA front1개(같은 Parachutes 그룹) = 서로 다른 후보 URL7개, 대상 앨범6/7.** 후보 URL은 검수 증거에만 보관하고 실행용 [artwork-enrichment-reviewed.json](../backend/catalog/artwork-enrichment-reviewed.json)의 url은7개 모두 null이다. 이미지 파일은 다운로드/재호스팅하지 않았다.

| 내부 albumId | 곡 수 | 실제 공급자 후보 | 확인한 식별 정보 | 보류 사유 |
| --- | --- | --- | --- | --- |
| be-2020 | 7 | [TheAudioDB2376379](https://www.theaudiodb.com/api/v1/json/123/album.php?m=2376379), thumb1 | BTS·BE·2020, release-group7917fe48-906d-464f-9909-0e4d18d59192 | 정확한 발매판 front·개별 표시 허가 미확인 |
| map-of-the-soul-7-2020 | 20 | [TheAudioDB2343241](https://www.theaudiodb.com/api/v1/json/123/album.php?m=2343241), thumb1 | BTS·MAP OF THE SOUL : 7·2020, group728f288b-eb1c-4ce1-98a1-d4124c897aaf | 시드의 digital-only ON(Feat. Sia) 포함 판본과 공급자 판본 대응·개별 허가 미확인 |
| get-up-2023 | 6 | [TheAudioDB2422455](https://www.theaudiodb.com/api/v1/json/123/album.php?m=2422455), thumb1 | NewJeans·Get Up·2023, groupd2b0e110-fe62-4c91-9504-5dbfbedf1374 | PDCV-5076의 정확한 front 판본과 개별 재사용 허가 미확인 |
| new-jeans-2022 | 4 | [TheAudioDB2422454](https://www.theaudiodb.com/api/v1/json/123/album.php?m=2422454), thumb1 | NewJeans·New Jeans, groupcad0949d-e2cc-4794-b4f0-1439907c1cbe, API 연도2023 | 공식 PDCV-9009/2022.08.01과 연도 차이. 다른 판본을 자동 병합하지 않음. 권리도 미확인 |
| parachutes-2000 | 10 | [TheAudioDB2109615](https://www.theaudiodb.com/api/v1/json/123/album.php?m=2109615), [CAA front](https://coverartarchive.org/release-group/1dc4c347-a1db-32aa-b14f-bc9cc507b843) | Coldplay·Parachutes·2000, group1dc4c347-a1db-32aa-b14f-bc9cc507b843, CAA release435fc965-9121-461e-b8da-d9b505c9dc9b·Front·image4086974851 | front/release 대응 확인. CAA 검수 승인과 저작권 허가는 별개. 두 후보의 개별 재사용 허가 미확인 |
| unknown-planet-2026 | 2 | IU/이 별로부터 TheAudioDB 검색200·0건 | [EDAM公式告知](https://www.edam-ent.com/html/sub02/sub02_0201.php?bbsCode=b_notice02&idx=87&page=1&vType=view)에서2026.09.10과2곡 확인 | 공급자의 정확한 앨범ID/front 후보 미확보·개별 이용 허가 미확인 |
| abbey-road-1969 | 1 | [TheAudioDB2109694](https://www.theaudiodb.com/api/v1/json/123/album.php?m=2109694), thumb1 | The Beatles·Abbey Road·1969, group9162580e-5df4-32de-80cc-f45a8d8a9b1d | exact release/판본·개별 표시 허가 미확인 |

위 API 링크는 식별 정보 재현용이며 이번 실행에서는 실제 기록된 요청과 결과만 집계했다. 표의 ID별 링크를 모두 추가 호출했다고 주장하지 않는다. IU의0건은 해당 질의에 대한 결과이며 서비스 전체에 자료가 없다는 뜻이 아니다.

## 권리 판단 근거와 제외한 대체안

- [TheAudioDB 약관](https://www.theaudiodb.com/docs_terms_of_use.php)은 개발 프로젝트용 API/아트워크 이용 안내와 별도로 제3자 콘텐츠의 권한 확보를 요구한다. 이번 응답에는 각 앨범 표지의 권리자 허가/자유 라이선스를 입증하는 필드를 찾지 못했다. 개발용 공개 키123 사용 가능성을 개별 표지 허가로 기록하지 않았다. 저작자 표시 조건도 미확정이다.
- [MusicBrainz 저작권 안내](https://musicbrainz.org/doc/Copyright_and_DMCA_Compliance)는 권리 정보의 한계를 설명하고 이미지가 Internet Archive에서 제공됨을 명시한다. [front 유형](https://musicbrainz.org/doc/Cover_Art/Types)은 발매판 대응 확인에만 활용했다. CAA JSON의 approved는 별도의 TUNIT rights approval로 복사하지 않았다. 실제 CAA 요청200과 이전 조사에서의 DNS/TLS 실패를 구별한다.
- [공식 BE](https://ibighit.com/legacy/bts/be-ko.html), [Get Up](https://www.newjeans.jp/discography/bsmjzj), [New Jeans](https://www.newjeans.jp/discography/kidbwk), [EDAM 공지](https://www.edam-ent.com/html/sub02/sub02_0201.php?bbsCode=b_notice02&idx=87&page=1&vType=view)는 발매/트랙 근거다. 해당 사이트에서 표지가 보인다는 사실을 재사용 허가로 취급하지 않았다.
- Commons의 BE/MOTS7 **로고**는 정확한 front 대체로 쓰지 않았다. [MOTS7 파일 삭제 논의](https://commons.wikimedia.org/wiki/User_talk:Scd314#File:BTS_-_Map_of_the_Soul_7.png)에는 저작권 문제 기록도 있어 자유 이용 표지로 승인하지 않았다. Mic Drop·Dynamite·Arirang 등 다른 앨범/싱글 표지도 시드 곡에 재사용하지 않았다.
- [Apple Search API의 이용 조건](https://developer.apple.com/library/archive/documentation/AudioVideo/Conceptual/iTuneSearchAPI/)도 검토했다. 스토어 콘텐츠 홍보·인접 배지/구매 링크 등 별도 조건이 있으므로 현재 TUNIT의 YouTube 검색 중심 취향 화면에 이미지를 가져오는 우회 경로로 채택하지 않았다.

검수자는 Codex이며 검수 날짜는2026-12-01이다. **실사용 승인자는 없고 모든 approval은 null**이다. 이 문서는 허가가 없다는 법률적 확정이 아니라, 사용자 요구 수준의 표시 허가 근거를 이번 조사에서 확인하지 못했다는 기록이다. 비상업 개발 검수이며 공개/상업 배포 승인도 부여하지 않았다.

## 구현한 안전 경로

- `--artwork-manifest`는 기존곡 존재·UUID/source/externalId/title를 전체 사전 검증하고 동일 catalog advisory lock 아래 **artwork_url만** UPDATE한다. INSERT/제목 변경/관계 추가/선호 삭제가 없다. 기존 non-null 표지도 보존한다.
- dry-run은 기본이며, 권리/identity/HTTPS 호스트가 모두 통과한 경우에만 명시 apply가 변경한다. 출처 API/이미지의 추가 네트워크 요청은 없다. 실행용 파일에는 승인된 URL만 넣는다.
- `CATALOG_ARTWORK_MANIFEST`는 선택적인 로컬 검수 파일이다. `ReviewedArtworkCatalog`는 시작할 때만 읽고, 정확한 provider+Recording ID+Release ID+제목+버전이 모두 일치할 때 검색/resolve에 사용한다. 파일 손상·모호한 중복·다른 버전은 null. 임의 URL 조회/주기적 동기화/검색 GET의 DB 쓰기는 없다.
- 저작자 표시가 필수인데 현재 공개 DTO/화면에 표시할 수 없는 자료는 `ARTWORK_ATTRIBUTION_UI_REQUIRED`로 보류한다. 그런 자료를 승인하려면 근거뿐 아니라 실제 표시 조건도 먼저 구현해야 한다. 이번에는 승인된 자료가 없어 UI·API 필드를 늘리지 않았다.

## 실제 검증과 ART/FALL 판정

| 항목 | 실제 결과 |
| --- | --- |
| 백엔드 전체 회귀 | **185 PASS**, 기존169+신규16. 임시 PostgreSQL/외부응답·허가는 fixture |
| 실제 개발 DB dry-run | tracks50·UPDATE0·INSERT0·SKIP50·그룹7·승인0 |
| 실제 개발 데이터 | users/선호 삭제 없음. artists7·사진6·tracks50·표지0, UUID/관계/선호 지문 전후 동일 |
| 실제 DB apply | **미실행**, 승인0이므로 백업/UPDATE 불필요. 테스트용 이미지를 개발 DB에 넣지 않음 |
| 실제 HTTP | Vite5173 http·Spring8080 카탈로그 응답 일치·곡50/표지URL0 |
| 실제 Chrome | 1440×1000·390×844 모두50행·실표지0·기본 Art50·가로 넘침0 |
| 실제 곡 이미지 Network | 요청0·로딩 실패0. 성공0을 실제 표지 PASS로 취급하지 않음 |
| 실제 기존 기능 | 검색·5명/10곡 선택·해제·상한·YouTube 링크·새로고침·UUID 보존8개 PASS |
| 실제 추천 |409, GENRE/MOOD 각각0으로 취향 INCOMPLETE. 추천식은 회귀검사 PASS, 실제 추천 완료는 미검증 |
| 최종 결과 | **실제 표지 표시 미완료**, 승인0/7·표지0/50·실표시0 |

| ID | 판정·범위 |
| --- | --- |
| ART-01 | PASS: 시드/실DB null50·실행 http 구분 |
| ART-02 / FALL-20 | PARTIAL: 7그룹 조사,6그룹 후보. 정확 front/판본 확정은 부족 |
| ART-03 | 검수 기록 PASS, 실사용 승인0. 권한 확보 완료는 아님 |
| ART-04 / ART-05 / FALL-21 | fixture+실제 PG/CLI의 apply2회·멱등/관계 보존 PASS. 실제 개발은 dry-run0만 |
| ART-06 / FALL-22 | fixture의 allowlist/DTO PASS, 실제 양의 URL 표시 경로는 미검증 |
| ART-07 / ART-08 | 신규 검수 registry→검색/resolve/DB fixture PASS. 실제 승인 외부 후보0 |
| ART-09 | PASS: 실제5173 http↔8080↔15432 |
| ART-10 / FALL-23 | **FAIL(미완료)**: 실제 표지0. 실제 이미지 실패 후 fallback은 승인 이미지가 없어 미실행 |
| ART-11 | PARTIAL: 기존 UI8검사·2화면크기 PASS, 실제 추천은 태그 미확보로409 |
| ART-12 / FALL-24 | 결과·제약 보고 PASS. 제품의 표지 확보 완료 판정은 아님 |
| FALL-18 | fixture의 DNS/TLS/404/503/429와 권리 보류 구분 PASS. 이번 실제 CAA는200 |
| FALL-19 | Recording/Release/Album ID 혼동 거부 fixture PASS |

증거는 ignored `.preview/artwork-p0-2026-12-01/`의 provider-candidates.json·mots7-exact-title.json·MB-release-group.json·CAA-release-group.json·development-before/after.json·development-dry-run.json·browser-report.json·browser/tracks-1440.png·tracks-390.png·backend-test.log다. 실제 DB는 기존7명/50곡/사진6건을 유지하고 승인 호스트를 임의 추가하거나 서버를 재시작하지 않았다. 새 백필/검수 registry 코드는 별도 빌드·임시 DB에서 검증했으며, 기존 실행 중인8080의 JAR를 교체하지 않았다.
