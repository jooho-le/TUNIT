<p align="center">
  <img src="docs/assets/readme/cover.svg" alt="TUNIT — 같은 취향에서, 새로운 연결로." width="100%" />
</p>

<h3 align="center">좋아하는 음악을 고르면, 닮은 취향의 사람과 이어집니다.</h3>

<p align="center">
  나를 닮은 음악을 모으고, 공통된 취향을 발견하고, 함께 들을 이야기를 나눕니다.<br />
  <strong>음악 취향 기반 소셜 웹서비스 · TUNIT</strong>
</p>

<p align="center">
  <img src="https://img.shields.io/badge/React-19-171717?style=flat-square&amp;logo=react&amp;logoColor=FFF21A" alt="React 19" />
  <img src="https://img.shields.io/badge/TypeScript-5.7-171717?style=flat-square&amp;logo=typescript&amp;logoColor=A66BFF" alt="TypeScript 5.7" />
  <img src="https://img.shields.io/badge/Vite-6-171717?style=flat-square&amp;logo=vite&amp;logoColor=FFF21A" alt="Vite 6" />
  <img src="https://img.shields.io/badge/Java-21-171717?style=flat-square" alt="Java 21" />
  <img src="https://img.shields.io/badge/Spring_Boot-4.1.2-171717?style=flat-square&amp;logo=springboot&amp;logoColor=A66BFF" alt="Spring Boot 4.1.2" />
  <img src="https://img.shields.io/badge/PostgreSQL-16-171717?style=flat-square&amp;logo=postgresql&amp;logoColor=FFF21A" alt="PostgreSQL 16" />
</p>

<p align="center">
  <a href="#서비스-소개">소개</a> ·
  <a href="#화면-미리보기">화면</a> ·
  <a href="#취향에서-연결까지">사용 흐름</a> ·
  <a href="#시스템-구조">아키텍처</a> ·
  <a href="#로컬에서-실행하기">실행하기</a> ·
  <a href="#문서-모아보기">문서</a>
</p>

<p align="center">
  <a href="http://s.jedutools.io:23107/"><strong>채점용 서비스 ↗</strong></a>
  &nbsp;&nbsp;·&nbsp;&nbsp;
  <a href="docs/report.pdf">최종 보고서 PDF ↗</a>
  <br /><sub>최신 핵심·확장 기능이 배포된 과제용 HTTP 환경입니다. 가상 계정만 사용합니다.</sub>
</p>

---

## 서비스 소개

<strong>TUNIT은 음악 취향을 나만의 프로필로 만들고, 그 취향을 사람 사이의 연결로 이어주는 1인 프로젝트입니다.</strong>

좋아하는 아티스트와 곡을 직접 고릅니다. 공통 음악과 장르를 바탕으로 상대를 발견하고, 관심을 주고받은 뒤 대화와 공동 플레이리스트로 함께 듣는 경험을 만듭니다.

<table width="100%">
  <tr>
    <td width="33%" valign="top"><img src="docs/assets/readme/feature-taste.svg" alt="취향을 고르다 — 레코드와 취향 카드 그래픽" width="100%" /></td>
    <td width="33%" valign="top"><img src="docs/assets/readme/feature-discover.svg" alt="닮은 사람을 찾다 — 두 취향이 겹치는 그래픽" width="100%" /></td>
    <td width="33%" valign="top"><img src="docs/assets/readme/feature-connect.svg" alt="음악으로 이어지다 — 파형과 대화 그래픽" width="100%" /></td>
  </tr>
  <tr>
    <td valign="top"><strong>나를 닮은 취향</strong><br />아티스트 5명·곡 10곡과 장르·무드를 모아 내 취향을 정리합니다.</td>
    <td valign="top"><strong>발견의 근거가 보이는 추천</strong><br />공통곡·아티스트·장르를 보고 닮은 점과 새로운 음악을 살펴봅니다.</td>
    <td valign="top"><strong>함께 듣는 관계</strong><br />관심을 수락한 두 사람은 대화하고, 같은 목록에 곡을 담습니다.</td>
  </tr>
