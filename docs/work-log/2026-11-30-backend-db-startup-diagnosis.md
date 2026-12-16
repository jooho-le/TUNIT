# Spring 시작 실패: DB 환경변수/개발 DB 확인

날짜: 2026-11-30. 요청: 사용자가 붙여넣은 backend 실행 실패 로그 확인. 작업 위치는 backend이며 코드/환경파일/서버/Git 이력은 변경하지 않았다.

## 확인한 원인

- 사용자 명령은 Java21을 지정하고 local 프로필로 `./gradlew clean bootRun`을 실행했다. 컴파일 이후 Spring DataSource 생성 단계에서 `'url' must start with "jdbc"`로 종료했다.
- `backend/src/main/resources/application.yml`은 datasource의 url/username/password를 각각 DB_URL/DB_USERNAME/DB_PASSWORD에서 받는다. local 프로필도 DB 연결 설정은 필요하다. `.env.example`은 자동 로드되지 않는다.
- 따라서 전달한 DB_URL이 없거나 JDBC 형식이 아니거나, 다른 datasource 설정이 이를 덮어쓴 상태를 먼저 확인해야 한다. 유효한 PostgreSQL 주소 형식은 `jdbc:postgresql://호스트:포트/DB이름`이다. 첨부 로그만으로 사용자의 터미널에 실제 어떤 값이 있었는지는 확정하지 않는다.
- 별도로 현재 Mac의127.0.0.1:5432에 `pg_isready -t 3`을 읽기 전용 실행했고 `no response`를 확인했다. 샌드박스 네트워크 제한 밖에서도 같은 결과였다. 다른 포트/원격 개발 DB 유무는 미확정이다.
- PostgreSQL16.15(Homebrew)와 JDK21 실행 파일은 설치되어 있다. 설치 여부와 실제 개발 DB 기동/계정 준비는 구분한다. 앞선 임시 테스트 클러스터는 검사 후 정리된 상태다.

## 진행한 조치

- [실행 안내](2026-11-30-local-server-run-guide.md)에 DB 설정이 반드시 선행되어야 함을 추가하고, 같은 터미널에서 환경변수를 주입하는 절차를 강조했다.
- DB 비밀번호/접속 문자열 전체를 출력하거나 요청하지 않았다. 첨부 로그 전체/인증 설정을 저장소 문서에 복제하지 않았다.
- 사용자가 준비한 개발 DB가 있는지 질문했다. 준비되지 않았다면 별도의 전용 개발 DB 준비가 필요하다. 기존 DB 위치/계정을 임의 추정하거나 새 서버를 시작하지 않았다.
- 실제 변경 파일: 이 기록, `docs/work-log/2026-11-30-local-server-run-guide.md`, `docs/work-log/README.md`.

## 검증 결과·남은 사항

- 첨부 로그의 최초 원인과 application.yml/local 프로필 대조 완료.
- DB 응답 확인:127.0.0.1:5432 `no response`(종료2). PostgreSQL 버전/바이너리 위치·JDK21 경로 확인.
- 문서 링크/`git diff --check` 확인. 앱 코드 변경이 없어 backend/frontend 전체 테스트는 재실행하지 않았다.
- 실제 사용할 개발 DB와 환경변수는 미확정이다. DB 생성·기동·자격증명 변경·백엔드 재실행·브라우저 E2E는 하지 않았다. 실행 성공으로 보고하지 않는다.

## 한국어 커밋 메시지

```text
docs: Spring 시작 실패의 DB 설정 원인과 실행 전제 보완
```
