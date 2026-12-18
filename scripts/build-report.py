#!/usr/bin/env python3
"""Build editable report HTML from checked-in evidence; no network or app server."""
import json,pathlib,html
R=pathlib.Path(__file__).resolve().parents[1];D=R/'docs'
a=json.loads((D/'verification/2026-12-08/automated.json').read_text());b=json.loads((D/'verification/2026-12-08/social-browser.json').read_text())
live=json.loads((D/'verification/2026-12-08/jcloud-final-submission.json').read_text())
if a['backend']['failures'] or a['backend']['errors'] or not b['success'] or not live['browser']['success'] or not all(live['preservation'].values()):raise SystemExit('Report requires successful automated, browser, deployment and data-preservation evidence')
source=live['sourceCommit']; live_count=len(live['browser']['groups'])
from datetime import datetime
from zoneinfo import ZoneInfo
ops=json.loads((D/'verification/2026-12-18/assessment-extension.json').read_text())
if not ops['browser']['success'] or not all(ops['preservation'].values()):raise SystemExit('Operational update requires successful extension and preservation evidence')
ops_source=ops['sourceCommit']
ops_expiry=datetime.fromisoformat(ops['expiresAt'].replace('Z','+00:00')).astimezone(ZoneInfo('Asia/Seoul')).strftime('%Y-%m-%d %H:%M:%S KST')
report_date='2026.12.18'
docker=json.loads((D/'verification/2026-12-16/docker-summary.json').read_text())
external=json.loads((D/'verification/2026-12-05/live-providers-actual.json').read_text())
contract=json.loads((R/'contracts/backend-foundation.openapi.json').read_text())
operation_count=sum(1 for methods in contract['paths'].values() for method in methods if method in ('get','post','put','patch','delete','head','options'))
if operation_count!=55:raise SystemExit('Report API count differs from the OpenAPI contract')
if any(v['fail'] for v in docker['actualHttpGroups'].values()) or any(v['fail'] for v in docker['actualChromeGroups'].values()):raise SystemExit('Docker verification evidence is not successful')
if not docker['standaloneImageLoad']['freshDatabase'] or docker['persistence']['result']!='PASS':raise SystemExit('Docker initialization/preservation evidence is missing')
backend_count=docker['regression']['backend']['tests'];frontend_count=docker['regression']['frontend']['pass']
if docker['regression']['backend']['failures'] or docker['regression']['backend']['errors'] or docker['regression']['frontend']['fail']:raise SystemExit('Latest regression evidence failed')

