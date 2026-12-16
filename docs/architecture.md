# 현재 아키텍처와 책임

2026-12-08 코드 기준. 공개 JCloud도 dev06ce60d·V5/55개 API로 재배포했다. 실제 외부13그룹과 기존 데이터 보존은 [최종 배포 증거](verification/2026-12-08/jcloud-final-submission.json)를 따른다.

```mermaid
flowchart LR
 B[React / TypeScript] -->|같은 출처 쿠키 + CSRF| V[Vite 개발 프록시 또는 Nginx]
 V --> S[Spring Security 세션 인증]
 S --> C[Controller / DTO 검증]
 C --> T[Service / 권한·정책·트랜잭션]
 T --> J[JPA / Repository / EntityManager]
 J --> P[(PostgreSQL)]
 F[Flyway V1~V5] --> P
 T --> L[제한된 외부 검색 / 후보 캐시 / resolve]
 A[명시적 관리자 CLI / 검수 manifest] --> P
```

- `frontend/src/app`: 라우트·세션·보호 화면. UI 차단과 별도로 서버가 모든 권한을 재검사한다.
- `frontend/src/api`: OpenAPI 생성 wire 타입 → HTTP 어댑터 → 화면 모델. mock은 디자인 체험용 별도 저장소. 확장 기능은 실제 서버만 사용한다.
- `backend/.../auth,config`: BCrypt·세션 고정 방어·CSRF·환경 정책. 불필요한 익명 request cache는 사용하지 않는다.
- `taste,match,invitation,interest,connection`: 취향5/10/태그, 규칙 기반 추천, 초대/관심 상태 전이.
- `social`: 공개 팔로우, 연결 기반 채팅/공동 목록, 공개 피드/좋아요/댓글. 스칼라 UUID 모델을 사용하고 SQL FK로 참조 무결성을 유지한다. Entity를 API로 직렬화하지 않는다.
- `music,catalog`: 기존 UUID를 재사용하는 검수 적재·안전한 이미지 링크·공급자 장애 격리. 표시권이 없는 표지는 null이다.
- `contracts`: 55개 작업의 OpenAPI 정본과 TypeScript 생성기. Controller 경로·공개 DTO 계약을 검사한다.
- `deploy`: 운영/채점 환경·systemd/Nginx·재배포/백업. 개발 서버와 운영 DB를 테스트 대상으로 사용하지 않는다.

## 일관성과 확장 정책

관심 수락은 요청 ACCEPTED와 연결 INSERT가 같은 트랜잭션이다. 사용자 쌍을 PostgreSQL UUID 순서로 잠그고 요청을 잠가 교착과 중복을 줄인다. 채팅 전송·공동 목록 변경도 같은 순서로 잠근 뒤 현재 연결을 다시 확인한다. 연결 해제 후 보존된 room/playlist는 접근 권한의 근거가 될 수 없다.

연결 키는 메시지/공동 목록에 보존하되 `connections` 삭제에 연쇄 삭제되지 않는다. 재연결은 새 UUID이므로 과거 대화를 자동 공개하지 않는다. 메시지는 `(room,sender,clientMessageId)` UNIQUE로 응답 유실 재전송을 멱등 처리한다. 다른 본문으로 같은 키를 쓰면409다.

피드는 작성자 자신의 글 또는 활성·공개 프로필의 글만 보여준다. 글/댓글 수정·삭제는 작성자만 가능하고 좋아요는 사용자·글 쌍 UNIQUE다. 글 삭제는 해당 좋아요·댓글만 함께 삭제한다. 공개 설정 변경은 다음 조회부터 적용된다. 연결/피드 쓰기는 상대/작성자 사용자 잠금 후 수행해 공개 설정 변경과 순서를 맞춘다.

## 보안과 운영 경계

prod는 HTTPS와 Secure 쿠키를 강제한다. 승인된 채점 HTTP 환경만 별도 DB/포트/쿠키/종료 시각과 가상 이메일 제한을 둔다. BCrypt·세션·CSRF·소유권 검사는 양쪽에서 유지한다. 공개 HTTP의 전송 기밀성은 제공하지 못한다. DB와 Spring은 loopback이며 공개 접근은 Nginx를 거친다.

검색·추천은 기존 카탈로그/선호를 유지한다. 유사도는 아티스트 Jaccard30%·곡 Jaccard30%·장르 cosine40%, 누락 특징은 가중치 재정규화한다. AI 호출·성공 확률이 아니다. 대규모 추천 최적화, 실시간 푸시, 이미지 권리 자동 취득은 제공하지 않는다. 대화는 명시적 새로고침과 페이지 조회이며 상시 작업을 추가하지 않았다.

원본 디자인/3색·글자 크기·기존 API 기능은 보존하고 확장 화면에 기존 토큰과 스타일을 재사용한다.