</table>

공개 범위는 사용자가 정합니다. 팔로우는 공개 취향을 구독하는 기능이고, 관심 요청을 수락한 연결과는 별개입니다. 음악 피드에서는 글·곡·좋아요·댓글로 취향을 나눌 수 있습니다.

## 화면 미리보기

<strong>현재 서비스의 실제 화면입니다.</strong> 최신 코드를 배포한 공개 JCloud에서 실제 Spring·PostgreSQL·외부 Chrome으로 확인했습니다.

<table width="100%">
  <tr>
    <td width="50%" valign="top"><strong>01 · My Taste</strong><br /><sub>내 취향과 선택한 음악 · 최신 공개 버전</sub><br /><br /><a href="docs/report-assets/deployed-my-taste.png"><img src="docs/report-assets/deployed-my-taste.png" alt="최신 공개 JCloud의 내 취향 화면. 아티스트 5명, 곡 10곡과 장르를 표시합니다." width="100%" /></a></td>
    <td width="50%" valign="top"><strong>02 · Music Feed</strong><br /><sub>공개·팔로잉 피드와 반응 · 최신 공개 검증</sub><br /><br /><a href="docs/report-assets/deployed-feed.png"><img src="docs/report-assets/deployed-feed.png" alt="실제 HTTP 모드의 음악 피드. 글과 좋아요·댓글·수정·삭제 버튼을 표시합니다." width="100%" /></a></td>
  </tr>
  <tr>
    <td valign="top"><strong>03 · Music Conversation</strong><br /><sub>연결된 두 사람의 대화 · 최신 공개 검증</sub><br /><br /><a href="docs/report-assets/deployed-chat.png"><img src="docs/report-assets/deployed-chat.png" alt="실제 두 검증 계정의 메시지가 표시된 음악 대화 화면." width="100%" /></a></td>
    <td valign="top"><strong>04 · Shared Playlist</strong><br /><sub>둘이 채워가는 공동 목록 · 최신 공개 검증</sub><br /><br /><a href="docs/report-assets/deployed-playlist.png"><img src="docs/report-assets/deployed-playlist.png" alt="제목 변경과 곡 추가·제거를 제공하는 실제 공동 플레이리스트 화면." width="100%" /></a></td>
  </tr>
</table>

<sub>이미지를 누르면 원본 크기로 볼 수 있습니다. 화면의 계정은 합성 검증 데이터입니다. [모바일 피드](docs/report-assets/deployed-feed-mobile.png) · [화면 경로 전체](docs/screens.md) · [실제 브라우저 검증](docs/verification/2026-12-08/jcloud-final-submission.json)</sub>

## 취향에서 연결까지

<p align="center">
  <img src="docs/assets/readme/journey.svg" alt="취향 선택 → 사람과 음악 발견 → 관심 요청·수락 → 대화·공동 플레이리스트" width="100%" />
</p>

1. <strong>내 음악을 고릅니다.</strong> 가입·로그인 후 아티스트 5명, 곡 10곡, 장르와 무드 각각 1~3개를 선택합니다.
2. <strong>닮은 취향을 발견합니다.</strong> 공통곡·아티스트·장르와 새로운 음악을 확인하고 상대의 공개 프로필을 둘러봅니다.
3. <strong>관심을 주고받습니다.</strong> 상대가 요청을 수락하면 연결됩니다. 초대 링크로 친구와 취향을 비교할 수도 있습니다.
4. <strong>함께 듣는 경험을 만듭니다.</strong> 연결된 상대와 대화하고 공동 목록을 채웁니다. 공개 프로필을 팔로우하거나 음악 피드에 글을 남길 수도 있습니다.

### 구현된 기능

