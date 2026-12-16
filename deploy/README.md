# 실행·배포·로그 안내

[문서 안내](../docs/README.md) · [실제 검증 결과](../docs/operations-verification.md) · [백엔드 안내](../backend/README.md)

2026-12-07 최신 공개 구성은 [과제 채점용 HTTP 실행·재배포](jcloud/assessment/README.md)를 따른다. 별도 assessment-http/채점 DB에서 가입·로그인·취향·추천을 공개하며 기존 prod는 보존한다. [최초 화면 전용 배포 기록](jcloud/README.md)과 아래 준비 예시는 작성 당시 범위를 보존한다.

아래는 Notion의 2026-12-05 정본에 맞춰 작성한 Linux 단일 VM 준비 자료와 당시 검증 범위다. 실제 적용 구성·결과는 위 JCloud 안내가 기준이다. 예시 설정을 현재 운영 서버에 그대로 덮어쓰지 않는다.

## 로컬 실행과 격리 검증

일반 개발 실행은 [프로젝트 README의 서버 실행 명령](../README.md)을 따른다. `.env.example`은 자동 로드되지 않는다. DB 비밀값은 private 환경에서 주입하고 로컬 HTTP에서는 `SPRING_PROFILES_ACTIVE=local`, `SESSION_COOKIE_SECURE=false`를 사용한다. 운영에서는 prod/true가 필수다.

DB→Spring→Vite 순서로 실행하고 브라우저 host와 `APP_PUBLIC_URL`을 맞춘다. 실제 프론트 연결은 `VITE_API_MODE=http`, `VITE_API_BASE_URL=/api/v1`이다. mock은 별도 데모다. 기존 DB를 사용할 때는 먼저 위치와 데이터를 확인한다.

별도 Spring 포트로 검사할 때는 **Vite 서버 전용** `TUNIT_API_PROXY_TARGET=http://127.0.0.1:18080`을 지정할 수 있다. 기본값은 `http://127.0.0.1:8080`이며 loopback HTTP origin만 받는다. 이 변수에 `VITE_`를 붙이거나 브라우저에서 target을 전달하지 않는다.

아래 검증기는 기존 `DB_URL`을 사용하지 않고 임시 PostgreSQL·계정·무작위 포트를 만들며 종료 시 자신의 프로세스/클러스터를 정리한다. 실제 Spring·DB·HTTP이며 외부 음악 transport는 테스트 클래스패스 fixture다. 운영 JAR에는 fixture가 포함되지 않는다. 임시 데이터와 태그는 기존 개발 DB에 넣지 않는다.

```sh
# 저장소 루트. JDK 21, PostgreSQL(initdb/pg_ctl/psql/pg_config), Node, Python 3 필요.
# 기본 JDK 경로와 다르면 TUNIT_JAVA_HOME을 JDK 21 경로로 지정한다.
# PostgreSQL 경로가 다르면 TUNIT_PG_BIN을 지정한다.
python3 scripts/verification/operations.py

# 1/5/10 동시 사용자: 단계마다 10초 워밍업 + 60초 측정
python3 scripts/verification/operations.py --performance

# 실공급자 호출 없이 캐시/제한/3초 timeout을 구분 측정
python3 scripts/verification/operations.py --live-metrics

# Playwright 모듈과 Chrome 설치 필요. 경로가 다르면 아래 환경변수로 지정한다.
# PLAYWRIGHT_MODULE=/absolute/path/to/playwright CHROME_PATH=/absolute/path/to/chrome
python3 scripts/verification/operations.py --browser

# bootJar를 만든 후 prod 프로필·쿠키 속성·로그 권한/비노출 검사
python3 scripts/verification/prod_smoke.py
python3 scripts/verification/deploy_test.py
```

`backend/scripts/test-postgres.sh`는 전체 백엔드 회귀와 bootJar를 만들지만 build를 정리하므로 **위 클래스패스 기반 검사와 동시에 실행하지 않는다.** 자동화 출력은 `.preview/codex-seven-2026-12-05/`에 남으며 Git에서 제외된다. 일반 터미널 실행은 해당 터미널의 Ctrl+C로 Vite→Spring 순서로 종료한다. PostgreSQL은 **본인이 만든 테스트 클러스터 경로**에만 `pg_ctl -D "$TUNIT_TEST_PGDATA" -m fast -w stop`을 사용한다. 기존 DB 프로세스를 일괄 종료하지 않는다.

