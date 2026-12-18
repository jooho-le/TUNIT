# 보고서 설계·검증 관리

2026-12-18. 과제 안내문8쪽과 현재 코드·계약·날짜별 실행 근거를 대조한다. 단독 프로젝트이므로 팀원별 기여율을 만들지 않는다. 현재 최종 PDF는 Docker 실행 재현을 포함한13쪽이다. [전체 내용·최종 PDF 검수](verification/2026-12-18/report-content-review-qa.json).

2026-12-15 보고서 문체를 정리하고 HTML/PDF를 재생성했다. [최종 PDF 검수](verification/2026-12-15/report-qa.json)는 12쪽 렌더링 결과이며, 구현·실행 검증 기준일은 2026-12-08로 유지했다.

2026-12-18 사용자 승인으로 채점 기한을2027-01-15까지 연장하고 보고서의 현재 운영 기한만 갱신했다. 기능 검증 기준일은12/8로 유지하며, [기간 갱신 당시12쪽 검수](verification/2026-12-18/assessment-extension-report-qa.json)와 [기한 연장 실제 검증](verification/2026-12-18/assessment-extension.json)을 구분한다.

전체 재검토에서 페이지 기본 크기(사람 추천10/일반 목록20), 현재 배포/이용 기한, Docker 검증 누락, 추천/외부 공급자 검증의 한계를 보완했다. 과거218/128·공개13그룹과12/16·12/18 검증을 같은 날의 재실행 결과로 합치지 않는다.

## 자료와 변경 경로

| 자료 | 정본 / 갱신 방법 |
| --- | --- |
| 최종 제출물 | [report.pdf](report.pdf). LMS에도 같은 파일을 제출 |
| 편집 원본 | [report.html](report.html), 텍스트/구성은 [생성 스크립트](../scripts/build-report.py)에 반영 후 재생성 |
| 설계 | [아키텍처](architecture.md), [ERD](erd.md), [상태전이](state-transitions.md), [OpenAPI](../contracts/backend-foundation.openapi.json) |
| 실제 공개 배포 | [12/8 JCloud13그룹](verification/2026-12-08/jcloud-final-submission.json) · [12/18 현재 배포/연장8그룹](verification/2026-12-18/assessment-extension.json) |
| 실제 증거 | [자동 검사](verification/2026-12-08/automated.json), [브라우저8그룹](verification/2026-12-08/social-browser.json), [DB](verification/2026-12-08/social-db.json) |
| AI/외부 자료 | [활용 기록](ai-usage.md), [이미지 권리 검토](artwork-source-review.md) |
| 캡처·도표 | [자산/출처](report-assets/README.md). 최신 공개 캡처와 과거 로컬/공개 캡처를 구분 |
| 변경 파일 전체 | [최종 제출 보완 목록](verification/2026-12-08/final-submission-files.json), [이전 확장 구현 목록](verification/2026-12-08/changed-files.json). 기존 감사 기록도 보존 |

실행 코드가 바뀌면 관련 테스트를 다시 실행하고 증거·보고서·API/생성 타입을 함께 맞춘다. 코드 테스트 통과를 실제 외부 API/공개 배포 성공으로 승격하지 않는다. 보고서 재생성만으로 테스트를 재실행한 것은 아니다.

## 요구사항과 검증 추적

| 항목 | 구현 근거 | 준비 / 행동 / 기대 | 실제 결과 |
| --- | --- | --- | --- |
| 주요 데이터 CRUD·유지 | taste PUT/DELETE, posts CRUD·FK | 가상2계정 / 저장·조회·수정·삭제·새로고침 / DB 반영 | JUnit + B01/B04/B08 PASS |
| 가입·로그인·비밀번호 해시 | SignupService·SecurityConfig | 가입 후 별도 로그인, 원문 미저장·오류 인증 차단 | 기존 회귀 + 외부 P01/P05 PASS |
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
| JCloud 외부 접속 | 현재dev4a99f77·기한2027-01-15 | 공개 주소·가상 로그인·취향·추천·보호 |12/8 전체13그룹·12/18 연장8그룹/기존 데이터 보존 PASS |
| Docker 재현 | Compose·export/load·전용 볼륨 | 이미지 load/빈 DB·실제 UI·정지/재적재 |12/16 ARM64/AMD64 각각HTTP10·Chrome6 PASS·23테이블 지문 동일 |
| 외부 음악 | 기존 provider/resolve·검수 CLI | fixture와 실공급자 분리 |12/5 실제7요청200·MB Recording PASS. 이번 재호출 없음 |
| 제출 재현성 | README·PDF·AI·실행 명령 | 로컬 빌드/실행·DB 초기화 설명 | 문서/링크·현재PDF13쪽 검토. 영상/LMS/최종 Git 게시 후속 |

## 12/8 기능 구현 검증 이력

