import { afterEach, expect, it, vi } from "vitest";
import { allowsApiTransport, createHttpClient } from "./client";
afterEach(()=>{vi.unstubAllGlobals();vi.unstubAllEnvs();vi.useRealTimers();});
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

it("allows private loopback or HTTPS API transport and blocks public plaintext HTTP",()=>{
 for(const origin of ["http://s.jedutools.io:23107","http://example.test"])expect(allowsApiTransport(origin)).toBe(false);
 for(const origin of ["https://localhost:18443","https://example.test","http://localhost:5173","http://127.0.0.1:5173","http://[::1]:5173"])expect(allowsApiTransport(origin)).toBe(true);
});

it("permits assessment HTTP only for the exact origin and an unexpired explicit build",()=>{
 vi.useFakeTimers();vi.setSystemTime(new Date("2026-12-07T00:00:00Z"));
 vi.stubEnv("VITE_ASSESSMENT_HTTP_ENABLED","true");vi.stubEnv("VITE_ASSESSMENT_HTTP_EXPIRES_AT","2026-12-08T00:00:00Z");
 expect(allowsApiTransport("http://s.jedutools.io:23107")).toBe(true);
 for(const origin of ["http://s.jedutools.io:23108","http://113.198.66.75:23107","http://example.test"])
  expect(allowsApiTransport(origin)).toBe(false);
 vi.setSystemTime(new Date("2026-12-08T00:00:00Z"));expect(allowsApiTransport("http://s.jedutools.io:23107")).toBe(false);
});
it("rejects an assessment build with missing or malformed expiry",()=>{
 vi.stubEnv("VITE_ASSESSMENT_HTTP_ENABLED","true");
 for(const value of ["","invalid"]){vi.stubEnv("VITE_ASSESSMENT_HTTP_EXPIRES_AT",value);expect(allowsApiTransport("http://s.jedutools.io:23107")).toBe(false);}
});
