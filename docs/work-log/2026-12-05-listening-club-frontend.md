# 승인한 리스닝 클럽 시안의 React 적용

## 요청과 시작 상태

- 승인한 `frontend/design/redesign.html`의 화면 구성을 실제 프론트에 적용한다.
- 기존 글자 크기·색·라운드 등 디자인 세부 값과 인증·API·취향 저장·추천·초대·관심 요청 동작을 유지한다.
- 시작 브랜치는 `backend`이며 `origin/backend`와 같았다. 시작 시 미추적 상태인 승인 시안 `frontend/design/redesign.html`만 있었다. 시안을 보존했다.
- 구현·화면 검증 단계에서는 브랜치 변경·커밋·푸시·병합을 하지 않았다. 이후 사용자가 이 작업을 `frontend`에 커밋·푸시하도록 승인했으며, 아래 후속 절차로 작업을 옮겼다. 개발 서버·프리뷰 서버·Spring·PostgreSQL을 시작하지 않았다.

## 변경 내용

- 공통 궤도 SVG·파형·챕터 그림을 React 컴포넌트로 분리했다. 외부 이미지나 패키지를 추가하지 않았다.
- 데스크톱은 왼쪽 주요 메뉴, 태블릿·모바일은 기존 하단 메뉴를 사용한다. 메뉴를 열면 왼쪽 메뉴도 `inert` 처리하며 기존 키보드 포커스 잠금·Escape 복귀를 유지한다.
- 랜딩에 비대칭 헤드셋 포스터, 파형 구분선, 기능별 챕터 카드 4개를 적용했다. 챕터 카드는 실제 랜딩 소개로 스크롤하며 경로 해시를 보존한다.
- 로그인·가입에는 궤도 포스터를 배치하고 실제 폼·안내·가입 후 이동을 유지했다.
- 취향 입력은 왼쪽 제목·단계·선택 수·다음 버튼, 오른쪽 검색·선택 목록으로 구성했다. 모바일에서는 세로로 배치한다. 단계 표시는 탐색 링크가 아니므로 저장·선택 개수 제한을 우회하지 않는다.
- 홈의 주요 행동·취향 카드·연결 영역을 재배치하고, 현재 사용자가 실제 저장한 곡 중 앞의 3개를 표시한다. 별도 카탈로그 로딩 실패는 해당 영역에서 다시 시도할 수 있다.
- 사람 찾기의 프로필과 초대 안내, 음악 발견의 추천 곡과 목록, 취향·프로필·비교·초대·관심·연결·준비 안내 화면을 시안 배치로 구성했다.
- 4.5초 스플래시의 시간·전환·건너뛰기 동작을 유지하고 궤도와 파형 장식을 추가했다. 모션 감소 설정에서는 새 파형 애니메이션도 정지한다.
- 기존 mock 안내의 접근성 텍스트를 유지하면서, 빈 고정 배너가 상대 위치로 바뀐 헤더를 가리는 문제를 수정했다.
- 태블릿 취향 곡 목록의 가로 넘침, 분석 화면의 강제 한 줄 제목, 모바일 레코드 크기를 보완했다. 기존 타이포그래피 값은 변경하지 않았다.
- 실제 React로 만든 49개 상태의 `showcase.html`을 갱신하고 내보내기 작업에 새 스타일과 랜딩 챕터를 포함했다. 승인 시안인 `redesign.html`은 수정하지 않았다.

## 관련 파일

| 파일 | 변경 |
| --- | --- |
| `frontend/src/components/ListeningArt.tsx` | 재사용 가능한 장식 SVG·파형·챕터 그림 |
| `frontend/src/components/shell/WorkspaceRail.tsx` | 주요 메뉴와 활성 경로 |
| `frontend/src/components/shell/EditorialHeader.tsx` | 왼쪽 메뉴 사용 시 헤더의 메뉴 중복 방지 |
| `frontend/src/components/Feedback.tsx` | 흐름 화면의 공통 제목·장식 배치 |
| `frontend/src/app/App.tsx` | 화면별 배치, 왼쪽 메뉴, 메뉴 접근성 경계 |
| `frontend/src/app/Session.tsx` | 기존 mock 안내의 배치용 클래스 |
| `frontend/src/styles/listening-club.css`, `frontend/src/main.tsx` | 승인 배치·반응형과 스타일 연결 |
| `frontend/src/features/landing/ChapterDeck.tsx` | 실제 소개로 연결하는 챕터 카드 |
| `frontend/src/features/landing/HeroSection.tsx`, `LandingPage.tsx`, `IntroSequence.tsx` | 랜딩·스플래시 구성 |
| `frontend/src/features/auth/Auth.tsx` | 로그인·가입 포스터 |
| `frontend/src/features/taste/Onboarding.tsx` | 단계·선택 요약과 목록 배치 |
| `frontend/src/pages/Home.tsx` | 실제 저장 곡 선반과 홈 구성 |
| `frontend/src/features/matching/Discover.tsx`, `frontend/src/features/discovery/Music.tsx` | 사람·음악 탐색 배치 |
| `frontend/src/pages/Home.test.tsx`, `frontend/src/components/shell/EditorialShell.test.tsx` | 저장 곡의 사용자별 정확성·정렬·비공개 보존, 메뉴 접근성 검사 |
| `frontend/design/export.test.tsx`, `frontend/design/showcase.html`, `frontend/design/README.md` | 최신 React 화면 보드와 설명 |
| `docs/work-log/README.md`, 이 파일 | 작업 기록과 목록 |

## 검증 결과

