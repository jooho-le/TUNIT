# JCloud 과제 채점용 HTTP 구현·배포·외부 브라우저 검증

- 날짜: 2026-12-07(KST)
- 요청: 기존 주소·별도 assessment-http/DB·채점 환경만 Secure=false·회원가입/로그인/분석/추천/관심·보호 유지·실제 외부 브라우저·실행/재배포 README. 사용자는 HTTP 위험을 인지하고 추가 질문 없이 구현·배포를 승인했다.
- 기준: dev799f5c278287c136472099b07cd897f2cc43979b와 GitHub dev 일치. 이전 HTTP 검토 기록/목록 변경은 보존했다. 작업 브랜치 생성·커밋·푸시·병합·Notion 수정은 하지 않았다.
- DuckDNS/acme.sh 작업은 취소된 상태로 유지하며 토큰·DNS 변경·인증서 설치·갱신 작업을 하지 않았다.

## 실제 접속과 환경 분리

**http://s.jedutools.io:23107/** 에서 과제 채점용 가입·로그인이 가능하다. 최초 종료 시각은 **2026-12-21 23:59:59 KST(2026-12-21T14:59:59Z)** 이다. 질문 없이 진행하라는 요청에 따라 초기14일 창을 두고 기간 변경·연장 방법을 README에 명시했다. 만료는 요청마다 검사하며 자동 연장 작업은 없다.

- Nginx80의 공개 /api만 전용127.0.0.1:8081로 연결. 기존 prod127.0.0.1:8080·운영 DB·SSH 내부HTTPS8443는 보존했다.
- systemd tunit-assessment·전용 OS 사용자·전용 tunit_assessment DB/비특권 역할. 기존 tunit/nginx/postgresql 및 새 서비스 active·enabled.
- 환경/계정 파일 /etc/tunit/assessment.env 및 assessment-accounts.json root0600. DB 비밀번호/테스트 비밀번호는 서버 난수 생성, Git/Notion/로그/프론트 코드에 미저장.
- 릴리스 /srv/tunit/assessment/releases/20261207-assessment-799f5c2-r3, 별도 current/previous와 사전 DB 백업. 기존 /srv/tunit/current 링크와 prod PID를 바꾸지 않았다.
- 실제 채점 DB: Flyway V1~V4·아티스트7/곡50/태그16·사용자3(준비 계정2+실제 브라우저 가입1)·아티스트 선호15/곡 선호30. 임의 장르 관계/표지 권리는 만들지 않았다.
- 기존 운영 DB15테이블의 데이터/UUID 지문·env/service 파일 지문·PID·릴리스·Secure 쿠키가 배포 전후와 최종 재배포 후에도 동일하다. 채점 DB 역할은 운영 DB CONNECT 권한이 없다.

## 구현과 보호

- AssessmentHttpPolicy/Filter: 전용 프로필·명시적 활성화·정확한 URL·전용 DB/역할·cookie 속성·loopback8081·미래 종료 시각(최대31일)을 검사. prod 동시 활성·설정 누락·다른 주소/Origin·기간 만료는 거부한다.
- 전용 TUNIT_ASSESSMENT_SESSION만 Secure=false. HttpOnly·SameSite=Lax·15분 세션·로그인 ID 교체·로그아웃 무효화/삭제는 유지한다.
- BCrypt·세션 인증·기존 자원별 권한·CSRF는 유지했다. SecurityConfig의 로그아웃 삭제 이름만 설정된 쿠키 이름에 연결했다.
- 사용자 후속 요청에 맞춰 회원가입을 허용하되 @example.test 합성 이메일만 받는다. 이전 검토안의 가입 차단 제안은 이 승인으로 대체했다. prod의 회원가입 정책은 그대로다.
- InvitationService의 공개 URL 검증은 동일 정책을 사용해 전용 HTTP 주소에서 초대 생성/참여/비교도 동작한다.
- 프론트 API 허용은 채점 빌드+정확한 origin+유효 기간에 한정. 일반 빌드/기존 prod의 HTTP 거부를 유지한다. Auth의 가상 이메일 placeholder/기존 이용 안내 문구만 변경했고 CSS/폰트/색/여백/컴포넌트 배치는 그대로다. 실제 CSS hash index-BJzr1yFe.css 동일.
- 별도 안전 로그·파일 권한·회전 구성. 실제 로그/JS에서 canary·운영/채점 DB 비밀번호·테스트 비밀번호 노출0을 확인했다.

## 실제 검증 결과

| 실행 | 실제 결과 |
| --- | --- |
| 자체 임시 PostgreSQL 백엔드 전체 회귀/bootJar | **202 PASS·FAIL0/ERROR0/SKIP0·빌드 PASS**. 기존193+정책6/전용 보안 통합3 |
| 프론트 회귀/기본 빌드 | **118 PASS/15파일·빌드 PASS**. 기존116+주소/기간 제한2 |
| 서버 빌드/구성 | 실제 Java21/Gradle9.5.1 bootJar·HTTP 채점 프론트 빌드·nginx -t·systemd PASS |
| 외부 Chrome PC1440 | 합성 회원가입→별도 로그인→검색→아티스트5/곡10/장르·무드→공개 설정→COMPLETE→실제 분석 표시→새로고침 UUID 유지 PASS |
| 추천/관심/연결 UI | 추천 카드/프로필→관심 전송→수신자 별도 브라우저 로그인/수락→양측 연결 화면→확인 후 연결 해제 PASS |
| 초대 UI | 실제 HTTP 초대 주소→양측 명시 동의→수신자 참여→실제 궁합 점수 표시 PASS |
| 보호 검사 | 익명/잘못된 비밀번호401·CSRF 누락/변조403·수신자 아닌 수락403·중복409·다른 Origin403/Host421·일반 이메일 가입400 PASS |
| 모바일390/재시작 후 | 로딩 완료된 실제 홈/추천·가로 넘침0·세션 ID 교체·로그아웃 삭제/401 PASS. JS 오류0 |
| 채점 재배포/백업 | 설치기 성공2회·시드 재적용 삽입/갱신0·기존 계정/취향 보존. 재배포 전 백업을 임시 DB에 복원해15테이블 UUID/데이터 동일, 생성한 임시 DB만 정리 |
| 운영 환경 보존 | 운영 DB15테이블·prod 설정/서비스/PID/릴리스·Secure=true 동일, 외부 직접 Spring/DB 공개 없음 |

