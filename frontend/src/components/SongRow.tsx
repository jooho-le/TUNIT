import { Art, Icon } from "./ui";
import type { Track } from "../types";
import { musicLink } from "../features/musicLinks";
export const musicUrl = (track: Track) => musicLink(track).href;
export function SongRow({
  track,
  index = 0,
  selected,
  onSelect,
  disabled = false,
  children,
}: {
  track: Track;
  index?: number;
  selected?: boolean;
  onSelect?: () => void;
  disabled?: boolean;
  children?: React.ReactNode;
}) {
  const listen = musicLink(track);
  const body = (
    <>
      <span className="track-index">{String(index + 1).padStart(2, "0")}</span>
      <Art art={track.art} artworkUrl={track.artworkUrl} />
      <span className="track-info">
        <strong>{track.title}</strong>
        <span>{track.artist}</span>
        {!onSelect && <span className="music-link-caption">{listen.label}</span>}
        {!!track.commonArtistGenres?.length && <span>공통 장르 · {track.commonArtistGenres.join(" · ")}</span>}
      </span>
      <span className="track-time">{track.length}</span>
      <span className="track-action">
        <Icon
          name={onSelect ? (selected ? "check" : "plus") : "external"}
          size={17}
        />
      </span>
    </>
  );
  return (
    <div className="song-row-wrap">
      {onSelect ? (
        <button
          className={`track-row ${selected ? "selected" : ""}`}
          aria-pressed={selected}
          disabled={disabled}
          onClick={onSelect}
        >
          {body}
        </button>
      ) : (
        <a
          className="track-row"
          href={listen.href}
          target="_blank"
          rel="noopener noreferrer"
          aria-label={`${track.title} ${listen.label}`}
        >
          {body}
        </a>
      )}
      {onSelect && <a className="song-listen-link" href={listen.href} target="_blank" rel="noopener noreferrer" aria-label={`${track.title} ${listen.label}`}>{listen.label}<Icon name="external" size={15} /></a>}
      {children}
    </div>
  );
}