| 영역 | 구현 내용 |
| --- | --- |
| 계정·취향 | 회원가입·로그인·닉네임 변경·취향 저장/수정/초기화·공개/비교 동의 설정 |
| 음악·발견 | 등록 카탈로그 검색·취향 분석·Music Twin 추천·새로운 음악·YouTube Music 검색 링크 |
| 친구·관심 | 24시간 초대 링크·양측 동의 비교·관심 요청/수락/거절/취소·연결 해제 |
| 팔로우 | 공개 프로필 팔로우/해제·내 팔로우 목록·팔로잉 피드 |
| 음악 대화 | 현재 연결된 두 사람의 메시지·최신 조회·중복 저장을 막는 전송 키 |
| 공동 목록 | 연결당 목록 1개·제목 변경·최대 100곡 추가/제거 |
| 음악 피드 | 글·곡 첨부·작성자 수정/삭제·좋아요·댓글 CRUD |
| 서버 기반 | 세션 인증·BCrypt·CSRF·소유권 검사·공통 오류·DB 제약·트랜잭션 |

연결 해제 뒤에는 양쪽 모두 대화와 공동 목록에 접근할 수 없습니다. 저장 이력은 보존하고, 새 연결은 새 대화와 목록을 사용합니다.

## 시스템 구조

<p align="center">
  <a href="docs/assets/readme/architecture.svg"><img src="docs/assets/readme/architecture.svg" alt="TUNIT 현재 코드 아키텍처. React → Vite 또는 Nginx → Spring Security → Spring Boot/JPA → PostgreSQL. 기본 OFF 외부 검색과 관리자 적재·Flyway를 분리합니다." width="100%" /></a>
</p>

<strong>화면은 같은 출처의 `/api/v1`을 호출하고, 서버가 세션·권한·공개 범위와 업무 상태를 검사한 뒤 DB에 반영합니다.</strong> 개발에서는 Vite 프록시, 배포에서는 Nginx를 거칩니다. 위 그림의 V5·55개 API를 공개 채점 환경에 배포했습니다.

| 설계 포인트 | 구현 방식 |
| --- | --- |
| 인증과 접근 | BCrypt·서버 세션·HttpOnly/Lax 쿠키·CSRF. 작성자·수신자·연결 당사자를 서버가 판정 |
| 데이터 일관성 | 사용자 쌍 잠금·하나의 트랜잭션·FK/UNIQUE/CHECK. 관심 수락과 연결 생성을 함께 처리 |
| 안전한 재시도 | 같은 메시지 전송 키는 동일 결과를 반환. 응답 유실이 곧 저장 실패라는 가정으로 중복 생성하지 않음 |
| 계약과 버전 | OpenAPI 정본·생성 TypeScript 타입·Flyway V1~V5. 기존 UUID와 사용자 선호 유지 |
| 외부 음악 | 명시적 검색/선택 확정 API·캐시/요청 제한/timeout. 관리자 검수 적재는 별도 경로 |

취향 유사도는 <strong>아티스트 Jaccard 30% + 곡 Jaccard 30% + 장르 cosine 40%</strong>의 초기 규칙을 사용합니다. 없는 특징은 가중치를 재정규화합니다. AI 추론이나 관계 성공 확률로 표현하지 않습니다.

[아키텍처 상세](docs/architecture.md) · [ERD](docs/erd.md) · [상태 전이](docs/state-transitions.md) · [API 계약](docs/api-spec.md)

## 기술 스택

| 영역 | 기술 |
| --- | --- |
| Frontend | React 19 · TypeScript 5.7 · Vite 6 · React Router 7 |
| Backend | Java 21 · Spring Boot 4.1.2 · Spring Security · Spring Data JPA |
| Database | PostgreSQL 16 · Flyway · UUID/FK/UNIQUE/CHECK |
| 인증 | BCrypt · 서버 세션 · CSRF · 소유권/공개 범위 검사 |
| 검증 | JUnit · 실제 PostgreSQL 통합 검사 · Vitest · Testing Library · Playwright/Chrome |
| 배포 | Ubuntu 24.04 · JCloud · Nginx · systemd · prod/assessment 환경 분리 |

