# 실제 외부 음악 API 연결 확인

- 날짜: 2026-12-05(KST)
- 요청: Nginx는 실제 실행 시 검증하고, 이번에는 실제 외부 음악 API 연결만 확인.
- 기준: `/Users/leejooho/Developer/TUNIT`, dev `a35c3098c132cb6f3824c0b1d785790bf74aca18`, 원격 dev와 동일·시작 미커밋0.
- 범위: 기존 production 코드 그대로 최신 JAR를 빌드하고 실제 공급자→세션/CSRF HTTP→임시 PostgreSQL을 확인. 프론트/Nginx/영구 env/기존 DB/Notion/Git 원격은 변경하지 않음.

## 실제 결과

| 검증 | 결과 |
| --- | --- |
| MusicBrainz 곡 Coldplay / Yellow | 검색200→정확 Recording lookup200→POST resolve200→DB1곡/참여자1명 저장 PASS |
| MusicBrainz 아티스트 Massive Attack | 검색200→정확 artist lookup200→resolve200→DB source/원본 ID 일치 PASS |
| TheAudioDB 아티스트 Coldplay | MusicBrainz 플래그를 테스트 프로세스에서만 끄고 검색200→lookup200→resolve200→DB 원본 ID 일치 PASS |
| TheAudioDB 곡 Coldplay / Yellow | 실제 검색200·후보1, 전체 참여자 근거 미확인으로 CREDITS_REVIEW_REQUIRED/선택 불가/토큰없음 유지 |
| 중복·보안·쓰기 경계 | 세 경우 모두 재선택 동일 UUID, 검색 GET DB쓰기0, 미검수 이미지 가져오기0. 정상 로그인/CSRF 사용 |
| 실제 공급자 요청 | MusicBrainz4회 + TheAudioDB3회, 모두200. fixture/응답 교체/자동 재시도 없음 |
| 최신 JAR 빌드 | bootJar PASS. 전체 JUnit/프론트 회귀는 앱 코드 변경이 없어 이번에는 반복하지 않음 |
| 종료·데이터 보존 | 두 임시 PG V1/V2/V3 정상, 실제 취향 관계0. 자체 Spring/PG 종료·임시 자격증명 제거. 기존5173/8080/15432는 전후 OFF |

[비밀값 없는 실제 응답·DB/네트워크 증거](../verification/2026-12-05/live-providers-actual.json). Recording ID는 60653512-157a-47c5-9ac8-50eb82185243이며 반환된 임시 내부 UUID와 source/external_id 일치를 검사했다. 원본 상세 전체 응답/쿠키/후보 토큰/비밀번호는 기록 파일에 포함하지 않았다.

## 실행·변경 파일

기존 `backend/scripts/verify-live-recording.py --allow-live-requests --jar backend/build/libs/tunit-backend-0.1.0-SNAPSHOT.jar --report-dir .preview/live-providers-2026-12-05/recording`을 사용했다. 아티스트별로 공급자를 독립 설정한 일회성 검사기는 `/private/tmp/tunit-live-provider-check-20261205.py`에서 실행했다. 원본 결과/안전 로그는 `.preview/live-providers-2026-12-05/`에 Git 제외로 보존했다. 별도 테스트 계정/임시 SCRAM PostgreSQL/무작위 loopback 포트만 사용했다.

수정 파일은 이 기록, 작업 기록 색인, 운영 검증/검증 결과/LIVE 매핑 문서와 위 JSON 증거뿐이다. backend/frontend/계약/환경변수 기능 코드는 변경하지 않았다. 커밋·푸시·병합은 하지 않았다.

공식 [MusicBrainz API](https://musicbrainz.org/doc/MusicBrainz_API)·[호출 제한](https://musicbrainz.org/doc/MusicBrainz_API/Rate_Limiting)·[TheAudioDB API](https://www.theaudiodb.com/free_music_api)를 확인하고 프로젝트 URL을 담은 기존 UA/공개 개발 키와 기존 공유 budget을 사용했다. 영구 플래그나 이용권 승인값을 바꾸지 않았다.

## 검증하지 않은 범위

- Nginx/JCloud/TLS/운영 적용은 사용자 요청대로 이번 범위에서 제외.
- 독립 timeout 성능 표본 부족은 기존 미완료로 유지, 이번 소량 smoke로 통계 기준 충족을 주장하지 않음.
- 실제 외부5명/10곡 전체 취향 PUT·브라우저 전체 E2E·장애 상황의 자동 fallback/교차 크레딧 경로는 이번에 재실행하지 않음.
- AudioDB 단독 곡 등록은 전체 참여자 증거 부족으로 계속 보류. FEATURED 추정·가짜 권리 승인·이미지 추가 없음. 기존 곡 표지/태그 문제와 별개.
- 표본에 대한 현재시점 성공이며 국내곡 전체 커버리지나 공급자 장기 가용성을 보장하지 않음.

## 한국어 커밋 메시지

```text
실제 외부 음악 공급자 검색과 저장 검증 결과 기록
```
