/** Approved C mark. Decorative SVG stays identical across platforms. */
export function ConnectionOrbit() {
  return (
    <svg
      className="connection-orbit"
      viewBox="-100 -90 200 180"
      width="200"
      height="180"
      fill="none"
      aria-hidden="true"
      focusable="false"
    >
      <ellipse rx="90" ry="38" transform="rotate(-38)" stroke="var(--orbit-secondary, #A66BFF)" strokeWidth="3" />
      <ellipse rx="90" ry="38" transform="rotate(38)" stroke="var(--yellow, #FFF21A)" strokeWidth="3" />
      <circle r="7" fill="var(--yellow, #FFF21A)" />
      <circle cx="70" cy="46" r="8" fill="var(--orbit-secondary, #A66BFF)" />
    </svg>
  );
}
