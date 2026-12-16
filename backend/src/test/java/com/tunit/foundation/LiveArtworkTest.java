package com.tunit.foundation;

import com.tunit.music.*;
import com.tunit.music.importing.*;
import java.nio.file.*;
import java.time.*;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import static com.tunit.music.importing.ReviewedArtworkManifest.*;
import static org.mockito.Mockito.*;
import static org.assertj.core.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static com.tunit.music.live.LiveCatalogTypes.*;

/** Real PostgreSQL/controller/registry logic, fixture transport and fixture permission only. */
class LiveArtworkTest extends LiveSearchFixture {
    @MockitoBean ReviewedArtworkCatalog artwork;@TempDir Path temp;
    final String url="https://reviewed.example.test/fixture-front.jpg";
    void registry(boolean approved,String release,String version) throws Exception {
        var rights=new Rights(approved?"APPROVED":"UNREVIEWED","NON_COMMERCIAL_DEVELOPMENT","EXPLICIT-PERMISSION","https://reviewed.example.test/fixture-permission","Fixture author",false,approved?ArtworkEnrichmentTest.FIXTURE:null);
        var album=new Album("fixture-album","Live Album","Original","AUTHORIZED_DIRECT","fixture",UUID.fromString(release),null,true,"https://reviewed.example.test/source",url,rights,List.of(),List.of(new ExternalBinding("MUSICBRAINZ",tid,release,"Live Song",version)));
        var file=temp.resolve("fixture.json");Files.writeString(file,mapper.writeValueAsString(new ReviewedArtworkManifest(1,"NON_COMMERCIAL_DEVELOPMENT","fixture-only",List.of(album))));
        var checked=new ReviewedArtworkCatalog(file.toString(),new SafeCatalogLinks("","reviewed.example.test"));doAnswer(i->checked.track(i.getArgument(0))).when(artwork).track(any());
    }
    @Test void ART07_08ApprovedSearchIsReadOnlyAndResolvePersistsExactImage() throws Exception {
        registry(true,rid,"original studio");var before=counts();var r=getSearch(Kind.TRACK,term,1,null);var item=r.path("items").get(0);assertThat(item.path("artworkUrl").asText()).isEqualTo(url);assertThat(item.path("imageStatus").asText()).isEqualTo("APPROVED");assertThat(counts()).containsExactly(before);
        String token=item.path("candidateToken").asText();var saved=resolve(Kind.TRACK,token).andExpect(status().isOk()).andExpect(jsonPath("$.artworkUrl").value(url)).andReturn();var id=mapper.readTree(saved.getResponse().getContentAsString()).path("id").asText();resolve(Kind.TRACK,token).andExpect(jsonPath("$.id").value(id));
        mvc.perform(get("/api/v1/catalog/tracks").param("q","Live Song").param("size","50").with(authenticated())).andExpect(status().isOk());
        assertThat(jdbc.queryForObject("select artwork_url from tracks where id=?",String.class,UUID.fromString(id))).isEqualTo(url);assertThat(jdbc.queryForObject("select count(*) from user_tracks where user_id=?",Integer.class,account.getId())).isZero();
    }
    @Test void ART07UnapprovedOrWrongEditionNeverLeaksUrlAndMetadataStillResolves() throws Exception {
        registry(false,rid,"original studio");var item=getSearch(Kind.TRACK,term,1,null).path("items").get(0);assertThat(item.path("artworkUrl").isNull()).isTrue();assertThat(item.path("imageStatus").asText()).isEqualTo("UNREVIEWED");
        registry(true,rid,"different edition");resolve(Kind.TRACK,item.path("candidateToken").asText()).andExpect(status().isOk()).andExpect(jsonPath("$.artworkUrl").isEmpty());
    }
    @Test void ART08ClientCannotForgeAnArtworkApproval() throws Exception {
        registry(true,rid,"original studio");String token=trackToken();var before=counts();mvc.perform(post("/api/v1/catalog/resolve/tracks").with(authenticated()).with(csrf()).contentType("application/json").content(mapper.writeValueAsString(Map.of("candidateToken",token,"artworkUrl",url)))).andExpect(status().isBadRequest());assertThat(counts()).containsExactly(before);
    }
    @Test void FALL22ProviderOutageDoesNotRemoveExistingLocalArtwork() throws Exception {
        var id=UUID.randomUUID();tracks.saveAndFlush(new Track(id,term,"MANUAL_REVIEWED",UUID.randomUUID().toString(),null,url,Instant.now()));replies=u->new ProviderHttp.Response(503,Map.of(),"");var r=getSearch(Kind.TRACK,term,1,null);assertThat(r.path("items").get(0).path("artworkUrl").asText()).isEqualTo(url);verifyNoInteractions(transport);
    }
}
