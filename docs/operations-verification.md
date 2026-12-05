# Codex 개발 7개 항목 구현·검증 — 2026-12-05

작업 트래커 37개 전체 행에서 `작업 구분 = Codex 개발`인 7개를 확인했다. 상태는 모두 진행중이었다. 각 페이지 맨 위 **2026-12-05 재검수 반영**을 정본으로 사용했다. 시작 `backend` HEAD와 최신 GitHub `dev`는 `210e9aa`로 같았고 미커밋 변경은 없었다. Notion 상태/본문과 원격 Git은 수정하지 않았다.

## 후속 실제 공급자 확인

2026-12-05 dev `a35c309`에서 실제 MB4/AudioDB3요청 모두200을 확인했다. MusicBrainz 직접 Recording/아티스트와 AudioDB 아티스트 검색→정확 조회→resolve→임시 PostgreSQL 저장·UUID 재사용 PASS. AudioDB 곡은 실제 검색200이지만 전체 참여자 증거 부족으로 선택 보류를 유지한다. [실제 검증 기록](work-log/2026-12-05-real-provider-connection.md). 아래 fixture 성능/브라우저 기록은 당시 결과로 구분한다. 사용자 요청에 따라 Nginx는 실제 실행 시 검증하며 이번에는 추가하지 않았다.

## 문서별 결과

