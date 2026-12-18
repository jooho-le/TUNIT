# 검증 기록

## 채점용 HTTP 기간 연장 — 2026-12-18

사용자가 승인한 **2027-01-15 23:59:59 KST**로 프론트/서버를 함께 갱신했다. dev4a99f77·릴리스20261218T085010-assessment-4a99f77, TypeScript/Vite·bootJar·Nginx 검사 PASS. 이번에218/128 전체 회귀를 다시 실행하지 않았으며 기존 앱 소스는 변경하지 않았다.

실제 외부 Chrome **8그룹 PASS**, JS 오류0·예상 밖500응답0: 만료 메타데이터, 기존 계정2개 UI 로그인·COMPLETE,5명/10곡 새로고침 유지, 양방향 사람 찾기, CSRF/Origin403,12/22를 가정한 브라우저 로그인, 새 만료 후 브라우저 HTTP 전송 차단, UI 로그아웃/401. 미래 날짜는 브라우저 Date.now만 가정했고 서버 시각은 변경하지 않았다.

채점7계정/22도메인테이블의 기존 모든 행·운영14테이블 전체 행과 prod PID/릴리스/env·Nginx/기존 자격증명 파일·기한 외 환경 설정 보존 PASS. DB/백엔드의 외부 포트 공개 없음. [실제 연장·보존·브라우저 근거](verification/2026-12-18/assessment-extension.json). 자동 연장/보안 규칙 해제/실제 사용자 데이터 변경은 없다.

## Docker 전체 실행·이미지 파일 채점 준비 — 2026-12-16

**ARM64 소스 빌드/빈 DB와 Linux AMD64 이미지 load/빈 DB 모두 PASS.** 각 환경의 실제 HTTP10그룹·Chrome6그룹 PASS, JS 오류0/예상 밖500응답0이다. 기존 회귀도 백엔드218 PASS(FAIL/ERROR/SKIP0)·프론트128 PASS/17파일·bootJar·TypeScript/Vite·OpenAPI 타입 PASS다.

독립 이미지 패키지를 해제해 `docker load` 후 소스 없이 `--no-build --pull never`로 기동했다. 두 DB는 V1~V5·22도메인테이블·7명/50곡·사진6/표지0이다. stop/up/reseed/demo 뒤 전체23테이블 행 수와 내용 지문이 같고, 초기 음악·사진의 삽입/수정·관계 추가0, 기존 시연 계정 생성0을 확인했다. DB/앱 비밀번호와 UUID/취향을 보존했다.

실제 브라우저에서는 두 격리 계정 모두 가입·로그인·5명/10곡/장르/무드·공개·분석·새로고침·양방향 추천·관심 전송/수락·대화·공동 목록·모바일·로그아웃을 수행했다. CSRF/발신자/중복/작성자 거절은 실제 HTTP로 구분했다. 네트워크 가로채기와 fixture는 사용하지 않았다.

[종합 결과](verification/2026-12-16/docker-summary.json) · [실제 아키텍처/DB/포트](verification/2026-12-16/docker-runtime.json) · [ARM HTTP](verification/2026-12-16/docker-http-arm64.json) · [ARM Chrome](verification/2026-12-16/docker-browser-arm64.json) · [AMD64 HTTP](verification/2026-12-16/docker-http-amd64.json) · [AMD64 Chrome](verification/2026-12-16/docker-browser-amd64.json) · [변경/실패 수정/한계](work-log/2026-12-16-docker-assessment-implementation.md).

AMD64는 ARM 맥에서 에뮬레이션했다. 교수의 특정 이미지/전달 형식과 물리 AMD64 호스트는 미검증이며 점수를 보장하지 않는다. JCloud/기존 개발 DB/디자인/업무 소스는 변경하지 않았다. 이미지 패키지는338MiB, 비밀값/DB 데이터 제외, 아직 Git 게시·제출하지 않았다. 이하 기록은 당시 환경의 이력이다.

## 최신 코드 공개 배포·제출 정리 — 2026-12-08 최종

코드 **06ce60d**를 JCloud 채점 환경에 재배포했다. **백엔드218 PASS/실패0·프론트128 PASS·빌드/타입 PASS**, V1~V5·22테이블·55개 API다. 실제 외부 Chrome **13그룹 PASS**(가입/로그인·5/10/태그/분석·검색·추천·관심 수락·팔로우·대화·공동 목록·피드/댓글/좋아요·비공개/권한/CSRF·모바일·초대 비교·로그아웃), JS 오류0/예상 밖500응답0을 확인했다.

사전 dump0600, 기존 채점14개 테이블의 모든 원래 행과 기존 prod 데이터/환경/PID/릴리스/Secure=true·Nginx·종료 시각 보존 PASS. 공개 시험용 합성2계정만 추가했다. 문서의 미커밋/미배포 상태를 실제 코드/배포 기준으로 정리했다. 영상/LMS 완료로 표시하지 않는다. [실제 배포·브라우저·DB 증거](verification/2026-12-08/jcloud-final-submission.json) · [촬영/제출 준비](submission/README.md). 이하 기록은 당시 환경의 이력이다.

## 최종 보고서·확장 구현 — 2026-12-08

**백엔드218 PASS·FAIL0/ERROR0/SKIP0, 프론트128 PASS/17파일, bootJar·TypeScript/Vite 빌드·생성 타입·diff 검사 PASS.** 임시 PostgreSQL의 V1~V5·22테이블·JPA validate·재적용0을 확인했다. V4→V5에서 기존 계정 UUID/해시/선호를 유지한다.

실제 Chrome + Spring + Vite + 전용 임시 PostgreSQL의 **8그룹 PASS**: 실제 가입/로그인·기존 취향 PUT·관심 수락·팔로우 유지·양측 메시지·공동 목록·글/좋아요/댓글·작성자403·비공개404·390px·CSRF403·해제 후 양측 차단·글 삭제/기존 추천 유지. 최종 DB: users2/음악7명50곡/messages2/playlist1곡/posts·likes·comments0(글 삭제로 정리). 이번 검증에 실제 외부 공급자 호출/새 JCloud 배포는 없다.

실패 수정: 테스트 이름 충돌/필수 resolved_at, 방·목록 사용자 FK 누락, 비동기 로그 정리 완료 시점, 편집 중 변하는 본문 선택자와 textarea 접근성 이름. 첫 브라우저 실패 기록을 보존했고 수정 후 전체 흐름을 다시 확인했다.

[설계·검증 관리](report-verification.md) · [자동 검사](verification/2026-12-08/automated.json) · [실제 브라우저](verification/2026-12-08/social-browser.json) · [최종 DB](verification/2026-12-08/social-db.json). 공개 JCloud의12/8 읽기 점검은 [별도 기록](verification/2026-12-08/term-project-audit.json)이며 확장 배포 성공으로 혼동하지 않는다. **이하 날짜별 수치는 과거 기록이다.**

## 과제 채점용 HTTP — 2026-12-07 후속

**백엔드202 PASS·FAIL0/ERROR0/SKIP0, 프론트118 PASS/15파일·서버/로컬 빌드 PASS.** 실제 외부 Chrome PC1440/모바일390에서 가상 회원가입→로그인→5명/10곡/태그→COMPLETE/분석→추천→관심/수락/연결 해제→초대 비교→로그아웃과 새로고침/재배포 후 유지·401/403/409 보호를 확인했다.

별도 assessment-http/DB/세션에서만 Secure=false·HttpOnly/Lax/BCrypt/CSRF 유지. 기존 prod의 DB15테이블 지문·설정·PID·릴리스·Secure=true 동일. 설치기 성공2회·재적용0·임시 DB 복원15테이블 동일. 채점 종료 **2026-12-21 23:59:59 KST**, HTTP/공유호스트 위험은 남는다. [상세 기록](work-log/2026-12-07-assessment-http-deployment.md) · [실제 검증 JSON](verification/2026-12-07/assessment-http.json) · [실행/재배포](../deploy/jcloud/assessment/README.md).

## JCloud 실제 HTTP 화면 배포·SSH 내부 API — 2026-12-07

공개 화면 http://s.jedutools.io:23107/ **200**, 공개 API403·Chrome 합성 로그인 API 전송0. 사용자 선택에 따라 HTTP 화면만 공개하고 prod Secure/CSRF/권한은 유지했다. 공개 HTTPS/로그인은 미완료다.

