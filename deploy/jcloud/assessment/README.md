# JCloud 과제 채점용 HTTP 실행·재배포

2026-12-07 사용자가 HTTP 전송 위험을 인지하고 승인한 **합성 데이터 전용** 환경이다. 접속 주소는 **http://s.jedutools.io:23107/** 이다. 실제 개인정보·다른 서비스에서 사용하는 비밀번호를 입력하지 않는다.

## 구성과 사용 기간

| 항목 | 채점 환경 | 기존 운영 환경 |
| --- | --- | --- |
| 프로필 | assessment-http | prod |
| Spring | 127.0.0.1:8081 | 127.0.0.1:8080 |
| DB/전용 계정 | tunit_assessment | tunit_prod / tunit_app |
| 서비스 | tunit-assessment | tunit |
| 환경 파일 | /etc/tunit/assessment.env(root0600) | /etc/tunit/tunit.env(보존) |
| 공개 API | 외부23107→Nginx80→8081 | 기존 SSH 내부HTTPS8443→8080 |
| 세션 쿠키 | TUNIT_ASSESSMENT_SESSION·Secure=false | 기존 Secure=true |
| 공통 보호 | HttpOnly·SameSite=Lax·BCrypt·세션/권한/CSRF 유지 | 변경 없음 |

2026-12-08 코드 `06ce60d8b38d79a211ee52103f014aafbf476089`를 재배포했다. 현재 V1~V5·22테이블·55개 API이며 실제 외부 Chrome13그룹을 검증했다. 릴리스는 `20261207T205517-assessment-06ce60d`(릴리스 ID 시각은UTC)다. 기존 채점14개 테이블의 원래 모든 행·prod 데이터/환경/PID/릴리스/Secure 쿠키·Nginx와 종료 시각을 보존했다. [최종 증거](../../../docs/verification/2026-12-08/jcloud-final-submission.json)를 따른다.

현재 채점 이용 기한은 **2027-01-15 23:59:59 KST(2027-01-15T14:59:59Z)** 이다. 2026-12-18 사용자 승인으로 초기12/21 기한을 연장했다. 현재 공개 소스는 `4a99f77a3967da8e97af52af3199243d9304742c`, 릴리스는 `20261218T085010-assessment-4a99f77`이다. 기존 두 계정의 실제 Chrome 검증8그룹과 기존 DB 전체 행/운영 환경 보존을 확인했다. [연장 근거](../../../docs/verification/2026-12-18/assessment-extension.json). 프론트와 서버가 매 요청 시 유효 기간을 확인하며 만료 후 API 이용을 차단한다. 별도 기간 연장은 운영자가 종료 시각을 정해 명시적으로 재배포한다. 한 번에31일을 넘는 창은 허용하지 않는다. 자동 연장·추가 동기화 작업은 없다.

assessment-http 프로필·명시적 활성 플래그·정확한 주소·전용 DB/계정·종료 시각이 필요하며 prod와 동시에 활성화하면 기동하지 않는다. 일반 프론트 빌드는 외부 HTTP 차단을 유지한다. 프론트의 허용 플래그는 보안 비밀값이 아니며 서버도 Host/Origin·기간·인증/권한/CSRF를 검증한다.

## 채점 계정과 회원가입

- 회원가입/로그인을 실제 Spring API로 처리한다. 합성 이메일 **이름@example.test**만 채점 환경에서 가입할 수 있다. 닉네임도 가상 이름만 사용한다.
- 사전 계정2개: grader-a@example.test, grader-b@example.test. 초기 취향5명/10곡/장르·무드와 공개/비교 동의를 가진 가상 계정이다. 서로 추천·관심 요청·친구 비교를 시험할 수 있다.
- 비밀번호는 서버에서 난수로 생성해 **/etc/tunit/assessment-accounts.json(root0600)** 에만 저장한다. GitHub/Notion/README에 넣지 않는다. 계정 적재 재실행은 기존 비밀번호·취향·설정을 덮어쓰지 않는다.
- 운영자는 SSH 터미널에서 아래처럼 확인한다. 표시된 값을 채팅/공유 문서/스크린샷에 붙이지 않는다.

```sh
ssh -t -i ~/.ssh/tunit-key.pem -p 13107 ubuntu@s.jedutools.io \
  'sudo less /etc/tunit/assessment-accounts.json'
```

공유 호스트 s.jedutools.io의 쿠키는 포트별로 격리되지 않는다. 전용 이름은 충돌을 줄이지만 다른 포트로부터의 격리를 보장하지 않는다. 별도 브라우저 프로필에서 시험하고 사용 후 로그아웃한다. HTTP에서는 세션/비밀번호 도청·응답 변조 위험이 남으며, BCrypt·CSRF가 전송 암호화를 대신하지 않는다.

## 실행·중지·점검

```sh
ssh -i ~/.ssh/tunit-key.pem -p 13107 ubuntu@s.jedutools.io
sudo systemctl start tunit-assessment
sudo systemctl status tunit-assessment nginx postgresql --no-pager
sudo nginx -t
sudo ss -ltnp
sudo tail -n 100 /var/log/tunit-assessment/application.log
sudo tail -n 100 /var/log/tunit-assessment/nginx-access.log
sudo systemctl restart tunit-assessment
```

