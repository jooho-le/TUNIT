# 프론트 행동 안내·탐색 UX 개선 — 2026-11-29

## 요청과 시작 상태

사용자는 프론트에서 어디를 눌러야 할지 알기 어렵고 검은 빈 공간이 많다며 UX 관점의 개선을 요청했다. 시작 브랜치는 `frontend`, 기준 커밋은 `f162deb`이며 기존 미커밋 변경은 없었다. 현재 작업 브랜치에서 수정하고 Git 이력·원격·설정은 변경하지 않았다.

## 문제와 변경

- 제목·장식과 반복 여백이 실제 행동보다 앞에 있었다. 공통 제목·구역 간격·푸터 여백을 줄이고 버튼을 쉽게 구별할 수 있는 면·테두리·간격을 적용했다. 기본 색상 `#FFF21A`, `#171717`, `#A66BFF`와 기존 타이포그래피·스플래시는 유지했다.
- 홈은 노란 첫 행동 카드와 보라색 취향 요약을 먼저 배치했다. 실제 후보가 있으면 사람 찾기, 없으면 음악 발견으로 안내한다. 실제 대기 요청이 있을 때만 받은 요청 알림을 표시하고 친구 초대·다른 음악·내 취향 분석은 작은 선택 카드로 제공한다. 공개 설정과 계정 데이터는 자동으로 변경하지 않는다.
- 홈·사람 찾기·음악 발견·내 연결·내 취향을 공통 내비게이션으로 통일했다. 데스크톱은 상단, 980px 이하는 하단 다섯 메뉴를 사용해 중복을 줄이고 하위 화면에서도 소속 메뉴를 표시한다. 앱 안의 로고는 홈으로 이동하며 메뉴의 키보드 접근은 보존했다.
- 랜딩은 과도한 워드마크 크기·최소 높이를 줄이고 설명·CTA와 헤드셋을 가까이 배치했다. 노란 헤드셋·보라 물감은 유지하고 설명과 이미지의 겹침을 정리했다. 네 기능 소개 각각에 실제 목적지 링크를 추가했다.
- 로그인/취향 입력이 필요하면 고른 기능의 경로를 `next`로 전달한다. `safeReturn`은 지정된 내부 경로와 초대 토큰 경로만 허용하고 외부 URL·임의 경로는 홈으로 돌린다. 취향 완성 후 버튼 이름도 목적지에 맞췄다. 인증 방식·CSRF·서버 API는 변경하지 않았다.
- 사람 찾기는 실제 후보의 장르 필터·결과 수·보이는 프로필 CTA를 추가하고 텍스트 검색과 함께 사용할 수 있게 했다. 빈 검색 결과에서는 두 필터를 함께 초기화한다.
- 음악 발견은 검색을 대표곡 위로 옮기고 결과 수·작은 대표곡 카드를 제공했다. 좁은 화면에서도 검색 입력 폭을 확보했다. 연결·받은 요청·보낸 요청은 같은 탭에서 이동할 수 있다.
- 취향 입력은 선택 방법과 다음 단계까지 필요한 수를 알려준다. 선택 바를 하단 메뉴 위에 두고 모바일 높이를 줄여 항목을 더 볼 수 있게 했다.
- 실제 React 코드로 Figma용 `frontend/design/showcase.html`을 재생성했다. S01~S27의 49상태를 유지했으며 메타데이터 목록은 내용이 같아 Git 차이가 없다.

## 관련 파일

| 구분 | 파일 |
| --- | --- |
| 공통 탐색 | `frontend/src/app/App.tsx`, `components/shell/EditorialHeader.tsx`, `EditorialReel.tsx`, 신규 `navigation.ts` |
| 주요 화면 | `pages/Home.tsx`, `features/landing/HeroSection.tsx`, `FeatureStory.tsx`, `features/matching/Discover.tsx`, `features/discovery/Music.tsx`, `features/interests/Interests.tsx` |
| 입력·복귀 | `features/taste/Onboarding.tsx`, `Taste.tsx`, `features/auth/Auth.tsx`, `returnTo.ts` |
| 스타일 | `frontend/src/styles/readability.css` |
| 검증 | 신규 `pages/Home.test.tsx`, `app/App.test.tsx`, `components/shell/EditorialShell.test.tsx`, `api/client.test.ts` |
| 디자인·문서 | `frontend/design/showcase.html`, `frontend/design/README.md`, `docs/screens.md`, `docs/README.md`, `docs/test-results.md`, `docs/work-log/README.md`, 이 기록 |

표의 축약 경로는 해당 행에 명시한 `frontend/src/` 또는 `features/` 아래 파일이다. 패키지·백엔드·DB·사용자 설정·기존 사본 백업·Notion은 수정하지 않았다.

## 실제 검증

| 검사 | 결과 |
| --- | --- |
| `npm test` | **76 PASS**, 12파일 |
| `npm run build` | **PASS**, TypeScript·Vite |
| `node frontend/design/generate.mjs` | **3 PASS**, 49상태·CSS/자산/보기 검사 |
| 사본 사전 검사 | **PASS**, test/build 전에 실행 |
| Chrome 정적 화면 검수 | **9조합 PASS**, 가로 넘침 없음 |
| `git diff --check` | **PASS** |

추가한 5개 시나리오는 후보 없음·비공개 보존, 실제 받은 요청 진입, 필터 조합·초기화와 상위 메뉴 강조, 로그인 후 기능 복귀, 취향 결과 버튼의 목적지와 이름이다. 기존 전체 메뉴의 초점 순환·Escape·보호 경로·초대/온보딩·설정/로그아웃 검사도 포함한다. 초기 실행의 2개 실패는 복귀 쿼리의 예전 기대값과 이동 전 DOM 참조를 수정해 해결했고 최종 실행은 모두 통과했다.

브라우저 검수는 현재 디자인 보드에서 추출한 실제 마크업·CSS와 디자인용 데이터로 진행했다. Chrome 기본 보안 설정·임시 프로필·파이프 제어를 사용했으며 개발/프리뷰/Spring 서버나 디버깅 네트워크 포트를 열지 않았다. 홈 1440/390/320px, 랜딩 1440/390px, 사람 찾기 320px, 아티스트 선택 390/320px, 음악 발견 320px을 확인했다. 주요 행동 버튼이 화면 밖으로 밀리지 않았고 입력 바는 하단 안내 위에 배치됐다. 390px 입력 바는 높이를 162px에서 86px로 줄였다.

로그·대표 PNG·치수 JSON: Git 제외 폴더 `.preview/ux-review-2026-11-29-4j3a7yiy/`. 앱 서버·상시 작업을 만들지 않았다.

## 미검증 사항

이번 결과는 mock/DOM 상호작용과 대표 정적 화면 검수이다. 실제 브라우저의 로그인·서버 세션·Spring/PostgreSQL 통합, 모든 49상태의 시각 비교, 실제 스크롤 애니메이션과 터치 동작, Figma 반입은 확인하지 않았다. 사용자 승인 없이 서버를 시작하거나 Git 커밋·푸시·병합·배포를 수행하지 않았다.

## 한국어 커밋 메시지

```text
feat: 주요 화면의 행동 안내와 탐색 UX 개선
```
