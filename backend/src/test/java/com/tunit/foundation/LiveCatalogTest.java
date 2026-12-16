package com.tunit.foundation;

import com.tunit.auth.TunitPrincipal;
import com.tunit.music.*;
import com.tunit.music.live.*;
import com.tunit.music.importing.*;
import com.tunit.taste.*;
import java.nio.file.*;
import java.time.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import static com.tunit.music.live.LiveCatalogTypes.*;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class LiveCatalogTest extends LiveSearchFixture {
    @Autowired TasteTagRepository tags;
    @Test void LIVE01ExistingCatalogGetIsUnchangedAndNeverCallsProvider() throws Exception {
        mvc.perform(get("/api/v1/catalog/artists").with(authenticated())).andExpect(status().isOk()).andExpect(jsonPath("$.page").value(0));
        verifyNoInteractions(transport);
    }
    @Test void LIVE02EnoughLocalArtistsReturnLocalOnly() throws Exception {
        var a=artists.saveAndFlush(new Artist(UUID.randomUUID(),term,"MANUAL_REVIEWED",UUID.randomUUID().toString()));var result=getSearch(Kind.ARTIST,term,1,null);
        assertThat(result.path("status").asText()).isEqualTo("LOCAL_ONLY");assertThat(result.path("items").get(0).path("catalogId").asText()).isEqualTo(a.getId().toString());verifyNoInteractions(transport);
    }
    @Test void LIVE03ExternalCandidatesCarryRealProviderIdentityWithoutWrites() throws Exception {
        var before=counts();var r=getSearch(Kind.ARTIST,term,20,null);assertThat(r.path("items").get(0).path("providerId").asText()).isEqualTo(aid);assertThat(r.path("items").get(0).path("candidateToken").asText()).hasSize(43);assertThat(counts()).containsExactly(before);
    }
    @Test void LIVE04SameTitleDifferentRecordingsAndVersionsRemainSeparate() throws Exception {
        var a=new LinkedHashMap<String,Object>(track());var b=new LinkedHashMap<String,Object>(track());b.put("id",UUID.randomUUID().toString());b.put("disambiguation","live remaster 한글");replies=u->response(Map.of("recordings",List.of(a,b),"count",2));var r=getSearch(Kind.TRACK,term,20,null);assertThat(r.path("items").size()).isEqualTo(2);assertThat(r.path("items").get(1).path("version").asText()).contains("live");
    }
    @Test void LIVE05DuplicateProviderIdsPreferExistingLocalUuid() throws Exception {
        var local=artists.saveAndFlush(new Artist(UUID.randomUUID(),term,"MUSICBRAINZ",aid));replies=u->response(Map.of("artists",List.of(artist(),artist()),"count",2));var r=getSearch(Kind.ARTIST,term,20,null);assertThat(r.path("items").size()).isEqualTo(1);assertThat(r.path("items").get(0).path("catalogId").asText()).isEqualTo(local.getId().toString());verify(transport).get(argThat(u->u.getRawQuery().contains("limit=19")),anyString(),anyInt());
    }
    @Test void LIVE06InvalidQueriesNeverCallProviderAndSqlMetacharactersAreBound() throws Exception {
        for(String q:List.of("","a"," ","x".repeat(101),"ab\ncd","ab\u0000cd"))mvc.perform(get("/api/v1/catalog/search/artists").with(authenticated()).param("q",q)).andExpect(status().isBadRequest());
        verifyNoInteractions(transport);long count=artists.count();getSearch(Kind.ARTIST,"%' OR 1=1; --",20,null);assertThat(artists.count()).isEqualTo(count);
        mvc.perform(get("/api/v1/catalog/search/artists").with(authenticated()).param("q","safe").param("limit","21")).andExpect(status().isBadRequest());
    }
    @Test void LIVE07TokenForgeryOtherUserExpiryAndReplay() throws Exception {
        String token=artistToken();var other=user("fixture-only-password");var before=counts();
        mvc.perform(post("/api/v1/catalog/resolve/artists").with(authenticated(other)).with(csrf()).contentType("application/json").content(mapper.writeValueAsString(Map.of("candidateToken",token)))).andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("CANDIDATE_EXPIRED"));
        resolve(Kind.ARTIST,"x".repeat(43)).andExpect(status().isConflict());assertThat(counts()).containsExactly(before);
        String id=mapper.readTree(resolve(Kind.ARTIST,token).andExpect(status().isOk()).andReturn().getResponse().getContentAsString()).path("id").asText();resolve(Kind.ARTIST,token).andExpect(status().isOk()).andExpect(jsonPath("$.id").value(id));clock.advance(601);resolve(Kind.ARTIST,token).andExpect(status().isConflict());
    }
    @Test void LIVE08UnselectedArtistAndTrackSearchesNeverWriteAnyCatalogOrPreference() throws Exception {var before=counts();getSearch(Kind.ARTIST,term,20,null);getSearch(Kind.TRACK,term,20,null);assertThat(counts()).containsExactly(before);}
    @Test void LIVE09ArtistSelectionIsIdempotentAndDoesNotCreatePreferences() throws Exception {
        String token=artistToken();var r=resolve(Kind.ARTIST,token).andExpect(status().isOk()).andReturn();String id=mapper.readTree(r.getResponse().getContentAsString()).path("id").asText();resolve(Kind.ARTIST,token).andExpect(jsonPath("$.id").value(id));assertThat(artists.findBySourceAndExternalId("MUSICBRAINZ",aid)).get().extracting(Artist::getId).isEqualTo(UUID.fromString(id));assertThat(jdbc.queryForObject("select count(*) from user_artists where user_id=?",Integer.class,account.getId())).isZero();
    }
    @Test void LIVE10TrackSelectionPersistsExactCreditsWithoutInventedFeatured() throws Exception {
        String token=trackToken();resolve(Kind.TRACK,token).andExpect(status().isOk()).andExpect(jsonPath("$.artists[0].name").value("Live Artist"));var t=tracks.findBySourceAndExternalId("MUSICBRAINZ",tid).orElseThrow();assertThat(jdbc.queryForList("select artist_role from track_artists where track_id=?",String.class,t.getId())).containsExactly("PRIMARY");assertThat(jdbc.queryForObject("select count(*) from user_tracks where user_id=?",Integer.class,account.getId())).isZero();
    }
    @Test void LIVE11DifferentProvidersAndSameNamesNeverMergeAndMismatchedIdRejects() throws Exception {
        var original=artists.saveAndFlush(new Artist(UUID.randomUUID(),"Live Artist","MANUAL_REVIEWED",UUID.randomUUID().toString()));String token=artistToken();resolve(Kind.ARTIST,token).andExpect(status().isOk());assertThat(artists.findById(original.getId())).isPresent();assertThat(artists.findBySourceAndExternalId("MUSICBRAINZ",aid).orElseThrow().getId()).isNotEqualTo(original.getId());
        aid=UUID.randomUUID().toString();term="different-"+UUID.randomUUID();clock.advance(20);token=artistToken();String wrong=UUID.randomUUID().toString();replies=u->response(Map.of("id",wrong,"name","Live Artist"));resolve(Kind.ARTIST,token).andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("IDENTITY_REVIEW_REQUIRED"));assertThat(artists.findBySourceAndExternalId("MUSICBRAINZ",aid)).isEmpty();
    }
    @Test void LIVE12ConcurrentSelectionsHaveOneRowAndOneUuid() throws Exception {
        String token=artistToken();var pool=Executors.newFixedThreadPool(2);
        try{var results=pool.invokeAll(List.<Callable<UUID>>of(()->resolver.artist(principal(),token).id(),()->resolver.artist(principal(),token).id()));assertThat(results.get(0).get()).isEqualTo(results.get(1).get());}finally{pool.shutdownNow();}
        assertThat(jdbc.queryForObject("select count(*) from artists where source='MUSICBRAINZ' and external_id=?",Integer.class,aid)).isEqualTo(1);
    }
    @Test void LIVE13ProviderFailureAndDatabaseFailureLeaveNoPartialRows() throws Exception {
        String token=trackToken();var before=counts();replies=u->new ProviderHttp.Response(503,Map.of(),"");resolve(Kind.TRACK,token).andExpect(status().isServiceUnavailable());assertThat(counts()).containsExactly(before);
        clock.advance(60);String fn="fixture_rollback_"+UUID.randomUUID().toString().replace("-","");String sql="create function "+fn+"() returns trigger language plpgsql as $$ begin if exists (select 1 from artists where id=NEW.artist_id and external_id='"+aid+"') then raise exception 'fixture rollback'; end if; return NEW; end $$";jdbc.execute(sql);jdbc.execute("create trigger "+fn+" before insert on track_artists for each row execute function "+fn+"()");
        try{replies=this::normal;resolve(Kind.TRACK,token).andExpect(status().isInternalServerError());assertThat(counts()).containsExactly(before);}finally{jdbc.execute("drop trigger "+fn+" on track_artists");jdbc.execute("drop function "+fn+"()");}
    }
    @Test void LIVE14OnlyReviewedLocalMediaIsExposedAndExternalUrlsAreNeverTrusted() throws Exception {
        var a=new Artist(UUID.randomUUID(),term,"MANUAL_REVIEWED",UUID.randomUUID().toString());a.updateImportedImage("https://reviewed.example.test/a.jpg");artists.saveAndFlush(a);var r=getSearch(Kind.ARTIST,term,20,null);assertThat(r.path("items").get(0).path("imageUrl").asText()).isEqualTo(a.getImageUrl());assertThat(r.path("items").get(1).path("imageUrl").isNull()).isTrue();
        config.setMusicbrainzEnabled(false);clock.advance(20);r=getSearch(Kind.ARTIST,term+" audio",20,null);assertThat(r.path("items").get(0).path("imageStatus").asText()).isEqualTo("UNREVIEWED");assertThat(r.path("items").get(0).path("imageUrl").isNull()).isTrue();
        for(String value:List.of("http://reviewed.example.test/a.jpg","https://reviewed.example.test.evil/a.jpg","https://localhost/a","https://user@reviewed.example.test/a"))assertThat(new SafeCatalogLinks("","reviewed.example.test").artwork(value)).isNull();
    }
    @Test void LIVE15UnreviewedGenresMoodAndLinksAreNotImported() throws Exception {
        var r=getSearch(Kind.TRACK,term,20,null);assertThat(r.path("items").get(0).path("genreNames").isEmpty()).isTrue();resolve(Kind.TRACK,r.path("items").get(0).path("candidateToken").asText()).andExpect(status().isOk()).andExpect(jsonPath("$.genres").isEmpty()).andExpect(jsonPath("$.externalUrl").isEmpty());assertThat(tracks.findBySourceAndExternalId("MUSICBRAINZ",tid).orElseThrow().getExternalUrl()).isNull();
    }
    @Test void LIVE16SessionAndCsrfPoliciesAndStrictBodyRemainEnforced() throws Exception {
        mvc.perform(get("/api/v1/catalog/search/artists").param("q","safe")).andExpect(status().isUnauthorized());
        mvc.perform(post("/api/v1/catalog/resolve/artists").with(csrf()).contentType("application/json").content("{\"candidateToken\":\"x\"}")).andExpect(status().isUnauthorized());
        mvc.perform(post("/api/v1/catalog/resolve/artists").with(authenticated()).contentType("application/json").content("{\"candidateToken\":\"x\"}")).andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value("CSRF_INVALID"));
        mvc.perform(post("/api/v1/catalog/resolve/artists").with(authenticated()).with(csrf().useInvalidToken()).contentType("application/json").content("{\"candidateToken\":\"x\"}")).andExpect(status().isForbidden());
        mvc.perform(post("/api/v1/catalog/resolve/artists").with(authenticated()).with(csrf()).contentType("application/json").content("{\"candidateToken\":\"x\",\"providerId\":\"forged\"}")).andExpect(status().isBadRequest());verifyNoInteractions(transport);
    }
    @Test void LIVE17ResolvedUuidsWorkWithExistingTastePutAndRecommendations() throws Exception {
        List<UUID> artistIds=new ArrayList<>(),trackIds=new ArrayList<>();
        for(int i=0;i<5;i++){String id=UUID.randomUUID().toString();var c=new Candidate(Provider.MUSICBRAINZ,Kind.ARTIST,id,"Taste Artist "+i,null,List.of(),null,null,null,true,null,false);String token=tokens.issue(account.getId(),c);replies=u->response(Map.of("id",id,"name",c.name()));artistIds.add(resolver.artist(principal(),token).id());}
        for(int i=0;i<10;i++){String id=UUID.randomUUID().toString();var credit=new Credit(artists.findById(artistIds.getFirst()).orElseThrow().getExternalId(),"Taste Artist 0",ArtistRole.PRIMARY);var c=new Candidate(Provider.MUSICBRAINZ,Kind.TRACK,id,null,"Taste Song "+i,List.of(credit),rid,"Live Album","original studio",true,null,false);String token=tokens.issue(account.getId(),c);replies=u->response(Map.of("id",id,"title",c.title(),"disambiguation",c.version(),"artist-credit",List.of(Map.of("artist",Map.of("id",credit.id(),"name",credit.name()),"joinphrase","")),"releases",List.of(Map.of("id",rid,"title","Live Album"))));trackIds.add(resolver.track(principal(),token).id());}
        var genre=tags.saveAndFlush(new TasteTag(UUID.randomUUID(),"[fixture] genre "+UUID.randomUUID(),TagType.GENRE,true));var mood=tags.saveAndFlush(new TasteTag(UUID.randomUUID(),"[fixture] mood "+UUID.randomUUID(),TagType.MOOD,true));var body=Map.of("artistIds",artistIds,"trackIds",trackIds,"tagIds",List.of(genre.getId(),mood.getId()));
        mvc.perform(put("/api/v1/me/taste").with(authenticated()).with(csrf()).contentType("application/json").content(mapper.writeValueAsString(body))).andExpect(status().isOk()).andExpect(jsonPath("$.tasteStatus").value("COMPLETE"));mvc.perform(get("/api/v1/me/taste").with(authenticated())).andExpect(jsonPath("$.artistIds.length()").value(5)).andExpect(jsonPath("$.trackIds.length()").value(10));mvc.perform(get("/api/v1/matches").with(authenticated())).andExpect(status().isOk());
    }
    @Test void LIVE18NewFourApiPathsAndGeneratedSchemasAgree() throws Exception {var spec=mapper.readTree(Files.readString(Path.of("../contracts/backend-foundation.openapi.json")));for(String p:List.of("/catalog/search/artists","/catalog/search/tracks","/catalog/resolve/artists","/catalog/resolve/tracks"))assertThat(spec.path("paths").has(p)).isTrue();assertThat(spec.path("components").path("schemas").has("UnifiedCatalogSearchResponse")).isTrue();
        var types=Map.of("UnifiedCatalogSearchResponse",SearchResponse.class,"LiveCatalogItem",Item.class,"CatalogResolveRequest",ResolveRequest.class,"LiveProviderState",ProviderState.class,"LiveArtistName",ArtistName.class);for(var entry:types.entrySet()){var properties=new HashSet<String>(spec.path("components").path("schemas").path(entry.getKey()).path("properties").propertyNames());assertThat(properties).containsExactlyInAnyOrder(java.util.Arrays.stream(entry.getValue().getRecordComponents()).map(java.lang.reflect.RecordComponent::getName).toArray(String[]::new));}}
    @Test void LIVE19ExistingFlywayTablesAndIdentitySurviveSearchAndResolve() throws Exception {assertThat(jdbc.queryForObject("select count(*) from information_schema.tables where table_schema='public' and table_name<>'flyway_schema_history'",Integer.class)).isEqualTo(22);assertThat(jdbc.queryForList("select version from flyway_schema_history order by installed_rank",String.class)).containsExactly("1","2","3","4","5");String token=artistToken();resolve(Kind.ARTIST,token).andExpect(status().isOk());assertThat(users.findById(account.getId())).isPresent();}
}
