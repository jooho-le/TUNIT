package com.tunit.foundation;

import com.tunit.music.*;
import com.tunit.music.importing.ProviderHttp;
import java.net.URI;
import java.util.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import static com.tunit.music.live.LiveCatalogTypes.*;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** PostgreSQL + HTTP controllers; provider responses are fixtures, never real network evidence. */
class LiveRecordingReviewTest extends LiveSearchFixture {
    String group=UUID.randomUUID().toString(),featured=UUID.randomUUID().toString();
    @BeforeEach void resetExpiredProviderCircuits(){
        // The shared Spring fixture clock has advanced a day; make independent tests start
        // after a success rather than inheriting another test's consecutive-failure counter.
        for(var p:Provider.values())gateway.request(p,"fixture-reset:"+term,
            URI.create(p==Provider.MUSICBRAINZ?"https://musicbrainz.org/ws/2/artist/":"https://www.theaudiodb.com/api/v1/json/123/search.php"),
            "TUNIT/0.1 (https://github.com/jooho-le/TUNIT)",System.nanoTime()+6_000_000_000L,
            body->new ProviderResult(p,ProviderStatus.OK,List.of(),false,0));
        clearInvocations(transport,budget);
    }
    Map<String,Object> linkedAudio(){return new LinkedHashMap<>(Map.of("idTrack","234567","idArtist","123456","strArtist","Live Artist","strTrack","Live Song","idAlbum","345678","strAlbum","Live Album","strMusicBrainzID",tid,"strMusicBrainzArtistID",aid,"strMusicBrainzAlbumID",group));}
    Map<String,Object> exact(){
        var row=new LinkedHashMap<String,Object>(track());
        row.put("artist-credit",List.of(Map.of("artist",artist(),"joinphrase"," feat. "),Map.of("artist",Map.of("id",featured,"name","Explicit Guest"),"joinphrase","")));
        row.put("releases",List.of(Map.of("id",rid,"title","Live Album","release-group",Map.of("id",group))));return row;
    }
    ProviderHttp.Response linkedReply(URI uri,Map<String,Object> audio,Map<String,Object> recording){
        if(uri.getHost().equals("www.theaudiodb.com"))return response(Map.of("track",List.of(audio)));
        return uri.getPath().endsWith("/recording/")?new ProviderHttp.Response(503,Map.of(),""):response(recording);
    }
    @Test void blockedMusicBrainzResultsStillTriggerFallbackAndVerifiedCandidateComesFirst() throws Exception {
        var incomplete=new LinkedHashMap<String,Object>(track());incomplete.remove("artist-credit");
        replies=u->u.getPath().endsWith("/recording/")?response(Map.of("recordings",List.of(incomplete),"count",1)):linkedReply(u,linkedAudio(),exact());
        var before=counts();var r=getSearch(Kind.TRACK,term,1,"Live Artist");var item=r.path("items").get(0);
        assertThat(item.path("provider").asText()).isEqualTo("MUSICBRAINZ");assertThat(item.path("selectable").asBoolean()).isTrue();assertThat(item.path("artists").size()).isEqualTo(2);assertThat(r.path("hasMore").asBoolean()).isTrue();assertThat(counts()).containsExactly(before);
        String token=item.path("candidateToken").asText();resolve(Kind.TRACK,token).andExpect(status().isOk());
        var saved=tracks.findBySourceAndExternalId("MUSICBRAINZ",tid).orElseThrow();
        assertThat(jdbc.queryForList("select artist_role from track_artists where track_id=? order by artist_role",String.class,saved.getId())).containsExactly("FEATURED","PRIMARY");
        assertThat(artists.findBySourceAndExternalId("THEAUDIODB","123456")).isEmpty();assertThat(tracks.findBySourceAndExternalId("THEAUDIODB","234567")).isEmpty();
        var after=counts();resolve(Kind.TRACK,token).andExpect(status().isOk()).andExpect(jsonPath("$.id").value(saved.getId().toString()));assertThat(counts()).containsExactly(after);
    }
    @Test void selectableShortageTriggersFallbackButEnoughDoesNot() throws Exception {
        var r=getSearch(Kind.ARTIST,term,2,null);assertThat(r.path("items").size()).isEqualTo(2);assertThat(r.path("providerStatuses").size()).isEqualTo(2);
        verify(transport).get(argThat(u->u.getHost().equals("www.theaudiodb.com")),anyString(),anyInt());
        clock.advance(20);reset(transport);when(transport.get(any(),anyString(),anyInt())).thenAnswer(i->normal(i.getArgument(0)));
        r=getSearch(Kind.ARTIST,term+" enough",1,null);assertThat(r.path("providerStatuses").size()).isEqualTo(1);verify(transport,never()).get(argThat(u->u.getHost().equals("www.theaudiodb.com")),anyString(),anyInt());
    }
    @Test void alreadyReturnedLocalCandidateDoesNotFillTheRemainingSlots() throws Exception {
        var existing=artists.saveAndFlush(new Artist(UUID.randomUUID(),term,"MUSICBRAINZ",aid));
        var r=getSearch(Kind.ARTIST,term,2,null);assertThat(r.path("items").size()).isEqualTo(2);assertThat(r.path("items").get(0).path("catalogId").asText()).isEqualTo(existing.getId().toString());
        assertThat(r.path("items").get(1).path("provider").asText()).isEqualTo("THEAUDIODB");
    }
    @Test void verifiedLinksAreCachedWithoutReissuingProviderRequests() throws Exception {
        replies=u->linkedReply(u,linkedAudio(),exact());var first=getSearch(Kind.TRACK,term,2,"Live Artist");
        for(int i=0;i<5;i++){var r=getSearch(Kind.TRACK,term,2,"Live Artist");assertThat(r.path("status").asText()).isEqualTo(first.path("status").asText());assertThat(r.path("items").get(0).path("selectable").asBoolean()).isTrue();}
        verify(transport,times(3)).get(any(),anyString(),anyInt());
    }
    @Test void mismatchedIdsTitleAlbumOrIncompleteCreditsNeverBecomeSelectable() throws Exception {
        for(String bad:List.of("id","title","artist","group","credits","primary")){
            clock.advance(301);var row=exact();row.put("id",bad.equals("id")?UUID.randomUUID().toString():tid);
            if(bad.equals("title"))row.put("title","Different version");
            if(bad.equals("artist"))row.put("artist-credit",List.of(Map.of("artist",Map.of("id",UUID.randomUUID().toString(),"name","Same Name"))));
            if(bad.equals("group"))row.put("releases",List.of(Map.of("id",rid,"title","Live Album","release-group",Map.of("id",UUID.randomUUID().toString()))));
            if(bad.equals("credits"))row.remove("artist-credit");
            if(bad.equals("primary"))row.put("artist-credit",List.of(Map.of("artist",Map.of("id",featured,"name","Explicit Guest"),"joinphrase"," feat. "),Map.of("artist",artist())));
            replies=u->linkedReply(u,linkedAudio(),row);var before=counts();var r=getSearch(Kind.TRACK,term+bad,2,"Live Artist");
            assertThat(r.path("items").size()).isEqualTo(1);var item=r.path("items").get(0);assertThat(item.path("selectable").asBoolean()).isFalse();assertThat(item.path("candidateToken").isNull()).isTrue();assertThat(item.path("reason").asText()).isEqualTo("CREDITS_REVIEW_REQUIRED");assertThat(counts()).containsExactly(before);
        }
    }
    @Test void absentOrMalformedCrossReferencesNeverCauseExtraLookup() throws Exception {
        for(String invalid:List.of("missing","invalid")){
            clock.advance(60);var audio=linkedAudio();audio.put("strMusicBrainzID",invalid.equals("missing")?"":"not-a-uuid");replies=u->linkedReply(u,audio,exact());
            var r=getSearch(Kind.TRACK,term+invalid,2,"Live Artist");assertThat(r.path("items").get(0).path("selectable").asBoolean()).isFalse();
        }
        verify(transport,never()).get(argThat(u->u.getPath().contains("/recording/")&&!u.getPath().endsWith("/recording/")),anyString(),anyInt());
    }
    @Test void lookupOutageOrSharedBudgetCannotApproveCredits() throws Exception {
        for(boolean denied:List.of(false,true)){
            clock.advance(60);when(budget.take("musicbrainz.org")).thenReturn(!denied);replies=u->u.getHost().equals("www.theaudiodb.com")?response(Map.of("track",List.of(linkedAudio()))):new ProviderHttp.Response(503,Map.of(),"");
            var before=counts();var r=getSearch(Kind.TRACK,term+denied,2,"Live Artist");assertThat(r.path("items").get(0).path("selectable").asBoolean()).isFalse();assertThat(counts()).containsExactly(before);
        }
    }
    @Test void retryAfterOnSearchAlsoBlocksLinkedRecordingRequests() throws Exception {
        replies=u->u.getHost().equals("www.theaudiodb.com")?response(Map.of("track",List.of(linkedAudio()))):new ProviderHttp.Response(429,Map.of("Retry-After",List.of("120")),"");
        var r=getSearch(Kind.TRACK,term,2,"Live Artist");assertThat(r.path("items").get(0).path("selectable").asBoolean()).isFalse();
        verify(transport,times(1)).get(argThat(u->u.getHost().equals("musicbrainz.org")),anyString(),anyInt());
    }
    @Test void cachedFollowupAfter503RetryAfterVerifiesCreditsWithoutRepeatingSearch() throws Exception {
        replies=u->u.getPath().endsWith("/recording/")?new ProviderHttp.Response(503,Map.of("Retry-After",List.of("1")),""):linkedReply(u,linkedAudio(),exact());
        var first=getSearch(Kind.TRACK,term,2,"Live Artist");assertThat(first.path("retryAfterSeconds").asInt()).isEqualTo(1);assertThat(first.path("items").get(0).path("selectable").asBoolean()).isFalse();
        clock.advance(2);var followup=getSearch(Kind.TRACK,term,2,"Live Artist");assertThat(followup.path("items").get(0).path("selectable").asBoolean()).isTrue();
        verify(transport,times(1)).get(argThat(u->u.getPath().endsWith("/recording/")),anyString(),anyInt());
        verify(transport,times(1)).get(argThat(u->u.getHost().equals("www.theaudiodb.com")),anyString(),anyInt());
        verify(transport,times(1)).get(argThat(u->u.getPath().contains("/recording/")&&!u.getPath().endsWith("/recording/")),anyString(),anyInt());
    }
    @Test void onlyOneLinkedRecordingIsVerifiedPerSearch() throws Exception {
        var second=linkedAudio();second.put("idTrack","234568");second.put("strMusicBrainzID",UUID.randomUUID().toString());
        replies=u->u.getHost().equals("www.theaudiodb.com")?response(Map.of("track",List.of(linkedAudio(),second))):linkedReply(u,linkedAudio(),exact());
        getSearch(Kind.TRACK,term,3,"Live Artist");verify(transport,times(1)).get(argThat(u->u.getPath().contains("/recording/")&&!u.getPath().endsWith("/recording/")),anyString(),anyInt());
    }
}
