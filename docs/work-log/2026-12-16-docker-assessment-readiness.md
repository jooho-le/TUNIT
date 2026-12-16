# Docker 채점 환경 준비 여부 확인

## 요청

교수가 Docker 이미지로 실행되지 않으면0점이라고 설명했다는 추가 정보에 따라 현재 TUNIT의 제출 준비 상태를 확인한다.

## 실제 확인

- 현재 저장소에는 Dockerfile·Compose 설정·.dockerignore가 없다. JCloud는 Java/Spring·Node/Vite 빌드·PostgreSQL·Nginx·systemd를 직접 구성한 배포다.
- README의 로컬 실행 조건은 Java21·Node20.19이상·PostgreSQL16 개발 도구 및 별도 DB/환경변수다. 교수 지정 이미지에서 이 조건과 초기 데이터 적재·HTTP 실행이 재현되는지는 검증하지 않았다.
- 제공된 Term_Project_안내문.pdf를 현재 원본에서 다시 읽었다.8쪽이며 Docker/도커/컨테이너와 명시적인0점 규정은 없다.2쪽은 기술 선택 자유,6쪽은 JCloud 배포와 재현 가능한 README,7쪽은 제출물을 규정한다.
- 수업 폴더의 실습3/과제안내.html에는 “텀프로젝트의 Docker 제출·TA 실행 검증과는 별도 실습입니다”라는 언급이 있다. 텀프로젝트의 별도 Docker 지침이 있을 가능성은 있으나, 이 실습의 nginx 예제를 TUNIT의 최종 채점 명세로 사용하지 않는다.
- 교수 지정 이미지의 이름/태그·공식 최종 공지·실제 실행 명령은 아직 확보하지 못했다.

## 판단

Docker 환경에서의 실행이 추가 필수 조건이라면 현재는 충족을 보증할 수 없다. 자체 Docker 이미지 제출을 요구한다면 관련 구성도 미비하다. 교수 제공 이미지에서 README로 실행하는 방식이라면 자체 Dockerfile이 필수라고 단정할 수 없지만, 해당 환경의 재현 검증은 필요하다.

기존 JCloud/로컬 검사 통과를 Docker 실행 성공 또는0점 위험 없음으로 보고하지 않는다. 정확한 추가 공지와 이미지 이름을 확인한 뒤 그 기준으로 빌드·DB 초기화·실제 브라우저 핵심 기능을 확인해야 한다.

## 범위와 변경 파일

이번에는 자료와 저장소를 읽고 점검 결과만 기록했다. Docker 설치/기동·이미지 다운로드·컨테이너 실행·서버 재시작·배포·환경변수 변경·Git 게시를 하지 않았다. 이전 촬영 대본·진단 기록 등의 미커밋 변경은 보존했다.

- `docs/work-log/2026-12-16-docker-assessment-readiness.md`
- `docs/work-log/README.md`

검사: 저장소 Docker 관련 파일 검색·README/Gradle 환경 대조·현재 PDF 원문 재추출·실습 안내 확인·`git diff --check` PASS. Docker 빌드/실행은 미실행이다.

## 한국어 커밋 메시지

```text
Docker 채점 환경의 실행 준비 여부와 확인 필요 사항 기록
```