## 구현과 검증 현황

| 최신 코드 | 자동 검사 | 실제 브라우저 |
| :---: | :---: | :---: |
| <strong>55개 API · 22개 테이블</strong> | <strong>백엔드 218 · 프론트 128 PASS</strong> | <strong>외부13개 그룹 PASS</strong> |
| Flyway V1~V5 · HTTP 확장 기능 | 2026-12-08 검증 기록 | 공개 JCloud + Spring + PostgreSQL + Chrome |

가입·기존 취향 저장·관심 수락부터 팔로우, 양측 대화, 공동 목록, 글/댓글/좋아요까지 확인했습니다. 작성자 권한·비공개 전환·CSRF·연결 해제 후 차단과 새로고침 유지도 포함합니다. [검증 기록](docs/test-results.md)과 [준비·행동·기대·실제 추적표](docs/report-verification.md)에 환경과 결과를 구분했습니다.

> [!NOTE]
> <strong>2026-12-08 최종 배포:</strong> 코드 `06ce60d`의 V5·22테이블·55개 API를 공개했습니다. 외부 브라우저13그룹 PASS와 기존 채점/운영 데이터 보존을 확인했습니다. Docker 실행 검증은 아래 로컬 안내와 2026-12-16 기록에서 별도로 확인합니다. 영상·최종 문서 게시·LMS 제출은 아직 사용자 확인이 필요합니다.

### 데이터·외부 API·현재 제한

- 검수 카탈로그 <strong>아티스트 7명·곡 50곡</strong>, 승인된 아티스트 사진 <strong>6명</strong>, 자체 초기 장르 8개·무드 8개입니다. The Beatles는 기본 아트를 사용합니다.
- 실제 승인 앨범 표지는 <strong>0/50곡</strong>입니다. 이미지 표시권이 없는 항목은 기본 아트를 유지하며 아티스트 사진으로 곡 표지를 대신하지 않습니다.
- 외부 실시간 검색은 기본 OFF입니다. [공급자 설정·조건](backend/catalog/live-search.md)을 충족한 경우에만 사용합니다. 실제 공급자 검증과 fixture 검증은 [별도 기록](docs/test-results.md)으로 구분합니다.
- 대화는 명시적 최신 조회 방식입니다. 상시 polling·WebSocket·읽음/푸시·그룹 채팅을 제공하지 않습니다.
- 회원탈퇴/보존 기간·초대 철회는 정책 확정 전이며, 공개 HTTPS도 아직 구성하지 않았습니다.

## 로컬에서 실행하기

### Docker로 전체 기능 실행하기 · 채점용 권장

Docker Engine/Desktop와 Compose V2 이상을 먼저 실행합니다. 호스트 Java·Node.js·PostgreSQL은 필요하지 않습니다.

#### 준비된 Docker 이미지 파일로 실행하기

- 파일명: `tunit-docker-linux-amd64.tar` — 약 **338MiB**, Linux AMD64용입니다. Apple Silicon에서는 에뮬레이션으로 실행합니다.
- 현재 생성된 파일 위치(저장소 루트 기준): `.preview/docker-assessment-2026-12-16/submission/tunit-docker-linux-amd64.tar`
- `.preview`는 숨김 폴더이며 Git에서 제외됩니다. 이미지 파일 제출 시 이 tar 파일을 별도로 전달합니다.

패키지에는 프론트/Nginx·Spring·PostgreSQL·초기화 도구 이미지와 실행 스크립트가 들어 있습니다. 전달받은 컴퓨터에서는 **tar 파일이 있는 폴더**에서 실행합니다.

```sh
tar -xf tunit-docker-linux-amd64.tar
cd tunit-docker-linux-amd64
sh start.sh
```

