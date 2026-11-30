import { fireEvent, render, screen } from "@testing-library/react";
import { describe, expect, it, vi } from "vitest";
import { Art } from "./ui";
import { SongRow } from "./SongRow";
import { musicLink, youtubeMusicSearch } from "../features/musicLinks";
import type { Track } from "../types";
import { MemoryRouter } from "react-router-dom";
import { Music } from "../features/discovery/Music";
import { api } from "../api";

const track: Track = { id: "fixture", title: "봄 & 여름? 🎵", artist: "가수 A & B", art: "lilac", length: "—" };
describe("EXT-11..15 reviewed cover and music links", () => {
  it("shows a monogram only when the artist photo is absent or fails", () => {
    const fallback=<span className="artist-monogram">B</span>;
    const view=render(<Art art="lilac" label="BTS 아티스트 사진" artworkUrl="https://covers.example.test/bts.jpg" fallback={fallback} />);
    expect(view.container.querySelector(".artist-monogram")).toBeNull();
    fireEvent.error(screen.getByAltText("BTS 아티스트 사진"));
    expect(view.container.querySelector("img")).toBeNull();
    expect(view.container.querySelector(".artist-monogram")).toHaveTextContent("B");
  });
  it("renders an HTTPS cover, falls back on error, and retries only a new URL", () => {
    const view = render(<Art art="lilac" label="검수한 표지" artworkUrl="https://covers.example.test/one.jpg" />);
    const image = screen.getByRole("img", { name: "검수한 표지" });
    expect(image).toHaveAttribute("loading", "lazy");
    expect(image).toHaveAttribute("referrerpolicy", "no-referrer");
    fireEvent.error(image);
    expect(view.container.querySelector("img")).toBeNull();
    expect(view.container.querySelector(".art-grain")).not.toBeNull();
    view.rerender(<Art art="lilac" label="검수한 표지" artworkUrl="https://covers.example.test/two.jpg" />);
    expect(screen.getByRole("img", { name: "검수한 표지" })).toHaveAttribute("src", "https://covers.example.test/two.jpg");
  });
  it.each([null, undefined, "", "http://covers.example.test/a.jpg", "javascript:alert(1)", "https://user:pass@covers.example.test/a"])("uses original art for %s", value => {
    const view = render(<Art art="lilac" artworkUrl={value} />);
    expect(view.container.querySelector("img")).toBeNull();
    expect(view.container.querySelector(".art-grain")).not.toBeNull();
  });
  it.each([null, undefined, "", "javascript:alert(1)", "http://open.spotify.com/track/1", "https://music.youtube.com.evil.test/watch?v=1", "https://user@music.youtube.com/watch?v=1", "https://music.youtube.com:8443/watch?v=1"])("falls back safely for %s", value => {
    const link = musicLink({ ...track, externalUrl: value });
    expect(link.label).toBe("YouTube Music에서 찾기");
    const url = new URL(link.href);
    expect(url.origin).toBe("https://music.youtube.com");
    expect(url.pathname).toBe("/search");
    expect(url.searchParams.get("q")).toBe(`${track.artist} ${track.title}`);
    expect([...url.searchParams.keys()]).toEqual(["q"]);
  });
  it.each(["https://open.spotify.com/track/reviewed", "https://music.apple.com/kr/album/reviewed", "https://music.youtube.com/watch?v=verified-id"])("keeps approved direct URL %s", url => {
    expect(musicLink({ ...track, externalUrl: url })).toEqual({ href: url, label: "음악 듣기" });
  });
  it("keeps track selection separate from the external action", () => {
    const select = vi.fn();
    const view = render(<SongRow track={track} onSelect={select} />);
    fireEvent.click(screen.getByRole("button"));
    expect(select).toHaveBeenCalledTimes(1);
    const link = screen.getByRole("link", { name: `${track.title} YouTube Music에서 찾기` });
    expect(link).toHaveAttribute("target", "_blank");
    expect(link).toHaveAttribute("rel", "noopener noreferrer");
    expect(link.closest("button")).toBeNull();
    fireEvent.click(link);
    expect(select).toHaveBeenCalledTimes(1);
    expect(view.container.querySelector("button button,button a")).toBeNull();
  });
  it("encodes a missing-track query without creating a catalog item", () => {
    const url = new URL(youtubeMusicSearch("", "한글 ? & 🎶"));
    expect(url.searchParams.get("q")).toBe("한글 ? & 🎶");
    expect(url.pathname).toBe("/search");
  });
  it("offers only an external search when the catalog has no result", async () => {
    vi.spyOn(api, "discovery").mockResolvedValue([]);
    const add = vi.spyOn(api, "addTrack");
    const save = vi.spyOn(api, "saveTaste");
    render(<MemoryRouter><Music /></MemoryRouter>);
    const search = await screen.findByLabelText("곡 검색");
    fireEvent.change(search, { target: { value: "미등록 & 곡 🎵" } });
    expect(screen.getByText("TUNIT에 아직 없는 곡이에요.")).toBeVisible();
    const link = screen.getByRole("link", { name: /YouTube Music에서 검색/ });
    expect(new URL(link.getAttribute("href")!).searchParams.get("q")).toBe("미등록 & 곡 🎵");
    fireEvent.click(link);
    expect(add).not.toHaveBeenCalled();
    expect(save).not.toHaveBeenCalled();
  });
});
