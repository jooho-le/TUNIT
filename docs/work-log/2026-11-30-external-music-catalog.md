# 외부 음악 카탈로그·표지·YouTube Music 구현

날짜: 2026-11-30. 기준 `dev`의 `1cc1192`. 실제 커밋·푸시·병합 없음.

## 요청과 출처

- Notion [외부 음악 API 연동·카탈로그 적재·YouTube Music (Codex 구현 명세)](https://app.notion.com/p/427d062130a981e99051fe625efec90d) 전체와 연결된 [외부 음악 데이터·앨범 표지 이용권한 검수](https://app.notion.com/p/427d062130a9817589e9ec81cca52662)를 읽고 비교했다. Notion은 수정하지 않았다.
- 시작 `backend`가 dev보다20커밋 뒤인 것을 확인했다. 사용자가 “dev 위에 개발”하도록 지시해 `git switch dev`만 수행했다. 기존 backend·main·원격 이력과 무관한 디자인 원본은 보존했다.
- 기존 V1/V2·14개 테이블·30개 HTTP 작업·세션/CSRF·추천/초대/관심 로직·최신 디자인과 세 가지 색상을 유지한다. 서버 실행·서브에이전트·자동 수집은 하지 않는다.

## 변경 내용

### 관리자 수집

- 일반 사용자 API와 분리한 일회성 non-web CLI를 추가했다. 검색 후보는 REVIEW만 출력하고 적재하지 않는다. manifest의 기본 동작은 dry-run이며 Flyway까지 비활성화해 스키마/데이터를 쓰지 않는다. 명시 `--apply`만 카탈로그를 저장한다.
- MusicBrainz 정확한 Artist/Recording MBID·원본 제목/이름·전체 크레딧을 확인한다. PRIMARY/FEATURED는 검토된 manifest를 받으며 제목/검색 순위만으로 합치지 않는다. 기존 내부 UUID·선호 FK·가중치를 유지하고 신규 recording은 별도 UUID로 저장한다.
- V1의 `(source,external_id)` 부분 UNIQUE를 재사용하고 apply의 advisory lock·단일 트랜잭션·롤백/동시성 검사를 추가했다. 기존 관계를 삭제하지 않는다. 검토된 metadata가 없으면 기존 URL을 임의로 지우지 않는다.
- 고정 HTTPS 공급자만 호출하며 리다이렉트 금지·1MiB 본문 상한·요청10초·최대3회 재시도/백오프를 둔다. MusicBrainz 최소1.1초·TheAudioDB 최소2.1초 간격, 429 제한 대기, CLI 중복 실행 잠금/마지막 간격 대기를 적용했다. 같은 출발 IP의 다른 OS계정/서버 간 조율은 운영 측에서 필요하다.
- 기본 MusicBrainz/TheAudioDB OFF, 의미 있는 연락처 User-Agent, 서버 환경의 키·DB 자격증명만 사용한다. CLI 실패는 요약 코드만 남기며 원문 응답/키/예외 본문을 출력하지 않는다.
- 표지는 권리 근거·정확한 release/group 관계·후보 URL·승인 HTTPS 호스트가 맞아야 저장한다. CAA community approved를 저작권 허가로 해석하지 않는다. TheAudioDB는 추가 opt-in이다. 이미지 다운로드/프록시는 추가하지 않았다.
- provider 장르 자동 수입은 하지 않는다. 직접 검수 또는 보조 데이터의 출처/라이선스 기록이 있는 기존 활성 GENRE만 연결하며 MOOD·미확인/비활성 태그를 제외한다. 누락 장르는 빈 관계로 남긴다.

### 프론트

- 기존 `TrackSummary.artworkUrl`을 view type과 공통 `Art`에 전달했다. HTTPS img·lazy/async·no-referrer를 사용하고 null/안전하지 않은 URL/onError 시 기존 추상 아트로 복귀한다.
- 허용된 직접 음악 URL은 ‘음악 듣기’, 나머지는 URLSearchParams로 만든 ‘YouTube Music에서 찾기’ 링크를 제공한다. null/undefined/빈 값/위험한 URL 모두 대체하며 target/rel로 안전한 새 탭을 사용한다.
- 온보딩의 곡 선택 버튼과 듣기 링크를 형제로 분리했다. 듣기로 선택 수가 바뀌지 않고 10곡 선택·해제·저장을 유지한다. HTTP에서도 검색을 노출하며 직접 추가는 기존 mock 전용으로 한정했다.
- 곡 검색 결과0건은 외부 검색만 제공하고 TUNIT 곡/선호를 새로 만들지 않는다. 49상태 디자인 HTML도 현재 코드로 다시 생성했다.

## 관련 파일

| 분류 | 실제 생성·수정 경로 |
| --- | --- |
| 새 관리자 코드 | `backend/src/main/java/com/tunit/music/importing/ImportManifest.java`, `ProviderHttp.java`, `MusicBrainzClient.java`, `ArtworkResolver.java`, `ProviderConfig.java`, `CatalogImportService.java`, `CatalogImportCli.java` |
| 기존 Spring 연결 | `backend/src/main/java/com/tunit/TunitApplication.java`, `music/Artist.java`, `ArtistRepository.java`, `Track.java`, `TrackRepository.java` |
| 관리자 실행/검수 | `backend/scripts/import-music.sh`, `backend/catalog/README.md`, `import-manifest.example.json`, `audit-duplicates.sql`, `source-review.md` |
| 서버 설정 | `backend/src/main/resources/application.yml`, `backend/.env.example` |
| 새 서버 테스트 | `backend/src/test/java/com/tunit/foundation/ExternalMusicProviderTest.java`, `ExternalMusicImportTest.java`, `backend/src/test/resources/external-music/artist.json`, `recording.json` |
| 공통 프론트 | `frontend/src/features/musicLinks.ts`, `frontend/src/types/index.ts`, `frontend/src/components/ui.tsx`, `SongRow.tsx`, `frontend/src/styles/flows.css` |
| 화면/HTTP | `frontend/src/features/discovery/Music.tsx`, `frontend/src/features/taste/Onboarding.tsx`, `frontend/src/api/http.ts`, `frontend/.env.example` |
| 프론트 테스트 | `frontend/src/components/MusicMedia.test.tsx`, `frontend/src/api/http.test.ts`, `frontend/src/app/App.test.tsx` |
| 디자인 보드 | `frontend/design/showcase.html`, `frontend/design/README.md` |
| 안내/기록 | `backend/README.md`, `docs/README.md`, `docs/api-spec.md`, `docs/screens.md`, `docs/test-results.md`, `docs/external-music-implementation-review.md`, 이 파일, `docs/work-log/README.md` |

위 표의 축약 파일명은 해당 행 첫 파일과 같은 폴더다. `contracts/`·기존 Flyway V1/V2·원본 `Design_Figma/`는 변경하지 않았다. 새 migration은 없다. `.preview/`와 `build/`의 테스트 로그/캡처/생성물은 Git 대상에서 제외한다.

## 검증 결과

| 실행 | 최종 결과 |
| --- | --- |
| `backend/scripts/test-postgres.sh` | **100 PASS, FAIL0/ERROR0/SKIP0**, 기존72+신규28. bootJar PASS |
| 임시 PostgreSQL 조회 | **PASS**, Flyway1/2·업무14테이블. 테스트 후 자신이 만든 SCRAM 클러스터 종료/삭제 |
| 관리자 테스트 | dry-run 무쓰기·명시 apply/재적용·동시 apply·UUID/FK/가중치·FEATURED·중복 감사·실제 DB 오류 롤백·권리/장르 게이트·실패 보고 PASS |
| 공급자 fixture 테스트 | 매핑·신원 충돌·UA/간격/백오프·연결 실패·CAA/AudioDB fallback·기본OFF·입력 오류 비노출 PASS |
| `npm test` | **98 PASS**, 13파일 |
| `npm run build` | **PASS**, TypeScript/Vite |
| `node contracts/generate-types.mjs --check` | **PASS**, 기존 API/생성 타입 보존 |
| `node frontend/design/generate.mjs` | **3 PASS**, 49상태 재생성 |
| HTTP 모의 Playwright | **3묶음 PASS**, 오류0. 표지/독립 새 탭·10곡 CSRF PUT/새로고침·빈 검색/1440·390·320px 가로 넘침 없음 |
| `bash -n backend/scripts/import-music.sh` / CLI `--help` | **PASS**, 서버·DB 연결 없이 빌드/도움말 확인 |
| 실제 MusicBrainz CLI `--search-artist BTS` | **FAIL**, 종료2 `PROVIDER_UNAVAILABLE`; 최대3회 제한 재시도 후 유효 응답/적재 없음 |
| `git diff --check` | **PASS** |

초기 백엔드94개 실행에서는 기존 V1 UNIQUE를 놓친 중복 검사1개가 실패했다. 실제 제약을 확인하고 불필요한 V3와 잘못된 가정을 제거해 최종100개를 재실행했다. 프론트 기능 검사는 통과했지만 테스트의 불필요한 `exact` 옵션이 타입 검사에 걸려 제거했고 최종 빌드를 다시 통과했다. 모두 수정 이력이며 성공을 가정해 기록하지 않았다.

임시 PostgreSQL은 실제 DB다. MockMvc는 실제 Spring 필터/업무/DB를 검사하지만 HTTP 서버를 열지 않았다. 브라우저는 실제 HTTP 모드 빌드를 사용하되 API·검증용 SVG·외부 탭에 모의 응답을 제공했다. **브라우저와 Spring/PostgreSQL을 잇는 전체 EXT-16 E2E는 수행하지 않았다.** 실제50~100곡·권리/검색 품질·실제 표지/외부 재생까지 성공한 것으로 보고하지 않는다.

로컬 증거: `backend/build/test-results/test/`, `backend/build/reports/postgres-verification.txt`, `.preview/external-music-2026-11-30/`의 프론트/보드/CLI 로그와 브라우저 JSON·PNG. EXT별 세부 결과는 [설계 대조](../external-music-implementation-review.md)에 있다.

## 남은 사항과 다음 순서

1. 실제 MusicBrainz 응답 미확보 원인(네트워크/TLS/공급자)을 분리 확인한다. 같은 실패를 자동 반복하지 않는다.
2. 실제50~100곡의 MBID/버전/전체 참여자와 기존 GENRE UUID를 검수한다. 표지 사용 근거·정확한 release/group·호스트·최종 URL은 별도로 확인한다. 승인 표지는 현재0건이다.
3. 전용 개발 DB의 dry-run 보고를 검토한 뒤 승인한 manifest만 apply·재적용해 품질 통계를 기록한다. 빈 예시 JSON은 실데이터가 아니다.
4. 사용자가 서버 실행을 허가한 환경에서 브라우저↔Spring↔PostgreSQL EXT-16을 수행한다. 국내곡 검색 성공률·커버 부족률을 측정한다.

사용자 API/인증/디자인 기본값, 실제 키, 개발 DB, Notion은 변경하지 않았다. 외부 공급자/TheAudioDB의 활성화나 이미지 권리를 임의로 확정하지 않았다.

## 한국어 커밋 메시지

```text
feat: 관리자 음악 카탈로그 적재와 표지·YouTube Music 연결 구현
```
