# 로컬 Figma 추출 디자인 반영 — 2026-11-30

## 요청·시작 상태

로컬 추출 데이터의 PNG·레이어·토큰·에셋을 기준으로 프론트를 구현하고 Playwright로 비교한다. 원본 수정·Figma MCP·외부 디자인 변환 API는 사용하지 않는다. 기존 API·상태·비즈니스 로직과 서버 실행 제한을 유지한다.

시작 브랜치는 `frontend`, HEAD는 `295b22c`였다. 기존 사용자 변경은 `.gitignore`와 미추적 `frontend/design/Design_Figma/`였다. 둘 다 그대로 보존했다. 루트 `design/`는 없어서 실제 자료 경로인 `frontend/design/Design_Figma/`를 사용했다.

## 분석과 판단

React 19·TypeScript 5.7·Vite 6·HashRouter와 mock/HTTP 어댑터, 가입·로그인·취향·추천/궁합·음악·초대·관심/연결 및 P1/P2 안내 화면을 확인했다. 최상위 추출은 Body 보드와 별도 image 3이지만, 보드 안의 제품 화면은 S01~S27의 49상태다. 1,041파일/7,899레이어 중 메타데이터를 먼저 읽고 구현 대상별 경량 레이어 인덱스로 분석했다.

CSS 파일과 등록된 토큰/컴포넌트 정의는 없었다. 관찰값·레이어 속성에서 토큰을 구성했다. 기존 구현과 일치하는 기능은 재사용하고 버튼·타이포그래피·카드·장식·특정 보조색 등 차이를 반영했다. 원본 폰트 파일은 없었다.

분석 화면의 “AI가 … 제공합니다” 문구는 실제로 AI를 호출하지 않는 코드와 충돌했다. 사용자가 **실제 기능에 맞는 문구 유지**를 승인해 “공통 음악과 태그 기반 기본 분석을 제공합니다.”로 반영했다. 새 AI 기능이나 정책은 만들지 않았다.

## 실제 생성·수정 파일

| 범위 | 파일과 변경 |
| --- | --- |
| 공통 스타일 | 신규 `frontend/src/styles/tokens.css`, `figma.css`; `main.tsx`에서 불러오기 |
| 공통 UI | `components/ui.tsx`의 ActionButton, `Feedback.tsx`의 화면별 Empty 클래스, `PaintSplash.tsx`의 원본 벡터 구성 |
| 원본 에셋 | 신규 `frontend/src/design/paint.ts`, `frontend/public/assets/figma/paint/`의 SVG 23개 |
| 앱·메뉴 | `app/App.tsx`, `Session.tsx`, `components/shell/EditorialHeader.tsx`, `EditorialReel.tsx`의 원본 문구/시각 상태 |
| 기능 화면 | `features/auth/Auth.tsx`, `features/taste/Onboarding.tsx`, `Taste.tsx`, `features/matching/Discover.tsx`, `Person.tsx`, `pages/Home.tsx` |
| 랜딩·스플래시 | `features/landing/FeatureStory.tsx`, `IntroSequence.tsx`, `SplashScenes.tsx` |
| 검사·보드 | `app/App.test.tsx`, `features/auth/AuthHttp.test.tsx`, `frontend/design/export.test.tsx`, `showcase.html`, `screens.json` |
| 문서 | `docs/design/figma-implementation-review.md`, `docs/README.md`, `docs/screens.md`, `docs/test-results.md`, `docs/work-log/README.md`, `frontend/design/README.md`, 이 기록 |

축약된 소스 경로는 `frontend/src/` 아래다. 원본 추출 폴더와 `.gitignore`는 이번 작업의 생성/수정 파일이 아니다.

로그인/가입 버튼은 원본처럼 263px 폭으로 중앙 정렬했다. 온보딩·분석의 96px 제목, 취향 카드의 비율과 여백, 상대 닉네임 줄바꿈, 후보 없음/소개 카드의 원본 색상을 반영했다. 코드 토큰은 원본 세 가지 기본색을 유지하면서 원본에 있는 보조색을 해당 화면에만 사용한다. 모바일에는 고정 크기 대신 별도의 축소·줄바꿈 규칙을 적용했다.

