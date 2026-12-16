# 학교 채점용 HTTP 환경 검토

- 날짜: 2026-12-07(KST)
- 요청: DuckDNS 중단. 기존 http://s.jedutools.io:23107 유지 가능성, 로그인 차단/Secure 확인, 채점 전용 설정과 위험·변경 범위를 먼저 보고.
- 범위: 코드·현재 서버 읽기와 제안 문서 작성. 애플리케이션/환경변수/Nginx/DB/systemd는 변경하지 않았다. 커밋·푸시·배포 없음.
- 시작 Git: dev799f5c278287c136472099b07cd897f2cc43979b, 원격 dev 일치·미커밋0.
- DuckDNS/acme.sh: 이전 요청에서도 상태 조회와 공식 문서 조사만 했으며 도메인 등록·토큰 저장·설치·인증서 발급·갱신 작업은 하지 않았다. 이전 DuckDNS 정보 요청은 취소된 방향으로 취급한다.

## 판단

기존 주소에서 세션 로그인·취향 저장·추천의 기능 시연은 기술적으로 가능하다. 단, 외부 HTTP에서 세션을 유지하려면 채점 전용 세션 쿠키에서 Secure 속성을 빼야 한다. prod의 HTTPS/Secure 요구는 유지하고 별도 assessment-http 환경으로만 예외를 한정해야 한다. 안전한 운영 HTTPS와 같은 보안 수준을 제공할 수는 없다.

## 확인한 현재 상태

| 구간 | 확인 결과 |
| --- | --- |
| 외부 HTTP | 화면 GET200, /api/v1/auth/csrf GET403. 자격증명은 전송하지 않음 |
| 서버 | tunit/nginx/postgresql active, prod·SESSION_COOKIE_SECURE=true·APP_PUBLIC_URL=https://localhost:18443 |
| 프론트 | frontend/src/api/client.ts의 allowsApiTransport가 외부 HTTP를 요청 전 차단 |
| Nginx | deploy/jcloud/nginx-http-view.conf 및 실제 설정이 공개 /api/에403 반환 |
| 쿠키 | application.yml의 HttpOnly=true/SameSite=Lax/Secure 기본true. application-prod.yml은 secure:true 고정 |
| prod 검증 | ProductionEnvironment는 prod의 HTTPS 공개 URL과 SESSION_COOKIE_SECURE=true를 요구 |
| 초대 | InvitationService 생성자도 외부 HTTP 공개 URL을 거부. prod 프로필만 빼도 이 검증에서 기동 실패 가능 |
| 기존 배포기 | install_release.py가 prod/Secure=true/localhost18443 및 화면 전용 Nginx를 고정하므로 채점 배포기를 별도로 구분해야 함 |
| 인증 보호 | BCryptPasswordEncoder, 세션 로그인/세션 ID 교체, 세션 저장 CSRF 토큰, 인증·권한 검사 사용 중 |

## 먼저 알아야 할 위험

