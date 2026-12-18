# 채점 서비스 기한을2027-01-15까지 연장

## 요청과 승인

사용자가 “응 그날까지 연장해주라”로2027-01-15 23:59:59 KST까지의 채점 서비스 연장을 승인했다. SSH와 해당 채점 환경 재배포를 이 범위에서 수행했다. Git 커밋/푸시·운영 prod 변경·기한 검증 제거·자동 갱신은 하지 않았다.

## 실제 적용

- 기존 기한:2026-12-21 23:59:59 KST.
- **새 기한:2027-01-15 23:59:59 KST =2027-01-15T14:59:59Z**.
- 주소:http://s.jedutools.io:23107/.
- 배포 소스:GitHub dev/로컬 HEAD 모두 `4a99f77a3967da8e97af52af3199243d9304742c`.
- 새 릴리스:`20261218T085010-assessment-4a99f77`.
- 기존 `redeploy.sh`로 프론트의 VITE 기한과 서버 환경변수를 같은 값으로 빌드·적용했다. 기존 코드/설정 변경 검사와31일 이내 미래 기한 검사를 그대로 통과했다. 변경을 숨기거나 검사를 우회하지 않았다. 기존 미커밋 제출 점검 기록·루트 안내 PDF는 보존했다.
- 채점용 Nginx/API만 기존 절차로 갱신했다. 운영 prod PID/릴리스/환경, DB·비밀번호·사용자 UUID/취향·인증/권한/CSRF 정책과 기존 디자인은 그대로 유지했다. 앱 소스는 변경하지 않았다.

## 백업과 데이터 보존

재배포 전 `/var/backups/tunit-assessment/extension-20261218-jan15`에 DB dump113,315바이트와 채점 env/Nginx/unit/배포 메타데이터를 보존했다. 디렉터리0700·파일0600. 설치기도 별도 사전 DB dump/env 백업을 만들었다. 기존 데이터의 원문은 외부로 출력하지 않고 서버 내부에서 행 해시 다중집합을 비교했다.

- 채점 DB:도메인22테이블+Flyway, **기존7계정과 모든 원래 행 보존 PASS**.
- 운영 DB:도메인14테이블+Flyway, **전체 행 동일 PASS**.
- prod PID `99727`·current 릴리스·prod env/unit·Nginx 내용·기존 테스트 자격증명 파일 동일 PASS.
- 채점 env는 만료 시각을 제외한 모든 키/값 동일 PASS.
- PostgreSQL5432·prod8080·채점8081은 loopback만 listen. 기존 네 서비스 active.
- 기존 테스트 계정/비밀번호/취향을 초기화하거나 새 사용자를 생성하지 않았다. 재시작으로 기존 메모리 로그인 세션은 다시 로그인해야 할 수 있다.

## 실제 검증

| 항목 | 결과 |
| --- | --- |
| 원격 TypeScript/Vite·bootJar 빌드 | PASS |
| Nginx 문법·새 릴리스 readiness·기존 계정 확인 | PASS |
| 실제 외부 Chrome E01:배포 메타데이터의 새 기한 | PASS |
| E02:기존2계정 UI 로그인·격리 세션·COMPLETE | PASS |
| E03:기존5명/10곡 조회·실제 내 취향·새로고침 유지 | PASS |
| E04:양측 사람 찾기 화면·상호 추천 | PASS |
| E05:CSRF 없는 변경403·다른 Origin403 | PASS |
| E06:브라우저 Date.now를12/22로 가정해 로그인 | PASS |
| E07:브라우저 Date.now를1/16로 가정해 HTTP 전송 차단 | PASS |
| E08:양측 UI 로그아웃·auth/me401 | PASS |
| 기존 행/운영 환경/자격증명 보존 | PASS |

JS 오류0·예상 밖500응답0이다. 미래 날짜 검사는 **브라우저 Date.now만 바꾼 검증**이며 서버 시계는 변경하지 않았다. 실제1월의 시간을 기다린 검증으로 표현하지 않는다. 기존218/128 전체 회귀는 이번에 재실행하지 않았고 날짜 설정 변경에 필요한 실제 접속/보호를 검증했다.

[실제 배포·DB·브라우저 결과](../verification/2026-12-18/assessment-extension.json).

## 문서와 보고서

현재 README·채점 배포 안내·제출 양식·문서 인덱스·검증 기록에 새 기한과 현재 배포 SHA를 반영했다. 과거 작업 기록/실행 증거는 당시 상태로 보존했다.

보고서는 현재 운영 기간만 갱신했고 과거12/8의 기능 검증 기준일/13그룹·218/128 결과를 유지했다.12/18의 기한 갱신/8그룹은 별도 기재했다. 기존 보고서 HTML/PDF/생성기는 `.preview/assessment-extension-2026-12-18/report-before/`에 보존했다. 재생성한 PDF12쪽의 페이지 경계·로컬 이미지와 전체12쪽 모아보기, 변경 페이지9/12의 한글/기한/줄바꿈을 확인했다.

[현재 PDF 검수](../verification/2026-12-18/assessment-extension-report-qa.json).

## 생성·수정 파일과 제한

- `README.md`, `docs/README.md`, `docs/submission/README.md`, `deploy/jcloud/assessment/README.md`.
- `docs/test-results.md`, `docs/report-verification.md`, `docs/report.html`, `docs/report.pdf`, `scripts/build-report.py`.
- `docs/verification/2026-12-18/assessment-extension.json`, `assessment-extension-report-qa.json`.
- 이번 기록과 `docs/work-log/README.md`.

셸/생성기 문법·JSON/문서 링크·diff 공백·실제 비밀값 비포함 검사 PASS. 계정 파일은 로컬 Git 제외0600으로만 사용했고 공개 증거에 비밀번호/쿠키/CSRF 원문을 넣지 않았다. 기존 Docker 이미지/로컬 개발 DB는 변경하지 않았다. 교수 PC·영상 촬영·LMS 제출은 수행하지 않았다. 이번 문서 변경은 아직 커밋/푸시하지 않았다.

## 한국어 커밋 메시지

```text
채점 서비스 기한을 2027년 1월 15일까지 연장하고 검증·문서 갱신
```
