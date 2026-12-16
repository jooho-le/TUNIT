import type { useCatalogSearch } from "../hooks/useCatalogSearch";
import type { Artist, Track } from "../types";
import { ErrorNotice } from "./Feedback";
import { Art, Icon } from "./ui";

type Search = ReturnType<typeof useCatalogSearch>;
export function CatalogSearchFeedback({ search, kind, selected, full, onChoose }: {
  search: Search; kind: "artists" | "tracks"; selected: string[]; full: boolean; onChoose: (value: Artist | Track) => void;
}) {
  if (!search.enabled) return null;
  return <>
    {search.error && <ErrorNotice error={search.error} retry={search.failedCandidate ? undefined : search.retry} />}
    <div className="action-row">
      {search.failedCandidate && <button type="button" className="text-link" disabled={!!search.resolving || Date.now() < search.cooldown || full} onClick={async () => { const item = await search.resolve(search.failedCandidate!); if (item) onChoose(item); }}>이 후보 다시 선택</button>}
      <button type="button" className="text-link" disabled={!search.canExternal} onClick={() => void search.requestExternal()}>
        {search.externalBusy ? "외부 음악 검색 중…" : "외부 음악 검색"}<Icon name="search" size={17} />
      </button>
      {search.hasMore && <button type="button" className="text-link" disabled={search.loading} onClick={search.more}>등록된 음악 더 보기 <Icon name="plus" size={17} /></button>}
    </div>
    {(search.loading || search.notice || search.cooldown > 0 || search.queryTooLong || search.empty) && <p className="sample-note" role="status">
      {search.loading ? "등록된 음악을 검색하고 있어요. " : ""}{search.notice}
      {search.empty ? " 등록된 검색 결과가 없어요. 다른 검색어나 외부 검색을 사용해 주세요." : ""}
      {search.cooldown > 0 ? " 서버가 안내한 재시도 시간이 지나면 외부 검색을 다시 할 수 있어요." : ""}
      {search.queryTooLong ? " 외부 검색은 2~100자로 입력해 주세요. 255자까지는 등록된 음악만 검색합니다." : ""}
    </p>}
    {!!search.candidates.length && <section aria-label="외부 검색 후보">
      <p className="eyebrow">EXTERNAL SEARCH</p>
      <div className={kind === "artists" ? "artist-grid" : "select-tracks"}>
        {search.candidates.map((candidate, index) => {
          const chosen = !!candidate.catalogId && selected.includes(candidate.catalogId);
          const name = kind === "artists" ? candidate.name || "이름 미등록" : candidate.title || "제목 미등록";
          return <div key={`${candidate.origin}:${candidate.provider}:${candidate.providerId || candidate.catalogId || index}`}>
            <button type="button" className={kind === "artists" ? `artist-card ${chosen ? "selected" : ""}` : `track-row ${chosen ? "selected" : ""}`}
              aria-pressed={chosen} disabled={!candidate.selectable || !!search.resolving || Date.now() < search.cooldown || (!chosen && full)}
              onClick={async () => { const item = await search.resolve(candidate); if (item) onChoose(item); }}>
              {kind === "artists" ? <>
                <div className="artist-art"><Art art="lilac" artworkUrl={candidate.imageUrl} label={`${name} 아티스트 사진`} /><span className="selection-check"><Icon name={chosen ? "check" : "plus"} size={16} /></span></div>
                <strong>{name}</strong><span>{candidate.genreNames.join(" · ") || "장르 미등록"}</span>
              </> : <>
                <span className="track-index">{String(index + 1).padStart(2, "0")}</span><Art art="lilac" artworkUrl={candidate.artworkUrl} />
                <span className="track-info"><strong>{name}</strong><span>{candidate.artists.map(a => a.name).join(" · ")}</span><span>{[candidate.album, candidate.version].filter(Boolean).join(" · ")}</span></span>
                <span className="track-action"><Icon name={chosen ? "check" : "plus"} size={17} /></span>
              </>}
            </button>
            <p className="sample-note">{candidate.provider}{candidate.selectable ? " · 선택 시 원본 확인" : " · 원본·참여 아티스트 검수가 필요해 선택할 수 없어요."}</p>
          </div>;
        })}
      </div>
    </section>}
  </>;
}