백엔드 **193 PASS**, 프론트 **116 PASS**/빌드 PASS. 실제 서버 Java/Node 빌드·Nginx/systemd active/enable·V1~V4·7명/50곡·자체태그8+8, SSH+검증된 private TLS를 통한 실제 COMPLETE/분석/추천1.0/초대/관심/연결 해제 PASS. 실제 재배포2회와15테이블 백업/복원·데이터/UUID 보존, 권한0640/0750·로그canary0을 확인했다. [상세 작업 기록](work-log/2026-12-07-jcloud-http-view-deployment.md) · [검증 JSON](verification/2026-12-07/jcloud-deployment.json).

## 실제 외부 음악 API 연결 — 2026-12-05 후속

기준 dev `a35c309`, 기존 코드 그대로 bootJar PASS. **실제 공급자 요청7회(MB4/AudioDB3) 모두200**, fixture0. MusicBrainz의 직접 Recording 검색→정확 조회→resolve→임시 PG 저장/참여자/재선택 UUID 검증 PASS, MB/AudioDB 아티스트 검색→원본 조회→저장도 PASS다. 검색 GET 쓰기0·선호 관계0·미검수 이미지 가져오기0, 자체 PG/Spring 종료를 확인했다.

TheAudioDB 곡은 실제 검색200/후보1이지만 **전체 참여자 근거 부족으로 CREDITS_REVIEW_REQUIRED/선택 불가를 유지**한다. Nginx는 사용자 요청대로 나중에 검증한다. 이번에 브라우저/실제 외부5명10곡 저장/장애 fallback/timeout 통계·기존 회귀 전체를 재실행한 것은 아니다. [작업 기록](work-log/2026-12-05-real-provider-connection.md) · [실제 증거 JSON](verification/2026-12-05/live-providers-actual.json).

## Codex 개발 7개 항목 — 2026-12-05

| 실행 | 실제 결과 | 범위 |
| --- | --- | --- |
| PostgreSQL 전체 백엔드 회귀·bootJar | **191 PASS, FAIL0/ERROR0/SKIP0·빌드 PASS** | 운영 env/로그·슬라이딩 예산·resolve Retry-After 추가, 기존 UUID/선호/인증/관계 회귀 |
| 프론트 회귀·production build | **115 PASS/15파일·빌드 PASS** | 서버 검색·명시적 외부 조회·Abort/늦은 응답·복구·형식 검사, 기존 CSS 동일 |
| 실제 Spring↔PG↔Vite↔Chrome | **10그룹 PASS·17캡처·JS오류0** | 임시DB·1440/390px·검색/resolve/PUT/새로고침·응답 유실·실제401/CSRF/CORS. 공급자는 fixture |
| prod JAR·private env/로그 검사 | **3그룹 PASS + Python5 PASS** | 안전 실패·Secure/HttpOnly/Lax 속성·0750/0640·회전/보관/비노출, 실제 TLS 검사는 아님 |
| 실제 HTTP 1/5/10 VU 전후 성능 | **모든 일반 API 기준 PASS·오류0·정합성 위반0** | 단계별10초 워밍업+60초, 10VU 후 p95최대38.15ms. 별도 pool 측정 peak10/active3 |
| live fixture cache miss/hit·제한·503 cache | **각100표본 PASS** | 실공급자 요청0, cache hit 중 공급자 호출0 |
| 독립 timeout 통계 | **BLOCKED, 4표본** | 회로 차단·공유 제한을 보존, 통계 최소100개 부족을 PASS로 표시하지 않음 |
| Nginx/JCloud/TLS/systemd 실제 적용 | **BLOCKED/미실행** | Nginx 바이너리·실제 인프라/secret 없음. 템플릿/정적 검사까지 완료 |

7개 Notion 정본별 결과·초기 실패와 수정·전후 p50/p95/p99·실제와 fixture 구분은 [운영 검증 상세](operations-verification.md), 재현/종료/로그 조회는 [실행·배포 안내](../deploy/README.md)에 있다. 테스트 프로세스와 임시 DB는 모두 종료했다. 기존 지속 DB/계정/이미지/설정과 원격 Git·Notion은 보존했다. 과거 기록은 아래에 당시 결과로 유지한다.

## P0 곡 표지 실제 표시 검수 — 2026-12-01

| 실행 | 결과 | 실제/fixture 구분 |
| --- | --- | --- |
| 전체 백엔드 회귀·bootJar | **185 PASS / FAIL0 / ERROR0 / SKIP0** | 임시 PostgreSQL. 신규16개는 가상의 이미지·허가를 fixture로 명시 |
| 공급자 앨범 조사 | 7그룹·실제 요청11회·후보6그룹/URL7개 | TheAudioDB/MB/CAA 실제200. 개별 권리 승인0 |
| 실제 개발 DB 전용 CLI | dry-run UPDATE0·INSERT0·SKIP50·그룹7·승인0 | DB 차원 read-only. apply 미실행 |
| 기존 DB 보존 | 아티스트7/사진6·곡50/표지0·V1/V2/V3 | UUID/출처/관계/선호 지문 전후 동일 |
| 실제 HTTP·Chrome | http5173↔8080·1440/390px, 기존 기능8검사 PASS | 실제 API/브라우저, route/image mock 없음 |
| **실제 표지 표시** | **미완료: 승인0/7·곡0/50·실표시0** | 곡 이미지 요청0. 빈 이미지를 PASS로 계산하지 않음 |
| 실제 추천 |409·GENRE/MOOD0으로 INCOMPLETE | 기존 추천 알고리즘은 회귀검사로만 PASS |

승인 URL만 반영하는 기존 행 전용 관리자 백필과 같은 검수 정보를 사용하는 검색/resolve를 구현했다. 표지 권리 근거를 확인하지 못해 기존 개발 DB에 이미지/임의 host를 넣지 않았다. 기존 렌더 경로를 유지하며 프론트·OpenAPI 필드를 변경하지 않았다. 실행 중인 개발 JAR/세션도 교체하지 않았다.

최초 신규 검사1건은 Mockito 재설정 시 이전 answer가 호출되는 테스트 오류였고, doAnswer 방식으로 고친 뒤 최종185개를 통과했다. 최초 브라우저 검사도 동적 ‘선택됨 첫 항목’ locator 때문에 복원 대상이 달라져 실패했으며, 고정 항목으로 바꾸고 실제8검사를 재실행했다. 두 경우 모두 기존 데이터/제품을 우회하거나 성공 조건을 완화하지 않았다.

[앨범별 후보·허가 근거·ART-01~12/FALL-18~24 판정](artwork-source-review.md), [작업 기록](work-log/2026-12-01-track-artwork-p0.md).

## Recording 실검증·선택 가능 후보 fallback 보완 — 2026-12-01

| 실제 실행 | 결과 | 범위 |
| --- | --- | --- |
| 최신 GitHub dev 대조 | `e345429`, 시작 backend와 동일·미커밋0 | main/브랜치/Git 원격 변경 없음 |
| 임시 PostgreSQL 백엔드 전체 회귀·bootJar | **169 PASS / FAIL0 / ERROR0 / SKIP0**, 빌드 PASS | 기존159+회귀10, LIVE01~20/FALL01~17·신규4 API·기존 취향 PUT 유지 |
| 실제 MB 직접 Recording 검색 | **미완료**, 공개 표본2개 모두503·Retry-After1초 | fixture로 대체한 성공 판정 없음 |
| 실제 AudioDB 식별자→MB 정확 Recording 교차 검증 | **PASS**, AudioDB200·MB정확조회200 | 전체 artist-credit·제목·PRIMARY ID·release-group 소속 release 확인 |
| 실제 resolve POST→PostgreSQL | **PASS**,200·곡1건·전체크레딧1건·재선택 동일 UUID | 임시 artists1/tracks1, user_*0, GET catalog쓰기0 |
| 실제 전체 목표 판정 | **PARTIAL**, opt-in smoke 종료2 | 직접 MB검색 시작 경로는 아직 미검증, 실제 외부5명/10곡 PUT은 미실행 |
| 보존·정적 검사 | frontend/contracts diff0, 기존8080/5173/15432 PID 유지 | 실제 개발DB/세션/관리자 기능/설정 변경 없음 |

