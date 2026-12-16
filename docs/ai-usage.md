# AI·외부 자료 활용과 검증 기록

이 프로젝트는 **1인 프로젝트**다. 팀원별 기여도나 비율을 만들지 않는다. 개발·문서화 과정에서는 Codex와 이미지 생성 도구의 도움을 받았으며, AI가 작성한 코드를 사람이 전부 직접 작성했다고 표현하지 않는다.

## 활용 범위

| 범위 | AI·도구가 도운 작업 | 프로젝트에서 정한 제약과 확인 근거 |
| --- | --- | --- |
| 제품/화면 | 노션 요구사항 대조, 화면 흐름과 React 구현 보조 | 사용자가 지정한3색·Figma 추출 데이터·기존 디자인 보존. 원본 설계와 코드 대조 |
| 백엔드 | Spring/JPA/Flyway, DTO·오류 처리·세션/CSRF, 상태전이 구현 보조 | 세션에서 사용자 식별, 권한/중복/상태 검사는 서버에서 수행. PostgreSQL 통합 테스트로 확인 |
| 추천 | 초기 유사도 공식 구현·설명 | 사용자 승인 Artist30%/Track30%/Genre40%. 규칙 기반 계산이며 AI 추론/관계 성공 확률로 표현하지 않음 |
| 확장 기능 | 팔로우·대화·공동 목록·피드의 API/화면/검증 보조 | 승인된 접근·공개·연결 정책을 코드와 테스트로 연결. 최종 결과는 현재 검증 자료를 기준으로 확인 |
| 데이터/이미지 | 외부 음악 API·검수 manifest·이미지 연결 조사 | 메타데이터 이용과 이미지 표시권은 별도. 승인 없는 표지는 null/fallback, 가짜 권리 승인 없음 |
| 그래픽 | 헤드셋 이미지 생성/색상 편집, SVG 구성 보조 | 색상·노랑 헤드셋·보라 물감은 사용자 요구. 구체 프롬프트와 자산은 [이미지 기록](design/hero-art-direction.md) 참고 |
| 검증 | 단위/통합 테스트, Playwright 조작, DB 지문 비교·복원 확인 보조 | fixture와 실공급자·실브라우저를 구분. 실패와 수정, 미검증 범위를 작업 기록에 보존 |
| 문서 | README, API·상태/스키마 자료, 보고서 초안·PDF 생성 | 실제 실행 결과와 코드에 근거. 이름/학번·미확인 경험·인원·성과를 생성하지 않음 |

## AI 제안을 그대로 통과시키지 않은 사례

1. **앨범 표지:** 공급자 URL이 존재해도 이미지 표시권을 확인하지 못한50곡은 기본 아트를 유지했다. 후보 발견을 실제 표지 확보 성공으로 계산하지 않았다.
2. **아티스트/곡 참여자:** TheAudioDB의 전체 참여자 근거가 부족한 곡을 임의 승인하지 않았다. 검증 가능한 MusicBrainz 식별자를 교차 확인한 경우만 별도 후보로 취급했다.
3. **상태 일관성:** 관심 요청의 상태만 ACCEPTED가 되고 연결이 없는 상황을 막기 위해 동일 트랜잭션과 실제 DB 실패/롤백 테스트를 사용했다.
4. **테스트와 실행:** mock/DOM 통과를 실제 Spring·PostgreSQL·JCloud 성공으로 보고하지 않았다. 실제 브라우저·서버/DB 결과를 별도 기록했다.
5. **권한과 HTTP 예외:** 운영 prod의 HTTPS/Secure 정책을 유지하고, 사용자 승인 하에 합성 데이터 전용 assessment-http/DB만 분리했다.
6. **조회 품질:** 관심 목록에서 상대 이름이 ‘상대’로 고정되던 부분을 DTO·OpenAPI·타입·화면 매핑까지 연결하고, 개인정보 비노출·소유권 테스트로 검증했다.

위 내용은 실제 작업 기록과 코드에 대한 설명이다. 개발자의 개인적 코드 이해나 별도 수작업 검토를 자동으로 증명하지는 않는다. 시연에서는 본인이 설계 선택·코드·DB 처리와 알려진 제한을 설명할 수 있어야 한다.

## 자료와 재사용

- 제품 요구사항: TUNIT Notion의 기획서·MVP·UI/Logic 흐름·API/필드 정의. 현재 구현과 다른 과거 문구는 날짜별 이력으로 구분했다.
- 화면 자료: 사용자가 제공한 Figma Plugin API 추출 PNG/JSON/CSS/원본SVG. Figma MCP·외부 디자인 변환 API를 사용하지 않았다.
- 프레임워크: React/TypeScript/Vite, Spring Boot/Security/Data JPA, PostgreSQL/Flyway의 기존 의존성과 공식 문서. 별도의 수업 과제 원본을 재사용했다고 확인된 근거는 없다.
- 검수 음악: [관리자 카탈로그](../backend/catalog/README.md)와 각 manifest의 출처/검수 정보를 따른다. 자동 청취 데이터 수집·무단 이미지 승인·아티스트 사진의 앨범 표지 대용은 하지 않는다.
- [Spring Security CSRF](https://docs.spring.io/spring-security/reference/servlet/exploits/csrf.html)
- [Spring 트랜잭션 롤백](https://docs.spring.io/spring-framework/reference/data-access/transaction/declarative/rolling-back.html)
- [Spring Data JPA query methods/entity graph](https://docs.spring.io/spring-data/jpa/reference/jpa/query-methods.html)
- [PostgreSQL 제약조건](https://www.postgresql.org/docs/16/ddl-constraints.html)

실행 증거는 [검증 기록](test-results.md), 변경/실패/수정은 [작업 기록](work-log/README.md), 제출용 설명은 최종 보고서에 모은다. 실제 비밀번호·SSH 키·API 토큰·전체 대화는 보고서/저장소에 넣지 않는다.

## 최종 공개 배포 검증 보조

2026-12-08 최신 dev 코드 `06ce60d`의 공개 JCloud 배포·DB 백업/보존 대조·외부 Chrome13그룹 검증과 보고서 갱신을 보조했다. 새 합성 계정2개만 사용했고 원래 사용자 행과 prod 설정/데이터를 보존했다. [실제 배포 증거](verification/2026-12-08/jcloud-final-submission.json)와 [촬영 대본](submission/video-script.md)을 구분한다. 외부 음악 공급자를 이번에 재호출하지 않았고 영상 촬영·본인의 이해도·LMS 제출은 자동 완료했다고 표시하지 않는다.

## Docker 실행 재현 보조 — 2026-12-16

Dockerfile/Compose·단발 초기화·비밀값 전용 볼륨·검수 음악 적재·가상 시연 계정·이미지 export/load와 실행 문서 작성을 보조했다. 소스 빌드와 이미지 파일 실행을 구분하고 ARM64/AMD64 각각 실제 HTTP10그룹·Chrome6그룹, 재시작 전후23테이블 지문 비교를 수행했다. AMD64는 ARM 맥의 에뮬레이션이며 교수 PC나 미제공 지정 이미지의 성공을 추정하지 않았다. [검증 결과](verification/2026-12-16/docker-summary.json) · [작업 기록](work-log/2026-12-16-docker-assessment-implementation.md).
