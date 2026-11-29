import { paintLayers, paintViewport } from "../design/paint";

/** The exported vector parts keep their original geometry, color and file bytes. */
export default function PaintSplash() {
  return (
    <svg
      className="paint-splash"
      viewBox={`0 0 ${paintViewport.width} ${paintViewport.height}`}
      fill="none"
      aria-hidden="true"
      focusable="false"
    >
      {paintLayers.map((layer) => (
        <image
          key={layer.id}
          href={layer.src}
          x={layer.x}
          y={layer.y}
          width={layer.width}
          height={layer.height}
        />
      ))}
    </svg>
  );
}
