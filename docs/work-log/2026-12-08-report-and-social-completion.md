# 최종 보고서·문서 정리와 승인된 확장 기능 구현

## 요청과 승인

- 과제 최종보고서 PDF, README, 보고서용 설계/검증 관리, AI 활용 내역을 정리한다.
- 1인 프로젝트이므로 개인별 기여율을 만들지 않는다. 영상/LMS/최종 Git 게시/운영 기간 변경은 나중에 진행한다.
- 사용자의 ‘싹다’ 범위 승인과 후속 정책 승인에 따라 팔로우·채팅·공동 목록·피드/좋아요/댓글을 구현한다.
- 공개 프로필 팔로우, 현재 연결된 두 사람만 협업, 연결 해제 후 차단/기록 보존, 작성자 권한, 2000/1000/500자·목록1개/100곡·좋아요 중복 방지 정책을 승인받았다.

## 기준과 보존

실제 저장소 `/Users/leejooho/Developer/TUNIT`, 브랜치 dev, 기준 f7f73631043f4d0cc56928b7cfa40295d47bff55. 시작 시 기존 과제 점검 JSON/작업 기록/인덱스 변경을 확인·보존했다. main·다른 브랜치·Git 이력·개발/운영 DB·환경변수/개인키·기존 JCloud 프로세스를 수정하지 않았다. 커밋·푸시·병합·배포·Notion 수정·서브에이전트는 수행하지 않았다.

## 실제 변경

- Flyway V5: follows/chat_rooms/messages/playlists/playlist_tracks/posts/post_likes/post_comments8개 테이블과 JPA Entity/Repository. V1~V4 무변경, 기존14개 테이블/UUID/선호 유지. 사용자 FK, 쌍/곡/반응/메시지 키 UNIQUE, 본문/순서 CHECK, 인덱스 추가.
- `social/SocialService`, `SocialController`, `SocialDtos`: 확장21개 HTTP 작업, 세션/공개/소유권, 페이지20/최대50, 사용자 쌍 잠금, 현재 연결 재검사, 멱등 메시지/팔로우/반응, 글 삭제 자식 정리. 연결 키는 current row와 분리해 이력 보존/재연결 새 방을 지원한다.
- `frontend/src/features/social/Collaborative.tsx`, social.css: 실제 팔로우·양측 대화·제목/곡 공동 관리·공개/팔로잉 피드·글/댓글 수정삭제·좋아요·곡 첨부. 기존3색/글자/라운드 재사용. 연결 화면과 전체 메뉴 진입점 연결. 명시적 최신 조회이며 상시 polling/작업 없음.
- `frontend/src/api/social.ts`: OpenAPI 타입·기존 CSRF HTTP client 사용. nested social API의401도 기존 세션 만료 흐름에 연결. mock에서는 실제 서버 모드 안내이며 저장 성공을 흉내 내지 않는다.
- 관심 DTO/EntityGraph/프론트 매핑: 현재 상대 닉네임 전달·이메일/해시 비노출. 익명 보호 GET의 request cache를 끄고 불필요한 세션 생성 방지. 채점 이메일 오류 코드를 명확히 전달.
- OpenAPI55작업/타입 생성, Controller/공개 record 계약 검사. 배포/운영 검증 스크립트의 최신 migration 기대값을 V5로 갱신(실제 재배포/성능 검사는 수행 안 함).
- README·문서 인덱스·개발/아키텍처·ERD·상태·API·화면·검증 정리. 공개 배포와 새 로컬 코드 구분. 실행 명령은 상대 경로, 검수 음악→사진 순서·이미지 허용 호스트·V4 태그 설명 수정.
- `docs/report.pdf`:12쪽, 같은 내용의 HTML/Python 생성 원본·SVG·실제 캡처 제공. 단독 수행/AI 사용·출처·실패/제한 구분. `docs/report-verification.md`, `docs/ai-usage.md` 추가.

전체 변경 경로는 [기계 판독 파일 목록](../verification/2026-12-08/changed-files.json)을 참고한다. 목록에는 보존한 이전 감사 기록도 명시한다.

