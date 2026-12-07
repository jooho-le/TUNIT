# 1~3분 촬영 대본과 설명 준비

목표 길이 약2분50초. 실제 배포 주소에서 정상 흐름과 대표 예외를 보여주고 코드·DB 이유를 설명한다. 대본은 연습용이며 본인이 이해한 내용으로 설명한다. AI 활용을 포함해 실제 수행하지 않은 수작업 기여를 말하지 않는다.

## 촬영 전 준비

- [제출 준비](README.md)의 가상 A/B 계정을 서로 다른 브라우저 프로필에서 로그인한다. 비밀번호 입력·토큰/SSH 키는 녹화하지 않는다.
- A/B의 취향5명·10곡·장르/무드 완료와 공개를 확인한다. 이번 검증용 A/B는 새 요청이 가능한 연결 해제 상태다.
- 브라우저 A의 추천/관심 화면, 브라우저 B의 받은 요청 화면을 준비한다. 이미 연결돼 있다면 임의로 다른 사람의 관계를 지우지 말고 이 두 시연 계정의 연결만 정리한다.
- VS Code에서 `backend/src/main/java/com/tunit/interest/InterestService.java`의 `act`, `backend/src/test/java/com/tunit/foundation/P0WorkflowTest.java`의 `connectionFailureRollsBackAlreadyFlushedAcceptedState`를 연다.
- [읽기 전용 SQL](demo-db.sql)을 사용할 터미널을 준비한다. 비밀번호 해시·초대 토큰을 출력하는 쿼리는 없다.

## 시간별 화면과 말할 내용

| 시간 | 화면/행동 | 설명 예시 |
| --- | --- | --- |
|0:00~0:15|배포 주소와 홈|“TUNIT은 음악 취향을 입력하고 닮은 사람을 발견해 연결하는 서비스입니다. 개인 프로젝트이고, 화면·Spring 서버·PostgreSQL을 JCloud에서 함께 실행합니다.”|
|0:15~0:40|내 취향5/10·분석 → 추천의 B 프로필|“아티스트5명, 곡10곡과 장르·무드를 저장합니다. 새로고침해도 DB의 선택이 유지됩니다. 공통 음악과 장르를 근거로 상대를 추천하며 AI 추론은 아닙니다.”|
|0:40~1:10|A 관심 요청 → B 받은 요청/수락 → A/B 연결|“서버가 발신자와 수신자를 세션으로 확인합니다. 수신자만 PENDING을 수락할 수 있고, 수락 상태와 연결을 함께 저장합니다.”|
|1:10~1:30|대화1개 전송 또는 공동 목록1곡 추가|“현재 연결된 두 사람만 접근할 수 있습니다. 연결을 해제하면 저장 이력은 남지만 양쪽 모두 접근을 차단합니다.”|
|1:30~1:50|잘못된 역할의 수락403 또는 중복 요청409 확인|“버튼 표시와 별도로 서버가 권한·현재 상태·중복을 검사합니다. 거절된 요청은 원래 데이터에 반영되지 않습니다.”|
|1:50~2:20|InterestService.act의 주체 검사·잠금·resolve·연결 저장|“사용자 쌍을 일정한 순서로 잠근 뒤 현재 상태를 읽습니다. 요청 상태 변경과 연결 생성을 같은 트랜잭션으로 묶어 중간 실패에 일부만 남지 않게 합니다.”|
|2:20~2:40|SQL 조회 또는 롤백 테스트와 결과|“DB에는 ACCEPTED 요청과 연결이 함께 있습니다. 실패 주입 테스트에서는 연결 저장이 실패하면 요청도 PENDING으로 복원되는지 실제 PostgreSQL로 확인했습니다.”|
|2:40~2:50|검증 요약·AI/제한|“백엔드218·프론트128 테스트와 외부 브라우저13그룹을 확인했습니다. AI 구현 보조와 검증 과정은 보고서에 기록했고, 곡 표지 권리 미확보와 HTTP 제한도 구분했습니다.”|

위 설명은 실제 화면/코드와 맞춰 사용한다. 전체 기능을 전부 클릭하기보다 관심 요청→수락→연결이라는 핵심 업무를 끝까지 보여준다. 학교 공지는 시연20점을 정상·예외·설계 선택·코드/DB 설명으로 평가한다.

## 권한/중복 예외를 안전하게 보여주는 방법

공개 브라우저 최종 검증에서는 실제 A 세션으로 본인이 보낸 요청의 수락을 호출해403, 같은 PENDING 상대 요청 재생성을409로 확인했다. 결과는 `docs/verification/2026-12-08/jcloud-final-submission.json`의 `browser.expectedRejections`에 있다.

직접 거절 응답을 재현하려면 **시연 계정 A**의 개발자 콘솔에서 아래를 실행한다. 토큰은 변수로만 사용하며 출력하지 않는다. 예시는 현재 로그인 계정의 가장 최근 보낸 요청을 읽는다. A가 보낸 요청이 없으면 먼저 정상 요청을 만든다.

```js
(async () => {
  const csrf = await (await fetch('/api/v1/auth/csrf', { credentials: 'include' })).json();
  const sent = await (await fetch('/api/v1/interests/sent?size=20', { credentials: 'include' })).json();
  const ownRequest = sent.items[0];
  if (!ownRequest) throw new Error('시연 A가 보낸 요청을 먼저 준비하세요.');
  const response = await fetch(`/api/v1/interests/${encodeURIComponent(ownRequest.id)}/accept`, {
    method: 'POST', credentials: 'include', headers: { [csrf.headerName]: csrf.token },
  });
  const error = await response.json();
  console.log({ status: response.status, code: error.code }); // 403 / ACCESS_DENIED
})();
```

주체 검사 뒤 상태 검사라는 순서이므로 A는 본인 요청을 수락할 수 없다. 개발자 도구의 Cookie/Headers 패널을 열어 비밀값을 보여주지 않는다. 코드 설명만 하면서 실제 예외가 발생했다고 주장하지 않는다.

## 본인이 설명할 핵심 네 가지

1. 사용자 ID를 요청 본문이 아니라 세션에서 가져오는 이유: 다른 사람을 사칭하는 요청값을 신뢰하지 않기 위해서다.
2. BCrypt와 CSRF의 역할: 비밀번호 저장 보호와 세션을 악용한 변경 요청 방어다. HTTP 전송 암호화를 제공하는 기능은 아니다.
3. 트랜잭션과 사용자 쌍 잠금: 상태/연결의 원자적 저장과 동시에 들어온 수락·취소/중복 요청의 순서를 보장한다.
4. 시험 근거의 구분: 자동 테스트, 실제 공개 브라우저/DB 검증, 아직 촬영하지 않은 본인 영상은 서로 다른 증거다.