**http://localhost:18080**에 접속합니다. `start.sh`가 체크섬 확인 → 이미지 불러오기 → 전용 DB/Flyway/음악/시연 계정 초기화 → 서버 실행을 수행합니다. 시작할 때 소스 빌드나 이미지 다운로드가 필요하지 않습니다.

18080 포트를 이미 쓰고 있다면 `TUNIT_HTTP_PORT=18081 sh start.sh`로 실행하고 **http://localhost:18081**에 접속합니다. 별도의 TUNIT Docker 프로젝트도 실행 중이라면 `COMPOSE_PROJECT_NAME=tunit-grading TUNIT_HTTP_PORT=18081 sh start.sh`로 DB와 비밀값 볼륨까지 분리합니다. 이후 명령에도 같은 프로젝트 이름을 지정합니다.

시연 계정 확인과 종료는 **압축 해제한 폴더**에서 실행합니다.

```sh
# 처음 생성된 테스트 계정 확인 — 출력에 테스트 비밀번호가 포함됩니다.
TUNIT_IMAGE_TAG=linux-amd64 docker compose -f compose.yaml -f compose.amd64.yaml run --rm --no-deps demo cat /run/secrets/demo/accounts.json
# DB·취향·비밀번호를 보존하며 종료
TUNIT_IMAGE_TAG=linux-amd64 docker compose -f compose.yaml -f compose.amd64.yaml stop
# 다시 실행
sh start.sh
```

두 계정은 일반 창/시크릿 창처럼 쿠키가 분리된 창에서 로그인합니다. 계정 비밀번호와 DB 데이터는 받은 컴퓨터에서 생성되며 제출 파일에 들어 있지 않습니다. [이미지 패키지 상세 안내](deploy/docker/BUNDLE-README.md).

#### 저장소 소스에서 직접 빌드하기

**Docker 파일이 포함된 제출 소스**의 루트에서 실행합니다.

```sh
docker compose up --build -d --wait --wait-timeout 300
```

**http://localhost:18080**에서 가입·취향 분석·사람 찾기·관심 요청·대화·공동 목록·피드를 사용할 수 있습니다. 전용 PostgreSQL에 Flyway V1~V5와 검수 음악7명/50곡·태그8/8을 자동 적용하고 가상 시연 계정2개를 준비합니다. 첫 실행 비밀번호는 난수로 생성하며 기존 DB/UUID/취향을 보존합니다.

```sh
# 이 Docker 환경의 시연 계정 확인 — 출력에 테스트 비밀번호가 포함됩니다.
docker compose run --rm --no-deps demo cat /run/secrets/demo/accounts.json
# 실제 Spring·PostgreSQL HTTP 통합 검사
docker compose --profile verify run --rm --no-deps verify
# 종료 / 데이터 유지 재실행
docker compose stop
docker compose up -d --wait --wait-timeout 300
```

두 계정은 일반 창/시크릿 창처럼 세션을 분리해 로그인합니다. 직접 가입한 계정은 **취향 완료·공개**여야 서로 추천됩니다. 웹만 localhost에 열리며 기존 JCloud·개발 DB·운영 보안 설정을 변경하지 않습니다.

이미지 파일 제출이 필요하면 `sh deploy/docker/export-assessment.sh .preview/docker-submission`으로 Linux AMD64용 실행 패키지를 생성할 수 있습니다. [Docker 실행·이미지 제출 안내](deploy/docker/README.md) · [실제 검증 근거](docs/verification/2026-12-16/docker-summary.json).

### 화면만 빠르게 보기

Node.js 20.19 이상과 npm을 준비합니다. 저장소 루트에서 실행합니다.

```sh
git clone --branch dev https://github.com/jooho-le/TUNIT.git
cd TUNIT
npm ci
VITE_API_MODE=mock npm run dev
```