연결 실패는 순서대로 DB 연결/인증, Spring 안전 로그의 lifecycle 상태, `/api/v1/auth/csrf`, Vite proxy target, 브라우저 쿠키의 host/Secure, CSRF 헤더를 확인한다. 환경변수 전체 출력이나 쿠키/토큰을 붙인 로그 공유는 피한다.

## 운영 구성과 환경변수

기본 구성은 Nginx HTTPS 종료→loopback Spring 8080→로컬/사설 PostgreSQL이다. 외부 서비스 포트는 80/443, SSH는 관리 범위로 제한하며 Spring/DB는 공개하지 않는다. 실제 인프라 지원 여부는 운영자가 확인해야 한다.

| 자료 | 역할 |
| --- | --- |
| [서버 env 템플릿](env/tunit.env.example) | 실제 secret 없는 변수 목록, 외부 검색·AI 기본 OFF |
| [env 사전 검사](validate_env.py) | 파일 소유자/0600·필수 prod/HTTPS/쿠키 변수 검사, 값 출력·shell source 없음 |
| [systemd 서비스](systemd/tunit.service.example) | 전용 tunit 계정, private env, JAR, 로그/상태 디렉터리 |
| [Nginx 예시](nginx/tunit.conf.example) | 같은 출처 `/api/`, SPA fallback, 안전 access log·프록시 헤더 |
| [Nginx logrotate](logrotate/tunit.example) | TUNIT vhost 로그만 회전·압축·권한 유지·reopen |
| [전용 로그 정리](log_maintenance.py) | TUNIT 이름의 보관 로그만 기간/총량 정리, symlink 거부 |

운영자는 별도 운영 DB/최소권한 계정을 준비하고 `/etc/tunit/tunit.env`에 secret을 직접 주입한다. root 소유 0600으로 관리하며 systemd `EnvironmentFile`로 읽는다. `DB_URL` 안에 비밀번호를 넣지 않는다. 실제 env 파일은 Git·Notion·프론트 번들에 넣지 않는다. 프론트 빌드에는 `VITE_API_MODE=http`, `VITE_API_BASE_URL=/api/v1`만 사용하며 서버 env와 분리한다.

```sh
# 운영자가 private 파일 준비 후 읽기 전용 사전 검사
sudo python3 /srv/tunit/deploy/validate_env.py /etc/tunit/tunit.env

# 운영자가 경로·계정·파일 설치와 검토를 끝낸 후에만 수행할 명령
sudo systemd-analyze verify /etc/systemd/system/tunit.service
sudo nginx -t
sudo systemctl daemon-reload
sudo systemctl start tunit
sudo systemctl status tunit --no-pager

# 설정/버전 변경 승인 후 재기동, 필요 시 명시적 종료
sudo systemctl restart tunit
sudo systemctl stop tunit
```

위 명령을 이번 작업에서 실행하거나 서비스를 자동 활성화하지 않았다. Nginx 예시는 아직 `127.0.0.1:8081`만 수신한다. 공개 전 실제 도메인·인증서·443 설정, HTTP→HTTPS, 방화벽, 운영 DB 백업/Flyway, 외부 브라우저 세션/CSRF를 검증해야 한다. TLS 없는 상태에서 Secure 쿠키를 false로 낮춰 운영하지 않는다.

`CATALOG_LIVE_*`와 공급자별 플래그는 기본 OFF다. 이용 범위·연락처/키가 승인된 경우에만 필요한 플래그를 켠다. 공유 예산 디렉터리 `/var/lib/tunit/provider-budget`는 tunit 전용 private 경로다. 이미지 허용 호스트는 기존 승인 목록만 사용하며 추가 수집/백필은 이번 범위 밖이다. AI 키는 필요하지 않다.

## CORS·프록시·요청 ID

