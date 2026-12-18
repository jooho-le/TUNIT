# 보고서 그림·화면의 출처

- architecture.svg, erd-identity.svg, erd-music.svg, erd-social.svg, interest-state.svg: 실제 코드/SQL에서 작성한 편집 가능한 SVG. Markdown 설계 문서에도 Mermaid 원본을 제공한다. ERD 화살표는1:N, users→profile/interest→connection은1:0..1이며 각 상자에 PK/FK를 적었다. N:M은 조인 테이블로 해소한다.
- public-my-taste.png, public-home-mobile.png: 2026-12-08 실제 JCloud 읽기 점검의 합성 채점 계정 화면. f7f7363 대응 핵심 버전이며 신규 확장 배포 증거가 아니다. 보고서는 첫 이미지를 사용한다.
- local-chat.png, local-playlist.png, local-feed.png, local-feed-mobile.png: 2026-12-08 실제 Chrome + 임시 Spring/Vite/PostgreSQL. 별도 가상2계정, 실제 HTTP·DB 결과이며 API fixture를 가로채지 않았다. 브라우저/DB 증거는 ../verification/2026-12-08/에 있다.

스크린샷을 사진처럼 수정하거나 미구현 기능을 합성하지 않았다. 이번 PDF는 모든 페이지를 PDFKit으로 다시 렌더링해 시각 검사했다. 실제 비밀번호·토큰·이메일 개인정보는 자산에 포함하지 않는다.

- deployed-my-taste.png, deployed-chat.png, deployed-playlist.png, deployed-feed.png, deployed-feed-mobile.png, deployed-comparison.png: 2026-12-08 코드06ce60d를 배포한 공개 JCloud에서 실제 외부 Chrome으로 검증한 당시 화면. 합성 A/B 계정이며 기존 local/public-* 캡처와 구분한다. 현재 보고서는 이 배포 캡처를 사용한다. 증거: ../verification/2026-12-08/jcloud-final-submission.json.
