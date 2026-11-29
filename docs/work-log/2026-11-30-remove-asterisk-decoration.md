# 초록 이모지 장식 제거와 C 연결 궤도 적용

- 날짜: 2026-11-30
- 요청: 첨부한 초록색 별표 그림을 모두 먼저 지우고, 대체할 그림은 대화에서 확인받은 뒤 적용한다.
- 시작 상태: 작업 트리 변경 없음.
- 상태: **제거 완료 · 사용자 C안 승인 후 적용/검증 완료**.
- 후속 승인: 사용자가 “c로 진행해”라고 선택해 연결 궤도 적용을 승인했다.

## 변경 내용

첨부 그림은 별도 PNG가 아니라 `✳️` 유니코드 문자의 이모지 표시였다. 플랫폼에 따라 같은 문자가 초록색 버튼 형태로 보일 수 있어, 같은 문양의 텍스트 표시형까지 서비스 마크업에서 제거했다.

| 파일 | 제거 위치 수 | 내용 |
| --- | ---: | --- |
| `frontend/src/components/Feedback.tsx` | 2 | 공통 로딩/빈 상태 장식 |
| `frontend/src/features/landing/SplashScenes.tsx` | 3 | 취향 창, 프로필 사이 장식, 음악 장면의 큰 장식 |
| `frontend/src/features/landing/FeatureStory.tsx` | 1 | 랜딩 취향 미리보기 |
| `frontend/src/features/matching/Person.tsx` | 1 | 상대 프로필 위 장식 |
| `frontend/src/features/taste/Taste.tsx` | 1 | 내 취향 카드 장식 |
| `frontend/src/features/interests/Interests.tsx` | 1 | 연결 목록 장식 |

총 9개 선언 위치다. 공통 컴포넌트와 스플래시 창이 재사용되므로 실제 화면에서는 여러 곳에 반복 표시되던 그림도 함께 제거된다. `frontend/src/styles/figma.css`의 이모지 폰트 강제/해당 장식 숨김 규칙을 제거했다. 로딩의 `role=status`와 안내 문구, 버튼·링크·데이터 처리·4.5초 스플래시는 유지했다. 기존 선형 SVG spark 아이콘과 앨범 이미지, 노랑/보라/검정은 별개 요소여서 유지했다.

`frontend/design/showcase.html`을 재생성해 최신 49상태 보드에서도 문양을 제거했다. Figma 추출 원본·이전 작업 캡처/이력은 수정하거나 삭제하지 않았다.

## 확인용 대체안

- A — 겹친 레코드: 노랑/검정의 두 레코드로 음악 취향의 교집합을 표현한다. 추천안.
- B — 주파수 리본: 노란 음파와 검정 선으로 리듬을 표현한다.
- C — 연결 궤도: 두 궤도와 점으로 사람 사이의 연결을 표현한다.

확인 파일:

- `frontend/design/proposals/decorative-mark-options.svg`: 수정 가능한 벡터 시안.
- `frontend/design/proposals/decorative-mark-options.png`: 대화에서 보여줄 1200×600 확인 이미지.

위 파일은 초기 **디자인 검토용** 3안이다. 선택 전에는 앱에 적용하지 않았고, 이후 사용자 승인에 따라 C안만 공통 SVG로 구현했다. A/B는 앱에서 사용하지 않는다. 실제 서비스 마크는 `frontend/src/components/ConnectionOrbit.tsx`이며 검토 보드 파일 전체를 이미지로 삽입하지 않았다.

## 제거 단계 검증 결과

| 실행 | 결과 |
| --- | --- |
| `npm test` | **76 PASS**, 12파일 |
| `npm run build` | **PASS**, TypeScript·Vite |
| `node frontend/design/generate.mjs` | **3 PASS**, 49상태 재생성 |
| 소스/보드 검색 | 앱 TS/TSX/CSS 및 최신 HTML에 해당 문자가 남아 있지 않음 **PASS** |
| 시안 연결 검사 | 앱/보드에서 확인용 파일을 참조하지 않음 **PASS** |
| 시안 검수 | SVG를 PNG로 렌더링해 실제 모양 확인 |
| `git diff --check` | **PASS** |

