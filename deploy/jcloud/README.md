# JCloud 운영·재배포 안내

2026-12-07 후속 승인으로 공개23107은 [별도 과제 채점 환경](assessment/README.md)으로 전환했다. 아래는 최초 HTTP 화면 전용 배포 당시 기록이다. 기존 prod/운영 DB/내부 HTTPS는 보존하며, 현재 공개 주소의 실행·재배포는 채점 안내를 따른다.

기준일: 2026-12-07. 사용자가 선택한 **공개 HTTP 화면 전용 + SSH 내부 HTTPS API 검증** 구성이다. 공개 HTTP 로그인을 열지 않는다. 실제 공개 주소는 **http://s.jedutools.io:23107/** 이다.

## 현재 구성

| 항목 | 실제 값·상태 |
| --- | --- |
| 서버 | Ubuntu24.04.5·4vCPU·RAM 약4GB·디스크19GB(확인 시15GB 여유) |
| 설치 | Java21.0.13.1·PostgreSQL16.15·Nginx1.24.0·Node24.23.0 LTS/npm11.21.3·Gradle9.5.1 |
| SSH | ubuntu@s.jedutools.io:13107 → 내부7777, 기존 개인키 사용 |
| 공개 화면 | 외부23107 → Nginx 내부80, 기존 React HTTP 빌드 |
| Spring | 127.0.0.1:8080, 외부53107 직접 접속 실패 확인 |
| DB | 127.0.0.1:5432/tunit_prod, 전용 비특권 tunit_app |
| 내부 API | Nginx 127.0.0.1:8443 HTTPS, SSH 로컬18443 터널로만 접근 |
| 외부 HTTPS | 외부33107 → 내부443 매핑은 있으나 공인 인증서/DNS 권한 없어 **미구성** |
| 서비스 | tunit/nginx/postgresql active·enabled, 서버 재부팅 자동 기동 설정 |
| 현재 릴리스 | /srv/tunit/releases/20261207-365d756-v4-http-view-r2 |
| 이전 릴리스 | /srv/tunit/previous → 최초 릴리스, /srv/tunit/current 원자적 링크 |

서버 실제 점검에서는 Git만 설치되어 있어 필요한 패키지를 새로 설치했다. Node 공식 배포 파일을 SHA256으로 확인했고 Gradle은 wrapper 다운로드 시간초과 후 동일 버전 공식 파일을 체크섬 검증해 /opt/gradle-9.5.1에 설치했다. 프로젝트 잠금/의존성 버전은 바꾸지 않았다.

공개 HTTP에서는 프론트 API 전송 가드가 로그인/개인 API 요청을 보내기 전에 거부한다. Nginx도 /api/를403으로 차단한다. Secure=true·HttpOnly·SameSite=Lax, 인증/권한/CSRF는 유지한다. 일반 사용자 가입·로그인 서비스가 공개됐다는 의미가 아니다.

## 운영 파일·데이터

- /etc/tunit/tunit.env: root 소유0600. DB 비밀번호는 서버에서 생성했으며 실제 값은 Git/Notion/브라우저에 넣지 않는다. 수정은 권한 있는 운영자가 sudoedit로 수행한다.
- APP_PUBLIC_URL=https://localhost:18443: 현재 SSH 검증용 주소. 실제 공개 HTTPS 주소가 아니다. 공개 HTTPS 전환 때 반드시 바꾼다.
- /etc/tunit/private/admin-local.key: 서버에만 있는 내부 검증 키0600. 공개 CA 인증서가 아니며 외부443에는 설치하지 않았다.
- /var/log/tunit:0750, application.log/nginx-access.log:0640. systemd stdout/stderr 중복 업무 로그는 null, journal은 프로세스 기동 진단용이다.
- /var/backups/tunit:0700·dump0600. 릴리스 적용 전에 운영 DB를 백업한다. 별도 임시 DB 복원으로15테이블 동일성을 검증했다. 자동 운영 DB 복원은 하지 않는다.
- Flyway V1~V4·14개 도메인 테이블. 승인 카탈로그7명/50곡·기존 검수 사진6명/표지0곡·자체 GENRE8/MOOD8. 아티스트/곡 장르 관계는 근거 없이 만들지 않아0이다.
- V4는 고정 UUID와 ON CONFLICT(type,name) DO NOTHING으로 신규 환경 재현·재실행·기존 UUID/활성 상태/사용자 선호 보존을 지원한다. 기존 V1~V3는 수정하지 않는다.
- 외부 live 공급자/AI는 기존 명세대로 기본 OFF다. 별도 승인한 이용 범위·실제 연락처/키가 준비된 경우에만 운영자가 켠다. 이번 배포 검증에서 실제 공급자를 부하 호출하지 않았다.