| Notion 정본 | 구현/검증 결과 | 남은 의존성 |
| --- | --- | --- |
| [환경변수 세팅](https://app.notion.com/p/83ad062130a982469a0b817a26000d4a) | PASS: 비공개 서버용 proxy target, local/prod 분리, 임시 DB→Spring→Vite 실제 HTTP, 누락/잘못된 DB 인증 안전 실패 | 기존 사용자 DB는 보존. 일반 개발 DB를 재시작해 검증한 결과가 아님 |
| [검색/필터/정렬/페이지](https://app.notion.com/p/62ed062130a983f79cd2818be926d93a) | PASS: 400ms DB 검색, 명시적 외부 검색, 취소·최신 응답·중복 방지, resolve UUID→5/10 선택→PUT→새로고침 | 외부 공급자 응답은 fixture. 실제 공급자 이용 승인/성능 성공을 의미하지 않음 |
| [서버 에러 시 화면 안죽게 처리](https://app.notion.com/p/693d062130a982e8a96001c2e9b3ea7d) | PASS: 1440/390px 오류 복구, 200 내부 장애/빈 값/JSON 오류, 실제 응답 유실 후 GET 확인, 세션·CSRF, JS 미처리 오류0 | 정상 동작한 기존 ErrorBoundary·업무 화면 재사용 |
| [CORS, 로깅, 에러처리 기본틀 설정](https://app.notion.com/p/3aed062130a982aabf16813dbfe1a990) | Spring/브라우저 PASS: 같은 출처·CSRF·서버 생성 ID·정제 로그. Nginx 템플릿/정적 검사 PASS | **BLOCKED:** Nginx 실행 파일 없음, nginx -t·실제 SPA/upstream/error 로그 검사 미실행 |
| [로그 확인 방법 설정](https://app.notion.com/p/993d062130a983b890b501a2629ecfff) | PASS: prod 파일 sink·회전 단위검사·기간/총량 정리기·실제 0750/0640·비밀 canary 비노출·조회 안내 | systemd/Nginx 실제 설치·회전은 BLOCKED. 비동기 회전/유휴 보관 한계는 배포 안내에 명시 |
| [성능/제한 기준 설계](https://app.notion.com/p/d54d062130a98384ae7b81580361d223) | 일반 HTTP 1/5/10 VU·정합성 PASS. 외부 fixture miss/hit/제한·음성 캐시 PASS | **BLOCKED:** 독립 timeout 표본4개로 통계 기준100개 미달. JCloud 운영 실측 미실행 |
| [배포 환경변수 세팅](https://app.notion.com/p/016d062130a983ed93a1819fdcbe0f94) | 템플릿·private env 검사·실제 prod JAR/임시 PG·누락/인증 오류·Secure 쿠키 속성 PASS | **BLOCKED:** 실제 JCloud·도메인·TLS·운영 secret 없음. 설치/배포하지 않음 |

## 실제로 바뀐 동작

- 검색 입력은 서버 DB 페이지를 조회한다. Enter/기존 스타일 외부 검색 CTA에서만 live API를 호출하며 기존 선택과 로컬 결과를 보존한다. 단일 문자/101~255자는 DB 전용, 제어 문자/형식 문자 및 범위를 벗어난 외부 질의는 제출하지 않는다.
- LOCAL은 기존 UUID를 사용한다. selectable EXTERNAL만 resolve하고 반환 내부 UUID를 추가한다. 409 만료는 재검색, 503/Retry-After는 수동 후보 재선택으로 처리한다. 처리 중·동일 성공 질의의 중복 제출을 막고 POST를 자동 재생하지 않는다.
- PUT/PATCH/관심 수락·거절·취소의 응답 유실은 GET 결과와 비교한다. 관심 생성·연결 해제의 기존 화면 GET 복구도 재사용했다. 실제 성공이 확인되지 않으면 성공으로 이동하지 않는다. 공개 설정과 취향 저장은 별도 요청/상태로 유지한다.
- AbortError를 네트워크 오류로 바꾸던 문제, artist→track 화면 재사용 중 이전 Artist DTO를 Track으로 렌더하던 실제 예외를 수정했다. 잘못된 성공 JSON/카탈로그 형식은 안전한 INVALID_RESPONSE로 처리한다. HTTP200 본문의 공급자 장애도 안내한다.
- 서버 사용자 예산은 실제 슬라이딩 창을 기준으로 재시도 시간을 계산한다. 공급자429 음성 캐시는 Retry-After보다 길게 재시도를 막지 않도록 최대30초 안에서 맞춘다. UNAVAILABLE 캐시·공유 예산·회로 차단·크레딧 검증은 유지한다.
- Spring metadata 허용 목록·UTC·오류 레벨·공급자 WARN 중복 억제·관리자 import 집계, prod rolling 파일 sink를 추가했다. raw framework 예외/SQL을 영구 기록하지 않는다. OpenAPI resolve503에 선택적 Retry-After 응답 헤더를 반영했다.

디자인/CSS/이미지·추천식·인증 방식·기존 migration·UUID·관리자 수집 기능을 바꾸지 않았다. 생성 CSS는 기존과 동일한 `index-BJzr1yFe.css`다. 실행 중 IDE가 추가한 `.vscode/settings.json` 변경은 이 작업과 무관하며 보존했다.

## 실행한 검사

| 검사 | 최종 결과 | 검증 구분 |
| --- | --- | --- |
| backend/scripts/test-postgres.sh | **191 PASS, FAIL0/ERROR0/SKIP0, bootJar PASS** | 임시 실제 PostgreSQL, 기존 LIVE/FALL·관계 동시성·UUID·rollback 회귀 포함 |
| npm test | **115 PASS / 15파일** | React DOM·HTTP fixture·debounce/Abort·후보 재시도·만료·형식 검사 |
| npm run build | **PASS** | TypeScript strict·Vite production build |
| deploy_test.py | **5 PASS** | private env·symlink·회전/보존·권한·Nginx 정적 템플릿 |
| operations.py HTTP smoke | **PASS** | V1~V3, 63건 페이지 중복/누락·Unicode·GET 무쓰기·resolve 멱등·기존 PUT |
| operations.py --browser | **PASS: 10개 검사 그룹·17개 캡처·JS 오류0** | 실제 Spring↔임시 PG↔Vite HTTP↔Chrome, 외부 공급자만 fixture |
| prod_smoke.py | **PASS: 3개 검사 그룹** | 실제 prod JAR↔별도 임시 PG; TLS 통신 자체 검사는 아님 |
| 최종 HTTP/비밀값 검사 | **PASS** | 실제 Vite 응답 모듈·production JS·프로세스 로그에서 임시 DB/계정 비밀값 노출0 |

브라우저는 실제 로그인과 DB에서 외부 후보→resolve→5명/10곡→COMPLETE→새로고침을 수행했다. PUT·관심 생성·수락·연결 해제는 서버에 쓰기를 전달한 후 응답만 끊어 GET 복구와 쓰기 각1회를 확인했다. offline은 실제 Chrome 네트워크 차단, 400/403/404/409/429/500/503·malformed JSON·빈 결과·200 PARTIAL은 명시적인 응답 fault fixture다. 실제 쿠키 만료→401 로그인, 틀린 비밀번호 입력 초기화, 서버 CSRF 회전→403/DB불변→수동 재시도, 브라우저 교차 출처 응답 읽기 실패·CSRF 없는 쓰기403도 확인했다.

최초 browser 확장 검사에서 controlled switch의 응답 전 상태를 `uncheck()`로 즉시 확인해 실패했다. 실제 클릭 후 서버 확정 상태를 기다리도록 검사기를 고쳐 전부 재실행했다. 초기 회귀에서 드러난 gateway UNAVAILABLE TTL 변경과 DTO 재사용 문제도 수정 후 재검증했다. 실패 실행을 최종 PASS 증거로 재사용하지 않았다.

검증 태그·음악·계정은 임시 DB에만 있었다. 기존 지속 개발 DB의 GENRE/MOOD·미승인 앨범 표지 문제는 이 결과로 해결됐다고 표시하지 않는다. 이번에 실제 외부 공급자 요청·새 이미지 확보는 하지 않았다.

## 일반 API 성능

macOS26.6·논리 CPU8·RAM16GiB·JDK21.0.12.1·PostgreSQL16.15에서 같은 임시 데이터 조건으로 전후 측정했다. 초기63아티스트/63곡·공개 COMPLETE 사용자20명·GENRE/MOOD fixture를 준비하고 smoke resolve 후 각64개로 측정했다. 각 VU는 별도 발신/수신 계정 쌍을 쓴다. 단계마다10초 워밍업+60초, 인증 세션/CSRF를 가진 실제 HTTP다. 운영 JCloud 성능 보장은 아니다.

| VU | 시나리오별 정상 표본 전→후 | 전체 정상 요청 전→후 | 최대 p95 전→후 | 예상 밖 오류 |
| --- | --- | --- | --- | --- |
| 1 | 687→722 | 4,809→5,054 | 24.69→23.39ms | 0→0 |
| 5 | 3,631→3,705 | 25,417→25,935 | 34.90→30.73ms | 0→0 |
| 10 | 7,130→6,747 | 49,910→47,229 | 34.57→38.15ms | 0→0 |

모든 단계의 목록/프로필 p95≤500ms, 추천/취향PUT/관심생성/수락/해제≤1000ms를 충족했다. 10VU 최종 p95는 순서대로9.84/4.25/38.15/3.79/7.25/2.98/2.18ms다. 중복 연결/부분 COMPLETE는0건이다. CPU peak는 전196.5%→후202.1%(프로세스의 여러 코어 합산), RSS peak는300.38→288.95MiB, SQL 실행수는4,128,271→3,906,514, Hikari 설정 최대10이다. SQL 수는 pg_stat_statements 전체 실행수이며 API별 N+1 분석 결과가 아니다. 성능 병목 기준을 넘지 않아 임의 인덱스/추천 튜닝은 하지 않았다.

전후 시나리오별 p50/p95/p99·전체 자원/쿼리 집계는 [초기 JSON](verification/2026-12-05/performance-before.json)과 [후속 JSON](verification/2026-12-05/performance-after.json)에 있다. 1VU p99는 표본1000개 미만으로 참고값이다.

실제 pool 관측을 보완한 [10VU 추가 측정](verification/2026-12-05/pool-followup.json)은 60.07초·시나리오별6490개/전체45,430개·오류0·최대p95 46.83ms로 PASS다. PostgreSQL JDBC 연결을 57회 관측해 전체 연결 peak10/쿼리 active peak3을 확인했다. pool 대기시간/획득시간 측정은 아니며 DB 관측용 쿼리가 추가된 별도 실행이다. CPU333.8%·RSS476.77MiB·SQL3,757,768회로 기록했다.

## 실시간 검색 fixture 성능·한계

| 시나리오 | 독립 표본/요청 | 실측 | 판정 |
| --- | --- | --- | --- |
| 정상 cache miss | 100 | p95 29.59ms | PASS, 실제 외부 속도 아님 |
| 양성 cache hit | 100 | p95 10.92ms | PASS |
| 429 제한 음성 캐시 hit | 100 | p95 2.36ms·hit 동안 공급자 호출0 | PASS, 외부 성공과 분리 |
| 독립 미캐시 timeout | 4 | 최대3024.87ms | **BLOCKED**, 통계 최소100개 미달 |
| 503 장애 음성 캐시 hit | 100 | p95 3.84ms·hit 동안 공급자 호출0 | PASS, 외부 성공과 분리 |

서버의 사용자6회/슬라이딩60초·burst2, 공급자 공유 간격·회로 차단을 유지했다. 정상 miss는20계정과1.2초 간격을 사용했다. timeout 뒤 캐시/회로 차단 응답을 새로운 timeout 표본으로 세지 않았다. 정상/429/timeout/장애 transport 호출은104/1/4/2회이며 실공급자 요청은0회다. [실측 JSON](verification/2026-12-05/live-fixture.json).

## 재현·증거·남은 범위

명령·env 주입/종료·보안·로그 조회는 [실행/배포 안내](../deploy/README.md)에 있다. 원본 임시 보고서/스크린샷은 `.preview/codex-seven-2026-12-05/`에 Git 제외로 남겼다. 추적 가능한 비밀값 없는 증거는 [검증 데이터 폴더](verification/2026-12-05/)의 JSON이다. `final/report.json`은 당시 구버전 browser 실패 때문에 전체false이며, 그 폴더의 performance.json만 성능 증거로 사용했다. 최종 브라우저 근거는 `browser-final2`다.

Nginx 설치/실행, 실제 TLS·JCloud·systemd 적용과 외부 접속, 독립 timeout 통계 기준은 **미완료**다. 7개 전체를 운영 검증 완료라고 표시하지 않는다. 후속 순서는 Nginx 격리 런타임 검증→충분한 timeout 표본 계획→운영자가 실제 infra/secret 준비→승인된 배포 후 외부 브라우저 재검증이다. Notion 완료 상태는 자동 변경하지 않았다.
