import { useState } from "react";
import { Link, useNavigate, useSearchParams } from "react-router-dom";
import { api, apiMode } from "../../api";
import { assessmentHttpEnabled } from "../../api/client";
import { useSession } from "../../app/Session";
import { Heading, ErrorNotice } from "../../components/Feedback";
import { ListeningOrbit } from "../../components/ListeningArt";
import { ActionButton, Icon } from "../../components/ui";

import { safeReturn } from "./returnTo";

export default function Auth() {
  const [mode, setMode] = useState<"login" | "signup">("login"),
    [email, setEmail] = useState(""),
    [nickname, setNickname] = useState(""),
    [password, setPassword] = useState(""),
    [consent, setConsent] = useState(false),
    [busy, setBusy] = useState(false),
    [error, setError] = useState<Error | null>(null);
  const [signupDone, setSignupDone] = useState(false);
  const session = useSession(),
    navigate = useNavigate(),
    [params] = useSearchParams();
  const next = safeReturn(params.get("next"));
  return (
    <>
      <aside className="rd-auth-scene">
        <p className="eyebrow">A CONNECTION BEYOND THE PLAYLIST</p>
        <p className="sample-note">취향이 먼저, 연결은 그다음.</p>
        <div className="rd-auth-orbit"><ListeningOrbit /></div>
        <div className="rd-auth-footer"><span className="tag">TASTE.</span><span className="tag">TUNE.</span><span className="tag">TOGETHER.</span></div>
      </aside>
      <section className={`focused-view auth-page ${mode === "signup" ? "is-signup" : ""}`}>
        <Heading
          id="S02"
          label="YOUR MUSIC STARTS HERE"
          title={
            next.startsWith("/invite/") ? (
              <>
                친구가 보낸 초대.
                <br />
                취향으로 답해볼까요?
              </>
            ) : (
              <>
                좋아하는 음악이,
                <br />
                우리의 시작.
              </>
            )
          }
        />
        <div className="segmented" role="group" aria-label="가입 또는 로그인">
          <button
            aria-pressed={mode === "login"}
            onClick={() => {
              setMode("login");
              setError(null);
            }}
          >
            로그인
          </button>
          <button
            aria-pressed={mode === "signup"}
            onClick={() => {
              setMode("signup");
              setError(null);
            }}
          >
            회원가입
          </button>
        </div>
        {error && <ErrorNotice error={error} />}
        {signupDone && <p role="status">가입이 완료됐어요. 비밀번호를 다시 입력해 로그인해 주세요.</p>}
        <form
          className="auth-form"
          onSubmit={async (e) => {
            e.preventDefault();
            if (busy) return;
            setBusy(true);
            setError(null);
            try {
              if (mode === "signup") {
                await api.signup({ email, nickname, password });
                if (apiMode === "http") {
                  setPassword(""); setMode("login"); setSignupDone(true); return;
                }
              }
              await api.login({ email, password });
              setPassword("");
              await session.refresh();
              const profile = await api.profile();
              navigate(
                profile.complete
                  ? next
                  : `/onboarding/intro?next=${encodeURIComponent(next)}`,
                { replace: true },
              );
            } catch (e) {
              setError(e as Error);
              if (apiMode === "http") setPassword("");
            } finally {
              setBusy(false);
            }
          }}
        >
          {mode === "signup" && (
            <label>
              닉네임
              <input
                name="nickname"
                autoComplete="nickname"
                value={nickname}
                maxLength={100}
                required
                onChange={(e) => setNickname(e.target.value)}
                placeholder="당신을 부를 이름"
              />
            </label>
          )}
          <label>
            이메일
            <input
              name="email"
              type="email"
              autoComplete="email"
              required
              value={email}
              onChange={(e) => setEmail(e.target.value)}
              placeholder={assessmentHttpEnabled() ? "grader@example.test" : "you@example.com"}
            />
          </label>
          <label>
            비밀번호
            <input
              name="password"
              type="password"
              autoComplete={
                mode === "signup" ? "new-password" : "current-password"
              }
              minLength={8}
              required
              value={password}
              onChange={(e) => setPassword(e.target.value)}
              placeholder="8자 이상"
            />
          </label>
          {mode === "signup" && (
            <label className="consent">
              <input
                type="checkbox"
                checked={consent}
                onChange={(e) => setConsent(e.target.checked)}
                required
              />
              <span>모든 내용을 확인했습니다.</span>
            </label>
          )}
          <ActionButton
            centered
            arrow={false}
            type="submit"
            disabled={busy || (mode === "signup" && !consent)}
          >
            {busy
              ? "확인하는 중…"
              : mode === "signup"
                ? "회원가입하기"
                : "로그인하기"}
          </ActionButton>
        </form>
        <details className="auth-notice">
          <summary>이용 안내</summary>
          <p>
            {assessmentHttpEnabled()
              ? "과제 채점 전용 HTTP 환경입니다. @example.test 가상 이메일과 다른 곳에서 사용하지 않는 테스트 비밀번호만 입력해 주세요. 실제 개인정보는 입력하지 마세요."
              : apiMode === "mock"
              ? "로컬 데모 계정은 이 기기에만 존재합니다. 비밀번호 원문은 저장하지 않으며 브라우저용 단방향 값으로 확인합니다. 실제 Spring Security·HttpOnly 세션 인증과는 별개입니다. 실제 서비스에서 사용하는 비밀번호는 입력하지 마세요."
              : "계정 정보는 같은 출처의 Spring API로 전송하며, HttpOnly 세션 쿠키와 CSRF 보호를 사용합니다. 서버에 설정된 공개 범위 안에서만 취향을 비교합니다."}
          </p>
        </details>
        <Link className="text-link" to="/landing">
          처음으로 <Icon name="back" size={16} />
        </Link>
      </section>
    </>
  );
}