채점 서비스는 systemd로 자동 시작한다. 채점 서비스를 중지하려면 `sudo systemctl stop tunit-assessment`를 쓴다. 기존 tunit/prod나 PostgreSQL 전체를 중지할 필요는 없다. 종료 시각이 지나면 신규 기동도 실패하므로 기간 설정/빌드부터 갱신해야 한다.

## 재배포

현재 설치한 코드는 원격 dev4a99f77이다. 이후 최종 문서 수정은 별도 커밋·푸시가 필요하며 자동으로 수행하지 않는다. 수정분을 작업 브랜치에서 커밋하고 dev에 통합·푸시한 뒤 아래 수동 명령을 사용한다.

```sh
cd /Users/leejooho/Developer/TUNIT
git status
git rev-parse HEAD
git ls-remote origin refs/heads/dev
export TUNIT_ASSESSMENT_EXPIRES_AT=2027-01-15T14:59:59Z
bash deploy/jcloud/assessment/redeploy.sh
```

예시 날짜가 지났다면 실제 승인한 미래 종료 시각을 지정한다. 프론트/서버 기간은 동일하게 빌드·적용한다. 스크립트는 코드/설정 미커밋 또는 원격 dev 불일치 시 중단한다. 현재 미커밋 작업본에서는 이 명령이 거부되는 것이 정상이다.

실제 순서:

1. 서버 새 staging에 dev clone→npm ci→채점 전용 프론트 빌드→Java21/Gradle9.5.1 bootJar.
2. root 설치기가 전용 DB/비특권 역할·환경 파일을 새 환경에 생성하거나 기존 값을 보존한다. 기존 prod 파일/DB/릴리스 링크는 건드리지 않는다.
3. 채점 DB 사전 pg_dump→최신 JAR의 Flyway V1~V5→검수 음악7명/50곡→기존 승인 사진6명→재적용 삽입/갱신0 확인. 근거 없는 곡 표지·장르 관계는 만들지 않는다.
4. /srv/tunit/assessment/releases의 새 불변 릴리스와 current/previous 링크를 구성하고 tunit-assessment만 재시작한다.
5. 정확한 Host의 실제 readiness를 확인한 후 Nginx 설정 백업·nginx -t·reload. 기존 prod 내부HTTPS는 보존한다.
6. 합성 계정 적재 또는 기존 계정 로그인 확인. 기존 사용자/취향/UUID를 초기화하지 않는다.

설치기 실행 실패 시 백업과 실패 릴리스를 보존하고 원인을 확인한다. DB를 자동으로 과거 시점으로 복원하지 않는다. 새 릴리스 ID를 사용하며 운영 DB DROP/비밀번호 강제 재설정은 하지 않는다.

원격 staging에서 수동으로 이미 빌드한 경우의 명령 형태:

```sh
sudo python3 deploy/jcloud/assessment/install.py \
  --source /home/ubuntu/tunit-deploy/staging/새릴리스/source \
  --release 새릴리스식별자 \
  --expires-at 2027-01-15T14:59:59Z
sudo python3 deploy/jcloud/assessment/seed_accounts.py
```

원본 검수 자료는 backend/catalog에 있다. 비밀값은 환경 파일만 사용하고 CLI 출력에 넣지 않는다. 외부 실시간 음악/AI는 기존 기본 OFF를 유지한다.

## 백업·종료 후 복구

- DB 백업: /var/backups/tunit-assessment(root0700), dump0600. /etc/tunit/backups에 이전 Nginx·채점 env·서비스 설정을 보존한다.
- 앱 로그: /var/log/tunit-assessment(0750), 파일0640. Logback 회전과 전용 Nginx logrotate를 사용한다. 비밀번호·토큰·원본 검색어/개인 식별자를 기록하지 않는다.
- 채점 종료 후 공개 API까지 닫으려면 기존 deploy/jcloud/nginx-http-view.conf를 권한 있는 운영자가 백업 후 적용하고 nginx -t→reload, tunit-assessment stop/disable을 수행한다. 기존 prod 서비스를 다시 배포할 필요는 없다.
- 채점 DB/계정/기록은 승인 없이 삭제하지 않는다. 실제 운영 HTTPS 전환은 별도 인증서/도메인을 준비한 후 기존 prod 보호를 유지해 검증한다.

## 검증 범위

최종 회귀: 백엔드218 PASS·프론트128 PASS/빌드 PASS. 실제 외부 브라우저13그룹과 DB 보존 PASS. 현재 결과는 [최종 배포 증거](../../../docs/verification/2026-12-08/jcloud-final-submission.json), 이전 초기 구축은 [12/7 기록](../../../docs/work-log/2026-12-07-assessment-http-deployment.md)에 보존한다. 영상 촬영과 제출은 [준비 문서](../../../docs/submission/README.md)를 따른다. HTTP 전송 보안과 실제 곡 표지 권리는 기능 테스트 성공과 구별한다.
