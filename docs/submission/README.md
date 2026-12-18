# 촬영·최종 제출 준비

2026-12-08 최신 코드 `06ce60d8b38d79a211ee52103f014aafbf476089`를 JCloud에 배포했다. 공개 주소는 **http://s.jedutools.io:23107/** 이고 V1~V5·22개 도메인 테이블·55개 API다. 실제 외부 Chrome13그룹 PASS와 기존 데이터/운영 환경 보존을 확인했다. [실제 증거](../verification/2026-12-08/jcloud-final-submission.json)를 따른다.

2026-12-18에는 동일한 앱 소스를 dev4a99f77로 재배포하고 채점 기한을2027-01-15까지 연장했다. 기존 계정/DB/보호를 보존하고 실제 Chrome8그룹을 확인했다.12/8의 전체13그룹 검증과 구분한다. [연장 근거](../verification/2026-12-18/assessment-extension.json).

## 이미 완료한 항목

- 백엔드218·프론트128 회귀/빌드 및 생성 타입 검사.
- 사전 DB 백업0600, 새 릴리스 빌드/설치, Nginx 검사, systemd 실행/자동 시작.
- 기존 채점14개 테이블의 모든 원래 행·기존 prod 데이터/설정/PID/릴리스/Secure=true 보존. 검증 후 새 합성 계정의 행을 제외하고 원본 지문이 동일하다.
- 외부 가입/로그인·아티스트/곡 검색·5명/10곡/태그 저장·분석·추천·관심 수락·팔로우·대화·공동 목록·피드/댓글/좋아요·초대 비교·새로고침·모바일·보호/로그아웃.
- 최신 실제 배포 캡처와 결과를 반영한 보고서·README·AI/검증 자료.

## 이제 사용자가 마무리할 항목

1. [촬영 대본](video-script.md)으로 본인이 설명하는 **1~3분 영상**을 촬영한다. 정상 흐름·대표 예외·관련 코드·DB 반영 설명을 포함한다.
2. 최신 문서/PDF를 검토해 커밋·푸시하고 **그 최종 SHA**를 확인한다. main은 빈 기준선이므로 제출 URL에는 `https://github.com/jooho-le/TUNIT/tree/dev`를 쓴다.
3. 아래 양식으로 LMS 정보를 채우고 같은 PDF를 첨부한다. 이름·학번·계정 비밀번호·영상 링크는 사용자가 입력한다. 영상 링크의 교수 열람 권한과 제출 완료를 확인한다.
4. 채점 서비스 이용 기한 **2027-01-15 23:59:59 KST**가 실제 채점 기간을 덮는지 확인한다. 12/18 승인된 기간으로 프론트/서버를 함께 갱신했다.

마감은 과제 공지 기준 **2026-12-18 23:59 KST**다. 영상 촬영/LMS 제출 완료로 표시한 적은 없다. 코드 배포 기준 SHA와 후속 문서 커밋을 포함한 최종 제출 SHA는 구분한다. 문서만 변경했다면 같은 코드 배포를 다시 할 필요는 없지만 제출란과 보고서에 차이를 설명한다. 이후 코드/설정을 바꿨다면 재검증·재배포한다.

## Docker 실행 자료

소스에서의 실행: 저장소 루트에서 `docker compose up --build -d --wait --wait-timeout 300`, 접속 주소는 **http://localhost:18080**이다. JCloud 공개 서비스와 별도 DB/세션/가상 계정을 사용한다. [실행·검사·정지·이미지 제출 안내](../../deploy/docker/README.md).

Linux AMD64 이미지 패키지는 `sh deploy/docker/export-assessment.sh .preview/docker-submission`으로 생성한다. 결과 `.preview/docker-submission/tunit-docker-linux-amd64.tar`에는 이미지4종·Compose·초기화·README·실행 스크립트가 들어 있고 비밀번호/DB 데이터는 포함하지 않는다. 받는 컴퓨터에서 해제 후 `sh start.sh`로 실행한다. 생성 파일은 Git에 올리지 않으며 LMS의 파일 크기/제출 형식과 별도로 대조한다.

교수가 수업에서 언급한 특정 이미지명·레지스트리·전달 형식은 아직 제공되지 않았다. 범용 Docker 실행을 검증한 사실과 교수의 미제공 환경에서의 실행 보장은 구분한다. Docker 관련 파일을 포함한 최종 커밋·푸시와 이미지 전달은 제출 전에 마무리해야 한다.

## 시연/채점 계정