- 백엔드218개 PASS(실패/오류/제외0), 프론트128개 PASS/17파일, bootJar와 TypeScript/Vite 빌드 PASS. OpenAPI 작업55개와 실제 Controller 일치, 생성 타입 검사 PASS.
- 최신 실제 외부 브라우저13그룹 PASS, JS 오류0·예상 밖500응답0. JCloud/Nginx/Spring/PostgreSQL의 실제 경계를 확인했고 합성 계정 두 개만 추가했다. 이전 임시 loopback8그룹 결과는 별도 이력으로 보존한다.
- 공개 검증용2계정은 COMPLETE·선호10명/20곡/태그4개·BCrypt이며 messages2/follows2/playlists1/목록곡1을 확인했다. 자신의 글 삭제 후 posts/likes/comments0, 연결 해제 후 현재 연결0·과거 ACCEPTED1과 이력은 보존했다. 원래 모든14개 테이블의 행은 새 합성 행을 제외해 동일 지문을 확인했다.
- 코드06ce60d는 dev에 게시되어 공개 JCloud로 배포했다. V5/22테이블/55작업이다. 실제 외부13그룹을 재검증했다. 이번 최종 문서 변경은 아직 로컬이며 추가 커밋/푸시는 수행하지 않았다.
- 승인 곡 표지0/50, TheAudioDB 곡 참여자 전체 검증, HTTPS, 미확정 탈퇴/초대 철회는 미완료다. 실시간 푸시/읽음·그룹 채팅·메시지 수정삭제는 구현 범위에 없다.

## 이후 검증과 현재 상태

12/16에는218/128 회귀와 Docker ARM64/AMD64 각HTTP10/Chrome6그룹을 확인했다.12/18에는 같은 앱 소스를dev4a99f77로 재배포해 기간을2027-01-15까지 연장하고 기존 계정Chrome8그룹을 확인했다. 이번 보고서 전체 재검토에서는 새 업무 E2E/외부 공급자 호출을 하지 않고 코드/계약/기록 대조·생성 타입·실제 공개 만료 메타데이터·PDF13쪽 렌더링을 확인했다.

## 실패와 수정 관리

테스트 헬퍼의 이름 충돌과 ACCEPTED fixture의 종료 시각 누락을 수정했다. 확장 이력 테이블의 사용자 FK 누락을 실제 DB 검사에서 발견해 추가했다. 로그의 비동기 보관 정리는 실제 작업 완료를 기다리도록 검사했다. 브라우저 편집에서 본문이 사라지는 선택자와 textarea 이름을 고정 식별자·명확한 접근성 이름으로 수정했다. [첫 브라우저 실패](verification/2026-12-08/social-browser-initial-failure.json)를 성공으로 덮지 않고 남겼다. 당시 최종 성공은 수정 후 전체8그룹 실행이다. 후속 공개 배포에서는 P01~P05와 B01~B08의13그룹을 실제 외부 환경에서 추가 검증했다.

## 보고서 재생성과 시각 검수

Chrome·설치된 Playwright 모듈을 준비한다. 모듈을 기본 require로 찾을 수 없으면 `TUNIT_PLAYWRIGHT_MODULE`에 절대 경로를 지정한다. Chrome 실행 파일은 `TUNIT_CHROME_PATH`로 지정할 수 있다. 앱 서버는 필요 없다.

```sh
python3 scripts/build-report.py
node scripts/build-report.cjs
```

현재 자동 검사/실제 브라우저 증거가 실패 상태면 생성기를 중단한다. HTML과 동일한 한글 폰트·print CSS로 PDF를 만든다. 빌드 시 모든 이미지 로드와 본문/푸터 경계를 검사한다. PDF는 PDFKit으로현재13쪽 전부 PNG 렌더링해 한글·줄바꿈·표·실제 배포 이미지·여백을 확인한다. 최종 출력 검수는 [12/18 전체 내용 검수 기록](verification/2026-12-18/report-content-review-qa.json)을 따른다. Linux에서는 `pdftoppm -png docs/report.pdf /tmp/tunit-report-page`로 같은 확인을 한다. 출력 PDF가 달라지면 시각 검사도 다시 한다.

## 후속 작업

코드 dev 반영·백업/재배포·공개 E2E·보고서 배포 결과 갱신을 완료했다. 다음은 최종 문서 커밋/푸시 → [촬영 대본](submission/video-script.md)으로 본인1~3분 시연 영상 → [제출 양식](submission/README.md)과 PDF를 LMS에 제출하는 순서다. 현재 main은 빈 기준선이므로 제출 링크는 dev와 최종 SHA를 명시한다. 채점 환경은12/18 사용자 승인으로2027-01-15 23:59:59 KST까지 연장했다. 기존 계정 Chrome8그룹과 전체 기존 행/운영 설정 보존은 [연장 근거](verification/2026-12-18/assessment-extension.json)에 기록했다. 실제 영상 촬영·LMS 제출과 이번 문서 변경의 Git 게시는 수행하지 않았다.
