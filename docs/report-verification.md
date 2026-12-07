# 보고서 설계·검증 관리

2026-12-08. 과제 안내문8쪽과 현재 코드/실행을 대조한다. 단독 프로젝트이므로 팀원별 기여율을 만들지 않는다. 기획/설계/구현/검증/제한/AI 활용은 최종 PDF12쪽에 정리했다.

## 자료와 변경 경로

| 자료 | 정본 / 갱신 방법 |
| --- | --- |
| 최종 제출물 | [report.pdf](report.pdf). LMS에도 같은 파일을 제출 |
| 편집 원본 | [report.html](report.html), 텍스트/구성은 [생성 스크립트](../scripts/build-report.py)에 반영 후 재생성 |
| 설계 | [아키텍처](architecture.md), [ERD](erd.md), [상태전이](state-transitions.md), [OpenAPI](../contracts/backend-foundation.openapi.json) |
| 실제 증거 | [자동 검사](verification/2026-12-08/automated.json), [브라우저8그룹](verification/2026-12-08/social-browser.json), [DB](verification/2026-12-08/social-db.json) |
| AI/외부 자료 | [활용 기록](ai-usage.md), [이미지 권리 검토](artwork-source-review.md) |
| 캡처·도표 | [자산/출처](report-assets/README.md). 로컬 신규 기능과 기존 공개 버전을 구분 |
| 변경 파일 전체 | [파일 목록](verification/2026-12-08/changed-files.json). 기존 감사 기록도 보존 |

실행 코드가 바뀌면 관련 테스트를 다시 실행하고 증거·보고서·API/생성 타입을 함께 맞춘다. 코드 테스트 통과를 실제 외부 API/공개 배포 성공으로 승격하지 않는다. 보고서 재생성만으로 테스트를 재실행한 것은 아니다.

## 요구사항과 검증 추적

| 항목 | 구현 근거 | 준비 / 행동 / 기대 | 실제 결과 |
| --- | --- | --- | --- |
| 주요 데이터 CRUD·유지 | taste PUT/DELETE, posts CRUD·FK | 가상2계정 / 저장·조회·수정·삭제·새로고침 / DB 반영 | JUnit + B01/B04/B08 PASS |
| 가입·로그인·비밀번호 해시 | SignupService·SecurityConfig | 가입 후 별도 로그인, 원문 미저장·오류 인증 차단 | 기존 회귀/이번 B01 PASS |
| 역할/소유권 | 수신/발신·연결 당사자·작성자 | 제3자/상대 글 변경 /403·원문 유지 | Social/P0Workflow + B04/B07 PASS |
| 상태 전이·일관성 | InterestService·UserPairLocks | 수락/취소 경합·연결 INSERT 실패 / 한 승자·롤백 | 기존 실제 PostgreSQL 테스트 PASS |
| DB 제약·업그레이드 | V1~V5·22 Entity | V4 기존 UUID/해시/선호 → V5 / 보존·재적용0 | SocialMigrationContractTest PASS |
| 세션·CSRF | SecurityConfig·HttpClient | CSRF 누락 POST /403, 익명 GET401·세션 안 만듦 | JUnit + B07 PASS |
| 팔로우 | follows UNIQUE·공개 검사 | 공개 상대 팔로우·재조회·비공개 전환 / 유지·숨김 | SocialWorkflow + B01/B05 PASS |
| 음악 대화 | room/messages·멱등 키 | 양측 송수신·중복 전송 / 실제 표시·행1개 | SocialWorkflow + B02 PASS |
| 공동 목록 | playlist UNIQUE·쌍 잠금 | 제목·곡 추가삭제·101번째 / 같은 목록·409 | SocialWorkflow + B03 PASS |
| 피드/댓글/좋아요 | parent 공개·작성자 검사 | 작성/수정/삭제·중복좋아요·비공개 / 반영·숨김 | SocialWorkflow + B04/B05/B08 PASS |
| 연결 해제와 기록 | connection_key·사용자 FK | 해제 후 조회·재연결 /404·기록 보존·새 방 | SocialWorkflow + B07/DB PASS |
| 실제 화면·반응형 | 기존 토큰·확장 React | Chrome1440/390·실제 API / 오류·가로 넘침 없음 | B01~B08 PASS |
| JCloud 외부 접속 | 기존 assessment 배포 | 공개 주소·가상 로그인/핵심 화면 |12/7 전체,12/8 읽기 점검 PASS. 신규 확장 미배포 |
| 외부 음악 | 기존 provider/resolve·검수 CLI | fixture와 실공급자 분리 |12/5 실제7요청200·MB Recording PASS. 이번 재호출 없음 |
| 제출 재현성 | README·PDF·AI·실행 명령 | 로컬 빌드/실행·DB 초기화 설명 | 문서/링크·PDF12쪽 검토. 영상/LMS/최종 Git 게시 후속 |

