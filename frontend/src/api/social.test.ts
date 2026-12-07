import { describe,it,expect,vi } from "vitest";
import { createSocialApi,unavailableSocial } from "./social";
describe("session-backed social contract",()=>{
 it("maps collaboration retry keys and idempotent mutations without inventing authors",async()=>{
  const request=vi.fn().mockResolvedValue({}),api=createSocialApi(request);
  await api.send("c",{clientMessageId:"key",body:"message"});
  expect(request).toHaveBeenLastCalledWith("/connections/c/messages",{method:"POST",body:JSON.stringify({clientMessageId:"key",body:"message"})});
  await api.playlistTrack("c","t",true);expect(request).toHaveBeenLastCalledWith("/connections/c/playlist/tracks/t",{method:"PUT"});
  await api.like("p",false);expect(request).toHaveBeenLastCalledWith("/posts/p/likes",{method:"DELETE"});
  await api.createPost({body:"hello",trackId:null});expect(request).toHaveBeenLastCalledWith("/posts",{method:"POST",body:'{"body":"hello","trackId":null}'});
 });
 it("bounds each page and escapes resource IDs",async()=>{
  const request=vi.fn().mockResolvedValue({}),api=createSocialApi(request);
  await api.feed(true,2);expect(request).toHaveBeenLastCalledWith("/posts?following=true&page=2&size=20");
  await api.comments("p?bad",1);expect(request).toHaveBeenLastCalledWith("/posts/p%3Fbad/comments?page=1&size=20");
  await api.follow("u/1",true);expect(request).toHaveBeenLastCalledWith("/follows/u%2F1",{method:"PUT"});
 });
 it("does not report browser-only social mock calls as server persistence",async()=>{await expect(unavailableSocial.feed()).rejects.toMatchObject({code:"HTTP_MODE_REQUIRED"});});
});
