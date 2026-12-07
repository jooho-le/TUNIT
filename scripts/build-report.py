#!/usr/bin/env python3
"""Build editable report HTML from checked-in evidence; no network or app server."""
import json,pathlib,html
R=pathlib.Path(__file__).resolve().parents[1];D=R/'docs'
a=json.loads((D/'verification/2026-12-08/automated.json').read_text());b=json.loads((D/'verification/2026-12-08/social-browser.json').read_text())
live=json.loads((D/'verification/2026-12-08/jcloud-final-submission.json').read_text())
if a['backend']['failures'] or a['backend']['errors'] or not b['success'] or not live['browser']['success'] or not all(live['preservation'].values()):raise SystemExit('Report requires successful automated, browser, deployment and data-preservation evidence')
source=live['sourceCommit']; live_count=len(live['browser']['groups'])
def table(headers,rows):return '<table><thead><tr>'+''.join('<th>'+html.escape(x)+'</th>' for x in headers)+'</tr></thead><tbody>'+''.join('<tr>'+''.join('<td>'+x+'</td>' for x in row)+'</tr>' for row in rows)+'</tbody></table>'
def img(name,alt,style=''):return f'<img src="report-assets/{name}" alt="{alt}" style="{style}">'
def note(text):return '<aside>'+text+'</aside>'
sections=[]
sections.append(('cover','최종 구현·검증 보고',f'''
<div class="cover-label">WEB SERVICE DESIGN · TERM PROJECT · 2026</div>
<h1 class="wordmark">Tunit<span>.</span></h1>
<h2 class="cover-title">같은 취향에서,<br>새로운 연결로.</h2>
<p class="cover-desc">음악 취향을 입력하고, 닮은 사람을 발견하고,<br>관심과 대화를 주고받는 웹서비스</p>
<div class="cover-meta"><b>1인 프로젝트</b><span>2026-12-08 KST · 구현·실행 결과 기준</span></div>
<div class="metrics"><div><b>55</b><span>서버 HTTP 작업</span></div><div><b>22</b><span>도메인 테이블</span></div><div><b>{a['backend']['tests']}</b><span>백엔드 테스트 PASS</span></div><div><b>{a['frontend']['tests']}</b><span>프론트 테스트 PASS</span></div></div>
<div class="cover-bottom">코드·배포 기준: dev {source[:7]} · V5 / 55개 API<br>공개 채점: {live['origin']} · 최신 핵심·확장 기능 배포 완료<br>실제 외부 Chrome {live_count}그룹 PASS · 기존 데이터/운영 환경 보존</div>
'''))
sections.append(('', '01 · 사용 문제와 범위', '''
<p class="lead">음악을 고르는 경험에서 사람을 만나는 경험까지 연결한다.</p>
<p>대상은 취향을 직접 정리하고 비슷한 음악을 좋아하는 사람을 찾고 싶은 사용자다. 개인 취향을 입력한 뒤 공개 여부를 정하고, 공통 음악·다른 음악을 근거로 상대를 살펴본다. 관심을 수락한 두 사람은 대화와 공동 목록을 이용한다.</p>
'''+table(['사용자 행동','구현된 결과'],[
('가입·로그인','비밀번호 BCrypt, 서버 세션, 별도 로그인, CSRF·소유권 검사'),
('취향을 선택·수정·초기화','아티스트5명·곡10곡·GENRE/MOOD 각1~3개. 저장 후 분석·공개 설정·새로고침 유지'),
('사람·음악을 발견','DB 카탈로그 검색, 취향 유사도, 공통/다른 곡, 명시적 외부 후보 검색/resolve'),
('초대·관심·연결','24시간 단일 상대 초대, 관심 수락/거절/취소, 연결 해제와 이력 보존'),
('다음 취향을 구독','공개 프로필 팔로우/해제, 공개 팔로우 목록·팔로잉 피드'),
('연결된 사람과 교류','2인 음악 대화·멱등 전송, 공동 목록 제목·곡 추가/삭제'),
('음악 이야기를 공유','글·곡 첨부, 작성자 수정/삭제, 좋아요 중복 방지, 댓글 CRUD')]) + '''
<h3>범위를 정한 기준</h3><p>기존3색·타이포·라운드·API/추천 로직을 유지했다. 노션의 확장 화면은 세부 정책이 부족해 사용자의 명시적 승인을 받은 뒤 구현했다. 회원탈퇴·초대 철회·임의 그룹 채팅·푸시/읽음 표시·메시지 수정/삭제는 확정된 범위가 아니다.</p>
'''+note('이 프로젝트는 단독 수행이다. 팀원별 기여율을 만들지 않으며 AI 도움을 받은 범위와 검증 책임은 12쪽에 공개한다.')))
sections.append(('', '02 · 구조와 보안 경계',img('architecture.svg','브라우저에서 프록시, Spring, PostgreSQL로 이어지는 구조','height:265px')+'''
<h3>기술 선택과 책임</h3><p>기존 React/TypeScript/Vite를 유지해 화면 상태와 API 어댑터를 분리했다. Java21·Spring Boot4.1.2·Spring Security·JPA는 인증·검증·트랜잭션 경계를 제공한다. PostgreSQL16과 Flyway는 제약조건과 버전별 변경을 관리한다. OpenAPI로 공개 DTO와 타입을 맞춘다.</p>
'''+table(['경계','구현과 의미'],[
('브라우저 → API','같은 출처 /api, credentials:include, 변경 전 세션 CSRF 토큰. CORS 와일드카드 없음'),
('세션/권한','로그인 세션 ID·CSRF 교체, HttpOnly/Lax, 로그아웃 무효화. URL의 사용자 ID를 신뢰하지 않음'),
('Service → DB','사용자 쌍 순서 잠금·상태 검사·하나의 트랜잭션. UNIQUE/FK가 중복·잘못된 참조를 보완'),
('환경 분리','prod HTTPS/Secure 유지. 별도 assessment-http만 승인된 origin·기간·DB·가상 이메일·Secure=false'),
('공개 네트워크','Nginx만 공개. prod8080·채점8081·PostgreSQL은 loopback. 키/비밀번호는 보호 파일·환경 주입')])+note('학교 요구의 역할/소유권 제어는 수신자·발신자·연결 당사자·작성자 권한으로 구현한다. 임의 관리자 계정을 추가하지 않았다. HTTP 채점 환경은 전송 암호화를 제공하지 않는다.')))
sections.append(('', '03 · 핵심 ERD와 무결성', '''<p>V1의 핵심14개 테이블은 유지한다. V2는 양방향 PENDING 유일성, V3는 사진 URL, V4는 승인 초기 태그를 추가한다. 각 그림의 PK/FK와 관계는 실제 SQL에 대응한다.</p>'''+img('erd-identity.svg','사용자, 프로필, 초대, 관심, 연결의 관계','height:225px')+img('erd-music.svg','카탈로그, 사용자 선호와 장르 관계','height:330px')+'''<p class="caption">users는 두 그림에 공통 표시한다. N:M은 user_artists/user_tracks/user_taste_tags, track_artists, artist_genres, track_genres로 해소하며 각 조인 연결은1:N이다. invitations와 interest_requests는 사용자 두 역할을 각각 참조한다.</p>'''+table(['DB 보장','서비스가 추가로 보장'],[('UUID PK·이메일/외부 ID UNIQUE·FK·상태 CHECK','5/10/태그 완료 수·GENRE 타입·공개/활성 상태'),('정규화 연결 쌍 UNIQUE·원인 요청 UNIQUE','ACCEPTED와 connection 생성의 동일 트랜잭션·참여자 일치')])) )
sections.append(('', '04 · 확장 ERD와 데이터 보존',img('erd-social.svg','팔로우, 대화, 공동 목록, 피드의 새 테이블8개','height:380px')+'''
<h3>연결 삭제와 이력 보존을 동시에 처리</h3><p>chat_rooms/playlists는 사용자 두 명을 FK로 참조하고 기존 connection UUID를 고유 키로 보존한다. 현재 connections 행에는 FK를 걸지 않는다. 해제 후 기록이 남아도 모든 조회/저장에서 현재 연결과 당사자를 검사하므로 접근은 차단된다. 재연결은 새 UUID·새 방·새 목록이다.</p>
'''+table(['중복/정합성','구현'],[('메시지 재전송','UNIQUE(room,sender,clientMessageId). 같은 키·같은 본문은 동일 ID, 다른 본문409'),('공동 목록','연결당1개·playlist/track UNIQUE·100곡. 쌍 잠금 후 현재 연결 재검사'),('피드','post/user 좋아요 UNIQUE. 글 삭제 시 해당 댓글·좋아요만 CASCADE'),('V4 → V5','기존 계정 UUID·비밀번호 해시·선호 UUID 유지, 새 테이블8개 추가, 재적용0건')])+'''<p class="caption">근거: SocialMigrationContractTest / SocialWorkflowTest. V1~V4를 수정하지 않았다. 탈퇴와 이력 보존 기간은 별도 정책이므로 자동 삭제하지 않는다.</p>'''))
sections.append(('', '05 · 상태 전이와 금지 행동',img('interest-state.svg','관심 요청 상태 전이','height:230px')+table(['현재 / 행동','허용 주체와 조건','결과'],[('없음 → 요청','본인 COMPLETE, 상대 활성/공개/COMPLETE','201 PENDING'),('PENDING → 수락','수신자만, 쌍 잠금 뒤 현재 상태 확인','ACCEPTED + connection / 동일 TX'),('PENDING → 거절/취소','수신자 거절, 발신자 취소','REJECTED / CANCELLED, 연결 없음'),('종료 상태 재처리','주체 권한 확인 후 상태 검사','409, 기존 상태 유지'),('연결 해제','현재 당사자만','현재 연결 삭제, ACCEPTED·대화·목록 보존'),('해제 후 재요청','새 요청 조건 재확인','새 UUID, 과거 대화 자동 공개 없음')])+'''
<h3>예외와 경합</h3><p>제3자의 수락/삭제는403, 비공개·없는 자원은404다. 동일/역방향 PENDING은 DB 부분 UNIQUE와 서비스 쌍 잠금으로 한 건만 허용한다. 수락 중 연결 INSERT가 실패하면 ACCEPTED 변경도 롤백한다. 동시 수락/취소는 한 쪽만 성공하며 반쪽 연결을 만들지 않는다.</p>
<h3>초대와 협업</h3><p>초대는24시간·단일 상대·토큰 해시 보관이다. 비교 때마다 양측 COMPLETE/공개/동의/기한을 검사한다. 협업은 현재 연결에서만 저장하고 해제 후404다. 메시지2000자·글1000자·댓글500자 제한을 검증하며 작성자 권한을 세션으로 판정한다.</p>'''+note('새 요청은 과거 종료 요청의 상태를 되돌리는 것이 아니다. 자동 복구를 이유로 POST를 무조건 재전송하지 않는다. 메시지만 명시적 멱등 키로 안전한 재시도를 제공한다.')))
sections.append(('', '06 · API와 추천 구현',table(['분야 / 작업 수','대표 API와 계약'],[('인증5','GET csrf/me, POST signup/login/logout. 세션·해시·CSRF 교체'),('카탈로그7','artists/tracks/tags + search GET2 / resolve POST2. 후보 토큰으로 정확한 외부 식별자를 검증'),('내 취향7','GET/PUT/DELETE taste, profile GET/PATCH, settings GET/PATCH'),('추천/발견3','GET matches, matches/{userId}, discover/tracks'),('초대4','POST create, GET status, POST complete, GET compare'),('관심/연결8','생성·수락·거절·취소·보냄/받음·연결 목록/해제'),('팔로우4','GET 목록/상태, PUT 팔로우, DELETE 해제'),('대화/목록6','messages GET/POST, playlist GET/PATCH, tracks PUT/DELETE'),('피드/반응11','posts 목록/생성/단건/수정/삭제, likes2, comments4')])+'''
<h3>일관된 wire 계약</h3><p>실제 경로 앞에는 /api/v1을 붙인다. 일반 목록은 items/page/size/totalElements, 기본20·최대50이다. 성공 DTO를 직접 반환하고204는 비운다. 공통 오류는 code/message/fieldErrors/timestamp/path다. 메시지의 발신자·글/댓글 작성자 필드는 클라이언트 입력을 받지 않는다.</p>
<h3>규칙 기반 추천</h3><p class="formula">S = 0.30 × Jaccard(artists) + 0.30 × Jaccard(tracks) + 0.40 × cosine(genres)</p><p>직접 선택·아티스트·곡의 장르 출처별 분포를 정규화한 뒤 결합한다. 없는 특징은 null로 취급해 가중치를 재정규화한다. 승인된 초기 공식이며 AI 추론이나 관계 성공 확률이 아니다. 기존 추천 계산을 확장 개발로 변경하지 않았다.</p><p class="caption">정본: contracts/backend-foundation.openapi.json. 생성 타입: frontend/src/api/generated.ts. ApiRouteContractTest와 공개 record 계약 테스트로 코드와 비교한다.</p>'''))
sections.append(('dense', '07 · 검증 준비·행동·결과',f'''<p>자동 검사: 백엔드 <b>{a['backend']['tests']} PASS / 실패0 / 제외0</b>, 프론트 <b>{a['frontend']['tests']} PASS</b>, bootJar·TypeScript/Vite 빌드·Flyway validate/재적용 PASS. 실제 외부 브라우저 <b>{live_count}그룹 PASS</b>. 서로 다른 환경의 결과를 합쳐 외부 공급자 성공으로 표현하지 않는다.</p>'''+table(['준비','행동','기대','실제'],[
('공개 JCloud·가상2계정','UI 취향5/10·태그 저장·수락','COMPLETE·현재 연결1개','P01/P02 PASS'),
('공개 상대','팔로우 후 새로고침','DB 상태 유지','B01 PASS'),
('현재 연결·별도 브라우저2개','A/B 메시지 전송·최신 조회','상대 본문 표시','B02 PASS'),
('현재 연결·카탈로그 곡','제목 변경·곡2개 추가·상대가1개 삭제','동일 목록·1곡 유지','B03 PASS'),
('공개 작성자 글','생성·수정·좋아요·댓글·새로고침','서버에 동일 내용 유지','B04 PASS'),
('다른 작성자 세션','상대 글 PATCH','403·원문 유지','B04 PASS'),
('작성자 공개 → 비공개','다른 계정 조회/피드','404·목록 숨김','B05 PASS'),
('390×844 Chrome','피드 렌더링','가로 넘침·JS 오류 없음','B06 PASS'),
('CSRF 누락·연결 해제','POST / 읽기 재시도','403 / 양측404','B07 PASS'),
('기존 취향과 글/댓글/좋아요','글 삭제·추천 재조회','자식 정리·취향/추천 유지','B08 PASS'),
('동일 클라이언트 메시지 키','동시2번 전송','행1개·동일 응답 ID','JUnit PASS'),
('DB 실패 트리거','메시지 INSERT 실패','방 생성도 롤백','JUnit PASS'),
('V4 기존 계정/선호','V5 적용·재적용','UUID/해시/선호 유지·재적용0','JUnit PASS')])+'''
<h3>실패에서 수정한 부분</h3><p>테스트 헬퍼 이름 충돌과 ACCEPTED fixture의 필수 종료 시각을 수정했다. 방/목록의 사용자 FK 누락을 보완했다. 비동기 로그 정리는 실제 완료를 기다리도록 검증했다. 피드 편집은 안정적인 ID와 명확한 textarea 접근성 이름으로 실제 화면을 다시 확인했다.</p><p class="caption">검증 증거: docs/verification/2026-12-08/automated.json · jcloud-final-submission.json. 기존 격리 검증8그룹과 첫 실패/수정 기록도 보존한다.</p>'''))
sections.append(('', '08 · 최신 공개 배포와 검증', f"""<p>최신 dev 코드를 JCloud 채점 서비스에 재배포했다. 실제 외부 Chrome에서 가입·취향 입력·추천·관심 수락과 팔로우·대화·공동 목록·피드까지 {live_count}그룹을 확인했다. API fixture는 사용하지 않았다.</p>"""+img('deployed-my-taste.png','최신 공개 JCloud에서 검증한 가상 계정의 취향 분석','max-height:365px;object-fit:contain')+"""<p class="caption">공개 주소의 실제 화면. 아티스트5명·곡10곡·장르/무드 저장과 분석을 확인하고 새로고침 뒤 같은 UUID가 유지됨을 검사했다.</p>"""+table(['항목','실제 결과'],[('URL / 소스',live['origin']+'<br>dev '+source),('배포 / DB','V1~V5·22테이블·55개 API. Nginx·systemd·PostgreSQL 정상'),('보존 / 백업','기존 채점14개 테이블의 원래 모든 행·운영 데이터/설정/PID/릴리스 보존. 사전 dump0600'),('보안 / 기간','prod Secure=true 유지. 채점 환경만 Secure=false·HttpOnly/Lax·세션/CSRF. 종료12/21 23:59:59 KST'),('남은 제한','공개 HTTPS 미구성·승인 곡 표지0/50·외부 live/AI 기본 OFF')])+note('공개 HTTP는 합성 계정 전용이다. 실제 개인정보와 재사용 비밀번호를 쓰지 않는다. 영상 촬영·LMS 제출은 별도 단계이며 실제 채점 기간에 맞는 운영 종료일 확인이 필요하다.')))
sections.append(('', '09 · 연결된 두 사람의 실제 협업', '''<p>최신 공개 JCloud + Nginx + 실제 Spring/PostgreSQL + 외부 Chrome. 별도 합성 계정 두 개로 검증했고 기존 계정/데이터는 보존했다. 채점 서비스는 계속 실행한다.</p>'''+'''<div class="two-shots">'''+img('deployed-chat.png','실제 두 계정의 메시지가 표시된 대화','height:365px;object-fit:contain')+img('deployed-playlist.png','다른 계정이 곡을 삭제한 공동 목록','height:365px;object-fit:contain')+'''</div><p class="caption">왼쪽 B02: A의 메시지를 B가 보고 응답, A가 최신 조회로 응답을 확인. 오른쪽 B03: 같은 연결의 제목·곡 목록을 공유하고 상대가 곡을 제거한 결과.</p>'''+table(['검증','화면과 DB 연결'],[('대화','POST messages 응답·상대 GET·실제 본문 표시. 새로고침에도 DB의 메시지 유지'),('공동 목록','등록 UUID 곡만 선택. 제목 변경·곡2개 추가·상대 삭제 후1개 조회'),('해제/이력','연결 해제 후 양측 협업 조회404·UI 차단. 메시지2개·목록1곡은 DB 보존')])+'''<p>이 기능은 현재 연결을 매 요청 재검사한다. 방 UUID나 화면 진입 링크만으로 권한이 생기지 않는다. 자동 polling·백그라운드 작업·WebSocket 서버를 추가하지 않았다.</p>'''))
sections.append(('', '10 · 피드와 모바일 실제 화면', '''<p>글을 올리고 다른 계정이 좋아요·댓글을 남겼다. 작성자가 수정한 뒤 새로고침으로 유지 여부를 확인했다. 공개→비공개 전환 시 상대는404/빈 목록을 받았다.</p>'''+'''<div class="feed-shots">'''+img('deployed-feed.png','실제 공개 피드 작성과 수정 결과','height:430px;object-fit:contain')+img('deployed-feed-mobile.png','390px 모바일 피드','height:430px;object-fit:contain')+'''</div><p class="caption">B04/B05/B06: 실제 공개 주소의1440px/390px Chrome. 같은 출처 API 응답으로 표시했다. 본문·작성자·반응은 합성 검증 데이터다.</p>'''+table(['권한·일관성','실제 확인'],[('작성자 권한','상대의 글 PATCH403, 작성자 UI 수정/삭제 성공'),('피드 공개 범위','비공개 전환 후 상대 단건404·목록 숨김, 공개 복원 후 팔로잉 피드 표시'),('삭제/기존 기능','글 삭제 뒤 댓글/좋아요0, 기존 취향COMPLETE와 사용자 추천 유지'),('모바일','390×844에서 document.scrollWidth ≤ viewport, 페이지 JS 오류0')])+'''<p>피드는 다음 페이지와 명시적 최신 조회를 제공한다. 확장 기능의 mock 응답을 실제 서버 저장으로 표시하지 않는다. 같은3색·글자 크기·모서리 토큰을 재사용했다.</p>'''))
sections.append(('dense', '11 · AI 활용·한계·재현', '''<h3>AI와 외부 자료 활용</h3><p>Codex는 노션/코드 대조·React/Java/SQL·테스트·문서/PDF 생성에 활용했다. 이미지 도구는 헤드셋 생성/색상 편집에 활용했다. AI 코드를 사람이 전부 직접 썼다고 표현하지 않는다. Figma 추출 PNG/JSON/CSS/SVG와 기존 코드를 재사용했다. 세부 정책은 사용자 승인 뒤 반영하고 실제 실행 결과로 검증했다.</p>
<p>무단 표지 승인, 모르는 FEATURED 추정, mock 결과의 실제 성공 취급을 하지 않았다. 취향 유사도는 AI가 아닌 승인된 규칙이다. 본인의 코드 이해/수작업 기여는 자동 추정하지 않으며 시연에서 설계·코드·DB 결과를 설명해야 한다.</p>
'''+table(['남은 항목','정확한 사유 / 다음 행동'],[('앨범 표지0/50','검수 후보는 있으나 표시권 미확보. 기본 아트 유지, 권리 확인 후 별도 백필'),('외부 API','12/5 실제7요청200·MB Recording 흐름 PASS. TheAudioDB 곡 전체 참여자 근거 미완료. 이번 실공급자 재호출 없음·공개 live OFF'),('공개 배포 검증','dev06ce60d·V5/55개 API 배포, 외부13그룹 PASS. 기존 데이터·prod 보존, HTTP/운영 기간 제한은 유지'),('미확정 기능','회원탈퇴/보존 기간·초대 철회·그룹 채팅·읽음/푸시 미구현'),('제출 후속','최종 문서 커밋/푸시, 본인 설명 영상1~3분, LMS(신원/URL/계정/SHA/PDF). 촬영 대본은 docs/submission/video-script.md')])+'''
<h3>재현과 변경 관리</h3><pre>bash backend/scripts/test-postgres.sh
npm test && npm run build
node contracts/generate-types.mjs --check
python3 scripts/verify-social-browser.py
# 공개 재검증은 docs/submission/README.md 참고
python3 scripts/build-report.py
node scripts/build-report.cjs</pre>
<p class="caption">JDK21·PostgreSQL16 도구·Node·Chrome·Playwright 필요. 실제 비밀값은 환경변수/보호 파일에만 주입한다. 실행/재배포는 README와 deploy/jcloud/assessment/README.md, 촬영/제출과 코드·DB 설명은 docs/submission/에 정리했다.</p>
<p class="sources">출처: Term_Project_안내문.pdf(8쪽, 제출기한2026-12-18 23:59 KST); TUNIT Notion 기획/MVP/UI/필드 문서; 실제 migration·OpenAPI·JUnit/Vitest·Playwright 증거. 프레임워크 자료: <a href="https://docs.spring.io/spring-security/reference/servlet/exploits/csrf.html">Spring Security CSRF</a> · <a href="https://www.postgresql.org/docs/16/ddl-constraints.html">PostgreSQL constraints</a>. AI·이미지 출처 상세: docs/ai-usage.md, docs/artwork-source-review.md, docs/design/hero-art-direction.md.</p>'''))
css='''@page{size:A4;margin:0}*{box-sizing:border-box}html,body{margin:0;color:#242129;background:#e7e5df;font-family:"Apple SD Gothic Neo","Noto Sans CJK KR",sans-serif;font-size:10.2pt;line-height:1.55;-webkit-print-color-adjust:exact;print-color-adjust:exact}.sheet{width:210mm;height:297mm;padding:16mm 17mm 20mm;position:relative;break-after:page;overflow:hidden;background:#fff}.sheet:last-child{break-after:auto}.running{font-size:8pt;letter-spacing:1.5px;border-top:2px solid #171717;padding-top:8px;color:#60576a;margin-bottom:22px;display:flex;justify-content:space-between}h1{font-size:24pt;letter-spacing:-1px;line-height:1.2;margin:0 0 18px}h2{font-size:17pt}h3{font-size:12pt;margin:20px 0 7px}p{margin:0 0 13px;word-break:keep-all;overflow-wrap:anywhere}.lead{font-size:16pt;line-height:1.5;margin:22px 0}.caption{font-size:8.4pt;color:#62576c;line-height:1.55;margin-top:10px}table{width:100%;border-collapse:collapse;font-size:9pt;line-height:1.5;margin:14px 0}th{text-align:left;background:#e9e0f9;color:#242129;border-bottom:1px solid #c5b5dd;padding:9px 10px}td{vertical-align:top;border-bottom:1px solid #e1dce6;padding:9px 10px}td:first-child{font-weight:600;width:27%}tr{break-inside:avoid}aside{background:#fffce0;border-left:3px solid #c6bb00;padding:13px 16px;font-size:9pt;margin:17px 0}img{display:block;max-width:100%;width:100%;height:auto}footer{position:absolute;left:17mm;right:17mm;bottom:10mm;border-top:1px solid #d8d2de;padding-top:8px;display:flex;justify-content:space-between;color:#71677b;font-size:8pt}.two-shots,.feed-shots{display:grid;grid-template-columns:1fr 1fr;gap:14px;background:#f2f0f5;padding:10px}.feed-shots{grid-template-columns:1.5fr 1fr}.formula{padding:15px;background:#f3eff9;font-weight:600;font-size:11pt}.dense table{font-size:8.5pt}.dense td,.dense th{padding:7px 8px}.dense p{font-size:9.5pt}.sources{font-size:8pt!important;color:#6e6378}pre{font:8.4pt/1.7 Menlo,monospace;background:#f2f0f5;padding:12px;white-space:pre-wrap}a{color:#634298}.cover{background:#171717;color:#fff}.cover .running,.cover footer{color:#bcb7c6;border-color:#635878}.cover-label{font:9pt/1.5 Arial,sans-serif;letter-spacing:2px;color:#bfa5e5;margin-top:25px}.wordmark{font:italic 800 100pt/1 Georgia,serif;letter-spacing:-9px;margin:52px 0 28px;color:#fff21a}.wordmark span{color:#a66bff}.cover-title{font-size:29pt;line-height:1.45;letter-spacing:-1px;margin:0 0 20px}.cover-desc{color:#ddd6e4;font-size:12pt;line-height:1.8}.cover-meta{display:flex;gap:30px;margin:30px 0;color:#d0c6dd;font-size:9pt}.metrics{display:grid;grid-template-columns:repeat(4,1fr);border-top:1px solid #665d71;padding-top:18px;gap:20px}.metrics b{display:block;font-size:28pt;color:#fff21a}.metrics span{display:block;font-size:8pt;color:#c9b8de}.cover-bottom{font-size:8.4pt;line-height:1.9;color:#c9bdcf;margin-top:28px}@media screen{.sheet{margin:16px auto;box-shadow:0 2px 18px #0002}}'''
parts=['<!doctype html><html lang="ko"><head><meta charset="utf-8"><title>TUNIT 최종 구현·검증 보고서</title><style>'+css+'</style></head><body>']
for i,(cls,title,body) in enumerate(sections):parts.append(f'<section class="sheet {cls}"><div class="running"><span>TUNIT / FINAL PROJECT REPORT</span><span>2026.12.08</span></div><div class="content">'+('' if cls=='cover' else '<h1>'+title+'</h1>')+body+f'</div><footer><span>1인 프로젝트 · 구현 / 검증 / 한계</span><span>{i+1:02d} / {len(sections):02d}</span></footer></section>')
parts.append('</body></html>');(D/'report.html').write_text(''.join(parts));print('Editable HTML created:',D/'report.html')