- 기존 `grader-a@example.test`, `grader-b@example.test` 계정·비밀번호·취향은 보존했다. 운영자는 SSH에서 `/etc/tunit/assessment-accounts.json`을 안전하게 확인해 LMS 지정란에 비밀번호를 전달한다.
- 이번 실제 검증/촬영용 **시연 리스너 A/B**도 준비했다. 이메일·비밀번호는 로컬 `.preview/submission-final-2026-12-08/demo-accounts.local.json`(0600)에만 보관한다. A/B는 취향 COMPLETE·공개 상태이고, 검증 종료 후 현재 연결0/과거 수락 이력1이라 새로운 관심 요청을 보낼 수 있다.
- 비밀번호·세션/CSRF 토큰·SSH 키를 영상·GitHub·Notion에 넣지 않는다. HTTP에서는 합성 데이터와 전용 비밀번호만 사용한다.
- A/B는 서로 다른 브라우저 프로필 또는 서로 쿠키를 공유하지 않는 두 컨텍스트에서 로그인한다. 같은 일반 창의 탭2개는 한 세션을 공유한다.

## 촬영용 DB 조회 실행

저장소 루트에서 다음 명령을 실행한다. 기본 예시는 기존 가상 채점 계정이며, 촬영용 A/B를 쓰면 `demo_email_a`, `demo_email_b`만 보호 파일에서 확인한 **가상 이메일**로 바꾼다. 비밀번호는 필요하지 않다. SSH 키와 DB 관리자 권한은 서버에서만 사용한다.

```sh
ssh -i ~/.ssh/tunit-key.pem -p 13107 ubuntu@s.jedutools.io \
  "sudo -u postgres psql -X -d tunit_assessment -v ON_ERROR_STOP=1 -v demo_email_a=grader-a@example.test -v demo_email_b=grader-b@example.test" \
  < docs/submission/demo-db.sql
```

조회는 읽기 전용 트랜잭션으로 실행하고 마지막에 ROLLBACK한다. 화면에서 두 시연 계정의 새 관심 요청을 수락한 직후 실행하면 `ACCEPTED`와 `currently_connected=true`를 함께 볼 수 있다. 이번 최종 검증 종료 상태는 의도적으로 연결을 해제해 `currently_connected=false`다. 이 SQL 자체가 상태를 바꾸지는 않는다.

## LMS에 붙여 넣을 양식

```text
이름: [본인 입력]
학번: [본인 입력]
수행 형태: 개인(1인)
GitHub: https://github.com/jooho-le/TUNIT/tree/dev
최종 제출 커밋 SHA: [최종 문서까지 커밋·푸시한 후 git rev-parse HEAD 값]
현재 배포 코드 SHA: 4a99f77a3967da8e97af52af3199243d9304742c
JCloud: http://s.jedutools.io:23107/
테스트 A: [이메일 / 비밀번호를 LMS 비공개 지정란에 입력]
테스트 B: [이메일 / 비밀번호를 LMS 비공개 지정란에 입력]
계정 역할: A는 요청 발신자, B는 수신자. 수락 후 양쪽이 대화·공동 목록 사용.
확인 순서: 로그인 → 내 취향/추천 → 관심 요청 → B 수락 → 연결/대화/공동 목록 → 피드
영상: [1~3분 영상 링크 / 교수 열람 권한 확인]
보고서: docs/report.pdf와 동일한 파일 첨부
알려진 제한: 합성 계정 전용 HTTP, 승인 곡 표지0/50, 외부 live/AI 기본 OFF.
채점 이용 기한: 2027-01-15 23:59:59 KST(2026-12-18 연장 완료)
```

## 실제 공개 브라우저 검사를 다시 실행할 때

`scripts/verification/jcloud-submission.cjs`는 **운영자가 수동으로 호출할 때만** 공개 채점 환경에 가상2계정을 만든다. 기존 사용자를 초기화하거나 삭제하지 않는다. 이미 사용한 출력 폴더의 계정 파일을 덮어쓰지 않고 중단한다. 계정이 추가되므로 단순 영상 촬영을 위해 반복 실행할 필요는 없다.

설치된 Playwright·Chrome이 필요하며 기본 모듈을 찾지 못하면 `TUNIT_PLAYWRIGHT_MODULE`, Chrome 경로는 `TUNIT_CHROME_PATH`로 지정한다.

```sh
node scripts/verification/jcloud-submission.cjs --help
TUNIT_VERIFY_SOURCE_SHA=4a99f77a3967da8e97af52af3199243d9304742c \
TUNIT_ASSESSMENT_EXPIRES_AT=2027-01-15T14:59:59Z \
node scripts/verification/jcloud-submission.cjs
```

이 명령의 source SHA는 설치된 릴리스의 `baseCommit`과 맞춰야 한다. 공개 브라우저 검사만으로 SHA나 원래 데이터 보존을 증명하지 않으므로 이번에는 별도로 SSH의 배포 메타데이터·DB 지문과 비교했다. 기존 운영 DB에 테스트를 연결하지 않는다.