React 점검에서는 여러 컴포넌트의 장식 노드 제거로 Hook 순서·타입·키·인증/데이터 로직·접근 가능한 상태/문구가 바뀌지 않았음을 확인했다. 새 의존성이나 테스트 전용 동작을 추가하지 않았다.

## 승인한 C안 적용

- `frontend/src/components/ConnectionOrbit.tsx`: C안의 두 타원·두 점과 회전값을 그대로 사용하는 공통 인라인 SVG. 장식으로 `aria-hidden=true`, `focusable=false`를 지정해 읽기/키보드 순서에 끼어들지 않는다. ID/외부 폰트/이모지에 의존하지 않는다.
- `frontend/src/styles/orbit.css`: 화면별 크기·위치·대비를 관리한다. 보라색 면에서는 검정/노랑, 어두운 면에서는 보라/노랑을 사용한다. 새 색을 추가하지 않았다.
- 기존 9개 선언 위치(로딩/빈 상태·스플래시3곳·랜딩·상대 프로필·내 취향·연결 목록)에 같은 컴포넌트를 배치했다.
- `frontend/src/main.tsx`, `frontend/design/export.test.tsx`: 실제 앱과 HTML 추출에 같은 새 스타일을 포함한다.
- `frontend/design/showcase.html`: 적용된 공통 SVG를 포함해 49상태를 다시 생성했다.
- `frontend/design/proposals/decorative-mark-options.svg`/PNG: C 선택 상태를 기록했다. 확인용 비교판은 서비스에 연결하지 않는다.
- `frontend/design/README.md`, `docs/screens.md`, `docs/test-results.md`, `docs/work-log/README.md`: 최종 적용 상태·검증을 반영했다.

새로운 회전 루프나 상시 작업은 만들지 않았다. 음악 스플래시 장식은 기존 등장 효과만 사용하며 동작 줄이기에서 정지한다. 4.5초 재생·브랜드 색상·API/세션·버튼 동작을 유지한다.

## C안 적용 후 실제 검증 결과

| 실행 | 결과 |
| --- | --- |
| `npm test` | **76 PASS**, 12파일 |
| `npm run build` | **PASS**, TypeScript·Vite |
| `node frontend/design/generate.mjs` | **3 PASS**, 49상태 갱신 |
| Playwright 장식 검수 | **18조합 PASS**, 대표9상태 × 1440/390px. SVG 잘림·크기·기존 세 색상·접근성 속성을 확인하고 PNG18장 저장 |
| Playwright 실제 랜딩 | **9크기 PASS**, 기능 소개36조합의 화면 높이·카드 경계·가로 넘침·하단 메뉴 가림 검사, 보호된 음악 CTA의 로그인 복귀 주소 유지 |
| 브라우저 런타임 오류 | **0**, 두 검수 모두 |
| 소스/보드 검사 | 기존 별표 문자 없음, 공통 마크9개 선언 위치, 보드에 인라인 SVG 포함 |
| `git diff --check` | **PASS** |

장식 검수는 현재 HTML에서 추출한 정적 마크업을 실제 CSS로 렌더링했다. 랜딩 검수는 실제 Vite 빌드를 요청 가로채기로 제공해 실행했다. 임시 Chrome과 로컬 폰트를 사용했고 개발/프리뷰/Spring 서버나 네트워크 포트를 열지 않았다. 실제 백엔드 통합 성공으로 확대하지 않는다.

증거: `.preview/orbit-2026-11-30/`(대표9상태, PNG18장·치수/색상 JSON·검수 스크립트), `.preview/landing-viewport-2026-11-30/orbit/`(실제 랜딩9크기, PNG54장·좌표 JSON). 기존 증거는 별도 경로로 보존했다.

## 미검증 사항

실제 Spring/PostgreSQL 통합·모든 브라우저·모든 화면의 사용자 상호작용·Figma 재반입은 이번 검사 범위가 아니다. Figma 원본은 수정하지 않았다. 커밋·푸시·병합은 수행하지 않았다.

## 한국어 커밋 메시지

```text
style: 별표 이모지를 승인한 연결 궤도 SVG로 교체
```
