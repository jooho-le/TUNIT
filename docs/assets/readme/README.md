# TUNIT README 시각 자료

프로젝트의 기존 `#FFF21A`·`#171717`·`#A66BFF`, 이탤릭 워드마크와 궤도/음악 파형을 README에 맞게 다시 구성했다. 제품 원본 이미지와 프론트 코드는 변경하지 않는다.

| 파일 | 용도 |
| --- | --- |
| [cover.svg](cover.svg) | TUNIT 타이포와 궤도 모티프의 표지 |
| [feature-taste.svg](feature-taste.svg) | 레코드·취향 카드로 취향 선택 소개 |
| [feature-discover.svg](feature-discover.svg) | 겹치는 궤도로 공통 취향 발견 소개 |
| [feature-connect.svg](feature-connect.svg) | 파형·대화로 연결 경험 소개 |
| [journey.svg](journey.svg) | 선택 → 발견 → 연결 → 함께 듣기 |
| [architecture.svg](architecture.svg) | 최신 코드의 React/프록시/Security/Spring/JPA/PostgreSQL·공급자·CLI·Flyway 구성 |

## 갱신과 출처

- 편집 가능한 벡터 원본이다. `python3 scripts/build-readme-assets.py`를 저장소 루트에서 실행해 동일하게 생성한다. Python 표준 라이브러리만 사용한다.
- 외부 폰트·링크 이미지·JavaScript·foreignObject 없이 SVG의 기본 도형/텍스트만 사용한다. GitHub SVG 표시를 고려했다. 새로운 실제 제품 사진이나 가짜 UI는 생성하지 않았다.
- 표지와 기능 그래픽은 소개용 추상 도형이다. 실제 화면은 [기존 캡처](../../report-assets/README.md)를 그대로 참조한다. 첫 화면은 기존 공개 버전, 대화·공동 목록·피드는 실제 로컬 HTTP 검증 화면이다.
- 구조/배치는 [A2A-agent-company README](https://github.com/jooho-le/A2A-agent-company/blob/main/README.md)의 시각적 계층을 참고했다. 해당 저장소의 SVG·이미지·캐릭터·문구를 복사하지 않았다.
- 구조도는 실제 [아키텍처 문서](../../architecture.md), `backend/build.gradle`, `frontend/package.json`, [OpenAPI](../../../contracts/backend-foundation.openapi.json)에 맞췄다. 외부 공급자 연결은 기본 OFF, dev와 공개 JCloud 모두06ce60d 기준 V5/55개 API다. 최신 실제 배포 증거는 docs/verification/2026-12-08/jcloud-final-submission.json에 있다.
- 기술 배지는 Shields.io를 사용하며 React/TypeScript/Vite/Spring Boot/PostgreSQL의 로고를 해당 기술 표시에 활용한다. 재배포/외부 서비스 접근을 보장하는 배지는 아니다.

2026-12-08: 로컬 GitHub 유사 Markdown 렌더링에서 이미지16개·목차6개 로드/대상 확인, SVG6개 XML/문자 경계,1320px/390px 및 명암 테마를 검수했다. 실제 GitHub 게시 후 렌더링은 커밋·푸시 후 별도 확인한다.
