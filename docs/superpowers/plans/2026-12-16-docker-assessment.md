# Docker 채점 실행 구현 계획

> 실행 방법: 사용자의 “싹다 해 한번에” 승인에 따라 한 세션에서 직접 구현·검증한다. 서브에이전트·worktree·커밋·푸시·기존 배포 변경 없이 진행한다.

**목표:** Docker와 Compose만으로 프론트·Spring·PostgreSQL을 실행하고 빈 DB 초기화, 가상 계정과 핵심 업무를 실제 브라우저까지 재현한다.

**구조:** Docker Compose의 비밀값 초기화 → 전용 PostgreSQL → Flyway/검수 음악 단발 적재 → Spring → 가상 시연 계정 단발 준비 → Nginx 정적 React/동일 출처 API 프록시 순서를 사용한다. 웹만 loopback18080에 공개한다. 비밀값과 DB는 전용 named volume에 보존한다.

**기술:** 기존 React/Vite·Java21/Spring·Flyway V1~V5·PostgreSQL16. 빌드/실행 이미지는 ARM64와 AMD64를 구분해 확인한다.

## 제약

- 기존 디자인·추천식·인증/BCrypt/CSRF/소유권과 prod HTTPS 정책 보존.
- local 프로필/loopback HTTP에서만 Secure=false. DB·Spring 호스트 포트 공개 금지.
- 기존 사용자 작업·JCloud·개발 DB·다른 Docker 자원 보존. 기존 DB 삭제나 비밀번호 초기화 금지.
- 실제 비밀값은 이미지/저장소/로그에 포함하지 않는다.
- 교수의 구체적인 지정 이미지/태그는 없으므로 범용 Compose 재현을 검증하고 특정 미제공 이미지 통과는 단정하지 않는다.

## 검토할 실패 조건

1. 빈 DB에서 Flyway·카탈로그 순서가 어긋나면 기동 중단.
2. 재실행 시 UUID/선호·비밀번호 보존, 초기 데이터 중복 방지.
3. 비공개/미완료는 추천 제외, 공개한 서로 다른 두 세션은 양방향 추천.
4. CSRF 누락·발신자 수락 차단, 수락과 연결의 일관성.
5. ARM64 맥과 Linux AMD64에서 다른 빌드 산출물/호스트 의존성 혼입 방지.

## 작업

- [x] 1. Docker 엔진/Compose·기존 자원을 확인하고 빌드 파일·Compose·비밀값 초기화·DB 역할·Nginx 설정 구현.
  파일: compose.yaml, .dockerignore, deploy/docker/*.
  검증: compose config, 실제 이미지 빌드, 빈 전용 named volume 시작, health/seed 로그.
- [x] 2. 가상 시연 계정과 HTTP 검증 도구 구현.
  파일: deploy/docker/check.cjs 및 비밀값/초기화 스크립트.
  검증: 실제 컨테이너 API로 가입/별도 로그인·5/10/태그·공개·양방향 추천·관심403/수락·보호/로그아웃.
- [x] 3. 실제 Chrome에서 Docker 프론트→Nginx→Spring→PostgreSQL의 화면 흐름 검증.
  검증: 두 격리 브라우저 컨텍스트, UI 가입/선택/저장/새로고침·추천·관심 수락·대화·권한 오류.
- [x] 4. 정지/재시작·재적재 보존 및 Linux AMD64 빌드/실행 확인.
  검증: 기존 데이터 지문/UUID·비밀값 동일, 신규 테스트 볼륨만 정리, 기존 자원 보존.
- [x] 5. README와 채점 실행 안내·검증 근거·작업 기록 정리 및 전체 변경 자가 검토.
  파일: README.md, deploy/docker/README.md, docs/test-results.md, docs/verification/2026-12-16/docker-*.json, docs/work-log/*.
  검증: 관련 회귀/계약·문서 링크·diff check. 실제 결과와 미검증 범위 구분.

## 진행 기록

- 초기 상태: dev, 기존 촬영 대본·진단 문서 미커밋 보존. Docker CLI만 실행되고 엔진/플러그인 연결이 끊겨 있었다.
- Docker Desktop 정상 시작 후 엔진29.9.3·Compose5.7.0·Buildx0.38.1 확인. 기존 컨테이너0개. macOS ARM64.
- 판단: 계획 승인/추가 에이전트/자동 커밋 단계는 사용자의 즉시 실행·한 세션·Git 승인 제한에 맞춰 생략한다.

- 완료: ARM64/AMD64 각각 소스 이미지 빌드, 독립 이미지 export/load와 빈 DB 기동, 실제 HTTP10·Chrome6그룹 PASS. 회귀218/128 PASS. 전체23테이블 정지/재기동/재적재 지문 동일. 이미지 패키지354,591,744바이트. 상세 근거는 docs/verification/2026-12-16/docker-summary.json.
- 최종 검토: 프론트/백엔드 업무 소스와 기존 사용자 변경 보존. Git 게시/기존 배포 변경 없음. 교수 지정 이미지·독립 물리 AMD64 PC·최종 파일 제출은 미검증.