1. HTTP 로그인 비밀번호·세션 쿠키·취향 데이터는 전송 암호화가 없어 도청·세션 탈취·응답 변조 위험이 있다. 테스트 계정이어도 해당 계정의 세션과 시험 데이터는 노출될 수 있다. BCrypt는 서버 저장 비밀번호를 보호하며 네트워크 전송을 암호화하지 않는다. CSRF/HttpOnly/SameSite도 TLS를 대신하지 않는다. [OWASP TLS 지침](https://cheatsheetseries.owasp.org/cheatsheets/Transport_Layer_Security_Cheat_Sheet.html).
2. Secure 쿠키는 일반 외부 HTTP에서 전송되지 않는다. 기능 시연의 필수 예외가 Secure=false이며, 이 예외를 prod에 적용해서는 안 된다. [MDN Set-Cookie](https://developer.mozilla.org/en-US/docs/Web/HTTP/Reference/Headers/Set-Cookie).
3. 쿠키는 포트별로 격리되지 않는다. 같은 s.jedutools.io의 다른 포트에 신뢰하지 않는 서비스가 있다면 쿠키 공유·오염 위험이 있다. 전용 쿠키 이름은 우발적 충돌을 줄이지만 이 격리를 보장하지 않는다. Domain 생략/HttpOnly만으로도 포트 격리는 되지 않는다. [RFC6265 §8.5](https://www.rfc-editor.org/rfc/rfc6265#section-8.5).
4. 따라서 시험 전용 계정·재사용하지 않는 비밀번호·가상 데이터만 쓰고, 채점 기간을 제한해야 한다. 별도 브라우저 프로필은 기존 계정의 우발적 혼용을 줄이는 보조 수단이다.

## 권장하는 별도 환경 — 아직 미적용

- 기존 prod 서비스127.0.0.1:8080와 운영 DB는 그대로 보존한다.
- 별도 tunit-assessment 서비스는 메모리 사용량을 점검해 한도를 정하고127.0.0.1:8081에서만 실행한다. Nginx 내부80의 /api/만 채점 서비스로 프록시한다. 기존 외부23107 주소를 유지하며8080/8081/5432를 직접 공개하지 않는다.
- 별도 tunit_assessment DB·최소 권한 전용 계정·root0600 환경 파일을 사용한다. 승인된 검수 음악/태그와 합성 채점 계정만 멱등 적재한다. prod 사용자/세션/취향/UUID를 복사하거나 삭제하지 않는다.
- 서버는 assessment-http 전용 프로필+명시적 활성 플래그+정확한 공개 URL+채점 종료 시각이 모두 있을 때만 외부 HTTP를 허용한다. prod와의 동시 활성은 기동 실패로 처리한다. 미설정·잘못된 호스트/포트·기간 만료는 차단한다. 종료 시각은 아직 정하지 않았으며 임의 확정하지 않는다.
- 종료 시각은 요청 시 검사해 기간 이후 API를 거부한다. 별도 상시 동기화/정기 작업은 추가하지 않는다.
- 채점 세션만 Secure=false, HttpOnly=true, SameSite=Lax, Domain 생략, 전용 이름 TUNIT_ASSESSMENT_SESSION을 쓴다. 짧은 세션 시간(예:15분)을 권장하며 로그인 시 세션 ID 교체·로그아웃 무효화/쿠키 삭제를 유지한다.
- BCrypt·인증·자원별 권한·CSRF를 그대로 적용한다. 세션 토큰을 localStorage/URL로 옮기거나 가짜 HTTPS 헤더를 넣지 않는다. CORS 전체 허용도 하지 않는다. [Spring Security CSRF](https://docs.spring.io/spring-security/reference/servlet/exploits/csrf.html).
- 채점 프로필에서 일반 회원가입은 차단하고 사전 준비한 합성 계정만 사용한다. 계정 값은 코드/문서/Notion에 넣지 않고 비밀 경로로 전달한다.
- 프론트 HTTP 허용은 채점 빌드에서 정확히 http://s.jedutools.io:23107일 때만 적용한다. 기본 빌드는 현재 차단을 유지하며 쿼리 파라미터/브라우저 저장소로 우회시키지 않는다. 서버 검증이 실제 접근 제어를 담당한다.

설정 형태 예시(제안용이며 실행 명령/실제 비밀값 아님):

```dotenv
SPRING_PROFILES_ACTIVE=assessment-http
ASSESSMENT_HTTP_ENABLED=true
APP_PUBLIC_URL=http://s.jedutools.io:23107
SESSION_COOKIE_SECURE=false
SERVER_PORT=8081
# ASSESSMENT_HTTP_EXPIRES_AT는 승인된 실제 채점 종료 시각을 별도로 지정
# DB_URL/DB_USERNAME/DB_PASSWORD는 전용 서버 비밀 파일에 주입
```

현재 코드에 assessment-http 프로필/활성 플래그/만료 검사가 없으므로 이 변수들만 넣어도 동작하는 것은 아니다. prod 보호를 우회하기 위해 프로필 이름만 바꾸는 방식은 사용하지 않는다.

## 구현 시 변경 범위

| 대상 | 필요한 변경 |
| --- | --- |
| 백엔드 프로필/환경 검증 | assessment-http 설정·필수 DB 검증·정확한 URL/활성/기간 검증·prod 혼용 차단 |
| 공개 URL 검증 | InvitationService의 검증을 공통 환경 정책으로 연결, 채점 환경의 정확한 HTTP 주소만 예외 |
| 인증 구성 | 기존 규칙 유지, 채점 프로필의 가입 차단·전용 쿠키 이름에 맞춘 로그아웃 삭제만 추가 |
| 프론트 API 클라이언트 | 채점 빌드·정확한 origin의 HTTP 예외. 디자인·기존 화면 구성 유지 |
| Nginx/systemd/배포기 | 별도 서비스·env·정적 빌드 경로·채점용 프록시/수동 배포 경로. 기존 prod 배포기와 구분 |
| 테스트 데이터 | 별도 DB에 검수 카탈로그·태그·합성 계정 적재. 운영 데이터 무변경 |
| 문서/검증 | 사용 기간·시험 계정 제한·복구 절차·브라우저/권한/CSRF 회귀 결과 기록 |

## 적용 후 확인해야 할 기준 — 아직 미실행

- 실제 외부 브라우저 로그인→5명/10곡/태그 저장→COMPLETE→분석→추천, 새로고침 후 유지.
- 익명401·권한 없는 자원403·CSRF 누락/변조403·잘못된 비밀번호 거부·로그아웃 후401·전용 세션 쿠키 속성/삭제.
- prod에서 HTTP/Secure=false는 계속 실패하고, 일반 프론트 빌드는 계속 외부 HTTP 차단.
- 채점 프로필의 활성 누락·다른origin·prod혼용·기간 만료를 거부. 운영DB/UUID/취향 보존 확인.
- Nginx 설정검사·원복, backend/frontend 적정 회귀. 실실행 전에는 기능 검증 PASS로 보고하지 않는다.

이번 실행은 현재 화면200/API403·서버 설정·코드 검토까지만 완료했다. 신규 HTTP 로그인·취향·추천 테스트는 하지 않았다.

## 변경 파일과 커밋 메시지

실제 변경은 이 검토 기록과 docs/work-log/README.md의 링크뿐이다.

```text
채점용 HTTP 환경의 보안 위험과 설정 분리 방안 검토
```