<strong>http://127.0.0.1:5173</strong>에서 디자인을 볼 수 있습니다. 기본 mock의 계정과 데이터는 브라우저 안에만 저장되며 실제 DB와 공유하지 않습니다. <strong>팔로우·채팅·공동 목록·피드는 아래 HTTP 서버 모드에서 사용합니다.</strong>

### Spring·PostgreSQL과 함께 전체 기능 실행하기

#### 준비 도구와 소스

개발 통합은 `dev`, `main`은 빈 기준선입니다. 저장소 첫 화면이 비어 있다면 <strong>dev를 선택</strong>합니다. 브랜치/최종 SHA 변경·푸시는 사용자가 별도로 결정합니다.

위 빠른 시작에서 이미 소스를 받았다면 다시 clone하지 않습니다. 아래 명령은 같은 저장소 루트를 기준으로 실행합니다.

Node.js 20.19 이상, npm, Java 21, PostgreSQL 16의 `psql`/`pg_config`/`initdb`/`pg_ctl`, Bash·Python3·OpenSSL이 필요합니다. macOS Homebrew JDK는 필요할 때 `JAVA_HOME=$(/usr/libexec/java_home -v 21)`을 지정합니다. 실제 프로젝트 위치에서 아래 상대 경로를 사용합니다.

#### 전용 DB 준비와 서버 실행

<strong>새 전용 개발 DB</strong>를 준비합니다. 다음 두 명령은 로컬 PostgreSQL 관리자 권한으로 실행하며 이미 존재하는 DB/사용자를 삭제하지 않습니다. 기존 DB를 쓸 때는 이 생성 단계를 건너뜁니다.

```sh
createuser --login --pwprompt tunit_dev
createdb --owner=tunit_dev tunit
```

환경 예시는 [backend/.env.example](backend/.env.example), [frontend/.env.example](frontend/.env.example)이며 자동 로드되지 않습니다. 비밀번호는 프로세스 환경에 안전하게 주입합니다. DB 호스트/포트는 자신의 전용 DB에 맞춥니다. 아래 터미널 코드는 Bash 기준입니다.

```bash
# 저장소 루트, 터미널 1
export DB_URL='jdbc:postgresql://127.0.0.1:5432/tunit'
export DB_USERNAME='tunit_dev'
read -r -s -p '개발 DB 비밀번호: ' DB_PASSWORD
printf '\n'
export DB_PASSWORD
export CATALOG_ARTWORK_HOSTS=upload.wikimedia.org
export SPRING_PROFILES_ACTIVE=local
export APP_PUBLIC_URL=http://127.0.0.1:5173
cd backend
./gradlew --no-daemon clean bootJar
TUNIT_APP_JAR=build/libs/tunit-backend-0.1.0-SNAPSHOT.jar
# 빈 manifest로 Flyway만 적용 → 검수 음악 → 아티스트 사진 순서
java -jar "$TUNIT_APP_JAR" --catalog-import --manifest catalog/import-manifest.example.json --apply
java -jar "$TUNIT_APP_JAR" --catalog-import --manual-manifest catalog/manual-seed-reviewed.json --dry-run
java -jar "$TUNIT_APP_JAR" --catalog-import --manual-manifest catalog/manual-seed-reviewed.json --apply
java -jar "$TUNIT_APP_JAR" --catalog-import --manual-manifest catalog/artist-photos-reviewed.json --dry-run
java -jar "$TUNIT_APP_JAR" --catalog-import --manual-manifest catalog/artist-photos-reviewed.json --apply
SERVER_PORT=8080 java -jar "$TUNIT_APP_JAR"
```

```sh
# 저장소 루트, 터미널 2
VITE_API_MODE=http VITE_API_BASE_URL=/api/v1 npm run dev --workspace tunit -- --port 5173 --strictPort
```