전용 합성 테스트 계정2개는 검증 후 비공개·비교 동의 해제로 유지했다. 비밀 계정정보는 로컬 Git 제외 .preview/jcloud-2026-12-07/verification-accounts.local.json(0600)에만 있다. 실제 사용자 개인정보/비밀번호를 HTTP로 전송하지 않았다.

## SSH 내부 HTTPS 확인

로컬 터미널1에서 다음 터널을 열고, 검증이 끝나면 Ctrl+C로 그 터널만 종료한다.

```sh
ssh -i ~/.ssh/tunit-key.pem -p 13107 \
  -o StrictHostKeyChecking=yes -o ExitOnForwardFailure=yes \
  -L 127.0.0.1:18443:127.0.0.1:8443 -N ubuntu@s.jedutools.io
```

터미널2에서 **공개 인증서만** 받아 특정 API 클라이언트에서 명시적으로 신뢰한다. 개인키는 복사하지 않는다. 시스템/브라우저 신뢰 저장소를 변경하거나 인증서 경고를 무시하지 않는다.

```sh
scp -i ~/.ssh/tunit-key.pem -P 13107 \
  -o StrictHostKeyChecking=yes \
  ubuntu@s.jedutools.io:tunit-deploy/admin-local.crt ./admin-local.crt
curl --cacert ./admin-local.crt -o /dev/null -w '%{http_code}\n' \
  https://localhost:18443/api/v1/auth/csrf
```

내부 검증 인증서는90일 유효이며 관리자가 만료 전에 갱신한다. 실제 공개 HTTPS와 구별한다. 현재 자동 인증서 발급/갱신 작업은 설정하지 않았다.

## 향후 재배포

이번 배포는 dev365d756에 승인 태그 V4와 HTTP 전송 가드를 추가한 작업본이다. **현재 로컬 변경을 적절한 작업 브랜치에서 커밋하고 dev에 통합·푸시한 뒤** 재배포 스크립트를 사용한다. 이 작업에서 자동 커밋/푸시는 하지 않았다.

```sh
cd /Users/leejooho/Developer/TUNIT
git status
git rev-parse HEAD
git ls-remote origin refs/heads/dev
bash deploy/jcloud/redeploy.sh
```

스크립트는 코드/설정의 미커밋 변경 또는 로컬 HEAD/원격 dev 불일치를 거절한다. 서버에서 dev를 새 staging에 clone하고 잠금 파일로 npm ci→HTTP 프론트 빌드→동일 Gradle9.5.1 backend 빌드 후 install_release.py를 명시적으로 실행한다. 자동 커밋/푸시·DB 초기화·전체 복원은 하지 않는다.

설치기는 다음 순서를 사용한다.

1. root0600 환경·빌드 산출물·V4 포함 여부 확인, 새 불변 릴리스 생성.
2. 운영 DB 백업, Flyway validate/migrate, 검수 음악/사진 dry-run→apply→재적용 결과 확인. 사용자 취향을 삭제하지 않는다.
3. current/previous 링크 갱신, 설정 백업, systemd/Nginx 검사, 서비스 재기동/readiness 및 Nginx reload.
4. 실패 시 중단하며 DB를 자동으로 과거 상태에 복원하지 않는다. 백업과 이전 릴리스를 보존해 호환성을 확인한 운영자가 처리한다.

