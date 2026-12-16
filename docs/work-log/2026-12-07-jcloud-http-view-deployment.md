# JCloud HTTP 화면 배포·SSH 내부 API 검증

- 날짜: 2026-12-07(KST)
- 요청: 실제 JCloud 배포·운영 DB/초기 데이터·빌드·Nginx/systemd·핵심 기능 검증·재배포 방법.
- 기준: 로컬/원격 dev365d756 일치. 기존 미커밋 Notion 작업 기록2개는 보존했다. Git 커밋/푸시/병합은 하지 않았다.
- 사용자 확정: 기존 장르8·무드8을 자체 초기 태그로 승인. 도메인/DNS/공인 인증서가 없어 **HTTP에는 화면만 공개, API 검증은 암호화된 SSH 경로**, prod/Secure=true/CSRF 유지.

## 실제 접속·구성

- 공개 화면: http://s.jedutools.io:23107/ → Nginx80. 공개 /api는403. 브라우저에서도 개인 API를 보내기 전에 차단해 합성 로그인 검사 시 API 요청0건.
- 내부 API: SSH 로컬18443→서버127.0.0.1:8443의 전용 HTTPS→Spring127.0.0.1:8080→PostgreSQL127.0.0.1:5432. 전용 인증서를 해당 클라이언트에서 검증했고 --insecure/브라우저 경고 무시는 사용하지 않았다.
- 공개 HTTPS33107은 인증서/DNS 권한 없어 미구성. HTTP 일반 가입/로그인은 의도적으로 미공개다. 공개 서비스 전체 완료로 표시하지 않는다.
- 시스템: Ubuntu24.04.5·4vCPU·RAM4GB·디스크19GB(확인 시15GB 여유). 실제 초기 점검에서는 Git만 있어 Java21.0.13.1/PG16.15/Nginx1.24/Node24.23.0/npm11.21.3/Gradle9.5.1을 설치·확인했다.
- 서비스 tunit/nginx/postgresql active·enabled. JVM heap768MiB, MemoryMax1536MiB. SSH 설정/개인키는 변경하지 않았다.
- root0600 /etc/tunit/tunit.env에 서버 생성 DB 비밀값, 전용 비특권 DB 계정. 비밀값/개인키를 Git/Notion/브라우저/로그에 넣지 않았다.
- 현재 릴리스 20261207-365d756-v4-http-view-r2. /srv/tunit/current 원자적 링크와 previous 보존. Nginx·systemd 기존 설정은 /etc/tunit/backups에 백업.

## 데이터·구현 변경

- 승인된 자체 GENRE8/MOOD8을 고정 UUID·ON CONFLICT DO NOTHING의 V4로 추가. 기존 태그 UUID/활성 상태/사용자 선호 보존. 기존 V1~V3와14개 도메인 테이블 유지.
- 운영 DB V1~V4·아티스트7/곡50/기존 승인 사진6/곡 표지0/태그16. 실제 장르 근거가 없어 artist_genres/track_genres0 유지.
- 관리자 CLI empty apply로 Flyway→검수 음악 dry-run/apply/repeat→기존 사진 dry-run/apply/repeat. 재적용 신규/갱신0 확인.
- frontend API 클라이언트에 공개 HTTP 전송 가드만 추가. CSS·색·폰트·라운드·디자인·이미지 자산은 변경하지 않았고 CSS hash index-BJzr1yFe.css 동일.
- install_release.py: 운영 DB 사전 백업, 불변 릴리스, 멱등 시드, 설정 백업, systemd/Nginx 검사 및 기동. redeploy.sh: 명시적 수동 실행, 코드 미커밋/원격 dev 불일치 차단, 자동 커밋/푸시/DB 복원 없음.

## 실제 검증 결과

