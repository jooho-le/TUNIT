# Docker 이미지 파일 위치와 README 실행 안내

## 요청

완성된 과제용 Docker 이미지 파일의 위치를 안내하고 루트 README에 실행 방법을 명확하게 적는다.

## 변경 내용

- 루트 README의 Docker 안내 첫 부분에 실제 tar 파일명·상대 경로·크기·Linux AMD64/Apple Silicon 실행 차이를 추가했다.
- tar 파일을 받은 컴퓨터에서 압축 해제 → 폴더 이동 → `sh start.sh` → localhost:18080 접속 순서를 명시했다.
- 포트 충돌/다른 프로젝트와의 분리, 패키지용 시연 계정 확인, 데이터 보존 종료/재실행 명령을 정리했다.
- 이미지 파일 실행과 저장소 소스 빌드의 명령 실행 위치를 구분하고, 이미지 파일은 Git에서 제외된 숨김 `.preview` 폴더에 있어 별도로 전달해야 함을 설명했다.

파일: `README.md`, 이번 기록, `docs/work-log/README.md`.

## 실제 파일

`/Users/leejooho/Developer/TUNIT/.preview/docker-assessment-2026-12-16/submission/tunit-docker-linux-amd64.tar`

354,591,744바이트(약338MiB). 현재 파일의 SHA-256을 계산해 2026-12-16 실제 실행 검증 기록과 일치함을 확인했다. 외부 tar 안에 `start.sh`, `compose.yaml`, `compose.amd64.yaml`, `images.tar.gz`, `SHA256SUMS`, `README.md`, `deploy/docker/init-db.sh`가 존재한다.

## 검증과 범위

- PASS: 현재 이미지 파일 존재·크기·SHA-256 일치, tar 내부 필수 실행 파일 존재.
- PASS: README 명령을 현재 실행 스크립트/패키지 파일명과 대조, 셸 문법·문서 링크·diff 공백 검사.
- 이번에는 문서만 변경했다. Docker 이미지 재생성·서버 시작/재시작·실제 앱 재검증·커밋·푸시·배포는 수행하지 않았다. 과거 실제 실행 결과는 [Docker 검증 기록](../verification/2026-12-16/docker-summary.json)을 참조한다.

## 한국어 커밋 메시지

```text
Docker 이미지 파일 위치와 실행 절차 README 정리
```
