# 외부 음악 명세 변경 대조 — 아티스트 사진

기준일: 2026-11-30. [수정된 Notion 명세](https://app.notion.com/p/427d062130a981e99051fe625efec90d)(수정 시각 2026-11-29T22:53:41Z)와 [권한 검수](https://app.notion.com/p/427d062130a9817589e9ec81cca52662)를 읽었다. 시작 브랜치 backend, HEAD d356a51. 기존 README 실행 안내와 진단 작업 기록은 보존했다.

## 기존 코드와 달라진 요구

| 항목 | 작업 전 | 반영 |
| --- | --- | --- |
| 아티스트 사진 | DB·Java DTO·프론트 경로 없음 | V3 nullable image_url, Entity/importer/ArtistSummary/CatalogMapper, OpenAPI→TS, HTTP view model, 온보딩/공통 아티스트 표시 |
| 곡 표지 | 코드 있음, 실제 데이터 0/50 | 기존 경로 유지. 사진을 표지로 대신 넣지 않음. 확인된 실제 표지 0/50 유지 |
| 데이터 보존 | V1/V2·14테이블·UUID·선호 FK | 기존 마이그레이션 무수정. V2→V3·재실행·선호/가중치 보존 검사 |
| 수동 수집 | 7명·50곡, 이미지 전부 null | 기존 메타데이터 시드 유지 + 별도 opt-in 사진 manifest 6명. (source, external_id)로 같은 UUID 갱신 |
| 사진 승인 | 없음 | 권리 승인·아티스트 ID·HTTPS exact host 독립 검사. TheAudioDB 후보는 별도 승인 및 후보 URL 일치 필수 |
| 표시 실패 | 곡 표지 fallback | 사진 null/비안전 URL/onError에서도 도형+모노그램. lazy·alt·5명 선택·해제 유지 |
| 모드 | 기본 mock, 예시12명 | 기본값/사용자 env 유지. HTTP에서 DB7명/50곡과 비교해야 함 |

명세 앞부분의 예전 ‘아티스트 사진 제외’와 최신 추가 범위가 충돌한다. 가장 최근의 정본 보완이 명시적으로 사진 구현을 필수로 바꿨으므로 이를 적용했다. 장르·추천 가중치·초대·인증 정책은 새로 확정하지 않았다. 공개 엔드포인트 수는30개이며 관리자 실행은 기존 CLI뿐이다.

## 실제 자산 검수

[기계 판독 출처](../backend/catalog/artist-photo-source-review.json), [사진 전용 manifest](../backend/catalog/artist-photos-reviewed.json), [서비스 출처 페이지](../frontend/public/assets/catalog-media/credits.html).

- 승인한 개발용 아티스트 사진 **6/7명**: BTS, Coldplay, IU, NewJeans, Halsey, Sia. 각 파일의 설명/저작자/라이선스 및 실제 사진을 대조했고 HTTPS 최종 호스트 upload.wikimedia.org의 200 이미지 응답을 확인했다. 단순 응답 성공을 권한 근거로 삼지 않았다.
- IU의 CC BY-SA 이미지 파생 부분은 동일 라이선스를 유지한다. 서비스에서 하단 ‘이미지 출처’로 저작자·원본·라이선스·표시 크롭을 고지한다. 사진은 외부 원본 URL을 사용하며 레포에 사진 바이너리를 복제하거나 프록시를 추가하지 않는다.
- The Beatles 후보의 미국 내 저작권 고지 부재 근거는 한국 서비스에 대한 이용 범위를 확정하기 어려워 이번 manifest에서 제외했다. BTS는 공식 White House 사진의 연방정부 저작물 표시를 개발 검수 근거로 사용했으며 초상·보증 권리나 상업 출시 승인으로 확대하지 않는다.
- 실제 곡 앨범 front 표지 **0/50곡**. 예를 들어 Commons의 Parachutes ‘album cover’ 후보를 실제 열어보니 디스크 라벨이어서 제외했다. 저작권 표시·사용 허가를 확인하지 못한 BE/Parachutes 등은 승인하지 않았다. 로고·아티스트 사진으로 표지를 대체하지 않는다.
- 이미지 확보는 **부분 완료**이며 앨범 표지 확보·상업 공개 검수는 미완료다. 도형 Art가 정상 표시되는 결과를 실제 커버 성공으로 보고하지 않는다.

## 적재 및 보안

기본 host 목록은 계속 비어 있다. 검수한 사진만 사용할 관리자가 import와 Spring 모두에 `CATALOG_ARTWORK_HOSTS=upload.wikimedia.org`를 명시한다. CLI는 네트워크 없이 승인 기록을 검증한다. 사진 원본의 현재 최종 호스트는 확인했지만 향후 변경/삭제/리다이렉트까지 보장하지 않는다. 에러는 기본 아트로 처리한다. 개인 키·DB 비밀번호를 manifest에 넣지 않는다.

기존7명/50곡 시드를 먼저 적용하고 별도 사진 manifest를 dry-run→명시 apply 한다. null 입력은 기존 승인 URL을 지우지 않고, 같은 사진 재적용은 중복/업데이트0이다. 미승인 사진은 리뷰 사유와 함께 제외한다. 의도적인 이미지 철회/삭제 도구는 이번에 추가하지 않았다.

## 검증 범위

- 백엔드: 최초122개 PASS 후, 장애 대응 문서까지 대조한 후속 검사에서 **123개 PASS**(기존116+사진6+503 수동 계획1), bootJar PASS. [후속 대조](external-music-resilience-review.md). 실제 non-web CLI로 metadata7명/50곡+사진6건·재적용0·선호 보존을 추가 확인했다. V2→V3/재실행·14테이블·선호 가중치 보존·HTTP MockMvc DTO·승인/호스트/ID·수동 오프라인 적재·AudioDB 후보 검사.
- 프론트: 사진 표시/오류/모노그램·5명 선택/해제·HTTP 매핑을 추가. 최종 수치는 작업 기록 및 test-results의 최신 결과를 따른다.
- 실제 브라우저 HTTP E2E: 별도 loopback Spring/Vite/임시 PostgreSQL 실행 도구와 실제 7명/50곡+6사진 입력을 준비했다. 실행 승인/실제 결과를 별도로 기록한다. 모의 API로 성공 처리하지 않는다.
- 메타데이터 시드에는 승인 GENRE/MOOD가 없다. 실제 서비스 취향 완성을 위해서는 별도 태그 검수가 필요하다. 격리 E2E에는 `[E2E]` 표기 테스트 태그2개만 사용하며 서비스 데이터/아티스트 장르라고 보고하지 않는다.

실행 증거는 `.preview/artist-images-2026-11-30/`, PostgreSQL 테스트 보고는 `backend/build/reports/`에 저장한다. 사용자5173·기존DB·환경 설정은 바꾸지 않는다. 마지막 read-only 확인에서5173은 연결 거부 상태였다. 이전 mock 진단 결과를 현재 실행 중이라는 뜻으로 확대하지 않는다.
