import { useCallback, useEffect, useRef, useState } from "react";
import { api, apiMode, ApiError } from "../api";
import { isAbortError } from "../api/client";
import type { Artist, Track } from "../types";
import type { CatalogPage } from "../api/types";
import type { LiveCatalogItem, UnifiedCatalogSearchResponse } from "../api/generated";

export function externalQuery(value: string): string | null {
  if (/[\p{Cc}\p{Cf}]/u.test(value)) return null;
  const normalized = value.normalize("NFKC").trim().replace(/[\s\p{Z}]+/gu, " ").toLowerCase();
  return [...normalized].length >= 2 && [...normalized].length <= 100 ? normalized : null;
}
export function searchNotice(result: UnifiedCatalogSearchResponse | null): string {
  if (!result) return "";
  if (result.status === "RATE_LIMITED" || result.externalStatus === "RATE_LIMITED" || result.providerStatuses.some(p => p.status === "RATE_LIMITED")) return "외부 검색 요청이 많습니다. 등록된 결과는 계속 선택할 수 있어요.";
  if (result.status === "PARTIAL" || result.status === "EXTERNAL_UNAVAILABLE" || result.externalStatus === "UNAVAILABLE" || result.providerStatuses.some(p => p.status === "UNAVAILABLE")) return "외부 검색을 잠시 이용할 수 없어요. 도착한 결과는 그대로 유지합니다.";
  if (result.externalStatus === "DISABLED" || result.externalStatus === "NOT_QUERIED") return "등록된 음악에서 검색했어요.";
  return result.items.length ? "외부 후보는 선택할 때 원본을 확인해 등록합니다." : "검색 결과가 없어요. 다른 검색어를 사용해 주세요.";
}

const failedExternal = (result: UnifiedCatalogSearchResponse | null) => !!result && (
  result.status === "PARTIAL" || result.status === "EXTERNAL_UNAVAILABLE" || result.status === "RATE_LIMITED" ||
  result.externalStatus === "UNAVAILABLE" || result.externalStatus === "RATE_LIMITED" ||
  result.providerStatuses.some(provider => provider.status === "UNAVAILABLE" || provider.status === "RATE_LIMITED")
);