| 항목 | 결과 |
| --- | --- |
| 임시 PostgreSQL 전체 백엔드 회귀·bootJar | 193 PASS·FAIL0/ERROR0/SKIP0, 새 태그 upgrade/repeat/fresh-ID2개 포함 |
| 프론트 npm test / build | 116 PASS/15파일·빌드 PASS |
| 서버 프론트/backend 빌드 | PASS. 실제 HTTP 모드·Java21·동일 Gradle9.5.1 |
| Nginx 설정/실행 | nginx -t PASS, API 경로/차단·private upstream·SPA·실제 로그 rotation/reopen 확인 |
| 외부 Chrome | 1440/390px 화면 캡처·JS오류0·가로넘침0·합성 로그인 API 전송0 |
| SSH 내부 실제 운영 API | 합성계정2개 가입/로그인·CSRF 누락403·5/10/태그 저장 COMPLETE·분석·추천1.0·초대비교·관심 중복409/수락·양측 연결목록/해제204·로그아웃401 PASS |
| 재시작·재배포 | 동일 설치기2회 실행, 사용자 선호10아티스트/20곡 유지·이전 릴리스 보존. 재시작 후 기존2계정 COMPLETE/5/10/태그 유지 |
| 백업/복원 | 별도 임시 복원 DB에서15테이블 UUID/데이터 동일. 재배포 직전 백업과 현재 운영 DB도15테이블 지문 동일. 임시 DB만 삭제 |
| 로그/비밀값 | 파일0640·디렉터리0750·env root0600. Nginx/Spring/전역 Nginx 로그5파일 canary0·DB비밀값의JS/로그 노출0 |
| 외부 직접 접근 | 공개53107의 Spring 직접 접근 실패·DB loopback 확인. private TLS8443도loopback |

실제 테스트 계정은 개인정보 없는 합성값이며 검증 후 비공개/비교동의 해제로 유지했다. 자격증명은 .preview Git 제외0600 파일로만 보관했다. 실제 로그인·취향 요청은 공개 HTTP로 전송하지 않았다. 임시 SSH 터널/Chrome은 검증 후 종료하고 실제 서버 서비스는 유지한다.

## 발견·해결·남은 항목

- export 소스에는 .git이 없어 기존 사본 검사에서 빌드 중단: 동일 dev 실제 clone으로 재시도, 검사 우회 없음.
- Gradle wrapper10초 다운로드 timeout: 동일 공식 버전을 체크섬 확인해 /opt에 설치 후 서버 빌드 성공.
- CLI가 systemd보다 먼저 만든 app 로그0644: 기존 파일0640 수정, CLI umask0027을 설치기에 반영. 재배포 후 권한 확인.
- 실제 공개 HTTPS/인증 브라우저 E2E·다른 스키마 간 앱 롤백은 미검증. 공인 인증서/DNS 제공 뒤 별도 전환 필요.
- 로그 정책은 비동기 회전/용량 목표이며 유휴 정리·선택적 timer/정기 DB 백업을 자동 활성화하지 않았다. 실제 주기 백업 운용은 별도다.
- 소량 외부 API 연결 성공은 기존12/5 증거이며 이번에는 공급자 호출/부하를 다시 실행하지 않았다. 운영 live/AI 기본 OFF 유지.
- 새 redeploy.sh의 dev-clone부터 전체 실행은 이번 코드의 dev 통합 후 사용할 명령이다. 하위 설치기의 실제 두 번 재배포와 구분한다.

## 파일·재현 자료

- [JCloud 운영·재배포·HTTPS 전환](../../deploy/jcloud/README.md)
- [실제 검증 JSON](../verification/2026-12-07/jcloud-deployment.json)
- backend/src/main/resources/db/migration/V4__approved_initial_taste_tags.sql
- backend/src/test/java/com/tunit/foundation/InitialTasteTagsMigrationTest.java 및 기존 버전 기대값2곳
- frontend/src/api/client.ts·client-errors.test.ts, scripts/verification/operations.py의 최신 migration 기대값
- deploy/jcloud의 service/Nginx/installer/redeploy, 루트/배포 README·검증 기록·작업 기록
- 원본 캡처/보고: .preview/jcloud-2026-12-07/ (Git 제외). 기존 로컬 개발 DB/디자인/비밀 설정·이전 Notion 기록 보존.

## 한국어 커밋 메시지

```text
JCloud 화면 배포와 비공개 API 검증 및 초기 태그 구성
```
