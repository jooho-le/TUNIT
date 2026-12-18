# 문서 안내

[프로젝트 README](../README.md) · [현재 디자인 기준](design/figma-implementation-review.md) · [작업 원칙](../AGENTS.md)

현재 동작과 향후 설계를 구분해서 읽기 위한 문서 목록이다. 구현 상태는 아래 표, 구체적인 검증 근거는 [검증 기록](test-results.md)을 기준으로 확인한다.

## 현재 구현 상태

공개 JCloud는 2026-12-08 코드06ce60d·V5/55개 API·외부 Chrome13그룹 검증 이력이다. 2026-12-16에는 별도 로컬 Docker ARM/AMD64 실행과 이미지 패키지를 검증했다.

| 영역 | 코드 상태 / 실제 확인 위치 |
| --- | --- |
| 인증·취향·추천·초대·관심·연결 | 구현, 격리 PostgreSQL 및 공개 JCloud 검증 이력 |
| 팔로우·대화·공동 목록·피드/댓글/좋아요 | HTTP API·화면·V5 구현/공개 배포 완료. [검증 관리](report-verification.md)에서 실제 결과 확인 |
| 디자인 | 기존 3색·타이포·라운드 유지. 확장 화면은 기존 토큰 사용 |
| DB/API | V1~V5·22개 테이블·55작업. 공개 배포도 V1~V5·22테이블·55작업 |
| 음악·이미지 | 검수 음악7명/50곡·사진6명·승인 표지0/50. 표지는 기본 아트 유지 |
| 초기 태그 | 승인 GENRE8/MOOD8을 V4로 제공. 근거 없는 음악 장르 관계 생성 없음 |
| Docker | 전용 DB 자동 초기화·ARM64/AMD64 소스/이미지 실행·각HTTP10/Chrome6 PASS. [실행/이미지 제출](../deploy/docker/README.md) · [근거](verification/2026-12-16/docker-summary.json) |
| JCloud | HTTP 채점 기능 운영, prod 분리. 기한2027-01-15 23:59:59 KST(12/18 연장 검증). HTTPS 미구성 |
| 제출 자료 | [최종 PDF](report.pdf)·[AI 활용](ai-usage.md)·[설계/검증 관리](report-verification.md). [촬영·제출 준비](submission/README.md). 영상·LMS·최종 문서 게시 후속 |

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
| [현재 DB 설계](erd.md)              | 관계·제약의 제안, 실제 스키마와의 차이       |
| [요구사항 원문](requirements.md)    | 현재 필터 26문서·기존 출처와 범위 해석          |
| [백엔드 안내](../backend/README.md) | Spring P0·검증 명령·남은 범위       |
| [실행·배포·로그 안내](../deploy/README.md) | 격리 검증·private env·systemd/Nginx·보관·조회와 실제 적용 전제 |

현재 26개 문서별 구현/보류 근거는 [Notion 대조](notion-p0-implementation-review.md)에 있다.

## 디자인과 기록

| 문서                                             | 확인할 내용                              |
| ------------------------------------------------ | ---------------------------------------- |
| [현재 디자인 기준](design/figma-implementation-review.md)                 | 사용자 지정 3색·현재 구성·모션·원본 위치 |
| [전체 화면 디자인 보드](../frontend/design/README.md) | 단일 HTML 보기·49개 상태·Figma 반입 방법 |
| [이미지 생성 기록](design/hero-art-direction.md) | 사용 자산·원본·생성/수정 프롬프트        |
| [검증 기록](test-results.md)                     | 최신 실행 결과·T01~T44 대응·검증 한계  |
| [작업 기록](work-log/README.md)                  | 날짜별 변경·검증·커밋 메시지             |

디자인 참고 원본은 `design/references/`, 날짜별 이력은 `work-log/`에 보관한다. 현재 상태를 설명하는 문서에는 대화 과정이나 임시 오류 로그를 반복해서 추가하지 않는다. 변경 이력은 작업 기록에 남긴다.

- [아티스트 사진 명세 변경 대조](artist-photo-implementation-review.md): V3·API·React·실사진6명/커버0곡·출처·HTTP 검증 범위.

- [실제 개발 DB·HTTP 이미지 검증](live-http-media-verification.md): 현재7명/50곡·사진6명 Network200·표지0·태그0 및 남은 범위.

- [12월1일 실시간 검색 백엔드 정본 대조](live-search-design-review.md) · [4개 API/설정/프론트 연결 계약](../backend/catalog/live-search.md).

곡 표지의 실제 후보·사용권·ART-01~12/FALL-18~24 판정은 [P0 표지 검수](artwork-source-review.md)를 따른다.
