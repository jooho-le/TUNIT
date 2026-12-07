# TUNIT 백엔드

Java21·Spring Boot4.1.2·Security 세션/CSRF·JPA·PostgreSQL·Flyway. 2026-12-08 코드 기준 V1~V5·22개 테이블·55개 HTTP 작업이다. V5는 팔로우/채팅/공동 목록/피드8개 테이블을 추가하고 기존 UUID·선호를 유지한다. 최신 실행/검증은 [프로젝트 README](../README.md), [검증 관리](../docs/report-verification.md), [API 계약](../contracts/backend-foundation.openapi.json)을 따른다.

공개 JCloud는06ce60d·V5/55개 API로 재배포했고 실제 외부 Chrome13그룹을 검증했다. 기존 채점/운영 데이터와 보안 경계를 보존했다. 아래 날짜가 있는 수치는 당시 기록이며 최신 통과 수가 아니다.

## 주요 구현

- Controller→Service→Repository, Entity와 공개 DTO 분리, 직접 DTO/페이지/공통 오류 응답.
- 취향 COMPLETE: 아티스트 5명·곡 10곡·GENRE/MOOD 각각 1~3개. 회원가입은 Unicode 8자 이상/UTF-8 72바이트 이하 비밀번호, 닉네임 공백 정리 후 Unicode 1~50자, 별도 로그인.
- 사용자 카탈로그 API는 등록 DB만 검색하며 이름/제목→UUID 순서, 기본20/최대50. 활성 GENRE·실제 참여 아티스트·곡/아티스트 장르 교집합을 반환한다. 기본 계정·음악·태그 자동 생성이나 기본 카탈로그 조회는 외부 호출이 없고, 명시적 search/resolve는 live 플래그와 공급자 조건을 충족한 경우에만 외부 호출한다.
- 개인 분석은 직접 선택·아티스트·곡 출처별 장르 분포를 정규화해 결합한다. 추천은 아티스트 Jaccard 30%·곡 Jaccard 30%·장르 cosine 40% 초기 가설이며 누락 특징은 null/가중치 재정규화한다. AI/임베딩·점수 영속 캐시가 없다.
- 초대는 24시간·난수 토큰 SHA-256 저장·한 상대·완료 중복 금지. 익명 GET은 개인정보 없이 상태만 제공하고 매 비교마다 양측 공개/완료/동의/기한을 검사한다.
- 관심 요청은 역할·PENDING 상태를 검사하고 수락과 연결 생성을 하나의 트랜잭션으로 처리한다. 사용자 쌍 잠금·부분 UNIQUE·@Version을 사용한다. 연결 해제는 현재 관계만 삭제하고 ACCEPTED 이력을 보존한다.
- 서버 생성 요청 ID·안전한 메타데이터 로그·no-store. SQL/원문 토큰/본문/쿠키/비밀번호는 애플리케이션 요청 로그와 오류 응답에서 제외한다.

전체 경로/본문/응답은 [API 문서](../docs/api-spec.md)와 [OpenAPI](../contracts/backend-foundation.openapi.json), 상태/경합 규칙은 [상태 규칙](../docs/state-transitions.md)을 참고한다.

## 보안과 환경

기존 HttpOnly·SameSite=Lax·기본 Secure=true·cookie-only 세션을 유지한다. local과 별도 승인된 assessment-http 프로필만 HTTP의 Secure=false를 사용한다. prod는 HTTPS/Secure를 강제한다. 로그인 시 세션 ID·CSRF 교체, 로그아웃은 CSRF 확인 후 세션 무효화/204다. 카탈로그는 로그인 필수이며 CORS 와일드카드를 추가하지 않았다. 프록시와 같은 출처 `/api`를 사용한다.

[.env.example](.env.example)은 이름 예시이며 Spring이 자동 로드하지 않는다. DB_URL/DB_USERNAME/DB_PASSWORD는 프로세스 환경에 주입한다. APP_PUBLIC_URL은 기본 HTTPS를 요구한다. local과 별도 승인된 assessment-http만 정해진 HTTP 주소를 허용한다. CATALOG_EXTERNAL_HOSTS/CATALOG_ARTWORK_HOSTS는 권한을 검토한 HTTPS 정확한 호스트만 쉼표로 설정한다. 기본 빈 목록에서는 URL을 null로 반환하며 원격 파일을 수집하지 않는다. 실제 비밀값을 소스/채팅에 넣지 않는다.

## 검증

저장소 루트에서 JDK21·PostgreSQL16 개발 도구·Bash·Python3·OpenSSL이 준비된 경우 실행한다.

```sh
backend/scripts/test-postgres.sh
```

