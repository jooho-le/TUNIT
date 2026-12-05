import { afterEach, expect, it, vi } from "vitest";
import { createHttpClient } from "./client";
afterEach(()=>vi.unstubAllGlobals());
it("preserves user aborts instead of converting them into network alerts",async()=>{
 const error=new DOMException("cancelled","AbortError");vi.stubGlobal("fetch",vi.fn().mockRejectedValue(error));
 await expect(createHttpClient().request("/catalog/artists",{signal:new AbortController().signal})).rejects.toBe(error);
});
it("never exposes unknown error messages or server stacks even in JSON",async()=>{
 for(const status of [400,500,503]){
  vi.stubGlobal("fetch",vi.fn().mockResolvedValue(new Response(JSON.stringify({code:"UNKNOWN_ERROR",message:"PRIVATE_SQL_PASSWORD_STACK",fieldErrors:[{field:"email",message:"PRIVATE_SQL_PASSWORD_STACK"}]}),{status})));
  await expect(createHttpClient().request("/me/taste")).rejects.toMatchObject({status,fieldErrors:[]});
  try{await createHttpClient().request("/me/taste");}catch(e){expect((e as Error).message).not.toContain("PRIVATE");}
 }
});
it("reads server Retry-After without retrying the request automatically",async()=>{
 const fetcher=vi.fn().mockResolvedValue(new Response("{}",{status:429,headers:{"Retry-After":"42"}}));vi.stubGlobal("fetch",fetcher);
 await expect(createHttpClient().request("/catalog/search/artists?q=test")).rejects.toMatchObject({retryAfterSeconds:42});expect(fetcher).toHaveBeenCalledTimes(1);
});
it("rejects same-origin-looking bases containing path escapes or query fragments",()=>{
 for(const base of ["/api/../private","/api/v1?secret=test","/api/v1#x","/api//other","//api/v1"])
  expect(()=>createHttpClient(base)).toThrow();
});