첫 회귀에서 새 테스트1개가 다른 테스트의 circuit 실패 횟수를 공유해 실패했다. fixture를 성공 상태로 분리한 뒤 전체 회귀를 재실행했고, 실제503 Retry-After를 반영한 최종169개도 모두 통과했다. 최초 실공급자 실행의 보류 결과도 별도 보존했다. 실제 성공은 캐시 후속 GET→MB 정확조회→resolve 재조회→저장으로 확인했으며, 서버의 자동 재시도/대기는 추가하지 않았다.

검수하지 않은 FEATURED·이미지/장르 권리 승인은 만들지 않았다. MBID/제목/앨범 그룹/전체 크레딧을 확인하지 못한 곡은 계속 보류한다. [단계별 실제 HTTP·DB 결과와 한계](live-search-test-matrix.md#후속-recording-검토--최신-실제-공급자-결과), [변경 파일·재현 명령·커밋 메시지](work-log/2026-12-01-recording-review.md).

## 12월1일 실시간 검색 백엔드 — 2026-12-01

| 실제 실행 | 결과 | 범위 |
| --- | --- | --- |
| 임시 PostgreSQL 전체 회귀 | **159 PASS / FAIL0 / ERROR0 / SKIP0**, bootJar PASS | 기존123+신규36 method, LIVE01~20/FALL01~17의37개 ID 매핑 |
| 실제 Spring HTTP 세션/CSRF | **PASS**, 외부 transport는 fixture | search 무쓰기→resolve→5명/10곡 기존PUT COMPLETE→다시GET→다른 공개사용자 추천점수1.0 |
| 실제 외부 API smoke 1차 | Artist MusicBrainz 검색/lookup/resolve200·재선택UUID 동일. Track은fallback 후보·선택보류 | 별도 실제 HTTP·임시 DB. 외부 공급자 fixture 아님 |
| 2차 JAR 실제 외부 API smoke | Artist MusicBrainz UNAVAILABLE→AudioDB 검색/lookup/resolve200·UUID 동일. Track AudioDB 후보1·CREDITS_REVIEW_REQUIRED | **PARTIAL**. 실제 외부 곡 등록 성공으로 표시하지 않음 |
| OpenAPI/생성 TS·npm build·공백 | **PASS** | 기존30+신규4 API, 프론트 변경은 generated.ts만 |
| 실제 개발 DB/8080/5173·React | **변경/재시작/화면구현 없음** | 기존 세션/JAR 보존. 테스트는 별도 build 경로/임시 DB·무작위포트 |

기본 live OFF이며 승인된 이용 범위·연락처·공급자 플래그가 필요하다. 미검수 이미지/장르는 null/빈 값, 기존6사진/50곡/표지0은 유지한다. 다중 호스트 같은NAT는 단일 outbound worker 또는 공유 budget 디렉터리 조건이 필요하다. [37개 테스트 매핑·실측 한계](live-search-test-matrix.md), [정본 대조](live-search-design-review.md), [API/설정/프론트 연결 안내](../backend/catalog/live-search.md).

## 실제 개발 DB·HTTP 이미지 표시 — 2026-11-30

| 실제 실행 | 결과 | 범위 |
| --- | --- | --- |
| 최신dev bootJar | **PASS** | origin/dev=22715a0·시작 미커밋0·dev전환 |
| 실제 개발 DB 관리 CLI | **PASS**,7명/50곡·사진6건·재적용0 | 기존15432/tunit, V1/V2/V3·14테이블, 적용 전0건/백업, 기존 UUID 유지 |
| 실제 Spring8080/Vite5173 HTTP 응답 | **200**,7명/사진6명·50곡/표지0곡 | 실제 로그인/쿠키·proxy와 직접 DTO 일치 |
| 실제 Chrome 이미지 표시 | **6명, 모두200**, 실패0 | 자연 크기/가림 확인,1440px·390px, mock/fixture0 |
| 실제 흐름15개·이미지 가림6개 | **PASS(확인한 범위)** | 검색·5명/10곡·상한·실제PUT·새로고침 보존 |
| 실제 전체 E2E | **FAIL(미완료)** | 표지0/50, 활성 GENRE/MOOD0으로 INCOMPLETE·완성 버튼 비활성 |
| README zsh 블록4개·타입·공백 | **PASS** | 문법 검사만, 기존 렌더링/업무 코드 diff0 |

기존 프론트101/백엔드123/보드3 결과는 이전 실행이며 이번에는 반복하지 않았다. 이번 사진 표시는 실제 개발 DB·Spring·브라우저에서 확인한 별도 증거다. 표지50곡은 권한 미확인으로 null이고 해당 이미지 요청 자체가 없다. 검증 태그를 개발 DB에 임의로 추가하지 않았다. [상세 결과표·이미지별응답·앨범조사](live-http-media-verification.md), [작업 기록](work-log/2026-11-30-live-http-media.md).

## 두 외부 음악 명세 통합 대조 — 2026-11-30

| 실제 실행 | 결과 | 범위 |
| --- | --- | --- |
| 임시 PostgreSQL 백엔드 검사 | **123 PASS / FAIL0 / ERROR0 / SKIP0**, bootJar PASS | 이전122+503 뒤 수동 계획1, 실제 CLI 사진 dry/apply/repeat·metadata 재적용·UUID/선호 보존 |
| 실제 non-web CLI/DB 집계 | **7명·50곡·사진6건·표지0건**, 검색50/50 | 시드 UUID 기준. 임시 DB이며 사용자 지속 개발 DB·실 UI와 별도 |
| 기존 MusicBrainz 진단 CLI | 검색**200**,직접 조회**503**, 각1회·종료2 | 부분 실패. 원인/영구 복구 미확정 |
| 실제 TheAudioDB4회 | **200×4**, 사진 후보2/2·곡 썸네일 후보1/2 | 표시권 승인0. 국내 표본1명/1곡·일반 커버리지 미측정 |
| OpenAPI 생성 타입/공백 | **PASS** | 공개30개 API 유지 |
| 실제 브라우저 HTTP E2E | **미실행, 서버 실행 승인 대기** | 실제 UI 사진 성공/오류/모바일 수치 미측정 |

프론트101개·보드3개·빌드 PASS는 직전 작업 결과이며 이번에는 프론트 변경이 없어 다시 실행하지 않았다. 실제 승인 사진6/7·앨범 표지0/50은 그대로다. [후속 작업 기록](work-log/2026-11-30-resilience-photo-cross-check.md), [두 명세 대조](external-music-resilience-review.md).

## 아티스트 사진 명세 보완 — 2026-11-30

| 실제 실행 | 결과 | 범위 |
| --- | --- | --- |
| 임시 PostgreSQL 백엔드 전체 검사 | **122 PASS / FAIL0 / ERROR0 / SKIP0**, bootJar PASS | 기존116+사진6, V2→V3/재실행/14테이블·UUID·선호 가중치 보존·DTO·승인/host/ID |
| `npm test` / `npm run build` | **101 PASS** / **PASS** | 기존98+사진/HTTP 매핑/5선택3, React 오류/기존 듣기 링크 회귀 |
| `node frontend/design/generate.mjs` | **3 PASS**,49상태 생성 | 사진 fallback/출처 링크 마크업, mock 보드 |
| OpenAPI 생성 타입 / 공백 | **PASS** | ArtistSummary optional nullable imageUrl, 기존30개 작업 유지 |
| 실제 사진 검수 | **6/7명** | 라이선스·저작자·소속 아티스트·실사진 확인,200·exact 최종 host. 저작권 근거는 source-review에 기록 |
| 실제 앨범 front 표지 | **0/50곡, 미완료** | 미승인 표지는 null 유지. 디스크·로고·인물 사진을 대신 넣지 않음 |
| 실제 브라우저 HTTP E2E | **실행 승인 대기** | 별도 포트/임시 DB/Spring/Vite 준비. mock/DOM 통과와 구분 |

5173은 마지막 확인에서 연결 거부 상태였고 시작/재시작하지 않았다. 기존 개발DB·개인 환경 설정도 변경하지 않았다. 상세 파일·초기 실패와 수정·미완료는 [작업 기록](work-log/2026-11-30-artist-photos.md), [명세 대조](artist-photo-implementation-review.md)를 따른다.

## 외부 음악 장애 대응·수동 시드 — 2026-11-30

| 실제 실행 | 결과 | 범위 |
| --- | --- | --- |
| `backend/scripts/test-postgres.sh` | **116 PASS / FAIL0 / ERROR0 / SKIP0**, bootJar PASS | 기존100+진단6+검수/적재10, clean 후 실제 임시 PostgreSQL·V1/V2·14개 테이블·완료 후 클러스터 정리 |
| non-web CLI 수동 dry-run/apply/재적용 | **PASS**, 50곡·7아티스트 | 외부 API 호출0, 재적용 신규 엔티티/관계0, UUID·선호 FK·명시 reuse·역할/GENRE·롤백·동시성 검사 |
| 수동 데이터 품질 | DB 제목 검색**50/50**, 표지/GENRE 각각**50/50 누락** | 미승인 자료 유지. 최소50곡 목표 충족. 실제 개발 DB/일반 국내곡 커버리지 통계 아님 |
| 실제 curl MusicBrainz | 검색**503**, Artist MBID 직접**200** | 각1회·curl exit0. 직접 응답의 실제 ID/The Beatles 이름 확인 |
| 실제 Java 진단 CLI | 검색**200**, Artist 직접**200**, 종료0 | 각1회·안전한 상태 출력. curl과 다른 시각/클라이언트이며 원인/영구 복구는 미확정 |
| 실제 TheAudioDB 소량 조회 | **200**, 13요청/13개 결과 | 아티스트2개·곡11개(BTS1·Coldplay10). 앨범 요청은 무료 제한으로1곡만 반환. 국내곡 표본1개·전체 크레딧/일반 커버리지 미확정, metadata 기본OFF 유지 |
| `npm test` / `npm run build` | **98 PASS** / **PASS** | 이번 프론트 코드 변경 없음, 기존 빈 음악/표지 오류/YouTube Music 동작 회귀 |
| OpenAPI 생성 타입·shell 문법·공백 검사 | **PASS** | public30 API·프론트·V1/V2 원본 diff 없음 |

이번 검사에서는 브라우저/디자인 보드를 재실행하지 않았고 **브라우저↔Spring↔PostgreSQL 전체 E2E는 미실행**이다. 실제 개발 DB 적재·공급자 전체 품질 측정·이미지 승인·상업 출시 조건도 미완료다. 개발/프리뷰/Spring 서버·Notion·실제 DB를 변경하지 않았다.

실패 이력: 테스트 컴파일의 Callable 타입 추론을 명시해 수정했다. 다음 실행은 `backend/build/resources/`에 생성된 동일 V1/V2 번호 사본 때문에116개 중89개가 실패했다. 원본 SQL은 정상이며 생성물 사본을 보존한 뒤 clean을 추가한 최종 실행에서116개가 통과했다. 사본 생성 프로그램은 미확정이다.

[설계/결과 대조](external-music-resilience-review.md) · [운영 안내](../backend/catalog/resilience.md) · [작업 기록](work-log/2026-11-30-external-music-resilience.md). 로컬 증거는 `.preview/music-resilience-2026-11-30/`, `backend/build/test-results/test/`, `backend/build/reports/manual-seed-quality.json`에 있다.

## 외부 음악 카탈로그·표지·YouTube Music — 2026-11-30

| 실제 실행 | 결과 | 검증 범위 |
| --- | --- | --- |
| `backend/scripts/test-postgres.sh` | **100 PASS / FAIL0 / ERROR0 / SKIP0**, bootJar PASS | 기존72+적재16+공급자12. 실제 임시 PostgreSQL·Flyway V1/V2·14개 테이블, 완료 후 해당 클러스터 종료/삭제 |
| `npm test` | **98 PASS**, 13파일 | 기존 기능·HTTP artwork 매핑·이미지 오류 대체·직접 링크/검색·선택 분리·빈 검색 |
| `npm run build` | **PASS** | TypeScript strict·Vite, 사본 사전 검사 포함 |
| `node contracts/generate-types.mjs --check` | **PASS** | 기존 OpenAPI/생성 타입 유지 |
| `node frontend/design/generate.mjs` | **3 PASS**, 49상태 | 현재 곡 행/외부 링크/CSS를 단일 HTML에 반영 |
| HTTP 모의 Playwright | **3묶음 PASS**, 런타임 오류0 | 표지/오류·선택과 외부 탭 분리, 10곡 CSRF 저장/새로고침, 빈 검색/1440·390·320px 배치 |
| `backend/scripts/import-music.sh --help` | **PASS** | 관리자 스크립트 빌드·도움말, DB/서버 연결 없음 |
| 실제 MusicBrainz CLI 검색 | **FAIL**, 종료2 `PROVIDER_UNAVAILABLE` | 최대3회 제한 재시도 후 유효 JSON 미확보, 적재 없음·추가 반복 중단 |

브라우저는 서버를 시작하지 않고 실제 HTTP 모드 빌드와 API/이미지/외부 탭의 모의 응답을 사용했다. **실제 PostgreSQL 검사는 별도이며 EXT-16 전체 브라우저↔Spring↔DB E2E는 미실행**이다. 실제 공급자 표지·YouTube Music 재생, 검수된50~100곡 적재·국내곡 검색 성공률/표지 부족률도 미확인이다. 기본 공급자 OFF를 유지했다.

첫 백엔드 실행은 V1에 이미 있는 외부 ID UNIQUE를 놓친 추가 검사1개가 실패해 중복 V3/잘못된 가정을 제거했고 최종100개를 재실행했다. 프론트 빌드의 테스트 옵션 타입 오류도 수정 후 빌드가 통과했다. 세부 [EXT-01~16 대조](external-music-implementation-review.md) · [작업 기록](work-log/2026-11-30-external-music-catalog.md). 로컬 로그·최종 브라우저 JSON/PNG는 `.preview/external-music-2026-11-30/`, JUnit XML은 `backend/build/test-results/test/`에 있다.

## 승인한 C 연결 궤도 적용 — 2026-11-30

- `npm test`: **76 PASS**, 12파일. `npm run build`: **PASS**.
- `node frontend/design/generate.mjs`: **3 PASS**, 49상태 갱신.
- Playwright 장식 검수: **18조합 PASS**(대표9상태 × 1440/390px), SVG 경계·크기·세 색상·접근성 속성 확인. 정적 HTML 마크업을 실제 CSS로 렌더링했다.
- Playwright 실제 랜딩: **9개 화면 크기 PASS**, 기능 소개36조합의 배치·카드 경계·하단 메뉴 가림 및 음악 CTA의 로그인 복귀 주소 검사. 런타임 오류는 두 검수 모두 0.
- 앱 소스/보드의 기존 별표 문자 없음, 공통 컴포넌트9개 선언 위치, 인라인 SVG 내보내기 확인. `git diff --check`: **PASS**.

캡처/좌표/스크립트는 `.preview/orbit-2026-11-30/`와 `.preview/landing-viewport-2026-11-30/orbit/`에 있다. 개발/프리뷰/백엔드 서버는 실행하지 않았으며 실제 Spring/DB 통합 검사가 아니다. [작업 기록](work-log/2026-11-30-remove-asterisk-decoration.md).

## 랜딩 카드 겹침·화면 높이 수정 — 2026-11-30

- `npm test`: **76 PASS**, 12파일. `npm run build`: **PASS**.
- `node frontend/design/generate.mjs`: **3 PASS**, 49상태 보드 갱신.
- Playwright 실제 빌드: **9크기 PASS**(320~3440px). 기능 소개 36조합의 높이/카드 경계, Hero/마지막 CTA 높이, 가로 넘침·앨범/재생 안내/캡션 겹침과 데스크톱 하단 메뉴 가림을 검사했다. 보호된 음악 CTA의 로그인 복귀 주소도 유지됐다. 런타임 오류 0.
- `git diff --check`: **PASS**. 개발/프리뷰/백엔드 서버는 실행하지 않았다.

모바일은 전체 내용을 읽을 수 있도록 한 화면보다 길어질 수 있다. Chrome의 로컬 mock 빌드를 요청 가로채기로 제공해 검사했으며 실제 Spring/DB 통합 결과가 아니다. 전체 49상태의 픽셀 비교는 재실행하지 않았다. 최종 PNG54장·좌표 JSON·검사 스크립트: `.preview/landing-viewport-2026-11-30/`. [상세 작업 기록](work-log/2026-11-30-landing-viewport-layout.md).

## 로컬 Figma 디자인 반영 — 2026-11-30

| 실제 실행 | 결과 | 범위 |
| --- | --- | --- |
| `npm test` | **76 PASS**, 12파일 | 가입/세션·취향·초대/관심/연결·HTTP 어댑터·키보드 접근 등 기존 기능 |
| `npm run build` | **PASS** | TypeScript·Vite, 사본 사전 검사 포함 |
| `node frontend/design/generate.mjs` | **3 PASS**, 49상태 | 현재 마크업·CSS·PNG/SVG 자산 포함, S07-B 실제 1095px |
| Playwright 기능 검증 | **8묶음 PASS**, 런타임 오류 0 | 원본 자산 23개+헤드셋, 가입/동의, 취향 저장, 모바일 메뉴, 로그인 복귀, 오프라인 대체, HTTP 모의 계약 |
| Playwright PNG 비교 | **49상태 완료** | 원본과 같은 뷰포트, 수정 영향 6상태는 재캡처 |
| 원본/에셋 무결성 | **PASS** | 원본1,041파일 SHA-256 일치, 사용 SVG23개 바이트 일치 |
| `git diff --check` | **PASS** | 공백 오류 없음 |

최종 픽셀 차이는 평균 1.312%, 최대 2.625%다(threshold 0.1, 안티앨리어싱 제외). 빈 배경이 포함된 비율이며 시각적 완전 일치를 보증하지 않는다. 원본 폰트·모바일 시안 미포함에 따른 렌더링/줄바꿈 차이가 남는다. 별도 image 3은 적용 위치 미확정으로 제품에 연결하지 않았다. 분석 안내의 AI 표현은 사용자 승인에 따라 실제 기능에 맞췄다.

실제 브라우저 클릭 검사는 디자인 전용 계정과 mock 저장소를 사용했다. HTTP 검사는 임시 HTTP 빌드와 Playwright 모의 응답으로 CSRF 갱신·별도 로그인·HttpOnly 쿠키 처리를 확인했다. 실제 Spring/PostgreSQL 통합 검사는 아니며 개발/프리뷰/Spring 서버나 디버깅 포트를 열지 않았다. 백엔드 72 PASS는 이전 기록으로 이번 실행 결과가 아니다.

세부 [디자인 대조](design/figma-implementation-review.md) · [작업 기록](work-log/2026-11-30-figma-local-design-implementation.md). 로컬 비교 HTML·PNG·JSON·로그는 `.preview/figma-implementation-2026-11-30/`에 있다.

## 프론트 행동 안내·탐색 UX 개선 — 2026-11-29

`frontend`에서 홈·랜딩·공통 메뉴·검색·연결 탭·취향 입력 안내를 개선했다. 기본 세 가지 색상과 스플래시는 유지했다.

| 실제 실행 | 결과 | 범위 |
| --- | --- | --- |
| `npm test` | **76 PASS**, 12파일 | 기존 흐름과 추가 5개 UX 시나리오, 복귀 주소 허용 목록·로그인 보호·메뉴 키보드 접근 포함 |
| `npm run build` | **PASS** | 앱 TypeScript·Vite 프로덕션 빌드, 사본 사전 검사 포함 |
| `node frontend/design/generate.mjs` | **3 PASS**, 49상태 | 현재 React 마크업·CSS·자산을 단일 HTML로 재생성 |
| 정적 HTML Chrome 검수 | **PASS**, 9조합 | 홈 1440/390/320, 랜딩 1440/390, 사람 찾기 320, 아티스트 선택 390/320, 음악 발견 320px |
| `git diff --check` | **PASS** | 공백 오류 검사 |

추가 시나리오: 후보가 없을 때 실제 음악 화면으로 이동·비공개 유지, 실제 받은 요청 강조와 수락 화면 이동, 장르+문자열 필터/초기화/상위 메뉴 강조, 랜딩에서 고른 기능으로 로그인 후 복귀, 취향 결과에서 실제 목적지 이름과 이동 확인. 기존 메뉴 검사는 다섯 목적지와 연결/요청 탭 이동까지 확인했다.

Chrome은 임시 프로필과 디버깅 파이프로 정적 디자인 데이터를 열었고 개발/프리뷰/Spring 서버나 네트워크 포트를 열지 않았다. 뷰포트 실제 너비·가로 넘침·주요 버튼과 하단 메뉴의 위치를 확인했다. 9조합 모두 가로 넘침이 없었고 홈/랜딩 첫 행동 버튼과 입력 하단 바가 보이는 범위에 있었다. 390px 입력 바 높이는 162px에서 86px로 줄여 선택 항목을 더 볼 수 있게 했다. 로그·대표 PNG·치수 JSON은 Git 제외 폴더 `.preview/ux-review-2026-11-29-4j3a7yiy/`에 보관했다.

초기 실행에서 복귀 쿼리 변경에 대한 예전 기대값과 이동 전 DOM 참조로 검사 2개가 실패했다. 목적지 보존을 검증하도록 기대값·재조회 시점을 수정한 뒤 최종 76개가 통과했다. 이번 결과는 mock/DOM 상호작용과 대표 정적 화면의 브라우저 검수이다. Spring HTTP·PostgreSQL·실제 브라우저 로그인·전체 49화면의 시각 비교·실제 스크롤 모션·Figma 반입은 이번에 검증하지 않았다. 백엔드 72개 PASS는 아래 11/27 기록이며 이번에 재실행한 결과가 아니다.

자세한 변경 범위는 [작업 기록](work-log/2026-11-29-frontend-ux-improvement.md)을 따른다.

[문서 안내](README.md) · [화면 지도](screens.md) · [작업 기록](work-log/README.md)

## 번호 사본 분리 후 전체 재검증 — 2026-11-27

이름에 ` 2`가 붙은 미추적 사본163개를 .preview/의 복구 가능한 백업에 분리한 뒤 실제 실행했다. 이전 감지 단계의 차단 결과와 구분한다.

| 검사 | 결과 |
| --- | --- |
| npm run check:copies | **PASS, 후보0개** |
| npm run test:copies | **7 PASS** |
| npm test | **71 PASS**, 11파일 |
| npm run build | **PASS**, TypeScript/Vite |
| node frontend/design/generate.mjs | **3 PASS**, 49상태, 기존 HTML/목록 해시 동일 |
| Gradle clean 후 backend/scripts/test-postgres.sh | **72 PASS / FAIL0 / ERROR0 / SKIP0**, bootJar PASS |
| OpenAPI 생성 타입 검사 | **PASS** |

백엔드는 새 SCRAM 임시 PostgreSQL에 V1/V2·14개 테이블을 적용해 검사한 뒤 종료/삭제했다. clean으로 이전 생성물의 사본/중복 XML도 제거했으며 새8개 JUnit suite만 집계했다. 원본 소스·디자인·다른 내용/미확인 사본은 보존했다. 상시 프론트/Spring 서버·실제 개발 DB·JCloud는 실행하지 않았다.

백업·커밋·frontend 준비 범위는 [작업 기록](work-log/2026-11-27-copy-cleanup-frontend-ready.md)에 있다. 사본 생성 프로그램은 미확정이며 실행 전 감지는 파일 생성 자체를 차단하지 않는다.

## 스플래시·P0 충돌 해결 재검증 — 2026-11-27

PR [#4](https://github.com/jooho-le/TUNIT/pull/4)의 frontend와 dev를 통합한 후보 코드에서 실행했다. 기존 스플래시4컷/3000ms·앱 시작 연결과 최신 세션/HTTP 어댑터/관심·연결 해제를 함께 유지한다.

| 검사 | 실제 결과 | 범위 |
| --- | --- | --- |
| npm test | **71/71 PASS**, 11파일 | 기존66개와 스플래시 경계/정리5개, 앱 시작/깊은 링크/동작 줄이기·기존 API/DOM |
| npm run build | PASS | TypeScript strict·Vite 프로덕션 빌드 |
| 디자인 보드 생성 | **3/3 PASS**, **49개 상태** | S01~S27·스플래시4컷·연결 해제 확인·CSS/자산/보기/내보내기 |
| 디자인 TS | PASS | src/design의 TS·TSX 검사 |
| OpenAPI 생성 타입 --check | PASS | 현재 API 계약/TS 일치 |
| dev 대비 backend/contracts/frontend API 파일 대조 | **162개 모두 동일** | 최신 서버·DTO·HTTP 어댑터 보존; 백엔드 테스트는 이번에 재실행하지 않음 |

백엔드72 PASS는 아래 앞선 실제 PostgreSQL 검사 결과를 유지한 것이다. 이번 검증은 서버를 시작하지 않은 DOM/빌드/정적 파일 비교이며 실제 브라우저 모션·Spring HTTP·운영 DB/JCloud·Figma 반입은 미검증이다. 충돌 해결 상세와 Git 승인 범위는 [작업 기록](work-log/2026-11-27-splash-conflict-dev-sync.md)을 따른다.

## 최신 P0 검증 — 2026-11-27

기준 브랜치 `feature/notion-p0-20261127`, 기준 dev `c69f959`. [Notion 26문서 대조](notion-p0-implementation-review.md)와 사용자 승인 정책을 반영한 결과다. 아래 과거 절의 43개/51개·미구현 설명은 당시 기록이며 현재 결과를 대신하지 않는다.

| 실제 실행 | 결과 | 범위 |
| --- | --- | --- |
| `backend/scripts/test-postgres.sh` | **72/72 PASS, FAIL 0, SKIP 0**, bootJar PASS | Spring 필터·MockMvc·트랜잭션·실제 PostgreSQL16.15 |
| Flyway/DB 조회 | PASS | V1·V2 성공, 업무 테이블 14개, Hibernate validate·재적용 no-op |
| `npm test` | **66/66 PASS**, 10개 파일 | 기존 mock/DOM + 생성 DTO를 쓰는 HTTP mock fetch + 오류/연결 해제/관심 생성 복구 |
| `npm run build` | PASS | TypeScript strict·Vite 프로덕션 빌드 |
| `node frontend/design/generate.mjs` | **3/3 PASS**, 46개 상태 | 기존 S01~S27·연결 해제 확인·전체 HTML 재생성 |
| 디자인 내보내기 TypeScript | PASS | 기존 앱 tsconfig를 확장해 src와 design의 TS/TSX를 검사 |
| `node contracts/generate-types.mjs --check` | PASS | OpenAPI → TypeScript 생성본 일치 |

### 서버 테스트 구성

| 클래스 | 개수 | 근거 |
| --- | ---: | --- |
| CommonContractTest | 4 | 기존 DTO·공통 오류·페이지 계약 |
| DatabaseFoundationTest | 9 | 14개 Entity/Repository·V1/V2·FK/CHECK/UNIQUE·롤백·GENRE 강제 경계 |
| SecurityFoundationTest | 14 | 실제 세션 로그인·세션 ID/CSRF 교체·로그아웃·인증 실패·안전한 오류 |
| OwnTasteApiTest | 15 | 가입·중복·BCrypt·취향 CRUD·설정·태그·동시성·롤백 |
| ApiRouteContractTest | 1 | 실제 Controller/Security의 30개 HTTP 작업과 OpenAPI 정확히 대조 |
| P0WorkflowTest | 24 | 실제 검색/분석/추천/초대/관심/연결 API·권한·DB 동시성·장르 교집합 |
| P0ValueContractTest | 4 | 누락 특징·Jaccard/cosine·허용 링크·공개 Java record와 schema 필드 대조 |
| RequestLoggingTest | 1 | UUID 요청 ID·MDC 정리·원문 토큰/쿠키/본문/쿼리 비노출 |

`P0WorkflowTest`는 고정 Clock과 격리 DB fixture를 쓴다. 수락 상태를 먼저 flush한 뒤 실제 PostgreSQL trigger로 연결 INSERT를 실패시켜 상태/버전/연결 전체 롤백을 확인했다. 두 스레드의 요청을 함께 시작해 같은/역방향 생성, 수락/취소, 초대 완료, 연결 해제와 재신청의 결과·DB 행을 확인했다. 무한 재시도·상시 서버가 없다.

프론트 신규 검사는 HTTP wire 변환 7개·가입/필드 오류 2개·연결 해제 4개·관심 생성 응답 실패 2개다. 실제 브라우저나 네트워크 장애를 만든 시험이 아니라 mock fetch/jsdom에서 안전한 UI 동작을 확인한 결과다.

### Notion T01~T44 대응

| 항목 | 이번 증거·한계 |
| --- | --- |
| T01~T02 | 가입/중복/해시 및 동시 UNIQUE 경합: 실제 DB PASS |
| T03~T04 | 인증·CSRF·본인 경계 PASS. 본인 API에 타인 ID를 보내면 거절하며 타인 취향 쓰기 경로 자체를 제공하지 않음 |
| T05~T08 | 미완료 409·취향 DB CRUD·중복 방지·개인 분석·빈 추천 PASS. 화면/서버 전체 E2E는 별도 |
| T09~T10 | 실제 두 취향 비교·동의/공개/기한/당사자 확인 PASS |
| T11~T19 | 자기 요청·중복·역방향·역할·종료 상태·수락/취소 동시성·실제 연결 INSERT 실패 롤백 PASS |
| T20 | AI 비활성에서 규칙 분석/추천 PASS. AI 클라이언트가 없으므로 실제 AI 타임아웃 주입은 미실행 |
| T21 | 비공개/탈퇴 후보 은닉·비공개 전환 다음 조회 반영 PASS |
| T22 | JCloud·외부 PC 브라우저 통합 미실행 |
| T23~T24 | 로그아웃 후 401·CSRF 없는 변경 403/DB 불변 PASS |
| T25 | 한 곡/아티스트에 복수 GENRE 저장·조회 PASS |
| T26 | Entity 생성자 MOOD 거절·조회에서 GENRE 필터 PASS. SQL 직접 입력 강제는 보류하며 그 한계도 테스트로 확인 |
| T27~T28 | 아티스트/곡 공통 없음+장르 공통 추천, GENRE 부재 null 처리 PASS |
| T29 | `commonArtistGenres`가 실제 태그 교집합만 반환·track_artists에 일치 플래그 없음 PASS |
| T30 | artist_genres/track_genres 각각 두 JDBC 동시 INSERT에서 한 행만 저장 PASS. 일반 사용자 장르 등록 HTTP API는 없음 |
| T31 | 출처별 정규화·중복 가산 방지·0~1·누락 특징 null·대칭성 PASS |
| T32~T35 | 연결 삭제204·제3자403·중복404·동시204/404·양측 목록/이력 PASS |
| T36~T37 | 해제/재신청 경합·수락/취소 경합·원자성·해제 후 새 요청 PASS. 가능한 모든 다중 연산 스케줄/부하 시험을 완전히 탐색한 결과는 아님 |
| T38~T40 | P1 초대 철회 보류·미실행 |
| T41 | 회원탈퇴/개인정보/세션/FK 정책 확정 전 보류·미실행 |
| T42 | 본인 취향 초기화만 반영·공용 카탈로그/타인/공개·동의 설정 유지 PASS |
| T43 | 연결 DELETE 응답 실패 후 GET으로 현재 상태 확인: DOM PASS, 실제 브라우저 네트워크 단절은 미실행 |
| T44 | 과거 ACCEPTED 유지·현재 연결에서 제거: 실제 DB PASS |

### 발견·수정한 문제와 남은 검증

초기 실행에서 큰 페이지 offset이 500이 되는 문제, 알 수 없는 JSON 필드를 묵인하는 문제를 검출했다. offset 상한은 400, 선언되지 않은 필드는 400으로 수정 후 통과했다. 테스트 fixture의 JDBC Instant 바인딩은 OffsetDateTime으로 정정했다. 개발 중 실패를 성공으로 계산하지 않고 마지막 실행의 XML을 집계했다.

실제 브라우저 쿠키·HTTP→Spring→DB 전체 실행, Figma 반입, Nginx 문법/HTTPS·JCloud, 운영 DB 적용·부하·실제 공급자/데이터 권한은 미검증이다. 기본 mock 설정과 사용자 환경 파일을 바꾸지 않았으며 상시 프론트/Spring 서버를 시작하지 않았다. 검사 후 임시 PostgreSQL은 종료·삭제했다.

로컬 증거: `backend/build/reports/tests/test/index.html`, `backend/build/test-results/test/TEST-*.xml`, `backend/build/reports/postgres-verification.txt`, `backend/build/libs/tunit-backend-0.1.0-SNAPSHOT.jar`. 빌드 산출물/테스트 비밀값은 커밋 대상이 아니다. 최신 변경 파일·명령·보류 사항은 [이번 작업 기록](work-log/2026-11-27-notion-p0-implementation.md)에 정리했다.

## 과거 검증 기록

## 백엔드 기반 검증 — 2026-11-19

실행 명령은 저장소 루트의 `backend/scripts/test-postgres.sh`다. Java 21·생성한 Gradle Wrapper 9.5.1·Spring Boot 4.1.2·실제 PostgreSQL 16.15를 사용했다. SCRAM 인증을 쓰는 임시 DB에 적용했으며 검사 후 해당 클러스터를 종료·삭제했다. 상시 Spring HTTP 서버·운영 DB·프론트는 실행하지 않았다.

| 검사 | 결과 | 확인한 범위 |
| --- | --- | --- |
| CommonContractTest | 4 PASS | OpenAPI 필수 필드와 DTO 대조·페이지 DTO 불변성·미확정 size 상한 미적용·민감 경로 마스킹·자격 증명 toString 비노출 |
| DatabaseFoundationTest | 9 PASS | V1·14개 테이블/Entity/Repository·재적용 no-op·PK/FK/CHECK/UQ·UUID 순서·@Version·실패 롤백·GENRE DB 보류 경계 |
| SecurityFoundationTest | 14 PASS | CSRF·세션 로그인/조회/로그아웃·ID 변경·옛/다른 세션 CSRF 거절·비활성 계정·로그인 DB 조회 실패 후 미인증 유지·잘못된 JSON 타입 거절·공통 오류 형식 |
| OwnTasteApiTest | 15 PASS | 가입 201·BCrypt·Unicode/UTF-8 경계·동시 중복 201/409·취향 CRUD/완료/입력/소유권·부분 설정·CSRF·삭제 계정·롤백·동시 전체 교체·활성 태그 |
| ApiRouteContractTest | 1 PASS | 실제 Controller와 Security 로그아웃의 11개 HTTP 작업이 OpenAPI와 일치 |
| 전체 JUnit | **43/43 PASS, FAIL 0, SKIP 0** | 실제 Spring 필터·Controller·임시 PostgreSQL, H2 미사용 |
| bootJar | PASS | 실행 JAR 생성, 테스트 전용 Controller가 포함되지 않음 |
| Gradle Wrapper | PASS | 공식 SHA-256 고정, Java 21에서 실제 실행 |

Security 검사에서 인증·CSRF·입력 오류 및 프로토콜 오류를 확인했지만, 관심 수락/취소 전체 동시성·친구 비교·비공개 후보 제외 같은 미구현 업무 API의 성공을 의미하지 않는다. GENRE의 DB 직접 쓰기와 PENDING 중복 방지는 보류 상태다. MockMvc는 브라우저 쿠키 전송·JCloud 외부 HTTP까지 확인한 결과가 아니다. 이 백엔드 작업에서는 변경하지 않은 프론트 검사를 재실행하지 않았다.

로그인 응답 준비 중 DB 조회가 실패하면 신규 인증 세션을 저장하지 않으며, JSON 문자열 필드에 숫자·불리언을 보내면 400으로 거절한다. 장애 테스트는 Repository 예외 주입이며 실제 DB 중단 시험은 아니다. 수정 전 실패·수정 후 통과와 동일 DB 재실행 근거는 [백엔드 재검증 기록](work-log/2026-11-19-backend-verification.md)에 있다.

생성된 로컬 증거는 `backend/build/reports/tests/test/index.html`, `backend/build/test-results/test/TEST-*.xml`, `backend/build/reports/postgres-verification.txt`다. 마지막 파일은 Flyway V1 성공 1건·업무 테이블 14개를 실제 PostgreSQL에서 조회한 결과다. 소스·변경 파일은 [백엔드 작업 기록](work-log/2026-11-19-backend-foundation.md)을 참고한다.

추가 API·사용자가 승인한 정책과 최신 파일 목록은 [누락 명세 추가 구현 기록](work-log/2026-11-19-backend-missing-specs.md)에 있다. 동시 가입은 사전 중복 검사를 통과하도록 두 요청을 맞춘 뒤 실제 PostgreSQL UNIQUE 경합으로 201/409를 확인했다. 취향 교체는 실제 FK 오류를 주입하고, 초기화는 앞의 두 관계 삭제 후 Repository 장애를 주입해 전체 롤백을 확인했다. PostgreSQL 프로세스 중단·장애 복구 시험은 아니다.

## 과거 프론트 앱 검증 — 2026-11-19

검증일은 2026-11-19(KST), 기준은 가독성·행동 구분을 개선한 `frontend` 파일이다. 앱 테스트·빌드와 HTML 보드 생성을 다시 실행했다. React·Vite·Vitest·React Testing Library·jsdom의 기존 검사 환경을 사용했다. 초기 검증 이력은 [25f5410](https://github.com/jooho-le/TUNIT/commit/25f54107bea95fbcc09d2183afc880d94601afab)에 보존한다.

| 검사                       | 기록된 결과              | 범위                                                          |
| -------------------------- | ------------------------ | ------------------------------------------------------------- |
| `npm test`                 | **51/51 통과**, 6개 파일 | 로컬 데이터·HTTP 계약·DOM 흐름·랜딩·모션 수명주기             |
| `npm run build`            | **통과**                 | TypeScript strict·Vite production build                       |
| HTML 디자인 보드 검사      | **3/3 통과**, 2개 파일   | 45개 상태 추출·CSS 구문·개별 화면/Escape·전체 HTML 내보내기 |
| 디자인 내보내기 TS 검사    | **통과**                 | 내보내기 소스·템플릿·전용 설정; 보기 JS는 별도 구문 검사 |
| 의존성 설치 당시 npm audit | **발견 0건**             | Vitest 4.1.12로 조정한 당시 lockfile 검사; 실시간 재검사 아님 |

변경 내용과 실행 범위는 [가독성 개선 작업 기록](work-log/2026-11-19-frontend-readability.md)에 있다. 이전 [DESIGN3 개편](work-log/2026-11-10-freshman-redesign.md)과 [문서 정리](work-log/2026-11-10-documentation-cleanup.md)는 각각의 기록에 보존한다. 수정본의 실제 브라우저 실측은 컴퓨터 사용 도구 오류로 완료하지 못했다. DOM·빌드 성공을 브라우저·Figma 반입·서버/DB 통합 성공으로 표시하지 않는다.

## 자동화 테스트 위치

| 파일                                                                                | 개수 | 확인한 것                                                                          |
| ----------------------------------------------------------------------------------- | ---- | ---------------------------------------------------------------------------------- |
| [mock.test.ts](../frontend/src/api/mock.test.ts)                                    | 16   | 계정·취향·후보·초대·관심 상태·로컬 저장 실패                                       |
| [client.test.ts](../frontend/src/api/client.test.ts)                                | 6    | 쿠키·CSRF 헤더·오류·자동 재시도 차단                                               |
| [App.test.tsx](../frontend/src/app/App.test.tsx)                                    | 12   | 가입·온보딩·후보 0명·취향 변경/삭제·요청·비공개·로그아웃·외부 링크                 |
| [LandingPage.test.tsx](../frontend/src/features/landing/LandingPage.test.tsx)       | 11   | 인트로 완료/건너뛰기·전체 타이틀·즉시 CTA·초점·저장값 보존·동작 줄이기·상태별 이동 |
| [scrollMotion.test.ts](../frontend/src/hooks/scrollMotion.test.ts)                  | 2    | 늦게 마운트된 장면·등장·화면 밖 일시 정지·observer/프레임 정리                     |
| [EditorialShell.test.tsx](../frontend/src/components/shell/EditorialShell.test.tsx) | 4    | 메뉴 초점·Escape·경로 보호·스크롤 복구·릴 경로/활성 표시·챕터 이동                 |

테스트는 격리된 jsdom/메모리 저장소와 mock fetch를 쓴다. 사용자의 실제 브라우저 데이터를 읽거나 지우지 않으며 실제 서버 인증·DB 결과의 증거는 아니다.

## Notion T01~T24 대응

| 시나리오                | 이번에 확인한 것                                                        | 실제 서버/DB 기준                            |
| ----------------------- | ----------------------------------------------------------------------- | -------------------------------------------- |
| T01 가입                | 폼→로컬 가입→온보딩, 원문 비밀번호 미보관                               | 가입 201·정규화·BCrypt 저장/검증·별도 로그인 확인 |
| T02 중복 가입           | 로컬 이메일 정규화·중복 409                                             | 동시 가입 201 한 건/409 한 건·DB 사용자 한 건 확인 |
| T03 미인증 변경         | 로컬 보호 작업 401·보호 경로 로그인                                     | 유효 CSRF를 동반한 미인증 변경 요청 401 확인; 업무 변경 미구현 |
| T04 타인 취향 변경      | 클라이언트는 `/me`만 제공, 삭제 시 다른 계정 취향 유지                  | 세션 본인만 변경·타인 ID query 변조 시 타인 보존; 타인 취향 수정 경로 미제공 |
| T05 미완료 취향         | 매칭 422·온보딩 안내                                                    | 부분 저장 INCOMPLETE·승인 기준 COMPLETE 확인; 매칭 API 미구현 |
| T06 취향 CRUD           | 단계 저장·재생성/조회·공개 변경·삭제·재진입                             | PUT/GET/PATCH/DELETE 실제 영속성·실패 롤백 확인 |
| T07 중복 곡             | 로컬 ID 중복 제거                                                       | user_tracks 복합 PK 확인; 취향 PUT 중복 UUID 검증 구현 |
| T08 사용자 한 명        | 후보 0명·혼자 탐색·초대 대안 DOM 확인                                   | 실제 후보 조회 미검증                        |
| T09 친구 비교           | 가입·온보딩 후 초대 복귀, 동의 후 실제 로컬 두 계정 비교                | 다른 기기·API 미검증                         |
| T10 초대 만료/동의 없음 | 미동의·대기·만료·타 참여자 거절                                         | 서버 토큰·인가 미검증                        |
| T11 자기 요청           | 로컬 400, 요청 없음                                                     | 실제 API 미검증                              |
| T12 중복 요청           | 같은/역방향 쌍 409                                                      | 여러 연결의 동시 요청·DB 제약 미검증         |
| T13 수락                | 로컬 ACCEPTED + 연결 한 건, 받은 목록→연결 DOM 확인                     | 실제 트랜잭션 미검증                         |
| T14 거절                | 로컬 REJECTED·연결 없음                                                 | 실제 API 미검증                              |
| T15 취소                | 로컬 CANCELLED·연결 없음                                                | 실제 API 미검증                              |
| T16 행동 주체 위반      | 로컬 sender/receiver/third-party 403, PENDING 유지                      | 서버 보안 주체 검증 미검증                   |
| T17 종료 상태           | 로컬 추가 행동 409, 중복 연결 없음; 충돌 DOM 새로 조회                  | 서버 잠금·DB 불변 미검증                     |
| T18 중간 저장 실패      | 로컬 저장 전 실패 주입→PENDING·연결 없음                                | 기본 DB 롤백 확인; 관심 수락 트랜잭션 롤백 미검증 |
| T19 수락/취소 경합      | 같은 JS 프로세스의 연속 경합에서 한 번 성공                             | @Version stale write 거절 확인; 수락/취소 업무 경합 미검증 |
| T20 AI 장애/비활성      | 기본 규칙 프로필·점수, 분석 화면 오프라인 대체 DOM                      | AI API를 호출하지 않음; 실제 타임아웃 미검증 |
| T21 비공개              | 로컬 후보 제외·상대 상세 403, DOM 비노출                                | 공개·비교 동의 각각 저장 확인; 후보 제외·비교 인가·추천 캐시 미구현 |
| T22 외부 접속           | 해당 없음                                                               | **실제 프론트 연동·JCloud 외부 접속 미검증** |
| T23 로그아웃            | 로컬 세션 무효·데이터 유지·로그인 복귀, 보호 요청 401 처리              | MockMvc의 Spring 세션 무효화·204·미인증 401 확인; 실제 브라우저 미검증 |
| T24 CSRF                | mock fetch로 토큰 선발급·헤더·없으면 미전송·403 재발급·자동 재시도 없음 | Spring 필터의 누락/옛/타 세션 토큰 403·취향 쓰기 전후 DB 불변 확인; 실제 브라우저 미검증 |

## 검증 한계와 다음 단계

- 실제 브라우저 스크린샷·터치·모바일 viewport·모션 프레임·외부 글꼴 다운로드는 미검증이다. 실행 중인 5173 포트가 다른 프로젝트의 서버임을 확인해 이 프로젝트의 화면 검사에 사용하지 않았다.
- Spring BCrypt·세션·CSRF, 본인 취향 소유권·CRUD·동시 전체 교체, PostgreSQL 제약·롤백·낙관적 잠금은 위 검사로 확인했다. 추천/초대/관심 업무의 인가·수락/취소 경합·실제 프론트 연동은 미구현/미검증이다.
- JCloud에서 다른 컴퓨터로 수행하는 가입→취향 저장→초대→관심 수락은 미검증이다.
- 개발·프리뷰·백엔드 서버를 새로 실행하거나 브라우저 설정을 바꾸지 않았다.

업무 API와 프론트 연결 후 T01~T24를 실제 HTTP·PostgreSQL로 다시 수행하고 화면/API/DB 결과를 함께 기록한다. 로컬 Promise 경합·JSON 저장 실패·mock CSRF 확인을 실제 동시 트랜잭션·롤백·서버 인가 테스트로 대체하지 않는다.

초기 구현 중 해결한 문제와 도구 변경의 이력은 [문서 정리 기록의 이관 메모](work-log/2026-11-10-documentation-cleanup.md#초기-구현-메모-이관)에 보존했다.

## 과거 스플래시 검증 — 2026-11-23

아래는 frontend 브랜치의 당시 결과이며 이번 통합 재검증과 구분한다.

## 마지막 앱 검증

최신 검증일은 2026-11-23(KST), 기준은 3초 스플래시를 취향·음악·연결·로고 4컷으로 개편한 `frontend` 파일이다. React 19·Vite 6.4.5·Vitest 4.1.12·React Testing Library·jsdom에서 테스트·빌드·디자인 보드 생성을 실행했다. 이전 초기 검증은 [25f5410](https://github.com/jooho-le/TUNIT/commit/25f54107bea95fbcc09d2183afc880d94601afab)에 보존한다.

| 검사                       | 기록된 결과              | 범위                                                          |
| -------------------------- | ------------------------ | ------------------------------------------------------------- |
| `npm test`                 | **56/56 통과**, 7개 파일 | 기존 흐름·4컷 순서/시간 경계·3초 타이머·건너뛰기·깊은 링크·저장값 보존·접근성 |
| `npm run build`            | **통과**                 | TypeScript strict·Vite production build                       |
| 디자인 보드 생성           | **1/1 통과**            | 48개 프레임·스플래시 컷별 단일 장면·CSS·자산 포함 검사 |
| 내보내기 TypeScript        | **통과**                | 앱 src·내보내기 검사·보드 템플릿을 포함한 임시 tsconfig의 strict 검사 |
| Chrome 스플래시 외형       | **확인**                | 로컬 정지 HTML의 네 컷, 1440×1000·390×844 배치; 실제 기기/브라우저 모션 실측 아님 |
| 의존성 설치 당시 npm audit | **발견 0건**             | Vitest 4.1.12로 조정한 당시 lockfile 검사; 실시간 재검사 아님 |

최신 변경과 한계는 [4컷 스플래시 작업 기록](work-log/2026-11-23-splash-sequence.md)에 있다. 이전 [스플래시 추가](work-log/2026-11-23-app-splash.md)·[DESIGN3 개편](work-log/2026-11-10-freshman-redesign.md)·[문서 정리](work-log/2026-11-10-documentation-cleanup.md)는 각각의 기록에 보존한다.
