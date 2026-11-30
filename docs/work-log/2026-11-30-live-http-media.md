# 2026-11-30 실제 개발 환경의 사진 표시 해결

## 요청

최신 dev 기준으로 DB→Spring DTO→실제 HTTP→React→브라우저 이미지 요청을 추적하고, 아티스트 사진6명을 실제 화면에 표시한다. 곡 표지는 개별 사용권을 추정하지 않으며, 실제 DB/선택/세션/디자인을 보존하고 실행 안내를 수정한다. 이번 사용자 요청이 실제 HTTP 서버 실행과 검수 데이터 적재를 명시적으로 포함하므로 이전의 서버 실행 승인 대기를 해소했다.

## 실제 확인·처리

- 시작 backend/0ee9473, 미커밋0. 원격 dev=로컬dev=22715a0. 두 트리 차이0을 확인하고 dev로 전환했다. fetch·merge·commit·push·main 변경 없음.
- 시작할 때 Vite5173/Spring8080은 꺼져 있고15432 PostgreSQL만 동작했다. DB 비밀번호가 없어 조회가 불가능하던 상태는 사용자가 비공개 ignored 파일을 준비한 뒤 해결했다. 비밀번호/쿠키를 채팅·로그·코드에 출력하지 않았다.
- 실제 개발 DB tunit은 V1/V2/V3·14테이블 적용 완료, 아티스트/곡/이미지/태그/사용자0이었다. 수정 예정 metadata57행·관계52·사진UPDATE6을 적용 전에 확인했다.
- DB private 백업 뒤 기존 non-web CLI로 metadata7명/50곡→사진6명 순서로 명시 apply. 재적용 신규/갱신/관계0. 원래 source/externalId/UUID를 유지했고 삭제/초기화하지 않았다.
- import와 Spring에만 승인 host upload.wikimedia.org를 런타임 주입. 기존 allowlist 기본값·사용자 env 파일·권한·추천식·프론트 디자인은 보존했다. 렌더링 코드는 이미 정상 경로라 수정하지 않았다.
- 실제 DB15432·Spring8080·HTTP Vite5173으로 연결해 실제 Chrome에서 사진6개 Network200/디코딩/화면 표시를 확인했다. Beatles 기본 아트 유지. 직접 Spring 응답과 Vite proxy 응답이 일치했다.
- 새 검증 계정1개로 검색·아티스트5선택/해제/상한·곡10선택/상한·실제 PUT·새로고침 유지 확인. 기존 실제 사용자0·기존 세션 접근/삭제 없음. 실제 DB에 user_artists5·user_tracks10이 남아 있다.
- 활성 GENRE/MOOD0 때문에 INCOMPLETE/완성 버튼 비활성. 테스트용 태그를 실제 개발 DB에 넣지 않았다.

## 실제 결과

| 항목 | 결과 |
| --- | --- |
| 현재 모드 | **http**, 실제 브라우저 apiMode 확인 |
| 실제 DB 아티스트 / 곡 | **7명 / 50곡** |
| DB 아티스트 사진 / 곡 표지 | **6명 / 0곡** |
| 실제 표시 아티스트 사진 / 곡 표지 | **6명 / 0곡** |
| 실제 이미지 로딩 실패 | **0건**,6개 URL 모두200. 표지50곡은 null이라 이미지 요청 없음 |
| 사진/검색/5명·10곡 저장·새로고침 | **PASS** |
| 전체 Spring↔DB↔브라우저 E2E | **FAIL(표지·완성 태그 미확보)** |
| 남은 범위 | 승인 표지0/50, GENRE/MOOD0으로 COMPLETE 불가. 이를 성공 처리하지 않음 |

## 앨범 표지 조사

7개 앨범 그룹의50곡을 공식 발매 출처와 대조했다. Parachutes는 TheAudioDB의 album.php?m=2109615에서200·정확한 Coldplay/2000년·release-group·앨범 thumb 후보를 확인했다. 초기 i 파라미터는 아티스트별 앨범 조회였으므로 빈 응답을 앨범 부재로 판단하지 않고 공식 문서대로 m으로 정정했다. 개별 표시권을 확인하지 못해 approval을 만들거나 DB에 URL을 넣지 않았다.