자체 SCRAM 임시 PostgreSQL을 127.0.0.1 임의 포트에 생성한다. 기존 DB_URL·개발 DB·5432 서비스를 사용하지 않으며 검사 후 자신이 만든 DB만 종료/삭제한다. H2·Docker·상시 Spring 서버를 사용하지 않는다. Gradle test와 bootJar를 실행한다. 도구 경로는 TUNIT_JAVA_HOME/TUNIT_PG_BIN으로 지정할 수 있다.

결과는 [최신 검증 기록](../docs/test-results.md)에 있다. 로컬 JUnit HTML은 `build/reports/tests/test/index.html`, XML은 `build/test-results/test/`, Flyway/테이블 조회는 `build/reports/postgres-verification.txt`, JAR는 `build/libs/tunit-backend-0.1.0-SNAPSHOT.jar`에 생성한다. MockMvc+실제 PostgreSQL 결과이며 외부 브라우저/HTTP/JCloud 검증은 아니다.

전용 테스트 DB를 따로 쓸 때만 TUNIT_TEST_DB_URL/TUNIT_TEST_DB_USERNAME/TUNIT_TEST_DB_PASSWORD로 `./gradlew test`를 실행한다. 테스트는 격리 DB의 데이터를 초기화하므로 기존 개발/운영 DB를 지정하지 않는다.

## 관리자 외부 음악 수집

최신 추가 사항은 [장애 진단·수동/TheAudioDB metadata 경로](catalog/resilience.md)를 따른다. 공통 writer·승인된 기존 UUID 재사용을 제공하고, 수동 경로는 외부 API 없이 동작한다. 생성물 번호 사본을 제외하도록 검사/적재 스크립트는 clean 후 빌드한다. **2026-11-30 당시 임시 PostgreSQL123 PASS**와 실제50곡 시드/부족 수량은 [검증 기록](../docs/test-results.md)에 있다. 아래100개 결과는 최초 구현 당시 기록이다.

[카탈로그 안내](catalog/README.md)의 CLI를 사용한다. 기본 dry-run은 Flyway/DB 쓰기를 하지 않으며 `--apply`만 저장한다. MusicBrainz 정확한 MBID로 내부 UUID·선호 FK를 재사용하고, 기존 V1 UNIQUE와 트랜잭션 잠금을 이용한다. 공급자는 기본 OFF이며 표지/GENRE는 별도 검수 근거·기존 태그·호스트 허용을 요구한다. 웹 관리 API·스케줄러·일반 사용자 등록은 추가하지 않았다.

2026-11-30 실제 임시 PostgreSQL 검사 **100 PASS**(기존72+외부 음악28), V1/V2·14개 테이블·bootJar 확인. 실제 MusicBrainz CLI 검색은 제한된 재시도 후 `PROVIDER_UNAVAILABLE`로 실패했다. 실데이터 50~100곡·실제 이미지 권리/품질 통계는 미완료다. [출처 검수](catalog/source-review.md)와 [EXT 검사 결과](../docs/external-music-implementation-review.md)를 구분해서 확인한다.

## 수동 실행과 남은 범위

로컬 실행은 별도 개발 DB·검토한 음악/태그 데이터와 환경변수를 준비한 사용자가 직접 진행한다. JCloud 채점 서비스는 배포를 완료했고 systemd로 실행 중이다.

```sh
cd backend
SPRING_PROFILES_ACTIVE=local ./gradlew bootRun
```

GENRE 복합 FK/DB 직접 쓰기 강화는 별도 설계 결정이다. 생성자는 MOOD를 거절하고 조회는 활성 GENRE만 사용하지만 SQL 직접 입력까지 차단하지 못한다. ACCEPTED와 connection의 쌍 일치는 서비스 트랜잭션에서 보장하며 임의 외부 SQL에는 강제하지 않는다. 기존 데이터에 중복 PENDING이 있으면 V2는 실패하고 자동 삭제하지 않는다.

추천/발견은 등록 데이터를 메모리에서 계산하는 MVP다. 2026-12-05 임시 데이터/실제 HTTP에서 1/5/10 동시 사용자 기준은 통과했으며 대규모 데이터/JCloud 부하는 별도다. 온라인 공급자 대량 적재·검증 없는 사용자 임의 음악 등록·회원탈퇴/보존·초대 철회(P1)·AI·공개 HTTPS·CI 백엔드 실행은 미구현/미검증이다. JCloud/Nginx 배포와 외부 핵심·확장 기능은 [최종 증거](../docs/verification/2026-12-08/jcloud-final-submission.json)로 확인했다.