http://127.0.0.1:5173 접속. Vite가 `/api`를 loopback8080으로 전달합니다. 같은5173에서 mock이 실행 중이면 그 터미널에서 종료한 뒤 모드를 바꿉니다. 모드 변경은 새로고침만으로 적용되지 않습니다. 서버는 각 실행 터미널에서 Ctrl+C로 종료하며 기존 PostgreSQL 서비스는 임의로 끄지 않습니다.

음악7명/50곡과 사진6명은 별도 관리자 manifest 적재입니다. 재적재는 기존 외부 ID/UUID를 재사용합니다. <strong>사진 import와 Spring 실행 양쪽의 `CATALOG_ARTWORK_HOSTS`가 필요</strong>하며 The Beatles는 기본 아트입니다. Flyway V4는 승인된 장르8/무드8을 중복 없이 준비합니다. 실제 음악의 장르 관계는 근거 없이 생성하지 않습니다. V5는 기존14개 테이블/UUID/선호를 바꾸지 않고 확장 테이블8개만 추가합니다.

표지50곡은 이미지 이용권 미확보로 여전히 기본 아트입니다. 실제 아티스트 사진을 곡 표지로 재사용하지 않습니다. 외부 실시간 검색은 기본 OFF이며 [공급자 설정·조건](backend/catalog/live-search.md)을 충족할 때만 켭니다. API 키를 코드에 넣지 않습니다.

### 화면이나 이미지가 예상과 다를 때

- <strong>예시 아티스트가 보임:</strong> 실행 모드가 mock인지 확인합니다. `VITE_API_MODE=http`로 프론트 프로세스를 다시 실행해야 하며 새로고침만으로 모드가 바뀌지 않습니다.
- <strong>아티스트 사진이 없음:</strong> 검수 음악 → 사진 manifest 순서로 적용했는지, import와 Spring 실행 양쪽에 `CATALOG_ARTWORK_HOSTS=upload.wikimedia.org`가 있는지 확인합니다.
- <strong>곡 표지가 기본 아트임:</strong> 현재는 승인 표지 0/50곡입니다. 사진 렌더링 기능과 이미지 권리/데이터 확보 상태를 구분합니다.
- <strong>취향 완료가 안 됨:</strong> 아티스트 5명·곡 10곡·장르와 무드 각 1~3개가 필요합니다. V4 초기 태그 적용 여부를 확인합니다.
- <strong>연결 기능에 접근할 수 없음:</strong> 상대가 관심을 수락한 현재 연결인지 확인합니다. 연결을 해제했다면 과거 대화/목록에도 접근할 수 없습니다.

### 테스트와 빌드

```sh
bash backend/scripts/test-postgres.sh
npm test
npm run build
node contracts/generate-types.mjs --check
```

DB 검사는 <strong>자체 임시 PostgreSQL</strong>만 생성·초기화·종료합니다. 개발/운영 DB를 테스트 환경변수에 지정하지 않습니다. JUnit HTML은 `backend/build/reports/tests/test/index.html`, DB 요약은 `backend/build/reports/postgres-verification.txt`에 생성됩니다.

실제 브라우저 통합 검사와 보고서 재생성은 [개발 가이드](docs/development.md) · [보고서 관리](docs/report-verification.md)를 따릅니다. mock/DOM 통과를 실제 공급자·배포 성공으로 표시하지 않습니다.

## 공개 채점 환경

