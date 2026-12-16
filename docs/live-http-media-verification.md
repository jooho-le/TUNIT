# 실제 개발 DB·HTTP 아티스트 사진 검증 — 2026-11-30

최신 원격 dev **22715a0**와 로컬 dev가 일치함을 확인했다. 시작 브랜치는 backend/0ee9473이며 미커밋 변경은 없었다. backend와 dev의 트리 차이도 없었다. 요청에 따라 dev로 이동했고 main·커밋·푸시·병합·사용자 설정 파일은 변경하지 않았다.

## 실제 결과

| 항목 | 결과 |
| --- | --- |
| 현재 실행 모드 | **http**, 브라우저에서 실제 `apiMode` 확인 |
| Vite / Spring / PostgreSQL | 127.0.0.1의 **5173 / 8080 / 15432**, 기존 전용 개발 DB tunit |
| 실제 DB 아티스트 수 | **7명** |
| 실제 DB 곡 수 | **50곡** |
| DB에 저장된 아티스트 사진 | **6명** |
| DB에 저장된 곡 앨범 표지 | **0곡** |
| 브라우저 실제 아티스트 사진 | **6명**, 1440px·390px에서 디코딩 및 표시 확인 |
| 브라우저 실제 곡 표지 | **0곡**, 실제 표시 미완료 |
| 이미지 로딩 실패 | 아티스트 **0건**, 승인6개 URL 모두 실제 **200**. 곡50개는 URL null이므로 요청 자체 없음 |
| 실제 Spring↔DB↔브라우저 E2E | **FAIL(전체 범위 미완료)**. 사진·검색·5명/10곡 저장·새로고침은 PASS |
| 남은 문제 | 승인 앨범 front 표지0/50, 활성 GENRE/MOOD 각각0으로 COMPLETE 불가 |

## DB → DTO → HTTP → React → 이미지 요청

1. 시작 시 5173/8080은 꺼져 있었고15432 PostgreSQL만 동작했다. 실행 중인 mock을 HTTP라고 오인하지 않았다. 소스 기본 모드는 mock이지만 현재 실행 프로세스는 명시적인 http다.
2. 실제 DB의 Flyway V1/V2/V3는 이미 적용돼 있었다. artists/tracks/photos/covers/users/tags는 모두0이었다. 이 조건에서는 manifest가 레포에 있어도 표시할 음악 데이터가 없다.
3. 사용자가 준비한 로컬 비공개 비밀번호 파일을 환경으로만 읽었다. DB 비밀번호를 코드·명령 인수·출력에 넣지 않았다. 적용 전에 기존 DB를 private dump로 백업했다.
4. 기존 non-web CLI의 metadata dry-run은 **57 INSERT(아티스트7+곡50), 관계52, UPDATE0, REVIEW0**이었다. 명시 apply로 같은 검수 UUID를 적재했다. 사진 dry-run은 **UPDATE6·INSERT0**, apply6, 재적용은 INSERT/UPDATE/관계 모두0이었다. 기존 데이터 삭제나 UUID 재생성은 없다.
5. import와 Spring 모두 런타임에 `CATALOG_ARTWORK_HOSTS=upload.wikimedia.org`를 주입했다. 기본 allowlist·개인 env 파일을 바꾸거나 미승인 CDN을 추가하지 않았다. Spring local profile은 기존 loopback HTTP 개발 설정을 사용한다. 공개 배포 인증/CSRF 설정은 변경하지 않았다.
6. `Artist.getImageUrl` → `CatalogMapper`/`SafeCatalogLinks` → `ArtistSummary.imageUrl` → 실제 catalog HTTP 응답 → 기존 http.ts Artist 변환 → Onboarding/Art가 같은6개 URL을 전달한다. 렌더링 코드는 정상 경로여서 재작성하지 않았다.
7. 실제 Spring8080 직접 응답과 Vite5173 proxy 응답 모두7명/사진URL6명·50곡/artworkUrl0을 확인했다. 이는 MockMvc/route fixture가 아닌 실제 HTTP다.
8. 실제 Chrome/Playwright에서 이미지6건의200 응답과 naturalWidth/naturalHeight를 확인했다. 추가로 각 사진 중심이 다른 요소에 가리지 않고 화면에 보임을 확인했다. The Beatles는 원래 도형+모노그램이다.5명 선택 후 나머지 카드가 어두워지는 것은 기존 disabled 스타일이며 이미지 실패가 아니다.

