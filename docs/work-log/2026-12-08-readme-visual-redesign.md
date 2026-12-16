# README 시각 구성 개편

## 요청과 기준

A2A-agent-company README처럼 이미지·아키텍처를 사용해 TUNIT 소개를 꾸미되 그대로 복제하지 않는다. GitHub 연결 도구로 참고 저장소 README와 hero.svg를 읽어 배너/기술 배지/사용 흐름/구조/실행 안내의 계층을 확인했다. 시각 자료와 문구는 TUNIT 기존 디자인과 코드로 새로 구성했다.

시작 시 dev/origin-dev, HEAD `5ed6305` 및 미커밋 변경 없음 확인. 기존 코드·데이터·환경설정·보고서는 유지한다.

## 변경

- 루트 README: 표지 → 소개/기능 카드 → 실제 화면 갤러리 → 사용 흐름 → 아키텍처 → 스택/검증 → 실행 → 채점/문서 순서로 재구성.
- 기존 노랑/차콜/보라·이탤릭 워드마크·궤도·파형 기반 자체 SVG6개. 참고 저장소의 이미지/캐릭터/문구 복제 없음.
- 실제 화면4장과 모바일 화면 링크는 기존 검증 캡처를 그대로 재사용. 공개 핵심 버전과 최신 로컬 확장 검증을 명시.
- 실행·DB 생성·manifest 적재·이미지 허용 호스트·HTTP 모드 명령을 보존하고 긴 내용은 details로 접어 읽도록 구성. 데이터/권리 제한과 채점 보안 조건 유지.
- 이미지 출처/편집 방법: `docs/assets/readme/README.md`. 표준 라이브러리 생성기: `scripts/build-readme-assets.py`.

## 실제 변경 경로

- README.md
- docs/assets/readme/{README.md,cover.svg,feature-taste.svg,feature-discover.svg,feature-connect.svg,journey.svg,architecture.svg}
- scripts/build-readme-assets.py
- docs/work-log/README.md
- docs/work-log/2026-12-08-readme-visual-redesign.md

## 검증

| 검사 | 결과 |
| --- | --- |
| 로컬 링크·이미지 대상 | 누락0 |
| 로컬 Chrome의 GitHub 유사 Markdown 미리보기 | 이미지16개 로드·목차6개 대상 PASS |
| SVG6개 | XML·외부 이미지/스크립트/foreignObject 없음·문자 경계 PASS |
|1320px /390px | 페이지 가로 넘침 없음, 명암 테마/갤러리/구조도 시각 확인 |
| 생성기 문법·git diff --check | PASS |

미리보기는 `.preview/readme-2026-12-08/index.html` 및 해당 폴더의 PNG/검사 JSON이다. 배포·앱 서버 실행 없이 file URL로 문서만 렌더링했다. README 작업이므로 기존 백엔드218/프론트128 테스트를 재실행하지 않았고, README 수치는2026-12-08의 기존 검증임을 표시했다. 실제 GitHub 게시 렌더링은 아직 확인하지 않았다.

## 커밋 메시지

프로젝트 소개 배너와 화면·아키텍처로 리드미 개편

커밋·푸시·병합·배포는 수행하지 않았다.
