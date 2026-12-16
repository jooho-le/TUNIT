import type { Track } from "../types";

// Defense in depth; the server separately applies its administrator-approved exact-host allowlist.
const musicHosts = new Set(["music.youtube.com", "www.youtube.com", "youtube.com", "youtu.be", "open.spotify.com", "music.apple.com", "soundcloud.com"]);
for (const host of (import.meta.env.VITE_CATALOG_EXTERNAL_HOSTS ?? "").split(",")) {
  if (/^[a-z0-9.-]+$/i.test(host.trim())) musicHosts.add(host.trim().toLowerCase());
}
export function safeHttpsUrl(value: unknown): string | null {
  if (typeof value !== "string" || !value.trim() || value.length > 4096) return null;
  try {
    const url = new URL(value);
    if (url.protocol !== "https:" || url.username || url.password || url.port && url.port !== "443") return null;
    return url.toString();
  } catch { return null; }
}
export function youtubeMusicSearch(artist: string, title: string): string {
  const url = new URL("https://music.youtube.com/search");
  url.searchParams.set("q", [artist.trim(), title.trim()].filter(Boolean).join(" "));
  return url.toString();
}
export function musicLink(track: Pick<Track, "artist" | "title" | "externalUrl">) {
  const safe = safeHttpsUrl(track.externalUrl);
  if (safe && musicHosts.has(new URL(safe).hostname)) {
    const search = new URL(safe).hostname === "music.youtube.com" && new URL(safe).pathname === "/search";
    return { href: safe, label: search ? "YouTube Music에서 찾기" : "음악 듣기" };
  }
  return { href: youtubeMusicSearch(track.artist, track.title), label: "YouTube Music에서 찾기" };
}