프론트는 상대경로 `/api/v1`을 사용한다. CORS는 브라우저의 응답 읽기를 제한하며 모든 교차 출처 요청 전송을 막는 수단은 아니다. 쓰기 요청은 기존 세션과 CSRF로 보호한다. wildcard+credentials를 추가하지 않는다.

Nginx는 외부 `Forwarded`/`X-Forwarded-For`/`X-Request-Id`를 버리고 proto/host를 현재 연결 값으로 덮어쓴다. Spring prod는 임의 전달 헤더를 신뢰하지 않는다. 외부 LB가 추가되면 실제 신뢰 경로를 확인한 뒤 별도로 설정해야 한다.

Spring이 생성한 `X-Request-Id`를 API 문의 기준으로 쓴다. Nginx access log의 `springRequestId`는 정상 upstream 응답의 ID, `nginxRequestId`는 Nginx 자체 ID다. 정적 요청이나 upstream 실패에서는 Spring ID가 `-`일 수 있으며 두 ID가 같다고 가정하지 않는다.

## 운영 로그 조회·보관

Spring은 검토된 metadata emitter만 기록한다. UTC 시간·서버 요청 ID·method·정제 route·status·duration/errorCode, 공급자별 상태/지연/제한, 관리자 import 실행 ID/집계만 포함한다. 원문 URI/query/body/쿠키/세션/CSRF/초대 토큰·hash/사용자 ID·검색어/취향/연락처/API 키/SQL은 기록하지 않는다. 예상 공급자 장애 WARN은 공급자별 30초 동안 중복을 억제한다.

```sh
sudo journalctl -u tunit -n 100 --no-pager
sudo journalctl -u tunit -f
sudo tail -n 100 /var/log/tunit/application.log
sudo tail -f /var/log/tunit/application.log
# REQUEST_ID에는 응답의 서버 생성 ID만 지정한다.
sudo grep -F -- "$REQUEST_ID" /var/log/tunit/application.log
sudo grep -F -- "$REQUEST_ID" /var/log/tunit/nginx-access.log
```

systemd stdout/stderr는 중복·원문 업무 로그가 journal에 저장되지 않도록 null이다. `journalctl`은 서비스 기동/프로세스 상태 확인용이며 앱 요청 상세는 전용 파일에서 조회한다. framework 원문 예외/stack은 저장하지 않아 세부 원인 진단에는 한계가 있다. 안전 lifecycle 실패 분류와 정제 오류 코드/요청 ID로 먼저 좁힌다.

Spring은 일 단위+10MiB 파일 회전, 14일/보관 파일 90MiB에 활성 파일 약10MiB를 더한 100MiB 목표다. Nginx는 전용 logrotate를 사용한다. 디렉터리 0750, 파일 0640, 서비스 umask0027을 적용한다. logrotate 주기와 비동기 압축/정리 사이에는 목표를 일시 초과할 수 있다. 두 로그를 함께 보관할 때 [전용 정리기](log_maintenance.py)로 14일/총100MiB를 다시 점검한다. 활성 파일은 자르지 않으며 활성 파일만으로 한도를 넘으면 `withinTarget=false`로 보고한다.

보관 만료는 Logback 쓰기/시작 또는 운영자의 전용 정리 실행 때 처리된다. 유휴 중에도 주기 정리가 필요하면 [전용 service](systemd/tunit-log-maintenance.service.example)·[timer](systemd/tunit-log-maintenance.timer.example)를 운영자가 검토해 설치할 수 있다. 이번 작업에서는 설치·활성화하지 않았다. 공용 journald 정책·다른 서비스 로그는 변경하지 않는다.

Nginx native error log에는 원문 URI/토큰이 포함될 수 있어 해당 vhost의 영구 raw sink를 `/dev/null crit`로 비활성화했다. 정제 access log와 Spring metadata로 진단한다. Nginx 설정/기동 오류 및 상위 프록시 로그는 이 vhost 설정만으로 보장되지 않는다. **실제 Nginx 실행·기동 오류 canary 검증은 BLOCKED**이며 공개 전 raw 값이 필터 전에 영구 저장되지 않는지 별도로 확인해야 한다. 법정 보존 의무 충족을 의미하지 않는다.
