# DB 스키마와 관계

2026-12-08 코드: **V1~V5·22개 테이블·22개 JPA Entity**. V1~V4/14개 테이블은 기존 핵심 기능, V5/8개는 승인된 확장이다. 공개 JCloud도 V1~V5·22테이블로 업그레이드했고 기존14개 테이블의 원래 모든 행을 보존했다. 실제 SQL은 [migration 디렉터리](../backend/src/main/resources/db/migration/), 재실행/업그레이드 검증은 [검증 관리](report-verification.md)를 따른다.

## 핵심 ERD

```mermaid
erDiagram
 users ||--o| taste_profiles : owns
 users ||--o{ user_artists : selects
 artists ||--o{ user_artists : selected
 users ||--o{ user_tracks : selects
 tracks ||--o{ user_tracks : selected
 users ||--o{ user_taste_tags : selects
 taste_tags ||--o{ user_taste_tags : selected
 artists ||--o{ track_artists : credited
 tracks ||--o{ track_artists : credits
 artists ||--o{ artist_genres : categorized
 taste_tags ||--o{ artist_genres : genre
 tracks ||--o{ track_genres : categorized
 taste_tags ||--o{ track_genres : genre
 users ||--o{ invitations : invites_or_accepts
 users ||--o{ interest_requests : sends_or_receives
 interest_requests ||--o| connections : accepted_into
 users ||--o{ connections : participates
```

| 테이블 | PK·관계와 주요 제약 |
| --- | --- |
| users | UUID, email UNIQUE 및 lower(email) UNIQUE, 해시·닉네임 필수 |
| artists | UUID, 외부 ID가 있을 때 source/external_id UNIQUE |
| tracks | UUID, 외부 ID 조건부 UNIQUE, 외부 링크 nullable TEXT |
| taste_tags | UUID, GENRE/MOOD CHECK, type/name UNIQUE |
| track_artists | track_id/artist_id 복합 PK·FK, PRIMARY/FEATURED CHECK |
| user_artists | user_id/artist_id 복합 PK·FK, weight 1~5 |
| user_tracks | user_id/track_id 복합 PK·FK, weight 1~5 |
| user_taste_tags | user_id/tag_id 복합 PK·FK, weight 1~5 |
| artist_genres | artist_id/tag_id 복합 PK·FK |
| track_genres | track_id/tag_id 복합 PK·FK |
| taste_profiles | user_id 공유 PK·FK, INCOMPLETE/COMPLETE, 공개·비교 동의 기본 false |
| invitations | UUID, inviter/accepted_by FK, token_hash UNIQUE, 상태·자기 초대·완료 필수 값 CHECK |
| interest_requests | UUID, sender/recipient FK, 다른 사용자·상태·version·종료 시각 CHECK, @Version |
| connections | UUID, 두 사용자·원인 요청 FK, 정규화 순서 CHECK, 사용자 쌍·원인 요청 각각 UNIQUE |

시각은 TIMESTAMPTZ/Instant이며 6개 복합 PK는 @EmbeddedId/@MapsId다. UUID 발급 버전은 정하지 않고 호출자가 제공한다. 연결 순서는 PostgreSQL과 같은 unsigned UUID 비교를 쓴다.

## 보류한 무결성과 정책

- [V2](../backend/src/main/resources/db/migration/V2__pending_interest_pair.sql)는 LEAST/GREATEST 사용자 쌍에 WHERE status=PENDING 부분 UNIQUE를 추가한다. 기존 중복 행을 자동 삭제하지 않으며 있으면 적용이 실패한다. 거절/취소/연결 해제 후 새 요청은 허용한다.
- GENRE 조인 생성자는 MOOD를 거부하지만 일반 FK는 참조 태그의 type을 검사하지 못한다. DB 직접 입력이 가능함을 실제로 확인했다.
- connections FK만으로 요청 ACCEPTED와 참여자 쌍 일치를 강제하지 못한다. 구현한 수락 서비스의 동일 트랜잭션·쌍 잠금으로 보장하며 외부 SQL 직접 입력까지 강제하지는 않는다.
- 취향 완료 수는 이번 사용자 확인에 따라 5명·10곡·GENRE/MOOD 각각 1~3개다. 초대24시간·인증된 DB 검색·초기 추천식을 반영했다. 탈퇴/보존·P1 초대 철회·GENRE 복합 FK는 보류한다. [최신 대조](notion-p0-implementation-review.md)를 따른다.
- users.visibility, match_snapshots, 관심 note 등 과거 프론트 초안의 필드/테이블은 추가하지 않았다.

현재 검사 결과를 전체 업무 무결성 완성으로 표시하지 않는다. [검증 기록](test-results.md)을 함께 확인한다.

## 승인된 확장 ERD

```mermaid
erDiagram
 users ||--o{ follows : follows_or_followed
 users ||--o{ chat_rooms : participates
 chat_rooms ||--o{ messages : retains
 users ||--o{ messages : sends
 users ||--o{ playlists : participates
 playlists ||--o{ playlist_tracks : contains
 tracks ||--o{ playlist_tracks : references
 users ||--o{ posts : authors
 tracks o|--o{ posts : optional_music
 posts ||--o{ post_likes : reactions
 users ||--o{ post_likes : likes
 posts ||--o{ post_comments : comments
 users ||--o{ post_comments : authors
```

| V5 테이블 | 제약·수명 |
| --- | --- |
| follows | follower/followed 사용자 FK·쌍 UNIQUE·자기 팔로우 CHECK 금지 |
| chat_rooms | 사용자 두 명 FK·순서 CHECK·connection_key UNIQUE |
| messages | room/sender FK·본문2000·room/sender/clientMessageId UNIQUE |
| playlists | 사용자 두 명 FK·connection_key UNIQUE·제목100 |
| playlist_tracks | playlist/track/addedBy FK·playlist/track UNIQUE·서비스100곡 상한 |
| posts | author FK·선택적 track FK·본문1000 |
| post_likes | post/user FK·쌍 UNIQUE |
| post_comments | post/author FK·본문500 |

room/playlist의 connection_key에는 현재 connections FK를 두지 않는다. 연결 해제는 current row를 삭제하지만 기록은 보존해야 하기 때문이다. 대신 두 사용자 FK와 변경 불가능한 연결 키를 보존하고 **모든 접근에서 현재 연결과 당사자를 서버가 재검사**한다. 새 연결 UUID는 이전 이력을 자동 승계하지 않는다. 메시지에는 별도 chat_members를 두지 않고 이미 정해진 2인 연결을 사용한다.

글 삭제만 좋아요/댓글을 CASCADE 삭제한다. 사용자·음악·대화 이력의 임의 연쇄 삭제는 제공하지 않는다. 사용자 탈퇴/보존 기간, 초대 철회, MOOD를 GENRE 관계에 직접 SQL로 넣는 것을 막을 복합 FK는 여전히 별도 정책/설계 과제다. 채팅 메시지 수정/삭제·임의 방 생성·그룹 채팅은 이번 승인 범위에 없다.
