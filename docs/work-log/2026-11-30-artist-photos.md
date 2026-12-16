# 2026-11-30 수정된 외부 음악 명세: 아티스트 사진

## 요청과 기준

수정된 Notion ‘외부 음악 API 연동·카탈로그 적재·YouTube Music (Codex 구현 명세)’를 다시 읽고 구현했다. linked 권한 검수 문서도 대조했다. [명세 변경·출처·미완료 대조](../artist-photo-implementation-review.md). 시작 backend/d356a51, 기존 README 실행 코드·온보딩 진단 기록은 보존했다. 서브에이전트/Notion 수정/Git 업로드는 수행하지 않았다.

## 실제 생성·수정

- `backend/src/main/resources/db/migration/V3__artist_image_url.sql`: nullable artists.image_url TEXT 하나 추가. V1/V2·14테이블·기존 UUID/선호 유지.
- `backend/src/main/java/com/tunit/music/{Artist,ArtistSummary,CatalogMapper}.java`: 사진 Entity/DTO/안전 URL 매핑.
- `backend/src/main/java/com/tunit/music/importing/{ImportManifest,ReviewedCatalogManifest,CatalogData,CatalogImportService,ReviewedCatalogAdapter,CatalogWriter,AudioDbClient,ArtistImageResolver}.java`: 수동/MB 이미지 승인 및 정확한 ID, AudioDB thumbnail 후보 분리, 동일 UUID upsert·null 보존. 기존 관리자 CLI만 사용.
- `backend/catalog/{artist-photos-reviewed.json,artist-photo-source-review.json}`: 별도 opt-in 실제 개발 사진6명. 기존7명/50곡 시드는 무수정. 실제 승인된 앨범 front 표지는0곡.
- `backend/src/test/java/com/tunit/foundation/{ArtistImageTest,DatabaseFoundationTest}.java`: V2→V3/재실행/14테이블·선호 FK/가중치, catalog/nested DTO·인증, host/권리/ID·오프라인·AudioDB 후보 테스트6개 추가 및 현재 버전3 확인.
- `contracts/backend-foundation.openapi.json`, `frontend/src/api/generated.ts`: optional nullable ArtistSummary.imageUrl 계약/생성 타입. public30 API 유지.
- `frontend/src/{types/index.ts,api/http.ts,components/ui.tsx,features/taste/Onboarding.tsx,features/matching/Person.tsx,app/App.tsx}`: HTTP 사진 전달, lazy/alt, 이미지 실패 모노그램 복귀, 공통 아티스트 사진, 기존 하단 출처 링크. 디자인/색상/선택·인증·추천 정책 보존.
- `frontend/public/assets/catalog-media/credits.html`: 실제 사진 저작자·원본·라이선스·크롭 고지. 사진 바이너리/프록시/새 외부 키 없음.
- `frontend/src/{api/http.test.ts,app/App.test.tsx,components/MusicMedia.test.tsx}`: nullable/중첩 매핑·오류 fallback·5선택/해제3검사 추가.
- `frontend/design/{showcase.html,README.md}`: 실제 마크업과 출처 링크를49상태 보드에 재생성. 보드 데이터는 mock이며 실제 이미지 성공 증거와 구분.
- `README.md`, `backend/{README.md,catalog/README.md}`, `contracts/README.md`, `docs/{README.md,api-spec.md,architecture.md,screens.md,test-results.md,artist-photo-implementation-review.md}`, 작업 기록/목록: 실행·계약·보존·데이터 확보와 검증을 구분해 안내.

## 검증

| 검사 | 실제 결과 |
| --- | --- |
| `backend/scripts/test-postgres.sh` | **122 PASS / FAIL0 / ERROR0 / SKIP0**, bootJar PASS, SCRAM 임시 DB 생성 후 종료·정리 |
| `npm test` | **101 PASS**, 13개 파일 |
| `npm run build` | **PASS** |
| `node frontend/design/generate.mjs` | **3 PASS**,49상태 생성 |
| `node contracts/generate-types.mjs --check` | **PASS** |
| `git diff --check` | **PASS** |
| 실제 이미지 출처/파일 검토 | **사진6/7명**: 설명/저작자/라이선스·실제 사진·200 응답/최종 HTTPS 호스트 확인. **앨범 표지0/50곡** |
| 브라우저→실제 HTTP Spring→PostgreSQL | **실행 승인 대기**. 완성된 격리 실행/검증 도구를 준비했으며 mock/DOM 결과로 대체하지 않음 |

최초 새 테스트 실행에서 Java 테스트 helper 이름 충돌과 mock 가입 닉네임 길이로 컴파일/테스트1개가 실패했다. 테스트 설정을 수정한 최종 실행이 위 수치다. 백엔드 원본 동작을 우회하거나 인증을 약화하지 않았다. 보드 생성 스크립트 자체가3검사를 실행하는 방식이며 별도 .test.mjs glob은 존재하지 않아 실행하지 않았다.

## 미완료·범위

- 실제 사진6명 외 The Beatles 사진1명은 이용 범위 미확정으로 null. 승인된 실제 앨범 표지는 **0/50곡, 확보 미완료**. 정상 fallback을 표지 확보 성공으로 보고하지 않는다.
- 직전 진단의5173은 기본 mock(예시12명)이었으며 이번 마지막 읽기 확인에서는 **5173 연결 거부(ConnectionRefused)** 였다. 사용자 서버를 시작/재시작하지 않았고 환경변수/기존 DB는 변경하지 않았다. HTTP 사진은 관리자 명시 적재와 Spring의 승인 host 주입이 필요하다.
- 실제 서비스 GENRE/MOOD 및 상업 공개·초상권 검수는 별도다. 격리 E2E의 `[E2E]` 태그는 테스트 목적이며 공개 카탈로그를 수정하지 않는다.
- 실제 개발 DB 적재·JCloud·공급자 전체 품질은 미검증. 외부 서비스/자동 동기화/신규 공개 쓰기 API는 추가하지 않았다.

## 한국어 커밋 메시지

`feat: 검수된 아티스트 사진 적재와 표시 및 V3 마이그레이션 구현`

실제 커밋·푸시·병합은 하지 않았다.
