import { act, renderHook } from "@testing-library/react";
import { afterEach, beforeEach, expect, it, vi } from "vitest";
import { externalQuery, searchNotice, useCatalogSearch } from "./useCatalogSearch";
import { ApiError } from "../api/types";
const calls=vi.hoisted(()=>({page:vi.fn(),external:vi.fn(),resolve:vi.fn()}));
vi.mock("../api",async()=>({apiMode:"http",ApiError:(await import("../api/types")).ApiError,api:{catalogPage:calls.page,searchExternal:calls.external,resolveCatalog:calls.resolve}}));
const initial=[{id:"saved",name:"기존 아티스트",genre:"",art:"lilac"}];
const page=(id="new")=>({items:[{id,name:id,genre:"",art:"lilac"}],page:0,size:20,totalElements:1});
const response=(status="COMPLETE",externalStatus="OK",retryAfterSeconds:number|null=null)=>({query:"next",kind:"ARTIST",items:[],status,externalStatus,hasMore:false,providerStatuses:[],retryAfterSeconds});
beforeEach(()=>{vi.useFakeTimers();calls.page.mockReset().mockResolvedValue(page());calls.external.mockReset().mockResolvedValue(response());calls.resolve.mockReset();});
afterEach(()=>vi.useRealTimers());
it("debounces DB reads, aborts the previous GET and discards late responses without external calls",async()=>{
 let old!:(v:unknown)=>void;calls.page.mockImplementationOnce(()=>new Promise(resolve=>{old=resolve;})).mockResolvedValue(page("latest"));
 const view=renderHook(({q})=>useCatalogSearch("artists",q,initial),{initialProps:{q:"old"}});
 await act(()=>vi.advanceTimersByTimeAsync(399));expect(calls.page).not.toHaveBeenCalled();
 await act(()=>vi.advanceTimersByTimeAsync(1));const signal=calls.page.mock.calls[0][3];
 view.rerender({q:"next"});expect(signal.aborted).toBe(true);await act(()=>vi.advanceTimersByTimeAsync(400));
 await act(async()=>old(page("obsolete")));
 expect(view.result.current.items[0].id).toBe("latest");expect(view.result.current.error).toBeNull();expect(calls.external).not.toHaveBeenCalled();
});
it("submits external search explicitly and prevents duplicate requests for the same successful query",async()=>{
 const view=renderHook(()=>useCatalogSearch("artists","next",initial));
 await act(()=>vi.advanceTimersByTimeAsync(400));expect(calls.external).not.toHaveBeenCalled();
 await act(async()=>{await view.result.current.requestExternal();await view.result.current.requestExternal();});
 expect(calls.external).toHaveBeenCalledTimes(1);
});
it("keeps local results when HTTP 200 reports an unavailable provider and honors cooldown",async()=>{
 calls.external.mockResolvedValue(response("EXTERNAL_UNAVAILABLE","UNAVAILABLE",2));
 const view=renderHook(()=>useCatalogSearch("artists","next",initial));await act(()=>vi.advanceTimersByTimeAsync(400));
 await act(()=>view.result.current.requestExternal());expect(view.result.current.items).toHaveLength(1);expect(view.result.current.notice).toContain("잠시");expect(view.result.current.canExternal).toBe(false);
 await act(()=>vi.advanceTimersByTimeAsync(2000));expect(view.result.current.cooldown).toBe(0);
});
it("distinguishes healthy local-only and empty external results from HTTP-200 failure statuses",()=>{
 expect(searchNotice(response("LOCAL_ONLY","DISABLED") as never)).not.toContain("잠시");
 expect(searchNotice(response() as never)).toContain("결과가 없어요");
 expect(searchNotice(response("PARTIAL","OK") as never)).toContain("잠시");
 expect(searchNotice(response("RATE_LIMITED","RATE_LIMITED") as never)).toContain("많습니다");
});
it("uses Unicode code points and NFKC without sending overlong, control or one-character external queries",()=>{
 for(const length of [0,1,101,255,256])expect(externalQuery("가".repeat(length))).toBeNull();
 expect(externalQuery("가".repeat(2))).not.toBeNull();expect(externalQuery("🎵".repeat(100))).not.toBeNull();
 expect(externalQuery(" ＡＢ　ＣＤ ")).toBe("ab cd");expect(externalQuery("ab\u200b")).toBeNull();
});
it("never renders old artist DTOs as tracks when the route changes before the track GET completes",async()=>{
 const tracks=[{id:"track",title:"새 곡",artist:"아티스트",art:"lilac",length:"—"}];
 const view=renderHook(({kind}:{kind:"artists"|"tracks"})=>useCatalogSearch(kind,"",kind==="artists"?initial:tracks),{initialProps:{kind:"artists" as "artists"|"tracks"}});
 await act(()=>vi.advanceTimersByTimeAsync(400));expect(view.result.current.items[0]).toHaveProperty("name");
 calls.page.mockResolvedValue({items:tracks,page:0,size:20,totalElements:1});view.rerender({kind:"tracks"});
 expect(view.result.current.items.every(item=>"title" in item)).toBe(true);
 await act(()=>vi.advanceTimersByTimeAsync(400));expect(view.result.current.items[0]).toHaveProperty("title","새 곡");
});
it("allows a manual retry when provider status reports a failure inside HTTP 200",async()=>{
 calls.external.mockResolvedValue({...response(),providerStatuses:[{provider:"MUSICBRAINZ",status:"UNAVAILABLE"}]});
 const view=renderHook(()=>useCatalogSearch("artists","next",initial));await act(()=>vi.advanceTimersByTimeAsync(400));
 await act(()=>view.result.current.requestExternal());expect(view.result.current.canExternal).toBe(true);
 await act(()=>view.result.current.requestExternal());expect(calls.external).toHaveBeenCalledTimes(2);
});
it("keeps a failed candidate for manual retry and clears expired tokens without replaying POST",async()=>{
 const candidate={origin:"EXTERNAL",selectable:true,candidateToken:"opaque-token"} as never;
 calls.resolve.mockRejectedValueOnce(new ApiError(503,"잠시 후 다시 선택해 주세요.","UPSTREAM_UNAVAILABLE",[],undefined,2))
  .mockRejectedValueOnce(new ApiError(409,"다시 검색해 주세요.","CANDIDATE_EXPIRED"));
 const view=renderHook(()=>useCatalogSearch("artists","next",initial));await act(()=>vi.advanceTimersByTimeAsync(400));
 await act(()=>view.result.current.resolve(candidate));expect(view.result.current.failedCandidate).toBe(candidate);expect(calls.resolve).toHaveBeenCalledTimes(1);
 await act(()=>vi.advanceTimersByTimeAsync(2000));expect(calls.resolve).toHaveBeenCalledTimes(1);expect(view.result.current.items).toHaveLength(1);
 await act(()=>view.result.current.resolve(candidate));expect(view.result.current.failedCandidate).toBeNull();expect(calls.resolve).toHaveBeenCalledTimes(2);
});
