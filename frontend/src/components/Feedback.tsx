import { Link } from "react-router-dom";
import { ApiError } from "../api";
import { Icon } from "./ui";
import { ListeningOrbit } from "./ListeningArt";
import { ConnectionOrbit } from "./ConnectionOrbit";
import type { ReactNode } from "react";
import { useEffect } from "react";
const featureHeadings = new Set(["S15", "S16", "S19", "S20", "S17", "S18", "S21", "S22", "S23", "S25", "S26", "PRIVATE"]);

export function Heading({
  id,
  label,
  title,
  description,
  children,
}: {
  id: string;
  label: string;
  title: ReactNode;
  description?: string;
  children?: ReactNode;
}) {
  const content = (
    <div className="page-greeting" data-screen={id}>
      <p className="eyebrow">{label}</p>
      <h1>{title}</h1>
      {description && <p>{description}</p>}
      {children}
    </div>
  );
  return featureHeadings.has(id) ? (
    <div className="rd-flow-feature">
      {content}
      <div className="rd-flow-art"><ListeningOrbit /></div>
    </div>
  ) : content;
}
export function Loading() {
  return (
    <div className="resource-loading" role="status">
      <ConnectionOrbit />
      <p>취향의 주파수를 맞추는 중입니다.</p>
    </div>
  );
}
export function ErrorNotice({
  error,
  retry,
}: {
  error: Error;
  retry?: () => void;
}) {
  const code = error instanceof ApiError ? error.status : null;
  useEffect(() => {
    if (error instanceof ApiError && error.status === 400 && error.fieldErrors[0]) {
      const field = document.getElementsByName(error.fieldErrors[0].field)[0];
      if (field instanceof HTMLElement) field.focus();
    }
  }, [error]);
  return (
    <section className="flow-notice" role="alert">
      <strong>
        {code === 401
          ? "다시 로그인해 주세요."
          : code === 403
            ? "공개 범위와 권한을 확인해 주세요."
            : code === 409
              ? "최신 상태를 확인해 주세요."
              : "잠시 멈췄어요."}
      </strong>
      <p>{error.message}</p>
      {error instanceof ApiError && error.fieldErrors.length > 0 && <ul>{error.fieldErrors.map((field, index) => <li key={`${field.field}-${index}`}>{field.message}</li>)}</ul>}
      <div className="action-row">
        {retry && (
          <button className="text-link" onClick={retry}>
            새로 확인하기 <Icon name="arrow" size={16} />
          </button>
        )}
        {code === 401 ? (
          <Link className="text-link" to={`/login?next=${encodeURIComponent(window.location.hash.slice(1) || "/home")}`}>
            로그인으로
          </Link>
        ) : (
          <Link className="text-link" to="/home">
            Home으로
          </Link>
        )}
      </div>
    </section>
  );
}
export function Empty({
  title,
  children,
  className = "",
}: {
  title: string;
  children: ReactNode;
  className?: string;
}) {
  return (
    <section className={`flow-empty ${className}`}>
      <ConnectionOrbit />
      <h2>{title}</h2>
      {children}
    </section>
  );
}
