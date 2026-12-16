package com.tunit.verification;

import com.tunit.TunitApplication;
import com.tunit.music.live.*;
import com.tunit.music.importing.ProviderHttp;
import java.net.*;
import java.nio.file.*;
import java.util.*;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.*;
import tools.jackson.databind.ObjectMapper;

/** Test classpath only, never included in bootJar. Makes zero outbound requests. */
public class VerificationApplication {
    public static void main(String[] args) throws Exception {
        if(!"1".equals(System.getenv("TUNIT_HTTP_VERIFICATION"))) throw new IllegalStateException("Verification is opt-in");
        String pid=System.getenv("TUNIT_VERIFICATION_PID_FILE");
        if(pid!=null)Files.writeString(Path.of(pid),Long.toString(ProcessHandle.current().pid()));
        var app=new SpringApplication(TunitApplication.class,Fixture.class);
        app.addInitializers(context -> com.tunit.config.ProductionEnvironment.validate(context.getEnvironment()));
        app.run(args);
    }
    @TestConfiguration(proxyBeanMethods=false)
    public static class Fixture {
        static final String ARTIST="aaaaaaaa-0000-4000-8000-000000000001", TRACK="bbbbbbbb-0000-4000-8000-000000000001", RELEASE="cccccccc-0000-4000-8000-000000000001";
        @Bean @Primary LiveProviderTransport fixtureTransport(ObjectMapper mapper) {
            var counters=new java.util.concurrent.ConcurrentHashMap<String,java.util.concurrent.atomic.AtomicInteger>();
            Object counterLock=new Object();
            return (uri,agent,timeout) -> {
                String query=URLDecoder.decode(uri.getRawQuery()==null?"":uri.getRawQuery(),java.nio.charset.StandardCharsets.UTF_8);
                String outcome=query.contains("timeout")?"timeout":query.contains("unavailable")||uri.getHost().equals("www.theaudiodb.com")?"unavailable":query.contains("throttled")?"rateLimited":"normal";
                counters.computeIfAbsent(outcome,key->new java.util.concurrent.atomic.AtomicInteger()).incrementAndGet();
                String destination=System.getenv("TUNIT_VERIFICATION_TRANSPORT_STATS");
                if(destination!=null)synchronized(counterLock) {
                    var snapshot=new java.util.TreeMap<String,Integer>();counters.forEach((key,value)->snapshot.put(key,value.get()));
                    try { Files.writeString(Path.of(destination),mapper.writeValueAsString(snapshot)); } catch(java.io.IOException ignored) { throw new IllegalStateException("Fixture counter write failed"); }
                }
                if(uri.getHost().equals("www.theaudiodb.com"))return new ProviderHttp.Response(503,Map.of(),"");
                if(query.contains("unavailable"))return new ProviderHttp.Response(503,Map.of(),"");
                if(query.contains("throttled"))return new ProviderHttp.Response(429,Map.of("Retry-After",List.of("2")),"");
                if(query.contains("timeout")){Thread.sleep(Math.min(timeout,3000));throw new java.net.SocketTimeoutException();}
                boolean browser=query.contains("browser")||uri.getPath().contains("000000000002");
                String artistId=browser?"aaaaaaaa-0000-4000-8000-000000000002":ARTIST;
                String trackId=browser?"bbbbbbbb-0000-4000-8000-000000000002":TRACK;
                var artist=Map.of("id",artistId,"name",browser?"Browser external artist":"Verification external artist");
                var track=Map.of("id",trackId,"title",browser?"Browser external song":"Verification external song","disambiguation","verification fixture", "artist-credit",List.of(Map.of("artist",artist,"joinphrase","")), "releases",List.of(Map.of("id",RELEASE,"title","Verification fixture album")));
                String path=uri.getPath();Object body;
                if(query.contains("empty"))body=Map.of("artists",List.of(),"recordings",List.of(),"count",0);
                else if(path.endsWith("/artist/"))body=Map.of("artists",List.of(artist),"count",1);
                else if(path.endsWith("/recording/"))body=Map.of("recordings",List.of(track),"count",1);
                else body=path.contains("/artist/")?artist:track;
                return new ProviderHttp.Response(200,Map.of(),mapper.writeValueAsString(body));
            };
        }
    }
}