## 운영 env·검색 복구·검증 (2026-12-05)

2026-12-05 당시 백엔드 전체 회귀는 **191 PASS·FAIL0/ERROR0/SKIP0, bootJar PASS**였다. 현재 재검증은 **218 PASS·FAIL0/ERROR0/SKIP0, bootJar PASS**다. 슬라이딩 검색 예산의 Retry-After 계산, resolve503 헤더, 안전 metadata 로그/관리자 집계, prod 환경변수 검증과 14일/10MiB rolling을 보완했다. 기존34개 API·UUID·인증·관리자 수집·추천식을 유지한다. 아래의185/169개는 당시 실행 이력이다.

[격리 HTTP/브라우저·성능·7개 Notion 대조](../docs/operations-verification.md), [prod private env/systemd/Nginx 템플릿·로그 조회/종료](../deploy/README.md)를 확인한다. 운영 JAR에는 검증 fixture 클래스가 들어가지 않는다. 당시 미완료였던 Nginx/JCloud는 현재 배포·검증을 완료했다. 공개 TLS와 독립 timeout 표본100개 기준은 미완료다.

## 아티스트 사진 추가 — 2026-11-30

기존14테이블/UUID/선호 FK를 유지하고 V3만 추가한다. ArtistSummary 및 곡/매칭의 중첩 ArtistSummary는 nullable `imageUrl`을 반환한다. DB 검색만 수행하고 사진 수집은 기존 관리자 CLI의 별도 승인 manifest로 실행한다. 승인된 개발 사진6명·실제 승인 앨범 표지0곡이며 기본 host 목록과 외부 공급자는 OFF를 유지한다. [대조·검수·테스트](../docs/artist-photo-implementation-review.md), [사진 적재](catalog/README.md#아티스트-사진-별도-적재)를 확인한다.

2026-11-30 실제 전용 개발 DB(15432/tunit)에 검수된7명/50곡·사진6건을 명시 CLI로 적재했고 HTTP5173→Spring8080에서6사진 Network200·5/10 저장을 확인했다. 승인 표지0/50·GENRE/MOOD0으로 전체 E2E는 미완료다. [현재 실행 증거](../docs/live-http-media-verification.md).

## 실시간 사용자 검색/선택 (12월1일 정본)

[새 4개 API·설정·후보/장애 정책](catalog/live-search.md)을 추가했다. 기존 30개 작업과 V1~V3·14테이블은 유지한다. 새 search GET은 DB 우선 검색과 제한된 외부 후보 조회를 수행하며, resolve POST만 검증 후 공용 catalog에 저장한다. 신규 기능은 기본 OFF다.

웹은 짧은 timeout·무재시도, 캐시·후보 토큰·single-flight·호출 제한·회로 차단을 사용한다. 기존 CLI도 동일 호스트의 budget과 Retry-After를 공유한다. 기존 catalog GET과 개인 취향 규칙은 유지한다. 선택 가능한 후보가 부족할 때도 대체 검색한다. TheAudioDB 곡 자체는 보류하며, 명시된 MBID3종을 정확 Recording/전체 artist-credit/발매 그룹으로 교차 확인한 경우에만 별도 MusicBrainz 후보를 제공한다.

Recording 후속 검토 당시 백엔드 회귀 **169 PASS**, 실제 대체 경로의 곡 resolve/DB 저장·재선택 UUID 유지 **PASS**. 당시 MusicBrainz 직접 Recording 검색은 실제503이어서 **미완료**였다. 이후12/5 실제 공급자7요청200과 Recording 전체 흐름을 확인했다. 이번 재배포에서는 공급자를 재호출하지 않았다. 정상 응답을 fixture로 위장하지 않았다. [LIVE/FALL 및 실측](../docs/live-search-test-matrix.md), [opt-in 실공급자 검증 실행](catalog/live-search.md#실제-recording-검증-실행)을 확인한다.

## P0 곡 앨범 표지 검수 (2026-12-01)

기존 행의 artwork_url만 갱신하는 별도 관리자 manifest/CLI와 검수 파일을 공유하는 검색·resolve 경로를 추가했다. 당시 백엔드 회귀는 **185 PASS**였다. 실제 공급자 후보는6그룹/7개 URL이지만 개별 표시권 승인0/7·곡0/50으로, **실제 표지 표시는 미완료**다. 실제 개발 DB dry-run 업데이트0·데이터 지문 동일, 실제 Chrome1440/390px에서도 표지0을 확인했다. [검수·ART/FALL 판정](../docs/artwork-source-review.md), [안전한 실행 절차](catalog/README.md#곡-표지-전용-안전-백필)를 따른다.