원본 SVG 23개는 바이트 그대로 복사해 상대 좌표로 구성했다. 헤드셋은 기존 public 파일과 추출 원본의 SHA-256이 같아 재사용했다. 전체 화면 PNG를 서비스 UI에 삽입하지 않았다. 시각적으로 없는 문자 장식의 공간과 원본에 보이는 이모지 상태를 각각 맞췄다. 데모·미리보기의 접근 가능한 안내는 보존했다.

## 실제 검증 결과

| 실행 | 결과 |
| --- | --- |
| `npm test` | **76 PASS**, 12파일 |
| `npm run build` | **PASS**, TypeScript·Vite |
| `node frontend/design/generate.mjs` | **3 PASS**, 49상태·자산 포함·SVG image의 data URI 검사 |
| 임시 HTTP 모드 Vite 빌드 | **PASS**, `.preview/`에만 생성·기본 mock 설정 불변 |
| Playwright 실제 빌드 기능 | **8묶음 PASS**, 런타임 오류 0 |
| Playwright 동일 뷰포트 캡처 | **49상태 비교 완료**, 수정 영향 6상태 재캡처 |
| 원본 무결성 | **1,041파일 전부 SHA-256 일치**, 신규/삭제 원본 없음 |
| 서비스 SVG | **23개 원본 바이트 일치**, 실제 URL 23개 로딩 성공 |
| `git diff --check` | **PASS** |

Playwright에서 원본 에셋, 가입 동의, 아티스트 5명/곡 10곡/장르/무드 저장, 비공개 기본값, 모바일 메뉴 5개, 로그아웃과 로그인 복귀, 오프라인 분석 대체를 실제 클릭했다. HTTP 모드는 요청을 가로채는 모의 응답으로 가입 후 별도 로그인·CSRF 갱신·브라우저 HttpOnly 쿠키 처리를 확인했다. 실제 Spring 서버/DB 통합 결과로 표시하지 않는다.

브라우저에는 빌드 파일을 요청 가로채기로 제공했다. 기본 샌드박스와 임시 브라우저만 사용했고 개발/프리뷰/Spring 서버·디버깅 포트·상시 작업을 만들지 않았다. 기존 테스트의 화면 문구 기대값은 새 디자인에 맞춰 갱신했다.

픽셀 비교는 threshold 0.1·안티앨리어싱 제외 기준이며 평균 1.312%, 최대 2.625%의 차이가 남았다. 배경도 분모에 포함되므로 이 수치를 “재현율”이나 완전 일치의 증거로 해석하지 않는다. 비교 기준과 전체 49상태 결과는 [대조 문서](../design/figma-implementation-review.md)에 있다.

로컬 로그·기능 캡처·원본/구현/차이 PNG·검사 스크립트는 `.preview/figma-implementation-2026-11-30/`에 보관했다. `comparison.html`은 49개 상태를 선택해 비교하는 보기 파일이다. 원본은 이 경로로 옮기거나 덮어쓰지 않았다.

## 남은 사항·제한

- 별도 image 3은 화면 연결/역할을 확인할 수 없어 제품에 임의 배치하지 않았다. 원본 보존 상태다.
- 원본 폰트 파일·별도 모바일 디자인이 없어 기존 서체와 반응형 규칙을 사용했다. 폰트 래스터·이모지·일부 줄바꿈/픽셀 간격 차이가 남는다.
- S07-B의 설명은 1200px이지만 실제 프레임은 1095px이다. 실제 값을 캡처와 새 보드 메타데이터에 사용했다.
- 실제 Spring/PostgreSQL·운영 데이터·외부 음원 재생·Figma 재반입은 이번에 검증하지 않았다.
- 백엔드·보안 설정·API DTO/어댑터·사용자 환경설정은 변경하지 않았다. 커밋·푸시·병합·배포는 수행하지 않았다.

## 한국어 커밋 메시지

```text
feat: Figma 추출 디자인을 공통 UI와 주요 화면에 반영
```