| 검사 | 결과 |
| --- | --- |
| `npm test` | **PASS**, 13개 파일·102개 테스트. 기존 HTTP 인증·미디어·취향·초대·관심 검사 포함 |
| `npm run build` | **PASS**, TypeScript·Vite 빌드 |
| `node frontend/design/generate.mjs` | **PASS**, 보드 검사 3개·49개 상태 생성 |
| Playwright / Chrome의 React 빌드 | **PASS**, 1440·1024·768·390px에서 캡처 64회, 가로 넘침·페이지 JS 오류 0건 |
| 실제 React의 격리 mock 흐름 | **PASS**, 가입 → 검색·아티스트 5명 → 곡 10개 → 장르·무드·비공개 → 저장 → 홈 저장 곡 → 새로고침 유지 → 메뉴/Escape → 모바일 내 취향 이동 |
| Playwright / Chrome의 전체 상태 검사 | **PASS**, 49개 상태 × 1440·768·390px = 147조합. 제목·버튼·입력·음악 카드 등의 가로 넘침·페이지 JS 오류 0건 |
| 승인 시안과 대표 스타일 비교 | **PASS**, 같은 폭에서 531개 대표 요소의 fontSize·fontFamily·fontWeight·fontStyle·letterSpacing·lineHeight·color·borderRadius 차이 0건 |
| `git diff --check` | **PASS** |
| 서버 상태 | 5173·8080·15432에서 LISTEN 프로세스 없음 |

브라우저 검증은 서버를 실행하지 않고 Playwright가 로컬 빌드 파일을 요청에 직접 제공하는 방식으로 진행했다. 계정·취향은 별도 브라우저 컨텍스트의 mock 데이터만 사용했다. 검증 스크립트·캡처·상세 JSON은 커밋 대상이 아닌 `.preview/listening-club-2026-12-05/`에 있다.

## 미검증 사항과 보존 범위

- 실제 Spring·PostgreSQL·외부 공급자와 연결한 HTTP E2E는 **미실행**이다. 위 브라우저 결과를 실제 백엔드 통합 성공으로 표시하지 않는다.
- API 어댑터·인증 처리·추천 계산·백엔드·DB·환경변수·토큰 원본 파일은 수정하지 않았다.
- 카탈로그 이미지 URL과 기존 이미지 실패 대체 처리를 그대로 사용한다. 이번 작업은 앨범 표지 이용권 승인이나 실제 표지 확보 작업이 아니다.
- 자동 배포·상시 작업·자동 동기화를 추가하지 않았다.

## 한국어 커밋 메시지

```text
승인한 리스닝 클럽 디자인을 실제 프론트에 적용
```

## 후속 브랜치 이동과 업로드 범위

- 사용자의 요청에 따라 커밋 제목에서 `feat:`를 제거했다.
- `git fetch origin`으로 확인한 최신 `dev`는 `58bc103`이며, 작업 당시 `backend`와 같은 커밋이었다. 기존 `frontend`는 `fae8ec7`로 18커밋 뒤에 있었고 독자적인 앞선 커밋은 없었다.
- 변경 파일 25개의 경로·SHA-256·패치를 `.preview/git-frontend-2026-12-05/`에 보관하고, 미추적 HTML을 포함한 작업을 stash `365d5cb16cf1d27fe0bce7c19aaa627908065efb`에 백업했다. 이 임시 보관본은 삭제하지 않았다.
- `git switch frontend` → `git merge --ff-only origin/dev` → 특정 stash 복원 순서로 이동했다. `frontend`가 최신 `dev`를 가리키도록 앞당겼으며 새 병합 커밋을 만들지 않았다.
- 복원 직후 25개 파일의 내용이 이동 전과 모두 같은지 해시로 확인했다. 이후 이 기록의 커밋 제목·이동 내용을 갱신했다.
- 이동 후 원래 없던 번호 사본 17개가 발견돼 최초 `npm test`·`npm run build` 재검증은 사본 검사에서 중단됐다. 17개 모두 원본과 바이트 단위로 같고 미추적 파일임을 확인한 뒤 `.preview/git-frontend-2026-12-05/numbered-copies/`에 디렉터리 구조와 함께 보존했다. 원본과 감지 설정은 변경하지 않았다. 생성 프로그램은 특정하지 않았다.
- 새로 추적하는 승인 HTML의 후행 공백 4줄만 정리해 staged diff 검사도 통과시켰다. 시각적 구성·문구·이미지·폰트 데이터는 유지했다.
- 분리 후 사본 검사·앱 테스트 102개·TypeScript/Vite 빌드가 다시 **PASS**했다. 재검증 과정에서 서버를 실행하지 않았다.
- 새 커밋의 범위는 승인 시안·React 프론트·HTML 내보내기·해당 작업 기록이다. 백엔드 파일 변경은 포함하지 않는다.
- 업로드 대상은 `origin/frontend`다. `dev`·`backend`·`main`의 브랜치 위치는 변경하지 않는다. 커밋 후 일반 푸시를 수행하고 로컬·원격 커밋 일치와 작업 트리 상태를 확인해 최종 응답에 보고한다.

브랜치는 프로젝트 전체의 특정 버전을 나타낸다. 프론트 작업도 같은 저장소에서 진행하며, 작업 전에 `git branch --show-current` 또는 VS Code 왼쪽 아래 브랜치 이름으로 위치를 확인한다. 다음 개발은 `frontend → dev` PR 병합을 마친 뒤 `dev`를 pull하고, `frontend`를 그 `dev`로 앞당긴 상태에서 시작한다.
