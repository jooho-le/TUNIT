# 문서 안내

[프로젝트 README](../README.md) · [현재 디자인 기준](design/figma-implementation-review.md) · [작업 원칙](../AGENTS.md)

현재 동작과 향후 설계를 구분해서 읽기 위한 문서 목록이다. 구현 상태는 아래 표, 구체적인 검증 근거는 [검증 기록](test-results.md)을 기준으로 확인한다.

## 현재 구현 상태

| 영역                   | 상태                                                            |
| ---------------------- | --------------------------------------------------------------- |
| 프론트 P0 흐름 | 기존 로컬 UI + Spring 계약에 맞춘 HTTP 어댑터·입력/네트워크 복구 |
| 랜딩                   | Freshman 인트로·큰 서비스 설명·확대 헤드셋·노랑 CTA·4개 소개 구현 |
| 가독성·행동 구분        | 본문 17~18px·큰 버튼·한글 메뉴·노랑/보라 핵심 카드·선명한 선택 상태 |
| Figma 디자인 반영 | 로컬 추출 49상태·공통 토큰/버튼·원본 SVG23개·화면별 크기/색상/정렬 반영 |
| 전체 화면 스플래시 | 앱 시작/새로고침 시 약4.5초·취향/음악/사람/브랜드4컷, 내부 이동 반복 없음 |
| P1 팔로우·공유         | 로컬 UI 구현, 실제 팔로우 API 미연동                            |
| P2 채팅·공동 목록·피드 | 경로·연결 확인·준비 안내만 제공                                 |
| Spring·PostgreSQL | 14개 테이블·V1/V2/V3·34개 API. 실제 개발 DB/HTTP에서 사진6명·검색·5/10 저장 확인 |
| 외부 음악 | 실제 개발 DB7명/50곡·사진6명 표시. 승인 커버0/50·태그0으로 전체 E2E는 미완료 |
| 검색·오류 복구 | 400ms 서버 검색·명시적 live/resolve·응답 유실 GET 확인·실제 세션/CSRF/CORS 검증 |
| JCloud | prod env/systemd/로그/Nginx 템플릿 준비, 실제 인프라/TLS 적용 미완료 |
| 최신 검증 | 12/5 백엔드191·프론트115 PASS·실제 Chrome10그룹 PASS(임시DB/공급자fixture). Nginx/JCloud·독립timeout 통계는 BLOCKED |

## 개발과 명세

| 문서                                | 확인할 내용                                  |
| ----------------------------------- | -------------------------------------------- |
| [개발 가이드](development.md)       | 설치·명령·로컬 테스트 계정·환경변수·API 전환 |
| [운영 검증 상세](operations-verification.md) | Notion Codex 개발7개·실제 HTTP/브라우저·성능 실측·미완료 범위 |
| [브랜치 운영](git-workflow.md)      | 작업 브랜치 → dev → main 흐름                |
| [화면 지도](screens.md)             | S01~S27 경로, 보호 화면, 랜딩 실제 동작      |
| [아키텍처](architecture.md)         | 폴더 책임·어댑터·저장소·유사도·백엔드 경계   |
| [백엔드 설계 비교](backend-design-review.md) | 초기 3문서 대조 이력; 현재 결과는 26문서 대조 참고 |
| [추가 API 검토](backend-api-gap-review.md) | 누락했던 3문서 대조·승인한 정책·경로별 구현/보류 |
| [외부 음악 설계 대조](external-music-implementation-review.md) | 공급자/권리 경계·EXT-01~16의 실제 검증과 미완료 |
| [외부 음악 장애 대응](external-music-resilience-review.md) | HTTP/DNS/TLS 진단·공급자 분리·오프라인 시드/UUID 재사용·최신 실제 결과 |
| [관리자 음악 적재](../backend/catalog/README.md) | manifest·기본 dry-run·명시 apply·검수/중복/속도 제한 |
| [API 계약](api-spec.md)             | 요청 경로·응답·세션/CSRF·미확정 API          |
| [상태 규칙](state-transitions.md)   | 관심 요청과 초대의 허용 행동·실패·승인 정책  |
| [DB 설계 초안](erd.md)              | 관계·제약의 제안, 실제 스키마와의 차이       |
| [요구사항 원문](requirements.md)    | 현재 필터 26문서·기존 출처와 범위 해석          |
| [백엔드 안내](../backend/README.md) | Spring P0·검증 명령·남은 범위       |
| [실행·배포·로그 안내](../deploy/README.md) | 격리 검증·private env·systemd/Nginx·보관·조회와 실제 적용 전제 |

현재 26개 문서별 구현/보류 근거는 [Notion 대조](notion-p0-implementation-review.md)에 있다.

## 디자인과 기록

| 문서                                             | 확인할 내용                              |
| ------------------------------------------------ | ---------------------------------------- |
| [현재 디자인 기준](../DESIGN.md)                 | 사용자 지정 3색·현재 구성·모션·원본 위치 |
| [전체 화면 디자인 보드](../frontend/design/README.md) | 단일 HTML 보기·49개 상태·Figma 반입 방법 |
| [이미지 생성 기록](design/hero-art-direction.md) | 사용 자산·원본·생성/수정 프롬프트        |
| [검증 기록](test-results.md)                     | 최신 실행 결과·T01~T44 대응·검증 한계  |
| [작업 기록](work-log/README.md)                  | 날짜별 변경·검증·커밋 메시지             |

디자인 참고 원본은 `design/references/`, 날짜별 이력은 `work-log/`에 보관한다. 현재 상태를 설명하는 문서에는 대화 과정이나 임시 오류 로그를 반복해서 추가하지 않는다. 변경 이력은 작업 기록에 남긴다.

- [아티스트 사진 명세 변경 대조](artist-photo-implementation-review.md): V3·API·React·실사진6명/커버0곡·출처·HTTP 검증 범위.

- [실제 개발 DB·HTTP 이미지 검증](live-http-media-verification.md): 현재7명/50곡·사진6명 Network200·표지0·태그0 및 남은 범위.

- [12월1일 실시간 검색 백엔드 정본 대조](live-search-design-review.md) · [4개 API/설정/프론트 연결 계약](../backend/catalog/live-search.md).

곡 표지의 실제 후보·사용권·ART-01~12/FALL-18~24 판정은 [P0 표지 검수](artwork-source-review.md)를 따른다.
