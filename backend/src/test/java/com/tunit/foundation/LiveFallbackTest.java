package com.tunit.foundation;

import com.tunit.music.*;
import com.tunit.music.live.*;
import com.tunit.music.importing.*;
import java.io.*;
import java.net.*;
import java.nio.file.*;
import java.time.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static com.tunit.music.live.LiveCatalogTypes.*;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class LiveFallbackTest extends LiveSearchFixture {
    @TempDir Path temp;
    @Test void FALL01LocalEnoughSkipsBothProviders() throws Exception {artists.saveAndFlush(new Artist(UUID.randomUUID(),term,"MANUAL_REVIEWED",UUID.randomUUID().toString()));assertThat(getSearch(Kind.ARTIST,term,1,null).path("externalStatus").asText()).isEqualTo("NOT_QUERIED");verifyNoInteractions(transport);}
    @Test void FALL02MusicBrainzPreservesKoreanCreditsAndVersions() throws Exception {
        var other=Map.of("id",UUID.randomUUID().toString(),"name","피처링 가수");var row=new LinkedHashMap<String,Object>(track());row.put("title","한글 & Song?");row.put("artist-credit",List.of(Map.of("artist",artist(),"joinphrase"," feat. "),Map.of("artist",other,"joinphrase","")));replies=u->u.getPath().endsWith("/recording/")?response(Map.of("recordings",List.of(row),"count",1)):response(row);
        String token=getSearch(Kind.TRACK,term,20,null).path("items").get(0).path("candidateToken").asText();resolve(Kind.TRACK,token).andExpect(status().isOk());var saved=tracks.findBySourceAndExternalId("MUSICBRAINZ",tid).orElseThrow();assertThat(jdbc.queryForList("select artist_role from track_artists where track_id=? order by artist_role",String.class,saved.getId())).containsExactly("FEATURED","PRIMARY");
    }
    @Test void FALL03Search503IsSeparateFromSuccessfulIdLookup() throws Exception {
        config.setTheaudiodbEnabled(false);replies=u->u.getPath().endsWith("/artist/")?new ProviderHttp.Response(503,Map.of(),""):normal(u);
        var r=getSearch(Kind.ARTIST,term,20,null);assertThat(r.path("status").asText()).isEqualTo("EXTERNAL_UNAVAILABLE");
        var candidate=new Candidate(Provider.MUSICBRAINZ,Kind.ARTIST,aid,"Live Artist",null,List.of(),null,null,null,true,null,false);assertThat(adapter.lookup(candidate,System.nanoTime()+6_000_000_000L).status()).isEqualTo(ProviderStatus.OK);
    }
    @Test void FALL04MusicBrainz503UsesAudioDbArtistWithPartialStatus() throws Exception {
        replies=u->u.getHost().equals("musicbrainz.org")?new ProviderHttp.Response(503,Map.of(),""):normal(u);var r=getSearch(Kind.ARTIST,term,20,null);assertThat(r.path("status").asText()).isEqualTo("PARTIAL");assertThat(r.path("externalStatus").asText()).isEqualTo("OK");assertThat(r.path("items").get(0).path("provider").asText()).isEqualTo("THEAUDIODB");assertThat(r.path("providerStatuses").get(0).path("status").asText()).isEqualTo("UNAVAILABLE");
    }
    @Test void FALL05AudioDbTrackUsesOnlySuppliedArtistAndTitle() throws Exception {
        replies=u->u.getHost().equals("musicbrainz.org")?new ProviderHttp.Response(503,Map.of(),""):normal(u);var r=getSearch(Kind.TRACK,term,20,"가수 & Name");assertThat(r.path("status").asText()).isEqualTo("PARTIAL");assertThat(r.path("items").get(0).path("providerId").asText()).isEqualTo("234567");verify(transport).get(argThat(u->u.getPath().endsWith("searchtrack.php")&&u.getRawQuery().contains("s=")&&u.getRawQuery().contains("&t=")),anyString(),anyInt());
    }
    @Test void FALL06TitleOnlyNeverInventsAudioDbArtist() throws Exception {
        replies=u->new ProviderHttp.Response(503,Map.of(),"");var r=getSearch(Kind.TRACK,term,20,null);assertThat(r.path("providerStatuses").get(1).path("status").asText()).isEqualTo("UNSUPPORTED_QUERY");verify(transport,never()).get(argThat(u->u.getHost().equals("www.theaudiodb.com")),anyString(),anyInt());
    }
    @Test void FALL07BothProvidersFailAndLocalDataSurvives() throws Exception {
        artists.saveAndFlush(new Artist(UUID.randomUUID(),term,"MANUAL_REVIEWED",UUID.randomUUID().toString()));replies=u->new ProviderHttp.Response(u.getHost().equals("musicbrainz.org")?503:429,Map.of("Retry-After",List.of("120")),"");var r=getSearch(Kind.ARTIST,term,20,null);assertThat(r.path("items").size()).isEqualTo(1);assertThat(r.path("externalStatus").asText()).isEqualTo("RATE_LIMITED");
    }
    @Test void FALL08SuccessfulEmptyResponsesAreNotAnOutage() throws Exception {replies=u->u.getHost().equals("musicbrainz.org")?emptyMb():response(Map.of("artists",List.of()));var r=getSearch(Kind.ARTIST,term,20,null);assertThat(r.path("status").asText()).isEqualTo("COMPLETE");assertThat(r.path("items").isEmpty()).isTrue();assertThat(r.path("externalStatus").asText()).isEqualTo("OK");}
    @Test void FALL09SharedFileBudgetCoordinatesInstancesAndRejectsUnsafeHosts() throws Exception {
        var a=new SharedProviderBudget(temp.resolve("shared"),clock);var b=new SharedProviderBudget(temp.resolve("shared"),clock);assertThat(a.take("musicbrainz.org")).isTrue();assertThat(b.take("musicbrainz.org")).isFalse();clock.advanceMillis(1099);assertThat(b.take("musicbrainz.org")).isFalse();clock.advanceMillis(1);assertThat(b.take("musicbrainz.org")).isTrue();assertThat(a.take("www.theaudiodb.com")).isTrue();clock.advanceMillis(2099);assertThat(b.take("www.theaudiodb.com")).isFalse();clock.advanceMillis(1);assertThat(b.take("www.theaudiodb.com")).isTrue();assertThat(a.take("localhost")).isFalse();
        clock.advance(5);var http=new ProviderHttp((uri,agent)->new ProviderHttp.Response(429,Map.of("Retry-After",List.of("120")),""),ms->{},()->0L,a);http.inspect("lookup",URI.create("https://musicbrainz.org/ws/2/artist/x"),"fixture");assertThat(b.take("musicbrainz.org")).isFalse();clock.advance(119);assertThat(b.take("musicbrainz.org")).isFalse();clock.advance(1);assertThat(b.take("musicbrainz.org")).isTrue();
    }
    @Test void FALL10ConcurrentIdenticalQueriesCoalesceAndRapidDistinctQueriesAreLimited() throws Exception {
        CountDownLatch entered=new CountDownLatch(1),release=new CountDownLatch(1);AtomicInteger calls=new AtomicInteger();replies=u->{calls.incrementAndGet();entered.countDown();try{release.await(2,TimeUnit.SECONDS);}catch(InterruptedException e){Thread.currentThread().interrupt();}return normal(u);};
        var pool=Executors.newFixedThreadPool(10);
        try{List<Future<?>> futures=new ArrayList<>();for(int i=0;i<10;i++)futures.add(pool.submit(()->search.search(principal(),Kind.ARTIST,term,20,null)));assertThat(entered.await(2,TimeUnit.SECONDS)).isTrue();release.countDown();for(var f:futures)f.get(5,TimeUnit.SECONDS);}finally{pool.shutdownNow();}
        assertThat(calls.get()).isEqualTo(1);for(int i=0;i<10;i++)getSearch(Kind.ARTIST,term,20,null);assertThat(calls.get()).isEqualTo(1);
        var r=getSearch(Kind.ARTIST,term+" fresh",20,null);var r2=getSearch(Kind.ARTIST,term+" third",20,null);assertThat(List.of(r.path("status").asText(),r2.path("status").asText())).contains("RATE_LIMITED");
    }
    @Test void FALL11PositiveAndNegativeTtlsExpireAndMemoryIsBounded() throws Exception {
        getSearch(Kind.ARTIST,term,20,null);getSearch(Kind.ARTIST,term,20,null);verify(transport,times(1)).get(any(),anyString(),anyInt());clock.advance(301);getSearch(Kind.ARTIST,term,20,null);verify(transport,times(2)).get(any(),anyString(),anyInt());
        config.setTheaudiodbEnabled(false);clock.advance(20);String q=term+" error";replies=u->new ProviderHttp.Response(503,Map.of(),"");getSearch(Kind.ARTIST,q,20,null);getSearch(Kind.ARTIST,q,20,null);verify(transport,times(3)).get(any(),anyString(),anyInt());clock.advance(31);getSearch(Kind.ARTIST,q,20,null);verify(transport,times(4)).get(any(),anyString(),anyInt());
        var cache=new BoundedExpiryCache<String,Integer>(clock,2);cache.put("one",1,1000);cache.put("two",2,1000);cache.put("three",3,1000);assertThat(cache.size()).isEqualTo(2);assertThat(cache.get("one")).isNull();clock.advance(2);assertThat(cache.size()).isZero();
    }
    @Test void FALL12RetryAfter120OpensCircuitWithoutWaitingOnWebThread() throws Exception {
        config.setTheaudiodbEnabled(false);replies=u->new ProviderHttp.Response(429,Map.of("Retry-After",List.of("120")),"");long start=System.nanoTime();getSearch(Kind.ARTIST,term,20,null);assertThat((System.nanoTime()-start)/1_000_000).isLessThan(1500);clock.advance(31);getSearch(Kind.ARTIST,term+" next",20,null);verify(transport,times(1)).get(any(),anyString(),anyInt());verify(budget).defer(eq("musicbrainz.org"),anyLong());clock.advance(90);getSearch(Kind.ARTIST,term+" after",20,null);verify(transport,times(2)).get(any(),anyString(),anyInt());
    }
    @Test void FALL13TransportFaultsAndHttpErrorsReturnSafeLocalFallback() throws Exception {
        config.setTheaudiodbEnabled(false);for(Exception fault:List.of(new java.net.SocketTimeoutException("secret body"),new UnknownHostException("private query"),new javax.net.ssl.SSLException("private key"))){clock.advance(60);reset(transport);when(transport.get(any(),anyString(),anyInt())).thenThrow(fault);var r=getSearch(Kind.ARTIST,term+UUID.randomUUID(),20,null);assertThat(r.path("status").asText()).isEqualTo("EXTERNAL_UNAVAILABLE");assertThat(r.toString()).doesNotContain("secret body","private query","private key");}
        for(int code:List.of(502,503,504)){clock.advance(60);reset(transport);when(transport.get(any(),anyString(),anyInt())).thenReturn(new ProviderHttp.Response(code,Map.of(),"secret body"));assertThat(getSearch(Kind.ARTIST,term+code,20,null).path("externalStatus").asText()).isEqualTo("UNAVAILABLE");}
    }
    @Test void FALL14CacheLossExpiryOrLookupOutageCannotWrite() throws Exception {String token=artistToken();var before=counts();tokens.clear();resolve(Kind.ARTIST,token).andExpect(status().isConflict());assertThat(counts()).containsExactly(before);token=artistToken();replies=u->new ProviderHttp.Response(503,Map.of(),"");resolve(Kind.ARTIST,token).andExpect(status().isServiceUnavailable());assertThat(counts()).containsExactly(before);}
    @Test void FALL15AudioDbSingleArtistDoesNotProveCompleteCredits() throws Exception {config.setMusicbrainzEnabled(false);var r=getSearch(Kind.TRACK,term,20,"Audio Artist");var item=r.path("items").get(0);assertThat(item.path("selectable").asBoolean()).isFalse();assertThat(item.path("reason").asText()).isEqualTo("CREDITS_REVIEW_REQUIRED");assertThat(item.path("candidateToken").isNull()).isTrue();assertThat(item.path("artists").size()).isEqualTo(1);}
    @Test void FALL16UnapprovedMediaIsNullAndSsrfRedirectsNeverFollowed() throws Exception {
        config.setMusicbrainzEnabled(false);var r=getSearch(Kind.ARTIST,term,20,null);assertThat(r.path("items").get(0).path("imageUrl").isNull()).isTrue();assertThat(r.toString()).doesNotContain("unreviewed.example.test");
        for(String uri:List.of("http://musicbrainz.org/x","https://user@musicbrainz.org/x","https://musicbrainz.org:444/x","https://localhost/x","https://musicbrainz.org.evil/x"))assertThatThrownBy(()->ProviderHttp.validateEndpoint(URI.create(uri))).isInstanceOf(ProviderHttp.Failure.class);
        config.setMusicbrainzEnabled(true);config.setTheaudiodbEnabled(false);clock.advance(20);replies=u->new ProviderHttp.Response(302,Map.of("Location",List.of("https://localhost/secret")),"");assertThat(getSearch(Kind.ARTIST,term+" redirected",20,null).path("status").asText()).isEqualTo("EXTERNAL_UNAVAILABLE");verify(transport,never()).get(argThat(u->u.getHost().equals("localhost")),anyString(),anyInt());
    }
}
