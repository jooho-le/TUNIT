package com.tunit.foundation;

import com.tunit.auth.*;
import com.tunit.music.*;
import com.tunit.music.live.*;
import com.tunit.music.importing.*;
import com.tunit.user.TunitUser;
import java.net.URI;
import java.time.*;
import java.util.*;
import java.util.function.Function;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.*;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import tools.jackson.databind.JsonNode;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static com.tunit.music.live.LiveCatalogTypes.*;

@TestPropertySource(properties={"app.catalog.live.enabled=true","app.catalog.live.musicbrainz-enabled=true","app.catalog.live.theaudiodb-enabled=true","app.musicbrainz.user-agent=TUNIT/0.1 (https://github.com/jooho-le/TUNIT)","app.theaudiodb.user-agent=TUNIT/0.1 (https://github.com/jooho-le/TUNIT)","app.catalog.artwork-hosts=reviewed.example.test"})
@Import(LiveSearchFixture.Time.class)
abstract class LiveSearchFixture extends FoundationIntegrationTest {
    static final class MutableClock extends Clock {
        private Instant now=Instant.parse("2026-12-01T00:00:00Z");
        public synchronized void advance(long seconds){now=now.plusSeconds(seconds);}
        public synchronized void advanceMillis(long ms){now=now.plusMillis(ms);}
        public java.time.ZoneId getZone(){return ZoneOffset.UTC;}public Clock withZone(ZoneId zone){return this;}public synchronized Instant instant(){return now;}
    }
    @TestConfiguration(proxyBeanMethods=false) static class Time {@Bean @Primary MutableClock liveFixtureClock(){return new MutableClock();}}
    @Autowired MutableClock clock;
    @Autowired ArtistRepository artists;@Autowired TrackRepository tracks;@Autowired CandidateTokenStore tokens;
    @Autowired CatalogRegistration registration;@Autowired CatalogResolveService resolver;@Autowired UnifiedCatalogSearchService search;
    @Autowired LiveCatalogProperties config;@Autowired MusicProviderSearchAdapter adapter;@Autowired LiveProviderGateway gateway;
    @MockitoBean LiveProviderTransport transport;@MockitoBean SharedProviderBudget budget;
    TunitUser account;String aid,tid,rid,term;Function<URI,ProviderHttp.Response> replies;
    @BeforeEach void fixture() throws Exception {
        clock.advance(86400);config.setEnabled(true);config.setMusicbrainzEnabled(true);config.setTheaudiodbEnabled(true);config.setPerUserRpm(6);
        reset(transport,budget);when(budget.take(anyString())).thenReturn(true);
        aid=UUID.randomUUID().toString();tid=UUID.randomUUID().toString();rid=UUID.randomUUID().toString();term="query-"+UUID.randomUUID();account=user("fixture-only-password");
        replies=this::normal;
        when(transport.get(any(),anyString(),anyInt())).thenAnswer(invocation->replies.apply(invocation.getArgument(0)));
    }
    ProviderHttp.Response response(Object body){return new ProviderHttp.Response(200,Map.of(),mapper.writeValueAsString(body));}
    ProviderHttp.Response emptyMb(){return response(Map.of("artists",List.of(),"recordings",List.of(),"count",0));}
    Map<String,Object> artist(){return Map.of("id",aid,"name","Live Artist");}
    Map<String,Object> track(){return Map.of("id",tid,"title","Live Song","disambiguation","original studio", "artist-credit",List.of(Map.of("artist",artist(),"joinphrase","")),"releases",List.of(Map.of("id",rid,"title","Live Album")));}
    ProviderHttp.Response normal(URI uri){
        String p=uri.getPath();if(uri.getHost().equals("www.theaudiodb.com"))return response(Map.of("artists",List.of(Map.of("idArtist","123456","strArtist","Audio Artist","strArtistThumb","https://unreviewed.example.test/private.jpg")),"track",List.of(Map.of("idTrack","234567","idArtist","123456","strArtist","Audio Artist","strTrack","Audio Song","idAlbum","345678","strAlbum","Audio Album"))));
        if(p.endsWith("/artist/"))return response(Map.of("artists",List.of(artist()),"count",1));
        if(p.endsWith("/recording/"))return response(Map.of("recordings",List.of(track()),"count",1));
        return response(p.contains("/artist/")?artist():track());
    }
    RequestPostProcessor authenticated(){return authenticated(account);}
    RequestPostProcessor authenticated(TunitUser u){return authentication(UsernamePasswordAuthenticationToken.authenticated(new TunitPrincipal(u),null,List.of()));}
    TunitPrincipal principal(){return new TunitPrincipal(account);}
    JsonNode getSearch(Kind kind,String q,int limit,String artist) throws Exception {
        var request=get("/api/v1/catalog/search/"+(kind==Kind.ARTIST?"artists":"tracks")).param("q",q).param("limit",Integer.toString(limit)).with(authenticated());if(artist!=null)request.param("artist",artist);
        var result=mvc.perform(request).andReturn();org.assertj.core.api.Assertions.assertThat(result.getResponse().getStatus()).isEqualTo(200);return mapper.readTree(result.getResponse().getContentAsString());
    }
    String artistToken() throws Exception{return getSearch(Kind.ARTIST,term,20,null).path("items").get(0).path("candidateToken").asText();}
    String trackToken() throws Exception{return getSearch(Kind.TRACK,term,20,null).path("items").get(0).path("candidateToken").asText();}
    org.springframework.test.web.servlet.ResultActions resolve(Kind kind,String token) throws Exception{return mvc.perform(post("/api/v1/catalog/resolve/"+(kind==Kind.ARTIST?"artists":"tracks")).with(authenticated()).with(csrf()).contentType("application/json").content(mapper.writeValueAsString(Map.of("candidateToken",token))));}
    long[] counts(){return java.util.stream.Stream.of("artists","tracks","track_artists","user_artists","user_tracks","user_taste_tags").mapToLong(t->jdbc.queryForObject("select count(*) from "+t,Long.class)).toArray();}
}