export function useCatalogSearch(kind: "artists" | "tracks", query: string, initial: (Artist | Track)[] | undefined) {
  const enabled = apiMode === "http" && !!api.catalogPage;
  const [result, setResult] = useState<CatalogPage | null>(null);
  const [external, setExternal] = useState<UnifiedCatalogSearchResponse | null>(null);
  const [additions, setAdditions] = useState<(Artist | Track)[]>([]);
  const [loading, setLoading] = useState(false), [externalBusy, setExternalBusy] = useState(false);
  const [resolving, setResolving] = useState<string | null>(null), [error, setError] = useState<Error | null>(null);
  const [failedCandidate, setFailedCandidate] = useState<LiveCatalogItem | null>(null);
  const [revision, setRevision] = useState(0), [cooldown, setCooldown] = useState(0);
  const [page, setPage] = useState(0);
  const read = useRef<AbortController | null>(null), live = useRef<AbortController | null>(null);
  const flight = useRef(false), resolvingRef = useRef(false), generation = useRef(0);
  const completed = useRef<string | null>(null);
  useEffect(() => {
    ++generation.current; completed.current = null; setPage(0); setExternal(null); setExternalBusy(false); setError(null); setFailedCandidate(null);
    read.current?.abort(); live.current?.abort(); flight.current = false;
  }, [query, kind]);
  useEffect(() => {
    if (!enabled || !initial) return;
    if ([...query.trim()].length > 255) { setError(new ApiError(400, "검색어는 255자 이하로 입력해 주세요.", "INVALID_INPUT")); setLoading(false); return; }
    const controller = new AbortController(); read.current?.abort(); read.current = controller;
    let active = true;
    setLoading(true);
    const timer = setTimeout(() => {
      void api.catalogPage!(kind, query, page, controller.signal).then(value => {
        if (!active || controller.signal.aborted) return;
        setResult(old => page && old ? { ...value, items: [...new Map([...old.items, ...value.items].map(item => [item.id, item])).values()] } : value);
      }).catch(error => { if (active && !controller.signal.aborted && !isAbortError(error)) setError(error as Error); })
        .finally(() => { if (active) setLoading(false); });
    }, 400);
    return () => { active = false; clearTimeout(timer); controller.abort(); };
  }, [kind, query, page, enabled, initial, revision]);
  useEffect(() => () => { read.current?.abort(); live.current?.abort(); }, []);
  useEffect(() => {
    if (!cooldown) return;
    const timer = setTimeout(() => setCooldown(Date.now() < cooldown ? cooldown : 0), Math.min(Math.max(0, cooldown - Date.now()), 2147483647));
    return () => clearTimeout(timer);
  }, [cooldown]);
  const requestExternal = useCallback(async () => {
    const q = externalQuery(query);
    if (!q || !api.searchExternal || flight.current || completed.current === q || Date.now() < cooldown || (external?.query === q && !failedExternal(external))) return;
    const controller = new AbortController(); live.current?.abort(); live.current = controller;
    const version = generation.current;
    flight.current = true; setExternalBusy(true); setError(null);
    try {
      const response = await api.searchExternal(kind, q, controller.signal);
      if (controller.signal.aborted || version !== generation.current) return;
      setExternal(response);
      if (!failedExternal(response)) completed.current = q;
      if (response.retryAfterSeconds && response.retryAfterSeconds > 0) setCooldown(Date.now() + response.retryAfterSeconds * 1000);
    } catch (error) {
      if (!controller.signal.aborted && version === generation.current && !isAbortError(error)) {
        setError(error as Error);
        if (error instanceof ApiError && error.retryAfterSeconds) setCooldown(Date.now() + error.retryAfterSeconds * 1000);
      }
    } finally { if (version === generation.current) { flight.current = false; setExternalBusy(false); } }
  }, [query, kind, cooldown, external]);
  const resolve = async (candidate: LiveCatalogItem): Promise<Artist | Track | null> => {
    if (!candidate.selectable || resolvingRef.current || Date.now() < cooldown) return null;
    if (candidate.origin === "LOCAL" && candidate.catalogId) {
      return kind === "artists" ? { id: candidate.catalogId, name: candidate.name || "", genre: candidate.genreNames.join(" · ") || "장르 미등록", art: "lilac", imageUrl: candidate.imageUrl }
        : { id: candidate.catalogId, title: candidate.title || "", artist: candidate.artists.map(a => a.name).join(" · "), length: "—", art: "lilac", artworkUrl: candidate.artworkUrl };
    }
    if (!candidate.candidateToken || !api.resolveCatalog) return null;
    const version = generation.current;
    resolvingRef.current = true; setResolving(candidate.candidateToken); setError(null);
    try {
      const value = await api.resolveCatalog(kind, candidate.candidateToken);
      if (version !== generation.current) return null;
      setFailedCandidate(null);
      setAdditions(old => [...old.filter(item => item.id !== value.id), value]);
      setExternal(old => old ? { ...old, items: old.items.map(item => item.candidateToken === candidate.candidateToken ? { ...item, origin: "LOCAL", catalogId: value.id, candidateToken: null } : item) } : old);
      return value;
    } catch (error) {
      if (version !== generation.current) return null;
      setError(error as Error);
      setFailedCandidate(candidate);
      if (error instanceof ApiError && error.retryAfterSeconds) setCooldown(Date.now() + error.retryAfterSeconds * 1000);
      if (error instanceof ApiError && error.status === 409) { completed.current = null; setExternal(null); setFailedCandidate(null); }
      return null;
    } finally { resolvingRef.current = false; setResolving(null); }
  };
  // A route change reuses this hook. Never render an artist DTO as a track while its GET is pending.
  const compatible = (item: Artist | Track) => kind === "artists" ? "name" in item : "title" in item;
  const base = (enabled ? result?.items ?? initial?.slice(0, 20) ?? [] : initial ?? []).filter(compatible);
  const merged = [...new Map([...base, ...additions.filter(compatible).filter(item => ("name" in item ? item.name : `${item.title} ${item.artist}`).toLowerCase().includes(query.toLowerCase()))].map(item => [item.id, item])).values()];
  return { enabled, items: enabled ? merged : merged.filter(item => ("name" in item ? item.name : `${item.title} ${item.artist}`).toLowerCase().includes(query.toLowerCase())),
    loading, externalBusy, resolving, error, failedCandidate, candidates: external?.items.filter(item => item.origin !== "LOCAL" || !merged.some(local => local.id === item.catalogId)) ?? [],
    notice: searchNotice(external), canExternal: !!externalQuery(query) && !externalBusy && Date.now() >= cooldown && (external?.query !== externalQuery(query) || failedExternal(external)),
    queryTooLong: [...query.trim()].length > 100, cooldown, requestExternal, resolve,
    hasMore: !!result && (result.page + 1) * result.size < result.totalElements,
    more: () => { if (!loading) setPage(p => p + 1); }, retry: () => { setError(null); setRevision(r => r + 1); },
    retryExternal: () => setExternal(null),
    empty: enabled && !loading && !!result && !merged.length,
  };
}