## 검증 결과

| 검사 | 실제 결과 |
| --- | --- |
| 임시 PostgreSQL16.15·Gradle 전체 test/bootJar |218 PASS / FAIL0 / ERROR0 / SKIP0 |
| Flyway/JPA |V1~V5·22개 도메인 테이블·22 Entity·validate·재적용0 PASS |
| V4→V5 업그레이드 |기존 계정 UUID/해시/선호 UUID 보존 PASS |
| 프론트 Vitest |128 PASS /17파일 |
| TypeScript/Vite 빌드 |PASS |
| OpenAPI 생성 타입·diff 검사 |PASS |
| 실제 Chrome·Spring·Vite·임시 PostgreSQL |B01~B08 모두 PASS, JS 오류0·예상 밖500응답0 |
| 실제 브라우저 기능 |기존 취향 PUT/수락·팔로우 새로고침·양측 메시지·목록 변경·피드/댓글/좋아요·작성자403·비공개404·모바일390·CSRF403·해제 후 차단·글 삭제/추천 유지 |
| 검증 종료 DB |users2/음악7명50곡/messages2/follows2/playlists1/목록곡1, 글 삭제 후 posts/likes/comments0 |
| PDF |12쪽 전체 렌더링·한글/표/도표/이미지/여백 확인, 출력 경계 검사 PASS |

자동 결과: [automated.json](../verification/2026-12-08/automated.json). 실제 브라우저: [social-browser.json](../verification/2026-12-08/social-browser.json), DB: [social-db.json](../verification/2026-12-08/social-db.json). 기존 공개 점검은 [term-project-audit.json](../verification/2026-12-08/term-project-audit.json)이다.

## 발견한 실패와 조치

1. 테스트 헬퍼 post/user 이름이 정적 import를 가려 컴파일 실패. 이름/참조를 명확히 수정했다.
2. ACCEPTED fixture의 필수 resolved_at 누락으로 FK 이전 단계에서 실패. 실제 CHECK에 맞췄다.
3. 연결 해제 보존을 위해 current FK를 빼던 중 방/목록 사용자 FK도 빠져 테스트 fixture 초기화에서 이력 잔존을 발견. 실제 사용자 FK·순서 CHECK를 추가했다.
4. 로그 회전의 마지막 압축/정리 경합으로 보관 크기 상한 검사가 일시 실패. 상한을 늘리지 않고 실제 비동기 정리 Future 완료 뒤 검증했다.
5. 편집 중 본문이 textarea로 이동하며 텍스트 기반 선택자가 사라지고, textarea의 명확한 접근성 이름이 필요했다. 고정 게시물 ID·각 입력의 정확한 이름·편집 회귀 검사를 추가했다. 첫 실패 JSON을 보존한 뒤 전체8그룹을 다시 실행했다.

## 남은 범위

- 이번 확장 코드는 미커밋·미배포. JCloud는 기존 V4/14테이블/34작업 버전을 보존한다. 새 공개 E2E·성능/부하·재배포/복원은 별도 실행이 필요하다.
- 승인 곡 표지는 여전히0/50. 이미지 이용권을 임의 승인하거나 아티스트 사진으로 대체하지 않았다.
-12/5 실제 외부7요청200·MusicBrainz 직접 Recording 흐름은 이전 증거다. 이번에는 실공급자를 재호출하지 않았다. TheAudioDB 곡의 전체 참여자 근거 부족은 유지한다.
- HTTPS·채점 운영 기간 후속·미확정 탈퇴/보존 기간/초대 철회·그룹 채팅/푸시/읽음/메시지 수정삭제는 미완료 또는 범위 밖이다.
- 영상1~3분, LMS의 신원/링크/계정/최종 SHA/PDF 제출, Git 최종 게시/기준 브랜치 정리는 사용자의 후속 작업이다.

## 한국어 커밋 메시지

팔로우·채팅·공동 목록·피드 구현과 최종 보고서 정리
