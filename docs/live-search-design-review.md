# 실시간 음악 검색 백엔드 설계 대조 — 2026-12-01

[검색/선택 정본](https://app.notion.com/p/427d062130a981e99051fe625efec90d)과 [장애 대응 정본](https://app.notion.com/p/427d062130a981bbb1a7c9cf71a16be1)의 12월1일 개정본을 모두 읽었다. 수정 시각은 각각2026-11-30T15:28:22.175Z/15:28:24.382Z(KST12월1일)다. 원격 dev/로컬 backend가 동일한 d4c5ae3이고 미커밋0이었다. 해당 작업 브랜치에서 구현하며 main/실제 개발 DB/기존 서버·세션은 변경하지 않는다.

## 기존 정책과 충돌 및 처리

- 이전 ‘사용자 GET은 DB만’ 정책은 새 두 문서가 사용자 검색에 대해 명시 폐기했다. 기존 catalog GET30개 작업은 그대로 두고 신규 search2 GET/resolve2 POST만 외부 후보 경로로 추가한다.
- 관리자의 승인 manifest를 사용자 후보 모델로 재사용하면 허위 Approval/creditsComplete가 필요하다. 전용 검증 모델을 사용하고 원래 CLI/Writer의 source-ID 중복 제한 및 같은 advisory lock을 공유한다.
- 14테이블/V1~V3/UUID는 그대로다. 정확한 Recording ID가 버전 정체성을 유지한다. 후보의 album/version은 비교·검증용 임시 모델에 보관하며 기존 Track DTO에 임의 새 영구 필드를 추가하지 않는다. LOCAL 행의 version/album은 데이터가 없어 null이다.
- TheAudioDB V1의 idArtist는 전체 credits를 증명하지 않는다. 검증 불가능한 곡은 CREDITS_REVIEW_REQUIRED로 선택 보류한다. 검색 후보를 반환하더라도 곡 등록 성공으로 보고하지 않는다. Artist는 ID lookup으로 재검증할 수 있다.
- 외부 새 이미지·genre는 승인 자료가 없으므로 null/빈 배열이다. 기존 DB에 승인 저장된 사진/커버는 SafeCatalogLinks로 제공한다. 기존6명 사진과50곡/표지0 상태를 자동 변경하지 않는다.
- 프론트는 생성 타입만 갱신한다. React 화면/API adapter/디자인 연결은 이번 범위 밖이다.

## 호출·캐시·선택

서버 입력 NFKC/공백/소문자 정규화,2~100자·control/format 거부, 합산limit20을 적용한다. 로컬 충분 시 외부0, 그 외 opt-in MusicBrainz 우선·TheAudioDB 조건부 대체. 웹은 재시도/장시간 sleep 없이 최대3초 provider timeout·총6초 예산을 사용한다.

정상300초/실패30초 캐시·1000항목·single-flight를 사용한다. 사용자6회/슬라이딩분·burst2, provider3연속실패후30초OPEN,429 Retry-After(날짜 포함)skip을 적용한다. 검색어/원문/UA/키/토큰은 로그에 쓰지 않는다.

공유IP 제한은 기존 CLI와 웹이 같은 사용자/호스트의 private file budget을 공유(1.1초 MB·2.1초 AudioDB)하도록 보완한다. 다중호스트 같은NAT 배포는 단일 outbound worker 또는 공유 디렉터리가 필요하며 JVM singleton만으로 IP 전역 제한을 보장한다고 주장하지 않는다. 파일 오류/락 충돌은 fail-closed다. 캐시/제한 파일은 타임스탬프만 기록한다.

후보는32바이트 난수 토큰·SHA256 key·사용자/종류 바인딩·10분TTL·상한10000이다. 서버 재시작/퇴출/위조/타 사용자/만료는409. 같은 선택 재시도는 기존 UUID를 반환한다. 원본 lookup/동일ID·제목·크레딧·버전/발매 검사 후 짧은 DB 트랜잭션에서만 등록한다. 외부 I/O는 DB 트랜잭션 밖, 실패는 전체 롤백, user_*는 resolve에서 변경하지 않는다.

완료 판정과 LIVE-01~20/FALL-01~17의 실제 실행·미실행은 작업 기록/검증 기록에 별도로 남긴다. 실제 공급자 성공과 fixture 및 실제 Spring HTTP를 분리한다.