정책의 활성 누락·prod 혼용·DB/주소 오류·만료/지나치게 먼 종료 시각은 자동화 테스트로 확인했다. 실제 시간을 운영 만료일로 변경하지 않았다. 외부 브라우저는 실제 JCloud/Nginx/Spring/PG를 사용했으며 fixture/route mocking은0이다. 테스트 계정은3개 모두 합성값이며 삭제·비밀번호 재설정하지 않았다. 브라우저 검증 프로세스는 종료했다.

## 발견·수정과 검증 구분

- 최초 신규 통합3건은 로깅 초기화가 /var/log를 사용해 실패. 테스트 시작 전 속성에 build 전용 경로를 주고 전체202개 재실행 PASS.
- 최초 배포는 root umask로 새 코드 폴더가0750이 되어 전용 사용자가 JAR을 읽지 못했다. 새 불변 릴리스의 코드 디렉터리만0755로 고쳐 성공. 비밀 파일0600/로그0640·0750은 유지했다. 실패는 공개 Nginx 전환 전이었다.
- 관심 UI 첫 검증은 기존 API가 상대 이름을 “상대”로 표시하는데 이름을 locator로 사용해 중단. 실제 요청 ID/상대 UUID 링크로 확인해 기존 계정/요청을 보존한 채 후속 전체 흐름 PASS. 이 표시/디자인을 임의 변경하지 않았다.
- 최초 모바일 캡처는 로딩 중이었다. 실제 .home-workspace/취향 요약/추천 카드가 렌더링된 뒤 다시 캡처·검증했다.
- 백업 복원 최초 검사는 postgres가 root 전용 dump 경로를 읽지 못해 실패. 파일 권한을 풀지 않고 root가 연 표준입력을 pg_restore에 전달해 실제 복원 PASS. 첫 시도와 성공 시도의 자체 임시 DB만 정리했다.
- 로그아웃 검증에서 기본 headers()의 Set-Cookie 비노출과 Max-Age만 요구한 가정을 수정했다. 실제 응답은 과거 Expires로 삭제한다. allHeaders로 삭제 응답을 읽고 외부 Chrome에서204·기존 인증 쿠키 제거·보호 API401을 모두 확인했다. 이후 생길 수 있는 새 익명 세션을 로그인 유지로 오판하지 않는다.

## 실행·재배포와 남은 제한

[채점 환경 README](../../deploy/jcloud/assessment/README.md)에 계정 안전 조회·start/stop/restart·시각 연장·dev 통합 후 재배포·백업·화면 전용 복구 방법을 정리했다. 비밀번호는 로컬 Git 제외 .preview/assessment-2026-12-07/assessment-accounts.local.json(0600)과 서버 root 전용 파일에서만 확인한다. 새 브라우저 가입 자격증명도 별도 .local.json(0600)으로 보존했다.

- HTTP 도청/변조와 같은 호스트의 포트 간 쿠키 공유 위험은 남는다. 이 환경은 실제 개인정보를 받는 운영 HTTPS가 아니다.
- 종료 시각 후에는 프론트/서버를 같은 새 기간으로 명시적으로 재배포해야 한다. 자동 연장/실제 운영 DB 복원·정기 동기화는 없다.
- GitHub dev fresh-clone부터 시작하는 redeploy.sh 전체 실행은 이 작업본의 커밋/dev 통합 후 사용한다. 이번에는 실제 dev clone 위 코드 overlay→서버 빌드와 같은 설치기2회 성공을 검증했다. 배포 소스 override/아티팩트 SHA는 release.json에 기록했다.
- 기존 실시간 외부 공급자/AI 기본 OFF, 승인 없는 곡 표지0/50·P1/P2 준비 화면은 유지했다. 이를 새로 구현한 것으로 보고하지 않는다.

## 실제 변경 파일

- backend/src/main/java/com/tunit/config/AssessmentHttpPolicy.java, AssessmentHttpFilter.java, ProductionEnvironment.java, SecurityConfig.java
- backend/src/main/java/com/tunit/auth/SignupService.java, invitation/InvitationService.java
- backend/src/main/resources/application-assessment-http.yml, logback-spring.xml
- backend/src/test/java/com/tunit/foundation/AssessmentHttpPolicyTest.java, AssessmentHttpSecurityTest.java
- frontend/src/api/client.ts, client-errors.test.ts, features/auth/Auth.tsx
- deploy/jcloud/assessment/{install.py,seed_accounts.py,redeploy.sh,tunit-assessment.service,nginx.conf,logrotate.conf,README.md}
- README.md, deploy/README.md, deploy/jcloud/README.md, docs/test-results.md, docs/work-log/README.md, 이 작업 기록
- [비밀값 없는 실제 검증 JSON](../verification/2026-12-07/assessment-http.json). 원본 캡처/검사기는 .preview/assessment-2026-12-07/(Git 제외).

## 한국어 커밋 메시지

```text
과제 채점용 HTTP 환경 분리와 핵심 기능 배포 및 검증
```
