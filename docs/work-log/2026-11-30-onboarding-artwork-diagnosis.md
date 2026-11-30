# 아티스트 사진 표시 진단·README 실행 코드

날짜: 2026-11-30. 요청: 아티스트 선택 화면에 실제 이미지가 보이지 않는 이유를 확인·보고하고 루트 README 하단에 서버 실행 코드를 추가한다. 기준 backend `d356a51`, 작업 시작 시 미커밋 변경 없음.

## 결론

스크린샷은 기본 추상 아트와 아티스트 이름 첫 글자를 표시하는 현재 구현이다. **아티스트 사진 기능은 미구현**이다. 이 화면의 사진 파일이 다운로드되다가 실패한 것이라고 판단할 근거는 없으며, 현재 코드에는 사진 URL을 요청/표시할 경로가 없다.

또한 확인 당시127.0.0.1:5173의 실제 Vite 모듈은 VITE_API_MODE가 설정되지 않아 **mock으로 실행 중**이었다. 스크린샷의12명·장르·‘직접 추가하기’는 기존 mock 카탈로그/UI와 일치한다. mock은 DB에 적재한7아티스트·50곡을 읽지 않는다. HTTP 모드로 바꾸더라도 아티스트 사진은 별도 기능 구현 전까지 도형으로 표시된다.

## 검증 스킬로 확인한 경로

검증 스킬의 UI→어댑터→응답→렌더링 흐름을 적용했다. 환경파일/사용자 쿠키/비밀번호/계정 저장소를 읽거나 변경하지 않고, 현재 Vite의 공개 모듈에서 API 모드 하나만 추출했다. 전체 환경 객체는 출력하지 않았다.

| 경계 | 결과/근거 |
| --- | --- |
| UI | 제공된 스크린샷에12개 아티스트 카드·도형·모노그램 표시. `Onboarding.tsx`의 Artist는 `<Art art={a.art} />`만 전달 |
| 실행 모드 | 현재5173의 `/src/api/index.ts`200, 공개 env의 configuredApiMode=null·effectiveApiMode=mock. `api/index.ts:3`의 기본값 확인 |
| mock 데이터 | `features/catalog.ts`의 wave to earth/백예린/혁오 등12명·장르·art 키가 스크린샷과 일치. 원본 데이터에 사진 URL 없음 |
| HTTP 계약 | `ArtistSummary.java`는 id/name/genres만, `Artist` view type도 사진 URL 없음. `http.ts`는 아티스트 art를lilac으로 지정 |
| 표시 분기 | `components/ui.tsx`의 Art는 안전한 artworkUrl이 있을 때만 img, 그 외 i/b/art-grain 도형. Artist 호출에는 artworkUrl이 전달되지 않음 |
| 곡 표지 | TrackSummary의 artworkUrl과 React의 연결은 구현되어 있음. 현재 수동 시드50곡의 artwork는 전부null이며 실제 DB의 적재/권리 상태는 이번에 조회하지 않음 |

아티스트 사진을 지원하려면 데이터 저장/검수·DTO/계약·프론트 타입/어댑터·사진 전달을 함께 추가해야 한다. 실제 사진 출처/표시 권한은 별도로 검수해야 하며 이번 요청에서는 이를 임의로 확장하지 않았다. 아티스트 선택/저장/디자인/CSS/인증/API를 수정하지 않았다.

## 변경 파일

- `README.md`: 하단에 mock/HTTP 모드, 전용 로컬 PostgreSQL15432/SCRAM·JDK21·Spring8080, Vite5173 실행 및 종료 명령을 추가했다.
- README 코드블록은 zsh의 `#` 오류가 재발하지 않도록 셸 주석 없이 작성했다. 실제 비밀번호는 read -s로 입력하고 코드/파일에 저장하지 않는다. 생성물 clean과 기존 데이터/인증 보존 범위를 명시했다.
- mode 전환에는 사용자가 기존 프론트를 종료하고 명시 VITE_API_MODE로 시작해야 함을 설명했다. 자동 시드 없음·태그 준비 필요·적재 wrapper 실행 시 bootRun 중지 조건도 적었다.
- 이 기록과 `docs/work-log/README.md`의 목록을 추가했다. 실제 변경은 위 Markdown3파일뿐이다.

## 실제 검증 결과

- `npm run test --workspace tunit -- src/components/MusicMedia.test.tsx src/api/http.test.ts src/app/App.test.tsx`: **41 PASS, 3파일**. Art의 URL/오류 대체, HTTP artwork 변환, mock 온보딩 선택/저장·기존 앱 흐름을 확인했다.
- README의 zsh 코드블록4개에 `zsh -n`: **4 PASS**, 셸 주석0. 명령은 실제 실행하지 않았다.
- 실제 실행 중인 Vite 모듈 읽기:200/기본mock 확인. 사용자 페이지에서 클릭·가입·세션/저장소 변경은 하지 않았다.
- 이번에 추가한 안내/기록 링크·`git diff --check`: **PASS**. 기존 README 상단의 DESIGN.md 링크 대상은 현재 없으며 이번 하단 추가 범위에서는 변경하지 않았다. 프론트/백엔드 코드·contracts·환경설정·기존 디자인 원본 diff 없음.

이번에는 전체 앱98개·백엔드116개·빌드·브라우저↔Spring↔PostgreSQL E2E를 재실행하지 않았다. README 구문 검사 결과를 서버 시작 성공으로 보고하지 않는다. 서버/DB를 시작·중지·재시작하거나 시드를 적용하지 않았다. Notion 수정·Git 커밋/푸시도 하지 않았다.

## 한국어 커밋 메시지

```text
docs: 아티스트 이미지 표시 현황과 서버 실행 방법 정리
```
