# 스플래시 재생 시간 1.5배 조정

- 날짜: 2026-11-30
- 요청: 현재 스플래시를 1.5배 느리게 재생한다.
- 작업 브랜치: `frontend`

## 변경 내용

총 재생 시간을 3,000ms에서 4,500ms로 늘렸다. 장면 전환의 기존 비율을 유지해 취향 → 음악 → 연결 → 로고 순서로 재생한다.

| 장면 | 변경 전 | 변경 후 |
| --- | --- | --- |
| 취향 | 0~660ms | 0~990ms |
| 음악 | 660~1320ms | 990~1980ms |
| 연결 | 1320~2040ms | 1980~3060ms |
| 로고 | 2040~3000ms | 3060~4500ms |

텍스트·스티커 등장 효과는 420→630ms, 미리보기 창은 530→795ms, 로고 글자는 450→675ms로 변경했다. 로고 글자 사이 지연도 40→60ms로 늘렸다. 진행 막대와 종료 효과는 공통 재생 시간에 따라 함께 느려진다.

건너뛰기·Escape·바로 시작·동작 줄이기·기존 복귀 경로 처리는 유지했다. 색상·화면 배치·API는 변경하지 않았다. 기존 Figma 구현 변경 사항과 사용자 `.gitignore` 변경을 보존했다.

## 관련 파일

- `frontend/src/features/landing/content.ts`: 총 재생 시간.
- `frontend/src/features/landing/SplashScenes.tsx`: 로고 글자 사이 지연.
- `frontend/src/styles/landing.css`: 스플래시 등장 애니메이션 시간.
- `frontend/src/features/landing/IntroSequence.test.tsx`: 4.5초 종료와 각 장면 전환 경계 검증을 기존 테스트에 반영.
- `frontend/design/template.ts`, `frontend/design/showcase.html`: 4.5초 안내와 최신 코드로 보드 재생성. `screens.json`은 재생성 후 내용 변화 없음.
- `frontend/design/README.md`, `docs/README.md`, `docs/screens.md`: 현재 재생 시간·장면 구간 안내.
- `docs/work-log/README.md`, 이 기록: 작업 이력.

## 실제 검증 결과

| 실행 | 결과 |
| --- | --- |
| `npm test` | **76 PASS**, 12파일. 스플래시 관련 11개 포함 |
| `npm run build` | **PASS**, TypeScript·Vite |
| `node frontend/design/generate.mjs` | **3 PASS**, 49상태 디자인 보드 재생성 |
| `git diff --check` | **PASS** |

기존 테스트로 4,499ms에는 종료되지 않고 4,500ms에 한 번만 종료하는 동작, 990/1,980/3,060ms의 장면 전환, 건너뛰기·동작 줄이기·타이머 정리를 확인했다. 개발/프리뷰/백엔드 서버는 시작하지 않았다.

## 미검증 사항

이번 변경 후 실제 브라우저의 모션 체감·Playwright 재캡처는 수행하지 않았다. DOM 타이머 검사와 빌드·정적 보드 검사 결과를 브라우저 시각 검증으로 표시하지 않는다. Figma 원본은 수정하지 않았다. 커밋·푸시·병합은 수행하지 않았다.

## 한국어 커밋 메시지

```text
feat: 스플래시 재생 시간과 등장 효과를 1.5배 늘림
```