같은 설치기를 실제로 두 번 실행해 두 번째 배포의 삽입/갱신0, 사용자 선호 유지와 이전 릴리스 보존을 확인했다. 재배포 직전 백업을 임시 DB로 복원해 현재15테이블과 UUID/데이터 지문까지 같음을 확인했다. 새 Git dev clone부터 시작하는 전체 재배포 셸은 이번 미커밋 변경의 dev 통합 후 실행할 명령이며, 지금 실행한 것으로 보고하지 않는다.

디스크가20GB이므로 배포 전 df -h를 확인하고 오래된 staging/릴리스/백업 정리는 운영자가 보존 대상을 확인해 수행한다. current/previous와 필요한 백업을 임의 삭제하지 않는다. 주기적 DB 백업/복원 자동화는 아직 설정하지 않았다.

## 운영 점검·롤백

```sh
ssh -i ~/.ssh/tunit-key.pem -p 13107 ubuntu@s.jedutools.io
sudo systemctl status tunit nginx postgresql --no-pager
sudo nginx -t
sudo ss -ltnp
sudo journalctl -u tunit -n 100 --no-pager
sudo tail -n 100 /var/log/tunit/application.log
sudo tail -n 100 /var/log/tunit/nginx-access.log
sudo logrotate --debug /etc/logrotate.d/tunit
sudo systemctl restart tunit
```

Nginx 로그 회전/reopen을 실제 실행했다. Logback은 일/10MiB·14일/보관90MiB+활성 약10MiB 목표, Nginx는 전용 logrotate 정책을 쓴다. 비동기 회전 사이에는 초과할 수 있다. 필요 시 권한 있는 운영자가 deploy/log_maintenance.py로 전용 로그를 점검한다. 선택적 별도 로그 정리 timer와 전역 journal 정책은 활성화/변경하지 않았다.

롤백은 이전 코드와 현재 스키마가 호환되는지 먼저 확인한 후 current 링크/앱 서비스를 되돌린다. DB는 별도 임시 복원 검증 후 승인된 절차로 처리하며 운영 DB DROP/강제 복원은 자동화하지 않는다. 첫 두 릴리스는 같은 V4/JAR이므로 이번 검증은 스키마가 다른 버전 사이 롤백 성공을 의미하지 않는다.

## 공개 HTTPS로 전환할 때

현재는 s.jedutools.io DNS 수정 권한·제공 인증서가 없고 표준 외부80/443도 이 VM에 직접 연결되지 않는다. 일반 HTTP-01/TLS-ALPN-01을 임의 포트23107/33107로 발급 완료할 수 없다. 관리 도메인의 DNS-01 검증 또는 JCloud 운영자가 제공하는 적법한 인증서/검증 경로가 필요하다. [Let's Encrypt 공식 검증 방식](https://letsencrypt.org/docs/challenge-types/).

인증서가 준비되면 다음 변경을 별도 검증한다.

1. 실제 호스트에 유효한 fullchain/key를 서버 내부 제한 경로에 설치한다. 키를 Git/Notion/채팅에 넣지 않는다.
2. Nginx 내부443 TLS와 외부33107 접속을 구성하고 같은 출처 /api를 loopback8080에 프록시한다. 현재 공개80의 API 차단은 이때까지 유지한다.
3. APP_PUBLIC_URL을 실제 https://도메인:포트로 바꾸고 Secure=true를 유지한다. 초대 링크도 이 주소를 써야 한다.
4. 현재 install_release.py는 HTTP 화면 전용 모드/localhost18443을 확인해 잘못된 덮어쓰기를 막는다. HTTPS용 배포 구성으로 명시적으로 전환한 뒤 재배포한다.
5. 인증서 검증을 켠 실제 외부 브라우저에서 가입/로그인·취향 COMPLETE/추천·초대·관심·연결 해제·CSRF·재시작을 다시 확인하고, 성공 후에만 공개 로그인을 완료로 기록한다.