## 이번 실제 결과와 제한

- 백엔드218개 PASS(실패/오류/제외0), 프론트128개 PASS/17파일, bootJar와 TypeScript/Vite 빌드 PASS. OpenAPI 작업55개와 실제 Controller 일치, 생성 타입 검사 PASS.
- 실제 브라우저8그룹 PASS, JS 오류0·예상하지 않은500응답0. Spring·PostgreSQL·Vite는 이 검사만을 위해 임시 loopback 포트에서 실행하고 종료했다. 운영/개발 DB는 사용하지 않았다.
- 검증 종료 시 users2/artists7/tracks50/messages2/follows2/playlists1/playlist_tracks1. 글 삭제 후 posts/likes/comments0이며 연결을 지워도 대화·목록 기록은 유지됐다.
- 새 기능은 현재 dev 작업트리에만 있다. 공개 JCloud는 f7f7363 대응 기존 핵심 버전이며 V4/14테이블/34작업이다. 커밋·푸시·병합·배포는 하지 않았다.
- 승인 곡 표지0/50, TheAudioDB 곡 참여자 전체 검증, HTTPS, 미확정 탈퇴/초대 철회는 미완료다. 실시간 푸시/읽음·그룹 채팅·메시지 수정삭제는 구현 범위에 없다.

## 실패와 수정 관리

테스트 헬퍼의 이름 충돌과 ACCEPTED fixture의 종료 시각 누락을 수정했다. 확장 이력 테이블의 사용자 FK 누락을 실제 DB 검사에서 발견해 추가했다. 로그의 비동기 보관 정리는 실제 작업 완료를 기다리도록 검사했다. 브라우저 편집에서 본문이 사라지는 선택자와 textarea 이름을 고정 식별자·명확한 접근성 이름으로 수정했다. [첫 브라우저 실패](verification/2026-12-08/social-browser-initial-failure.json)를 성공으로 덮지 않고 남겼다. 최종 성공은 수정 후 전체8그룹 실행이다.

## 보고서 재생성과 시각 검수

Chrome·설치된 Playwright 모듈을 준비한다. 모듈을 기본 require로 찾을 수 없으면 `TUNIT_PLAYWRIGHT_MODULE`에 절대 경로를 지정한다. Chrome 실행 파일은 `TUNIT_CHROME_PATH`로 지정할 수 있다. 앱 서버는 필요 없다.

```sh
python3 scripts/build-report.py
node scripts/build-report.cjs
```

현재 자동 검사/실제 브라우저 증거가 실패 상태면 생성기를 중단한다. HTML과 동일한 한글 폰트·print CSS로 PDF를 만든다. 빌드 시 모든 이미지 로드와 본문/푸터 경계를 검사한다. 이번 PDF는 PDFKit으로12쪽 전부 PNG 렌더링한 뒤 한글·줄바꿈·표·이미지·여백을 육안 확인했다. Linux에서는 `pdftoppm -png docs/report.pdf /tmp/tunit-report-page`로 같은 확인을 한다. 출력 PDF가 달라지면 시각 검사도 다시 한다.

## 후속 작업

최신 코드를 검토·커밋하고 dev에 반영 → 운영 백업/명시적 재배포 → 확장 기능 공개 E2E → 보고서의 배포 버전/최종 SHA 갱신 → 1~3분 시연 영상 → LMS 제출 순서다. 현재 main은 빈 기준선이므로 제출 링크는 dev와 최종 SHA를 명시한다. 채점 환경 종료12/21 23:59:59 KST가 실제 채점 기간을 덮는지 별도로 확인한다. 사용자가 이번에 나중에 하겠다고 한 제출/운영 단계는 수행하지 않았다.