<strong>[http://s.jedutools.io:23107/](http://s.jedutools.io:23107/)</strong>

별도 `assessment-http` 프로필·DB로 운영합니다. 현재 공개 코드 기준은 `4a99f77a3967da8e97af52af3199243d9304742c`이며 핵심 기능과 팔로우·대화·공동 목록·피드를 함께 사용할 수 있습니다.

### 채점 계정·사용 순서·운영 범위

- 계정: `grader-a@example.test`, `grader-b@example.test`. 비밀번호는 GitHub/보고서에 싣지 않고 별도 채점 전달 경로를 사용합니다. 서버 보호 파일은 `/etc/tunit/assessment-accounts.json`입니다.
- 가입은 `@example.test` 가상 이메일만 허용합니다. 실제 개인정보·재사용 비밀번호를 입력하지 않습니다.
- 가입/로그인 → 아티스트 5명·곡 10곡·장르/무드 → 취향 완료·공개 → 추천/상대 프로필 → 관심 요청 → 다른 계정의 수락 → 내 연결 순서로 확인합니다. 두 계정은 별도 브라우저 컨텍스트를 사용합니다.
- 현재 이용 기한: <strong>2027-01-15 23:59:59 KST</strong>. 2026-12-18 프론트·서버를 함께 갱신하고 기존 계정 로그인·취향·상호 추천·보호8그룹을 확인했습니다. [연장 검증](docs/verification/2026-12-18/assessment-extension.json).
- HTTP는 암호화되지 않습니다. 이 환경에서만 Secure=false이며 BCrypt·세션·접근 권한·CSRF는 유지합니다. prod DB와 HTTPS/Secure 정책은 분리·보존합니다.

[실행·재배포·복구](deploy/jcloud/assessment/README.md) · [기존 운영/HTTPS 전환](deploy/jcloud/README.md)

## 저장소 구성

```text
frontend/       React 화면 · 상태 · HTTP/mock 어댑터
backend/        Spring API · 인증 · 업무 로직 · Flyway · 검수 카탈로그
contracts/      OpenAPI 정본 · TypeScript 타입 생성
scripts/        검사 · 브라우저 검증 · 보고서/README 자산 생성
deploy/         Docker Compose · Nginx · systemd · JCloud · 재배포 안내
docs/           설계 · 검증 근거 · 보고서 · AI 활용 · 작업 기록
```

개발 흐름은 <strong>작업 브랜치 → dev → main</strong>입니다. 현재 소스는 `dev`에 통합하며 `main`은 빈 기준선입니다. [브랜치 운영](docs/git-workflow.md)을 따릅니다.

## 문서 모아보기

| 찾는 내용 | 문서 |
| --- | --- |
| 영상·제출·코드/DB 설명 | [제출 준비](docs/submission/README.md) · [촬영 대본](docs/submission/video-script.md) · [읽기 전용 DB 조회](docs/submission/demo-db.sql) |
| 프로젝트 전체 보고서 | [최종 PDF](docs/report.pdf) · [편집 가능한 HTML](docs/report.html) |
| 설계와 검증을 함께 확인 | [요구사항·검증 관리](docs/report-verification.md) · [검증 기록](docs/test-results.md) |
| 서버·데이터·상태 | [아키텍처](docs/architecture.md) · [ERD](docs/erd.md) · [상태 전이](docs/state-transitions.md) · [API 계약](docs/api-spec.md) |
| 개발·실행·배포 | [Docker 실행·이미지 제출](deploy/docker/README.md) · [개발 가이드](docs/development.md) · [백엔드 안내](backend/README.md) · [채점 환경 재배포](deploy/jcloud/assessment/README.md) |
| 화면·디자인·이미지 | [화면 지도](docs/screens.md) · [Figma 반영](docs/design/figma-implementation-review.md) · [카탈로그 적재](backend/catalog/README.md) |
| AI·외부 자료·변경 이력 | [AI 활용](docs/ai-usage.md) · [작업 기록](docs/work-log/README.md) · [문서 전체](docs/README.md) |

단독 프로젝트로 진행했으며 AI·외부 자료 활용과 검증 근거를 공개합니다. [촬영·제출 준비](docs/submission/README.md) · [3분 촬영 대본](docs/submission/video-script.md)을 참고해 영상과 LMS 제출을 마무리합니다. 채점 기간 확인과 최종 문서 커밋·푸시는 후속 단계입니다.

---

<p align="center">
  <strong>TUNIT.</strong><br />
  <sub>SAME TASTE. NEW CONNECTION.<br />좋아하는 음악에서, 함께 듣는 사이로.</sub>
</p>
