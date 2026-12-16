import { render, screen, waitFor, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { describe, expect, it } from "vitest";
import App from "../app/App";
import { api } from "../api";
import { actor, validTaste } from "../test/helpers";

async function signIn(isPublic = true) {
  const user = await api.signup({ email: "listener@example.test", nickname: "리스너", password: "test-password-123" });
  await api.saveTaste(validTaste(isPublic));
  return user;
}
function open(path: string) {
  window.history.replaceState(null, "", `/#${path}`);
  return render(<App />);
}

describe("product navigation and next-action UX", () => {
  it("offers a working music path without inventing matches or changing a private profile", async () => {
    await signIn(false);
    const user = userEvent.setup();
    open("/home");
    const spotlight = await screen.findByRole("region", { name: /먼저, 나를 위한/ });
    await user.click(within(spotlight).getByRole("link", { name: /새로운 음악 둘러보기/ }));
    expect(await screen.findByRole("heading", { name: /나의 다음 곡으로/ })).toBeVisible();
    expect(window.location.hash).toBe("#/music");
    expect((await api.profile()).taste.public).toBe(false);
  });

  it("surfaces real incoming requests on home and opens the actionable inbox", async () => {
    const me = await signIn();
    const peer = await actor("friend@example.test", localStorage);
    await peer.api.sendInterest(me.id, "같은 노래를 좋아해요.");
    const user = userEvent.setup();
    open("/home");
    const spotlight = await screen.findByRole("region", { name: /같은 노래를 좋아하는/ });
    expect(within(spotlight).getByRole("link", { name: /취향이 맞는 사람 찾기/ })).toHaveAttribute("href", "#/discover");
    await user.click(screen.getByRole("link", { name: /새로운 관심 요청 1개/ }));
    expect(await screen.findByRole("button", { name: /수락/ })).toBeEnabled();
    expect(window.location.hash).toBe("#/interests/inbox");
  });

  it("combines genre and text filters, resets empty results, and keeps the parent destination active", async () => {
    await signIn();
    await actor("indie@example.test", localStorage);
    const jazz = await actor("jazz@example.test", localStorage);
    await jazz.api.saveTaste({ ...validTaste(), genres: ["Jazz"] });
    const user = userEvent.setup();
    open("/discover");
    await user.click(await screen.findByRole("button", { name: "Jazz" }));
    expect(screen.getByRole("status")).toHaveTextContent("공개 취향 1명");
    await user.type(screen.getByLabelText("공개 프로필 검색"), "no-result");
    expect(screen.getByRole("status")).toHaveTextContent("공개 취향 0명");
    await user.click(screen.getByRole("button", { name: "전체 후보 보기" }));
    expect(screen.getByRole("button", { name: "전체 취향" })).toHaveAttribute("aria-pressed", "true");
    expect(screen.getByLabelText("공개 프로필 검색")).toHaveValue("");
    expect(screen.getByRole("status")).toHaveTextContent("공개 취향 2명");
    await user.click(screen.getByRole("link", { name: /jazz.*취향 프로필 보기/ }));
    await waitFor(() => expect(window.location.hash).toBe(`#/people/${jazz.user.id}`));
    expect(within(screen.getByRole("navigation", { name: "주요 메뉴" })).getByRole("link", { name: "사람 찾기" })).toHaveAttribute("aria-current", "page");
  });

  it("returns a signed-out visitor to the feature they chose after login", async () => {
    await signIn();
    await api.logout();
    const user = userEvent.setup();
    open("/landing");
    await user.click(screen.getByRole("link", { name: "새로운 음악 둘러보기" }));
    expect(await screen.findByLabelText("이메일")).toBeVisible();
    expect(window.location.hash).toBe("#/login?next=%2Fmusic");
    expect(screen.queryByText("친구가 보낸 초대.")).not.toBeInTheDocument();
    await user.type(screen.getByLabelText("이메일"), "listener@example.test");
    await user.type(screen.getByLabelText("비밀번호"), "test-password-123");
    await user.click(screen.getByRole("button", { name: /로그인하기/ }));
    expect(await screen.findByRole("heading", { name: /나의 다음 곡으로/ })).toBeVisible();
    expect(window.location.hash).toBe("#/music");
  });

  it("names the chosen destination correctly after completing taste setup", async () => {
    await signIn();
    const user = userEvent.setup();
    open("/taste?next=%2Fmusic");
    await user.click(await screen.findByRole("link", { name: "음악 발견하러 가기" }));
    expect(await screen.findByRole("heading", { name: /나의 다음 곡으로/ })).toBeVisible();
    expect(window.location.hash).toBe("#/music");
  });

  it("shows the current listener's saved tracks on the new record shelf", async () => {
    await signIn(false);
    const catalog = await api.catalog();
    const selected = catalog.tracks.slice(-10).map(track => track.id).reverse();
    await api.saveTaste({ ...validTaste(false), tracks: selected });
    open("/home");
    const shelf = await screen.findByRole("region", { name: "지금, 당신의 플레이리스트." });
    await waitFor(() => expect(within(shelf).getAllByRole("link")).toHaveLength(4));
    const cards = shelf.querySelectorAll(".rd-record-card");
    expect([...cards].map(card => card.querySelector("strong")?.textContent)).toEqual(
      selected.slice(0, 3).map(id => catalog.tracks.find(track => track.id === id)!.title),
    );
    expect(cards[0]).toHaveAttribute("href", "#/my");
    expect((await api.profile()).taste.public).toBe(false);
  });
});
