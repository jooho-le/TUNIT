import type { CSSProperties } from "react";

/** Shared decorative artwork from the approved listening-club HTML study. */
export function ListeningOrbit() {
  return (
    <svg className="rd-orbit" viewBox="0 0 600 600" fill="none" aria-hidden="true" focusable="false">
      <g stroke="currentColor">
        <circle cx="300" cy="300" r="234" />
        <circle cx="300" cy="300" r="176" />
        <circle cx="300" cy="300" r="118" />
        <path d="M30 300h540M300 30v540" opacity=".28" />
        <ellipse cx="300" cy="300" rx="270" ry="92" transform="rotate(-32 300 300)" />
      </g>
      <circle cx="300" cy="300" r="48" fill="var(--canvas)" stroke="currentColor" />
      <circle cx="489" cy="167" r="18" fill="var(--yellow)" />
      <circle cx="143" cy="451" r="12" fill="var(--purple)" />
      <path d="m282 300 12 14 27-30" stroke="var(--yellow)" strokeWidth="3" />
    </svg>
  );
}

export function ListeningWave() {
  return (
    <div className="rd-wave" aria-hidden="true">
      {Array.from({ length: 39 }, (_, i) => (
        <i key={i} style={{ "--n": i, "--amplitude": `${18 + Math.sin(i * .7) ** 2 * 60}%` } as CSSProperties} />
      ))}
    </div>
  );
}

export function ChapterGraphic({ index }: { index: number }) {
  return (
    <svg viewBox="0 0 200 200" aria-hidden="true" focusable="false">
      {index === 0 ? <>
        <g fill="none" stroke="var(--purple)" strokeWidth="2">
          {[22, 38, 54, 70, 86].map(r => <circle key={r} cx="100" cy="100" r={r} />)}
        </g>
        <circle cx="100" cy="100" r="7" fill="var(--yellow)" />
      </> : index === 1 ? <>
        <circle cx="72" cy="100" r="64" fill="var(--purple)" />
        <circle cx="128" cy="100" r="64" fill="none" stroke="var(--yellow)" strokeWidth="3" />
        <path d="M99 43a64 64 0 0 1 0 114 64 64 0 0 1 0-114Z" fill="var(--yellow)" />
      </> : index === 2 ? <>
        {Array.from({ length: 12 }, (_, n) => <path key={n} d={`M${18 + n * 15} ${100 - (20 + n % 5 * 13)}v${40 + n % 5 * 26}`} stroke={n % 3 ? "var(--purple)" : "var(--yellow)"} strokeWidth="6" />)}
      </> : <>
        <path d="M42 138 92 57 160 128 42 138" fill="none" stroke="var(--purple)" strokeWidth="2" />
        <circle cx="42" cy="138" r="22" fill="var(--yellow)" />
        <circle cx="92" cy="57" r="16" fill="var(--purple)" />
        <circle cx="160" cy="128" r="30" fill="none" stroke="var(--yellow)" strokeWidth="2" />
      </>}
    </svg>
  );
}