def table(headers,rows):return '<table><thead><tr>'+''.join('<th>'+html.escape(x)+'</th>' for x in headers)+'</tr></thead><tbody>'+''.join('<tr>'+''.join('<td>'+x+'</td>' for x in row)+'</tr>' for row in rows)+'</tbody></table>'
def img(name,alt,style=''):return f'<img src="report-assets/{name}" alt="{alt}" style="{style}">'
def note(text):return '<aside>'+text+'</aside>'
sections=[]
sections.append(('cover','최종 구현·검증 보고',f'''
<div class="cover-label">WEB SERVICE DESIGN · TERM PROJECT · 2026</div>
<h1 class="wordmark">Tunit<span>.</span></h1>
<h2 class="cover-title">같은 취향에서,<br>새로운 연결로.</h2>
<p class="cover-desc">음악 취향을 입력하고, 닮은 사람을 발견하고,<br>관심과 대화를 주고받는 웹서비스</p>
<div class="cover-meta"><b>1인 프로젝트</b><span>보고서 기준일: 2026-12-18</span></div>
<div class="metrics"><div><b>55</b><span>HTTP API</span></div><div><b>22</b><span>도메인 테이블</span></div><div><b>{backend_count}</b><span>12/16 백엔드 테스트 PASS</span></div><div><b>{frontend_count}</b><span>12/16 프론트 테스트 PASS</span></div></div>
<div class="cover-bottom">현재 배포: dev {ops_source[:7]} · V5 / 55개 API / 22개 테이블<br>배포 주소: {live['origin']} · 채점 기한 2027-01-15 23:59:59 KST<br>12/8 공개 Chrome {live_count}그룹 · 12/16 Docker ARM64/AMD64 실행 검증<br>12/18 기존 계정 Chrome 8그룹 · 운영 환경과 데이터 보존</div>
'''))
sections.append(('', '01 · 기획 배경과 구현 범위', '''
<p class="lead">음악을 고르는 경험에서 사람을 만나는 경험까지 연결한다.</p>
<p>TUNIT은 음악을 매개로 교류할 상대를 찾는 사용자를 위한 서비스다. 취향 등록에서 상대 발견·관심 수락·연결 이후의 교류까지 하나의 흐름으로 묶는 것을 목표로 했다. 사용자는 아티스트와 곡을 선택해 취향 프로필을 만들고 공개 범위를 설정한다. 공통 음악과 장르를 바탕으로 상대를 탐색하며, 관심 요청이 수락되면 대화와 공동 플레이리스트를 이용할 수 있다.</p>
'''+table(['사용자 행동','구현된 결과'],[
('가입·로그인','비밀번호 BCrypt, 서버 세션, 별도 로그인, CSRF·소유권 검사'),
('취향을 선택·수정·초기화','아티스트 5명·곡 10곡·장르/무드 각 1~3개. 저장·분석·공개 설정과 새로고침 후 유지'),
('사람·음악을 발견','DB 카탈로그 검색·취향 유사도·공통/다른 곡. 외부 후보 검색/resolve 구현(공개 기본 OFF)'),
('초대·관심·연결','24시간 단일 상대 초대, 관심 수락/거절/취소, 연결 해제와 이력 보존'),
('다음 취향을 구독','공개 프로필 팔로우/해제, 공개 팔로우 목록·팔로잉 피드'),
('연결된 사람과 교류','2인 대화·메시지 중복 전송 방지, 공동 목록 제목 변경·곡 추가/삭제'),
('음악 이야기를 공유','글·곡 첨부, 작성자 수정/삭제, 좋아요 중복 방지, 댓글 CRUD')]) + '''
<h3>구현 범위</h3><p>취향 등록과 추천, 관심 요청과 연결을 핵심 흐름으로 구성했다. 연결 이후에는 2인 대화와 공동 플레이리스트를, 공개 프로필에는 팔로우와 음악 피드를 제공한다. 화면은 노랑·검정·보라의 세 가지 색상과 공통 글꼴·모서리 스타일을 사용한다.</p>
'''+note('개인 프로젝트로 기획·설계·구현·배포를 진행했다. 개발 도구와 외부 자료의 활용 범위는 마지막 장에 정리했다.')))
sections.append(('', '02 · 구조와 보안 경계',img('architecture.svg','브라우저에서 프록시, Spring, PostgreSQL로 이어지는 구조','height:265px')+'''
<h3>계층별 역할</h3><p>React·TypeScript·Vite로 화면을 구성하고 상태 관리와 API 호출을 분리했다. 서버는 Java 21·Spring Boot 4.1.2 기반으로, Spring Security가 인증과 접근 권한을, JPA가 데이터 저장을 담당한다. PostgreSQL 16과 Flyway로 데이터 제약조건과 스키마 변경 이력을 관리하며 OpenAPI로 응답 DTO와 프론트엔드 타입을 일치시켰다. 같은 출처의 화면/API 구조에서 서버 세션으로 사용자를 식별하고, 세션 쿠키를 사용하는 변경 요청에는 CSRF 검사를 적용했다.</p>
'''+table(['경계','구현과 의미'],[
('브라우저 → API','같은 출처 /api, credentials:include, 변경 전 세션 CSRF 토큰. CORS 와일드카드 없음'),
('세션/권한','로그인 세션 ID·CSRF 교체, HttpOnly/Lax, 로그아웃 무효화. URL의 사용자 ID를 신뢰하지 않음'),
('Service → DB','사용자 쌍 순서 잠금·상태 검사·하나의 트랜잭션. UNIQUE/FK가 중복·잘못된 참조를 보완'),
('환경 분리','prod HTTPS/Secure 유지. 별도 assessment-http만 승인된 origin·기간·DB·가상 이메일·Secure=false'),
('공개 네트워크','Nginx만 공개. prod8080·채점8081·PostgreSQL은 loopback. 키/비밀번호는 보호 파일·환경 주입')])+note('접근 권한은 요청 발신자·수신자, 현재 연결 당사자, 글·댓글 작성자로 구분한다. 채점용 HTTP 환경에서도 세션 인증·CSRF·소유권 검사를 적용하며, 전송 구간 암호화는 제공하지 않는다.')))
sections.append(('', '03 · 핵심 ERD와 무결성', '''<p>V1은 핵심 테이블 14개를 정의한다. V2는 양방향 PENDING 요청의 중복을 제한하고, V3는 아티스트 사진 URL, V4는 초기 장르·무드 태그를 추가한다. 아래 ERD는 마이그레이션 SQL의 기본키·외래키와 테이블 관계를 나타낸다.</p>'''+img('erd-identity.svg','사용자, 프로필, 초대, 관심, 연결의 관계','height:225px')+img('erd-music.svg','카탈로그, 사용자 선호와 장르 관계','height:330px')+'''<p class="caption">users는 두 그림에 공통 표시한다. N:M은 user_artists/user_tracks/user_taste_tags, track_artists, artist_genres, track_genres로 해소하며 각 조인 연결은1:N이다. invitations와 interest_requests는 사용자 두 역할을 각각 참조한다.</p>'''+table(['DB 보장','서비스가 추가로 보장'],[('UUID PK·이메일/외부 ID UNIQUE·FK·상태 CHECK','5/10/태그 완료 수·GENRE 타입·공개/활성 상태'),('정규화 연결 쌍 UNIQUE·원인 요청 UNIQUE','ACCEPTED와 connection 생성의 동일 트랜잭션·참여자 일치')])) )
sections.append(('', '04 · 확장 ERD와 데이터 보존',img('erd-social.svg','팔로우, 대화, 공동 목록, 피드의 새 테이블8개','height:380px')+'''
<h3>연결 해제 후 이력 보존</h3><p>chat_rooms와 playlists는 두 사용자를 외래키로 참조하고 connection UUID를 고유 키로 보관한다. 연결 해제 시 삭제되는 connections 행에는 외래키를 두지 않아 대화와 곡 목록을 보존한다. 조회와 저장 시 현재 연결 상태를 검사해 해제된 관계의 접근을 차단하며, 재연결하면 새 대화방과 목록을 생성한다.</p>
'''+table(['중복/정합성','구현'],[('메시지 재전송','UNIQUE(room,sender,clientMessageId). 같은 키·같은 본문은 동일 ID, 다른 본문409'),('공동 목록','연결당1개·playlist/track UNIQUE·100곡. 쌍 잠금 후 현재 연결 재검사'),('피드','post/user 좋아요 UNIQUE. 글 삭제 시 해당 댓글·좋아요만 CASCADE'),('V4 → V5','기존 계정 UUID·비밀번호 해시·선호 UUID 유지, 새 테이블8개 추가, 재적용0건')])+'''<p class="caption">검증: SocialMigrationContractTest / SocialWorkflowTest. V1~V4를 유지한 상태에서 V5를 적용했다. 회원탈퇴와 이력 보존 기간은 미정이며 자동 삭제는 적용하지 않았다.</p>'''))
sections.append(('', '05 · 상태 전이와 예외 처리',img('interest-state.svg','관심 요청 상태 전이','height:230px')+table(['현재 / 행동','허용 주체와 조건','결과'],[('없음 → 요청','발신자 COMPLETE, 상대 활성/공개/COMPLETE','201 PENDING'),('PENDING → 수락','수신자만, 쌍 잠금 뒤 현재 상태 확인','ACCEPTED + connection / 동일 TX'),('PENDING → 거절/취소','수신자 거절, 발신자 취소','REJECTED / CANCELLED, 연결 없음'),('종료 상태 재처리','주체 권한 확인 후 상태 검사','409, 기존 상태 유지'),('연결 해제','현재 당사자만','현재 연결 삭제, ACCEPTED·대화·목록 보존'),('해제 후 재요청','새 요청 조건 재확인','새 UUID, 과거 대화 자동 공개 없음')])+'''
<h3>권한 오류와 동시 요청</h3><p>제3자의 수락·연결 해제는 403, 비공개 또는 존재하지 않는 자원 조회는 404를 반환한다. 동일하거나 역방향인 PENDING 요청은 부분 UNIQUE 제약과 사용자 쌍 잠금으로 중복을 방지한다. 수락 상태 변경과 연결 생성을 같은 트랜잭션에서 처리하므로 연결 저장이 실패하면 요청 상태도 롤백된다.</p>
<h3>초대와 협업</h3><p>초대 링크는 24시간 유효하며 한 명의 상대가 참여를 확정하면 다른 상대가 재사용할 수 없다. 토큰 원문은 생성 응답의 링크로 전달하고 DB에는 해시를 저장한다. 비교 시 양측의 취향 완료·공개·동의 상태와 유효 기간을 검사한다. 대화와 공동 목록은 현재 연결된 두 사람만 이용할 수 있다. 입력 길이는 메시지 2,000자·글 1,000자·댓글 500자로 제한하고 작성자는 세션에서 식별한다.</p>'''+note('거절·취소·연결 해제 이후의 요청은 새 이력으로 저장한다. 메시지는 clientMessageId를 기준으로 중복 저장을 방지하며, 같은 키와 본문으로 재전송하면 기존 결과를 반환한다.')))
sections.append(('', '06 · API와 추천 구현',table(['분야 / 작업 수','대표 API와 계약'],[('인증5','GET csrf/me, POST signup/login/logout. 세션·해시·CSRF 교체'),('카탈로그7','artists/tracks/tags + search GET2 / resolve POST2. 후보 토큰으로 정확한 외부 식별자를 검증'),('내 취향7','GET/PUT/DELETE taste, profile GET/PATCH, settings GET/PATCH'),('추천/발견3','GET matches, matches/{userId}, discover/tracks'),('초대4','POST create, GET status, POST complete, GET compare'),('관심/연결8','생성·수락·거절·취소·보냄/받음·연결 목록/해제'),('팔로우4','GET 목록/상태, PUT 팔로우, DELETE 해제'),('대화/목록6','messages GET/POST, playlist GET/PATCH, tracks PUT/DELETE'),('피드/반응11','posts 목록/생성/단건/수정/삭제, likes2, comments4')])+'''
<h3>공통 API 응답</h3><p>API 경로는 /api/v1로 시작한다. 페이지 목록은 items·page·size·totalElements로 구성한다. 카탈로그·관심·연결·피드는 기본 20개, 사람 추천은 기본 10개이며 page는 0부터 시작하고 size는 1~50만 허용한다. 태그와 공동 목록 등은 각 DTO 구조를 사용한다. 성공 시 DTO를 직접 반환하고 204 응답에는 본문을 포함하지 않는다. 오류 응답은 code·message·fieldErrors·timestamp·path를 공통으로 사용한다. 메시지 발신자와 글·댓글 작성자는 요청 본문이 아닌 세션에서 결정한다.</p>
<h3>규칙 기반 추천</h3><p class="formula">S = 0.30 × Jaccard(artists) + 0.30 × Jaccard(tracks) + 0.40 × cosine(genres)</p><p>장르는 직접 선택한 태그, 아티스트의 장르, 곡의 장르를 출처별로 정규화해 결합한다. 일부 특징이 없으면 해당 항목을 제외하고 가중치를 다시 계산한다. 아티스트와 곡에는 Jaccard 유사도, 장르 분포에는 cosine 유사도를 적용한다. 무드는 프로필 표시용이며 점수에 포함하지 않는다. 가중치는 초기 설계값으로, 실제 사용자 데이터에서 추천 품질을 측정한 결과는 없다.</p><p class="caption">정본: contracts/backend-foundation.openapi.json. 생성 타입: frontend/src/api/generated.ts. ApiRouteContractTest와 공개 record 계약 테스트로 코드와 비교한다.</p>'''))
sections.append(('dense', '07 · 검증 방법과 결과',f'''<p>12/8 공개 기능 검증에서는 백엔드 <b>{a['backend']['tests']}개</b>와 프론트엔드 <b>{a['frontend']['tests']}개</b> 테스트가 통과했다. bootJar·TypeScript/Vite 빌드와 Flyway 검증·재적용을 확인했으며, 공개 JCloud의 외부 브라우저 검증은 <b>{live_count}개 그룹</b>을 통과했다. 12/16에도 같은 회귀 검사를 통과했다. Docker 검증과 12/18 기한 연장 검증은 환경과 시점이 달라 별도로 기록했다.</p>'''+table(['준비','행동','기대','실제'],[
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
('DB 저장 실패','연결·메시지 INSERT 실패','요청 상태·대화방 생성 롤백','JUnit PASS'),
('V4 기존 계정/선호','V5 적용·재적용','UUID/해시/선호 유지·재적용0','JUnit PASS')])+'''
<h3>검증 중 발견한 문제와 수정</h3><p>테스트 헬퍼의 이름 충돌과 ACCEPTED 테스트 데이터의 종료 시각 누락을 수정했다. 대화방·공동 목록에는 누락된 사용자 외래키를 추가했다. 비동기 로그 정리 검사는 완료 시점을 기다리도록 보완했으며, 피드 편집 영역에는 고정 ID와 접근성 이름을 적용해 본문이 잘못 선택되는 문제를 해결했다.</p><p class="caption">검증 기록: docs/verification/2026-12-08/automated.json · jcloud-final-submission.json. 격리 환경의 8개 그룹 결과와 초기 실패·수정 이력은 별도 파일로 보관했다.</p>'''))
sections.append(('', '08 · JCloud 배포와 검증', f"""<p>12/8에는 공개 JCloud에서 핵심·확장 기능 {live_count}그룹을 확인했다. 12/18에는 같은 앱 코드의 배포 소스를 dev {ops_source[:7]}로 갱신하고 채점 기한을 연장했다. 기존 두 계정의 로그인·취향·상호 추천·보호를 실제 Chrome 8그룹으로 확인했다.</p>"""+img('deployed-my-taste.png','12월8일 공개 JCloud의 취향 분석 화면','max-height:310px;object-fit:contain')+"""<p class="caption">12/8 가상 계정 캡처. 아티스트5명·곡10곡·태그 저장 후 새로고침에도 UUID가 유지됐다. 12/18 운영 점검 화면과 검증 결과는 별도 증거로 기록했다.</p>"""+table(['항목','현재 상태와 확인 근거'],[
('접속 / 소스',ops['origin']+'<br>현재 dev '+ops_source+' / 기능13그룹 검증 dev '+source[:7]),
('배포 / 데이터','Flyway V1~V5·도메인22테이블·55개 API. 12/18 기존7계정과 모든 원래 행 보존'),
('운영 환경 보존','prod DB 전체 행·PID·릴리스·env, 기존 계정 자격증명 파일·Nginx 내용 동일. 사전 DB dump0600'),
('이용 기한',ops_expiry+' · 프론트 빌드와 서버 설정에 동일 적용'),
('기간 검증','브라우저 Date.now를12/22로 가정하면 로그인 허용, 1/16로 가정하면 HTTP 전송 차단. 서버 시각은 변경하지 않음'),
('접근 / 제한','DB5432·prod8080·채점8081은 loopback. 공개 HTTPS 미구성·실시간 음악 검색/AI 기본 OFF')])+note('공개 HTTP는 합성 계정 전용이다. BCrypt·세션·CSRF·권한 검사를 유지하지만 전송 구간은 암호화하지 않는다. 운영 prod의 HTTPS/Secure=true와 채점 DB를 분리했다.')+"""<p class="sources">12/8: docs/verification/2026-12-08/jcloud-final-submission.json<br>12/18: docs/verification/2026-12-18/assessment-extension.json</p>"""))
sections.append(('', '09 · 대화와 공동 플레이리스트', '''<p>관심 요청을 수락한 두 계정으로 대화와 공동 플레이리스트를 검증했다. 한 계정이 저장한 메시지와 곡 목록을 다른 계정의 화면에서 조회했으며, 기존 계정과 데이터는 유지했다.</p>'''+'''<div class="two-shots">'''+img('deployed-chat.png','실제 두 계정의 메시지가 표시된 대화','height:365px;object-fit:contain')+img('deployed-playlist.png','다른 계정이 곡을 삭제한 공동 목록','height:365px;object-fit:contain')+'''</div><p class="caption">12/8 공개 검증. 왼쪽 B02: A의 메시지를 B가 보고 응답, A가 최신 조회로 응답을 확인. 오른쪽 B03: 같은 연결의 제목·곡 목록을 공유하고 상대가 곡을 제거한 결과.</p>'''+table(['검증','화면과 DB 연결'],[('대화','POST messages 응답·상대 GET·실제 본문 표시. 새로고침에도 DB의 메시지 유지'),('공동 목록','등록 UUID 곡만 선택. 제목 변경·곡2개 추가·상대 삭제 후1개 조회'),('해제/이력','연결 해제 후 양측 협업 조회404·UI 차단. 메시지2개·목록1곡은 DB 보존')])+'''<p>대화방과 공동 목록의 접근 권한은 매 요청마다 현재 연결 상태와 참여자를 기준으로 판단한다. 메시지는 전송 후 조회하거나 최신 대화 확인 버튼으로 갱신한다. WebSocket과 자동 polling은 사용하지 않는다.</p>'''))
sections.append(('', '10 · 음악 피드와 모바일 화면', '''<p>작성자가 글을 게시한 뒤 다른 계정으로 좋아요와 댓글을 등록했다. 글 수정 후 새로고침해도 내용이 유지됐으며, 작성자가 프로필을 비공개로 전환하면 다른 계정의 단건 조회는 404를 반환하고 피드 목록에서는 글이 숨겨졌다.</p>'''+'''<div class="feed-shots">'''+img('deployed-feed.png','실제 공개 피드 작성과 수정 결과','height:430px;object-fit:contain')+img('deployed-feed-mobile.png','390px 모바일 피드','height:430px;object-fit:contain')+'''</div><p class="caption">12/8 B04/B05/B06: 실제 공개 주소의1440px/390px Chrome. 같은 출처 API 응답으로 표시했다. 본문·작성자·반응은 합성 검증 데이터다.</p>'''+table(['권한·일관성','실제 확인'],[('작성자 권한','상대의 글 PATCH403, 작성자 UI 수정/삭제 성공'),('피드 공개 범위','비공개 전환 후 상대 단건404·목록 숨김, 공개 복원 후 팔로잉 피드 표시'),('삭제/기존 기능','글 삭제 뒤 댓글/좋아요0, 기존 취향COMPLETE와 사용자 추천 유지'),('모바일','390×844에서 document.scrollWidth ≤ viewport, 페이지 JS 오류0')])+'''<p>피드는 페이지 이동과 최신 목록 조회를 제공한다. 글·좋아요·댓글은 서버에 저장하며, 화면에는 공통 색상·글꼴·모서리 스타일을 적용했다.</p>'''))
sections.append(('dense', '11 · Docker 실행 재현', """<p>호스트에 Java·Node.js·PostgreSQL을 별도로 설치하지 않고 실행하도록 프론트/Nginx, Spring, PostgreSQL, 초기화 도구 이미지를 Compose로 묶었다. 검수 음악과 초기 태그를 빈 DB에 적용하고 가상 시연 계정을 준비한다.</p>
<h3>단계별 시작과 데이터 보존</h3><pre>비밀값 단발 생성 → PostgreSQL healthy
→ Flyway V1~V5 / 검수 음악·사진 적재 완료
→ Spring healthy → 시연 계정 단발 준비 → Nginx healthy</pre>"""+table(['구성','구현'],[
('초기 데이터','검수 아티스트7명·곡50곡·사진URL6명, GENRE8/MOOD8. 외부 공급자 호출 없이 적재'),
('저장 / 재실행','DB·관리자/앱 비밀번호·시연 계정을 별도 named volume에 보존. 재실행 시 기존 UUID·취향·비밀번호 유지'),
('공개 범위','웹만127.0.0.1:18080. DB/Spring 호스트 포트 없음. 로컬 전용 HTTP와 별도 쿠키를 사용'),
('이미지 파일','tunit-docker-linux-amd64.tar, 약338MiB. 이미지4종·Compose·체크섬·start.sh. DB 데이터와 실제 비밀값 제외')])+"""<h3>실행 방법</h3><p>소스 빌드에는 이미지/패키지 저장소 접속이 필요하다. 받은 이미지 패키지는 tar 파일이 있는 폴더에서 실행하며 시작 시 빌드나 이미지 다운로드가 없다.</p><pre># 저장소 소스에서 실행
docker compose up --build -d --wait --wait-timeout 300
# 전달받은 이미지 패키지에서 실행
tar -xf tunit-docker-linux-amd64.tar
cd tunit-docker-linux-amd64
sh start.sh</pre>"""+table(['12/16 실제 검사','결과와 범위'],[
('ARM64 / AMD64','각 실제 HTTP10그룹·Chrome6그룹 PASS. AMD64는 ARM 맥에서 에뮬레이션'),
('이미지 load / 빈 DB','패키지 해제·체크섬·docker load 후 --no-build --pull never 기동 PASS'),
('정지 / 재적재','전체23테이블(도메인22+Flyway) 행 수/내용 지문 동일. 음악·사진 추가/수정0·시연 계정 재생성0')])+"""<p class="caption">필요 환경: Docker Engine/Desktop·Compose V2 이상. 접속 http://localhost:18080. 종료는 docker compose stop으로 데이터 볼륨을 보존한다. 공개 JCloud와 별도 DB/프로필이며 1/15 HTTP 채점 기한은 이 로컬 구성에 적용되지 않는다.</p><p class="sources">근거: docs/verification/2026-12-16/docker-summary.json 및 docker-runtime.json. 실행/파일 생성: deploy/docker/README.md. 교수 지정 이미지나 독립 물리 AMD64 장비에서의 실행은 검증하지 않았다.</p>"""))
sections.append(('dense', '12 · 개발 도구와 한계', '''<h3>AI 도구와 외부 자료</h3><p>1인 프로젝트로 기존 React·TypeScript·Vite 화면에 Spring/API·DB·배포 구성을 연결하고 기능을 확장했다. Codex를 요구사항 대조, React·Java·SQL 코드 작성, 테스트 구성, 문서와 PDF 작성에 활용했다. 헤드셋 이미지는 이미지 생성 도구로 제작하고 색상을 편집했다. 화면 구현에는 Figma에서 추출한 PNG·JSON·CSS·SVG와 기존 프로젝트 코드를 사용했다.</p>
<p>AI 제안은 실제 동작과 대조했다. DB 오류를 주입해 관심 수락/연결 생성의 롤백을 확인했고, 화면 검증에서 발견한 선택자 문제를 수정했다. 외부 이미지 URL이 있어도 표시권을 확인하지 못한 표지는 기본 아트로 남겼다. 관련 변경과 실패 기록은 검증 자료에 보존했다.</p>
'''+table(['구분','현황과 한계'],[('앨범 표지','50곡 모두 이미지 표시권을 확보하지 못해 기본 아트를 사용한다. 아티스트 사진을 앨범 표지로 대체하지 않는다.'),('외부 음악 API','12/5 임시 DB에서 실제 공급자 요청7건과 MusicBrainz Recording 검색·선택·저장/재선택 UUID 유지를 확인했다. 전체 참여자 근거가 부족한 TheAudioDB 곡은 보류했다. 실제 외부 검색 결과로5명/10곡을 선택·저장하는 흐름, 공급자 간 연계 fallback, 이미지 권리는 이 검증에 포함하지 않았으며 공개 실시간 검색은 기본 OFF다.'),('배포 환경','12/8 dev06ce60d·V5·55개 API·외부 Chrome13그룹을 검증했다. 12/18 dev'+ops_source[:7]+'로 기간을 갱신하고 기존 계정 Chrome8그룹을 확인했다. 공개 HTTPS는 미구성이며 채점용 HTTP 기한은 '+ops_expiry+'다.'),('미구현 기능','회원탈퇴와 이력 보존 기간, 초대 철회 정책은 미정이다. 그룹 채팅·읽음 표시·푸시 알림·메시지 수정과 삭제는 구현 범위에 포함하지 않았다.')])+'''
<h3>검증 환경과 재현</h3><pre>bash backend/scripts/test-postgres.sh
npm test && npm run build
node contracts/generate-types.mjs --check
python3 scripts/verify-social-browser.py
python3 scripts/build-report.py
node scripts/build-report.cjs</pre>
<p class="caption">이 명령은 개발 도구가 있는 로컬 환경용이다. 검증 환경은 JDK21·PostgreSQL16·Node.js·Chrome·Playwright이며, Docker 실행은 앞 장의 절차를 사용한다. DB 비밀번호와 API 키는 환경변수 또는 보호 파일로 관리했다. 실행·배포 절차는 README와 deploy/jcloud/assessment/README.md, 도구 활용과 이미지 출처는 docs/ai-usage.md 및 관련 검수 문서에 기록했다.</p>
<p class="sources">자료: TUNIT Notion 기획·MVP·UI 흐름·필드 정의, Flyway 마이그레이션, OpenAPI 계약, JUnit·Vitest·Playwright 검증 기록. 기술 문서: <a href="https://docs.spring.io/spring-security/reference/servlet/exploits/csrf.html">Spring Security CSRF</a> · <a href="https://www.postgresql.org/docs/16/ddl-constraints.html">PostgreSQL constraints</a>. 이미지 검수: docs/artwork-source-review.md · docs/design/hero-art-direction.md.</p>'''))
css='''@page{size:A4;margin:0}*{box-sizing:border-box}html,body{margin:0;color:#242129;background:#e7e5df;font-family:"Apple SD Gothic Neo","Noto Sans CJK KR",sans-serif;font-size:10.2pt;line-height:1.55;-webkit-print-color-adjust:exact;print-color-adjust:exact}.sheet{width:210mm;height:297mm;padding:16mm 17mm 20mm;position:relative;break-after:page;overflow:hidden;background:#fff}.sheet:last-child{break-after:auto}.running{font-size:8pt;letter-spacing:1.5px;border-top:2px solid #171717;padding-top:8px;color:#60576a;margin-bottom:22px;display:flex;justify-content:space-between}h1{font-size:24pt;letter-spacing:-1px;line-height:1.2;margin:0 0 18px}h2{font-size:17pt}h3{font-size:12pt;margin:20px 0 7px}p{margin:0 0 13px;word-break:keep-all;overflow-wrap:anywhere}.lead{font-size:16pt;line-height:1.5;margin:22px 0}.caption{font-size:8.4pt;color:#62576c;line-height:1.55;margin-top:10px}table{width:100%;border-collapse:collapse;font-size:9pt;line-height:1.5;margin:14px 0}th{text-align:left;background:#e9e0f9;color:#242129;border-bottom:1px solid #c5b5dd;padding:9px 10px}td{vertical-align:top;border-bottom:1px solid #e1dce6;padding:9px 10px}td:first-child{font-weight:600;width:27%}tr{break-inside:avoid}aside{background:#fffce0;border-left:3px solid #c6bb00;padding:13px 16px;font-size:9pt;margin:17px 0}img{display:block;max-width:100%;width:100%;height:auto}footer{position:absolute;left:17mm;right:17mm;bottom:10mm;border-top:1px solid #d8d2de;padding-top:8px;display:flex;justify-content:space-between;color:#71677b;font-size:8pt}.two-shots,.feed-shots{display:grid;grid-template-columns:1fr 1fr;gap:14px;background:#f2f0f5;padding:10px}.feed-shots{grid-template-columns:1.5fr 1fr}.formula{padding:15px;background:#f3eff9;font-weight:600;font-size:11pt}.dense table{font-size:8.5pt}.dense td,.dense th{padding:7px 8px}.dense p{font-size:9.5pt}.sources{font-size:8pt!important;color:#6e6378}pre{font:8.4pt/1.7 Menlo,monospace;background:#f2f0f5;padding:12px;white-space:pre-wrap}a{color:#634298}.cover{background:#171717;color:#fff}.cover .running,.cover footer{color:#bcb7c6;border-color:#635878}.cover-label{font:9pt/1.5 Arial,sans-serif;letter-spacing:2px;color:#bfa5e5;margin-top:25px}.wordmark{font:italic 800 100pt/1 Georgia,serif;letter-spacing:-9px;margin:52px 0 28px;color:#fff21a}.wordmark span{color:#a66bff}.cover-title{font-size:29pt;line-height:1.45;letter-spacing:-1px;margin:0 0 20px}.cover-desc{color:#ddd6e4;font-size:12pt;line-height:1.8}.cover-meta{display:flex;gap:30px;margin:30px 0;color:#d0c6dd;font-size:9pt}.metrics{display:grid;grid-template-columns:repeat(4,1fr);border-top:1px solid #665d71;padding-top:18px;gap:20px}.metrics b{display:block;font-size:28pt;color:#fff21a}.metrics span{display:block;font-size:8pt;color:#c9b8de}.cover-bottom{font-size:8.4pt;line-height:1.9;color:#c9bdcf;margin-top:28px}@media screen{.sheet{margin:16px auto;box-shadow:0 2px 18px #0002}}'''
parts=['<!doctype html><html lang="ko"><head><meta charset="utf-8"><title>TUNIT 최종 구현·검증 보고서</title><style>'+css+'</style></head><body>']
for i,(cls,title,body) in enumerate(sections):parts.append(f'<section class="sheet {cls}"><div class="running"><span>TUNIT / FINAL PROJECT REPORT</span><span>{report_date}</span></div><div class="content">'+('' if cls=='cover' else '<h1>'+title+'</h1>')+body+f'</div><footer><span>1인 프로젝트 · 구현 / 검증 / 한계</span><span>{i+1:02d} / {len(sections):02d}</span></footer></section>')
parts.append('</body></html>');(D/'report.html').write_text(''.join(parts));print('Editable HTML created:',D/'report.html')
