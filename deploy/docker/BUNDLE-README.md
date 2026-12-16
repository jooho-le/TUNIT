# TUNIT Docker 이미지 실행 패키지

Linux AMD64용 React/Nginx·Spring·도구·PostgreSQL 이미지가 들어 있습니다. Docker Engine/Desktop와 Compose V2 이상이 필요합니다. 호스트 Java·Node.js·PostgreSQL이나 별도 API 키는 필요하지 않습니다. 최초 실행 때 비밀번호와 전용 DB를 생성합니다. 패키지에는 계정 비밀번호·DB 데이터·개인키가 없습니다.

## 실행

압축 해제한 이 디렉터리에서 실행합니다.

```sh
sh start.sh
```

브라우저: **http://localhost:18080**. 포트가 사용 중이면 `TUNIT_HTTP_PORT=18081 sh start.sh`로 실행하고 해당 포트로 접속합니다. 다른 TUNIT Docker 프로젝트가 이미 실행 중이라면 기존 프로젝트를 먼저 확인하거나 `COMPOSE_PROJECT_NAME=tunit-grading TUNIT_HTTP_PORT=18081 sh start.sh`처럼 별도 프로젝트를 사용합니다.

이미지 SHA-256 검증 → 이미지 load → 빈 DB의 Flyway V1~V5 → 검수 음악7명/50곡·태그8/8 → Spring → 가상 시연 계정2개 → 웹 순으로 시작합니다. 이미지 파일에서 시작하므로 실행 중 이미지 다운로드나 소스 빌드가 필요하지 않습니다. 외부 사진 서버 접근이 막혀도 가입·취향·추천 기능은 동작합니다.

## 계정과 채점

직접 회원가입하거나 아래 명령으로 **이 환경에 새로 생성된 가상 시연 계정**을 터미널에서 확인합니다. 출력에는 테스트 비밀번호가 있으므로 공개 저장소에 복사하지 않습니다.

```sh
TUNIT_IMAGE_TAG=linux-amd64 docker compose -f compose.yaml -f compose.amd64.yaml run --rm --no-deps demo cat /run/secrets/demo/accounts.json
```

두 계정은 일반 창과 시크릿 창처럼 쿠키가 분리된 창에서 로그인합니다. 초기 시연 계정은 취향 COMPLETE·공개 상태입니다. 직접 가입한 계정은 아티스트5명·곡10곡·장르/무드 각1~3개를 저장하고 **취향 공개**를 켜야 상대의 사람 찾기에 표시됩니다.

실제 HTTP 통합 검사(가상 계정2개 추가 생성):

```sh
TUNIT_IMAGE_TAG=linux-amd64 docker compose -f compose.yaml -f compose.amd64.yaml --profile verify run --rm --no-deps verify
```

10개 그룹의 `PASS`와 최종 `success: true`를 확인합니다. 가입/로그인·취향·비공개 제외/양방향 추천·CSRF403·발신자403·수신자 수락·대화·공동 목록·피드·로그아웃을 검사합니다.

## 상태 확인·종료·재실행

```sh
TUNIT_IMAGE_TAG=linux-amd64 docker compose -f compose.yaml -f compose.amd64.yaml ps -a
TUNIT_IMAGE_TAG=linux-amd64 docker compose -f compose.yaml -f compose.amd64.yaml logs --tail 80 backend seed demo
TUNIT_IMAGE_TAG=linux-amd64 docker compose -f compose.yaml -f compose.amd64.yaml stop
sh start.sh
```

정지·재실행 시 named volume의 DB·UUID·취향·비밀번호를 보존합니다. 데이터와 비밀값 볼륨은 함께 보관해야 합니다. `down -v`는 모든 해당 데이터를 지우므로 일반 종료에 사용하지 않습니다. 실행 시 다른 프로젝트 이름을 사용했다면 이후 명령에도 같은 `COMPOSE_PROJECT_NAME`을 지정합니다.

## 범위

웹은 이 컴퓨터의 `127.0.0.1`에만 노출되고 DB·Spring 포트는 외부에 공개하지 않습니다. 로컬 HTTP 전용 프로필이며 BCrypt·세션·접근 권한·CSRF를 유지합니다. 실제 개인정보·다른 서비스의 비밀번호는 입력하지 않습니다. 공개 JCloud 운영 설정은 포함하거나 수정하지 않습니다.

외부 실시간 음악 검색과 AI 호출은 기본 OFF입니다. 검수 카탈로그는 네트워크 없이 초기화됩니다. 권리를 확인하지 못한 앨범 표지50곡은 기존 기본 아트이며, 아티스트 사진6명은 외부 이미지 호스트 상태에 영향을 받습니다.

본 패키지는 Linux AMD64용입니다. Apple Silicon에서 실행하면 에뮬레이션을 사용합니다. ARM64 네이티브 소스 빌드는 저장소의 기본 `compose.yaml`로 실행합니다. 교수자가 별도로 지정한 이미지·레지스트리·제출 형식은 확인이 필요합니다.