이번 MusicBrainz curl은TLS오류35, CAA는DNS오류6이다. 원인/전체 공급자 장애를 단정하지 않고 TLS 우회나 반복 조회도 하지 않았다. 아티스트 사진·로고·CD 라벨을 앨범 front로 대체하지 않았다. BTS/뉴진스/IU/Beatles 공식 발매 출처에서의 이미지 존재를 재사용 권한으로 확대하지 않았다. 구체적7개 앨범·개별 Network 결과는 [상세 검증](../live-http-media-verification.md)을 따른다.

## 생성·수정 파일

- `README.md`: import/Spring 양쪽 승인 host, metadata→사진 순서, JDK21 절대 실행 경로, V3 준비, HTTP와 mock 구분, 실제 코드/태그/표지 한계.
- `backend/README.md`: 현재 회귀 수치/실제 개발 DB·HTTP 검증 범위.
- `docs/README.md`: 현재 DB·사진 표시·전체 미완료 상태.
- `docs/test-results.md`: 이번 실제 실행 결과를 이전 mock/임시 DB 검사와 구분.
- `docs/live-http-media-verification.md`: 요청한 결과표·DB→화면 추적·6개 이미지별200/크기·7앨범 표지 검토/남은50곡.
- `docs/work-log/2026-11-30-live-http-media.md`, `docs/work-log/README.md`: 이번 기록/목록.

원본 앱 코드·OpenAPI·마이그레이션·검수 manifest는 이번 작업에서 변경하지 않았다. 로컬 실행/진단 자료는 `.preview/http-media-2026-11-30/`에만 둔다. db-tools/import-reviewed/serve-http/browser-media-check/capture-artist-grid/cover-candidate-probe 및 JSON/로그/PNG는 ignored 자료다. 인증 파일/검증 계정/DB dump는700 디렉터리·600 파일로 보관하며 Git에서 제외한다.

## 실행 검사와 한계

- 최신 dev `./gradlew bootJar`: **PASS**.
- 실제 Playwright 흐름 **15개 PASS**, 사진6개 중심 표시/가림 **PASS**. 1440px/390px 이미지 표시·스크린샷6개 확보. API/이미지 mocks0.
- **전체 E2E FAIL**: 실제 곡 표지0/50·완성 태그0. 코드 테스트 PASS로 이를 대체하지 않았다.
- README zsh 블록4개 `zsh -n`: **PASS(문법만)**. 예시 전체 초기화/시작 명령을 그대로 실행했다는 뜻은 아님.
- OpenAPI 타입·`git diff --check`·원본 앱 코드 diff 없음·private 파일 권한: **PASS**.
- 기존 프론트101/백엔드123/보드3 회귀는 소스 변경이 없어 이번 미재실행. 이전 결과를 이번 새 실행으로 보고하지 않았다.
- 최초 dry-run의 로컬 보고 파서가 framework 로그 줄 때문에 실패했지만 CLI dry-run 자체는 성공·DB 무변경이었다. 마지막 JSON 보고를 추출하도록 로컬 도구를 수정한 뒤 apply/report를 확인했다. 앱/보호 설정을 우회하지 않았다.

현재 HTTP5173/Spring8080은 요청대로 실행 중이며 기존15432 DB도 유지한다. 실행 프로세스 정보는 ignored running-services.json에만 저장한다. 사용자의 실제 env 설정 파일·다른 서버·auth/session 파일을 수정하지 않았다. 실제 개발 DB의 확인된 변경은 검수 카탈로그/사진과 검증 계정1개 및 해당 계정 선호5/10이다.

## 한국어 커밋 메시지

`docs: 실제 HTTP 이미지 검증과 사진 적재·서버 실행 절차 정리`

커밋·푸시·병합·Notion 수정은 하지 않았다.
