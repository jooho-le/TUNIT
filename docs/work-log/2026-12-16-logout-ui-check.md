# 로그아웃 UI 위치와 동작 확인

## 요청

프론트에 로그아웃 화면 요소가 없는 것처럼 보이는 원인을 확인한다.

## 확인 결과

- `frontend/src/features/taste/Taste.tsx`의 `view === "my"` 영역에 로그아웃 버튼이 있다.
- 위치는 `#/my`의 선택 곡 목록·공개 설정·닉네임·취향 수정/삭제 아래다. `내 취향 삭제` 다음에 텍스트 버튼으로 표시된다.
- 홈·분석 화면과 공통 헤더/전체 메뉴에는 별도 로그아웃 버튼이 없다. 기능 누락보다는 발견하기 어려운 배치다.
- 클릭은 `session.logout()` → HTTP 모드의 `POST /api/v1/auth/logout` → 세션 상태 초기화로 이어진다. 보호 화면에서는 로그인 화면으로 이동한다.
- `logout-button` CSS에는 숨김 처리가 없고 위쪽 여백만 적용돼 있다.

## 검증

```sh
npm run test --workspace tunit -- src/app/App.test.tsx -t 'logs out from My Taste'
```

기존 DOM/mock 테스트 **1 PASS, 나머지12개는 이름 필터로 제외**됐다. 실제 버튼 클릭·세션 해제·보호 페이지의 로그인 이동을 확인한다. 현재 공개 서버의 실제 HTTP 로그아웃은 이번에 재실행하지 않았다.

프론트 코드·배포·실제 계정/세션은 수정하지 않았다. 기존 미커밋 촬영 대본과 기록을 보존하고 이 확인 기록만 추가했다.

## 관련 파일

- `frontend/src/features/taste/Taste.tsx`
- `frontend/src/app/Session.tsx`
- `frontend/src/api/http.ts`
- `frontend/src/app/App.tsx`
- `frontend/src/components/shell/EditorialHeader.tsx`
- `frontend/src/app/App.test.tsx`
- `frontend/src/styles/flows.css`

## 한국어 커밋 메시지

```text
로그아웃 버튼 위치와 동작 확인 기록
```