## 이미지별 실제 Network·화면 결과

모든 원본 호스트는 upload.wikimedia.org이며 기존 검수 manifest와 일치한다. 이미지/HTTP 응답 대체·fixture·네트워크 차단 모의는 사용하지 않았다.

| 아티스트 | HTTP | 디코딩한 원본 크기 | 실제 표시 |
| --- | --- | --- | --- |
| BTS | 200 | 3000×2000 | PASS |
| Coldplay | 200 | 800×600 | PASS |
| Halsey | 200 | 1867×2800 | PASS |
| IU | 200 | 534×658 | PASS |
| NewJeans | 200 | 1280×802 | PASS |
| Sia | 200 | 558×630 | PASS |
| The Beatles | 요청 없음(null) | — | 기본 Art |

## 곡 표지 조사와 남은50곡

기존 `artwork`는 별도 권리 검수 없이 이미지를 넣지 않도록 모두 null이었다. 다음7개 앨범/발매 그룹에50곡이 연결된다. 아티스트 사진·로고·CD 라벨을 앨범 front 대신 쓰지 않았다. 공식 사이트에 커버가 보이는 것과 TUNIT 표시권을 확인하는 것은 구분한다.

| 기존 albumId | 곡 수 | 검토한 기존 원본 | 현재 연결 여부 |
| --- | --- | --- | --- |
| be-2020 | 7 | [메타데이터/발매 출처](https://ibighit.com/legacy/bts/be-ko.html) | 미연결·개별 표시권 미확인 |
| get-up-2023 | 6 | [메타데이터/발매 출처](https://www.newjeans.jp/discography/bsmjzj) | 미연결·개별 표시권 미확인 |
| parachutes-2000 | 10 | [메타데이터/발매 출처](https://www.theaudiodb.com/api/v1/json/123/searchtrack.php?s=Coldplay&t=Yellow) | 미연결·개별 표시권 미확인 |
| unknown-planet-2026 | 2 | [메타데이터/발매 출처](https://www.edam-ent.com/html/sub02/sub02_0201.php?bbsCode=b_notice02&idx=87&page=1&vType=view) | 미연결·개별 표시권 미확인 |
| abbey-road-1969 | 1 | [메타데이터/발매 출처](https://www.thebeatles.com/come-together) | 미연결·개별 표시권 미확인 |
| map-of-the-soul-7-2020 | 20 | [메타데이터/발매 출처](https://shop.weverse.io/ja/shop/USD/artists/2/sales/3398) | 미연결·개별 표시권 미확인 |
| new-jeans-2022 | 4 | [메타데이터/발매 출처](https://www.newjeans.jp/discography/kidbwk) | 미연결·개별 표시권 미확인 |

- **Parachutes:** 정확한 TheAudioDB album id2109615를 `album.php?m=2109615`로 조회해200·Coldplay·2000년·release-group1dc4c347-a1db-32aa-b14f-bc9cc507b843·실제 album thumb 후보를 확인했다. 앨범ID 조회에는m을 사용한다. i는 아티스트별 앨범 조회 파라미터여서 초기 빈 응답을 앨범/표지 부재로 해석하지 않았다. 후보 URL이 있어도 개별 사용권/발매판 front 검증은 완료되지 않아 승인/적재하지 않았다.
- MusicBrainz release-group 조회는 이번 curl에서TLS 오류(exit35), CAA는 DNS 오류(exit6)를 관측했다. 전체 서비스 장애/영구 실패로 단정하지 않았고 인증서 검증을 끄거나 무한 재시도하지 않았다.
- [CAA 공식 정책](https://musicbrainz.org/doc/Cover_Art_Archive)은 공개 접근 가능한 아카이브와 아티스트/레이블 권리 존중을 설명한다. 공개 접근이나 community approved=true를 개별 사용 허가로 기록하지 않았다.
- [TheAudioDB 공식 API](https://www.theaudiodb.com/free_music_api)와 [이용 조건](https://www.theaudiodb.com/docs_terms_of_use.php)의 개발용 데이터/아트워크 사용 설명을 확인했다. 반환된 개별 커버의 별도 권리 근거를 확인하지 못해, 이번 요청의 기준에 따라 approval=true를 만들지 않았다. 사진의 승인 호스트에 r2.theaudiodb.com을 자동 추가하지 않았다.
- BTS BE·MOTS7, NewJeans 두 EP, IU 발매 공지, Beatles 곡 페이지에서 발매/트랙·커버 후보 출처를 확인했지만 개별 재사용 허가는 확인하지 못했다. MOTS7의 digital-only Sia 곡 등 판본 차이를 임의로 다른 커버로 합치지 않았다. IU의 internal albumId는 기존 안정 키로 유지했다.
- 따라서 **확인된 승인 커버0/50, 남은50곡**이다. 허가된 출처 및 정확한 릴리스/발매판 대응 근거가 확보되면 기존 ArtworkResolver/검수 manifest/CLI 경로로 연결할 수 있다. 이번에는 승인 상태와 tracks.artwork_url을 바꾸지 않았다.

## 저장·태그·기존 데이터 보존

검증용 새 계정1개를 실제 signup/login UI로 만들었다. 기존 사용자0명 상태에서 시작했고 실제 사용자 세션을 가져오거나 지우지 않았다. 비밀번호는 ignored private 파일에만 보관하고 로그/스크린샷에 남기지 않았다.

실제 UI의 아티스트5명 선택·해제·상한, 곡10곡 선택·상한, 실제 PUT 및 새로고침 후 UUID 유지가 PASS다. DB에서도 user_artists5·user_tracks10을 조회했다. GENRE/MOOD가 모두0이므로 INCOMPLETE가 맞고 완성 버튼은 비활성이다. 검증 편의를 위한 테스트 태그를 실제 개발 DB에 넣지 않았다. Music Twin 추천식·인증·CSRF·디자인·기본 팔레트·공개 범위는 변경하지 않았다.

## 실행 검사와 증거

- 최신 dev `./gradlew bootJar`: **PASS**.
- 실제 Playwright15개 흐름 검사: **PASS(사진/검색/선택 저장 범위)**. 사진 중심 가림 검사6개: **PASS**.
- 전체 E2E: **FAIL(표지0·태그0)**. 이미지 없는 화면을 성공으로 합산하지 않았다.
- README의 모든 zsh 블록은 `zsh -n`으로 문법만 검사했다. 이 문법 검사는 새 DB 초기화 명령을 실제 실행했다는 뜻이 아니다.
- 기존 렌더링/업무 코드 변경이 없어 프론트101개·백엔드123개 회귀는 이번에 반복하지 않았다. 이전 결과와 실제 브라우저 결과를 구분한다.
- OpenAPI 타입 일치·`git diff --check`: **PASS**.

로컬 증거는 `.preview/http-media-2026-11-30/`의 database-before/after-import/after-browser.json, catalog-http-response.json, browser-media-report.json, photo-visibility.json, cover-candidates.json, audiodb-correct-album-candidate.json 및 browser/*.png다. 별도 backup/인증 파일은700 디렉터리·600 파일로 보관하며 Git에 포함하지 않는다. 실제 DB는 보존하고 HTTP5173·Spring8080은 요청대로 실행 중이다.
