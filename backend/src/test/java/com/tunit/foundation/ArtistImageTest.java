package com.tunit.foundation;

import com.tunit.music.*;
import com.tunit.auth.TunitPrincipal;
import com.tunit.music.importing.*;
import jakarta.persistence.EntityManager;
import java.time.*;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;
import javax.sql.DataSource;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.TestPropertySource;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import static com.tunit.music.importing.ImportManifest.*;
import static org.assertj.core.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@TestPropertySource(properties="app.catalog.artwork-hosts=covers.example.test")
class ArtistImageTest extends FoundationIntegrationTest {
    @Autowired DataSource dataSource;
    @Autowired ArtistRepository artists;
    @Autowired TrackRepository tracks;
    @Autowired TrackArtistRepository credits;
    @Autowired CatalogMapper catalogMapper;
    @Autowired CatalogWriter writer;
    @Autowired PlatformTransactionManager transactions;
    static final Approval REVIEW=new Approval(true,"fixture reviewer","fixture-only source/rights evidence",Instant.parse("2026-01-01T00:00:00Z"));
    static final String PHOTO="https://covers.example.test/artist.jpg";
    @Test void ext17UpgradeFromV2PreservesUsersArtistsPreferencesAndAddsOnlyNullableImage() throws Exception {
        String schema="photo_upgrade_"+UUID.randomUUID().toString().replace("-","");
        UUID user=UUID.randomUUID(),artist=UUID.randomUUID();
        try {
            var before=Flyway.configure().dataSource(dataSource).schemas(schema).defaultSchema(schema).target("2").load();before.migrate();
            jdbc.update("insert into "+schema+".users(id,email,password_hash,nickname) values (?,?,?,?)",user,"fixture@example.test","fixture-not-a-password-hash","검증");
            jdbc.update("insert into "+schema+".artists(id,name,source,external_id) values (?,?,'MANUAL_REVIEWED',?)",artist,"기존 아티스트","fixture-external");
            jdbc.update("insert into "+schema+".user_artists(user_id,artist_id,weight) values (?,?,4)",user,artist);
            var after=Flyway.configure().dataSource(dataSource).schemas(schema).defaultSchema(schema).target("3").load();
            assertThat(after.migrate().migrationsExecuted).isEqualTo(1);assertThat(after.migrate().migrationsExecuted).isZero();
            assertThat(jdbc.queryForObject("select name from "+schema+".artists where id=?",String.class,artist)).isEqualTo("기존 아티스트");
            assertThat(jdbc.queryForObject("select image_url from "+schema+".artists where id=?",String.class,artist)).isNull();
            assertThat(jdbc.queryForObject("select weight from "+schema+".user_artists where user_id=? and artist_id=?",Integer.class,user,artist)).isEqualTo(4);
            assertThat(jdbc.queryForObject("select count(*) from information_schema.tables where table_schema=? and table_name<>'flyway_schema_history'",Integer.class,schema)).isEqualTo(14);
        } finally {jdbc.execute("drop schema if exists "+schema+" cascade");}
    }
    @Test void ext18PhotoAppearsInCatalogAndNestedArtistWithExistingAuthentication() throws Exception {
        var artist=new Artist(UUID.randomUUID(),"사진 아티스트 "+UUID.randomUUID(),"MANUAL_REVIEWED",UUID.randomUUID().toString());artist.updateImportedImage(PHOTO);artists.saveAndFlush(artist);
        var track=tracks.saveAndFlush(new Track(UUID.randomUUID(),"사진 연결 곡","MANUAL_REVIEWED",UUID.randomUUID().toString(),null,null,Instant.now()));credits.saveAndFlush(new TrackArtist(track,artist,ArtistRole.PRIMARY));
        var account=user("fixture-only-password");
        var authenticated=authentication(UsernamePasswordAuthenticationToken.authenticated(new TunitPrincipal(account),null,List.of()));
        mvc.perform(get("/api/v1/catalog/artists").param("q",artist.getName()).with(authenticated))
            .andExpect(status().isOk()).andExpect(jsonPath("$.items[0].id").value(artist.getId().toString())).andExpect(jsonPath("$.items[0].imageUrl").value(PHOTO));
        mvc.perform(get("/api/v1/catalog/tracks").param("q","사진 연결 곡").with(authenticated))
            .andExpect(status().isOk()).andExpect(jsonPath("$.items[0].artists[0].imageUrl").value(PHOTO));
        mvc.perform(get("/api/v1/catalog/artists")).andExpect(status().isUnauthorized());
    }
    @Test void ext18NullAndUnsafeStoredPhotoAreNeverExposedAndMapperMakesNoProviderCall() {
        for(String url:Arrays.asList(null,"http://covers.example.test/a.jpg","https://covers.example.test.evil.test/a.jpg","https://u:p@covers.example.test/a.jpg","javascript:alert(1)")) {
            var artist=new Artist(UUID.randomUUID(),"Fallback artist","MANUAL_REVIEWED",UUID.randomUUID().toString());artist.updateImportedImage(url);artists.saveAndFlush(artist);
            new TransactionTemplate(transactions).executeWithoutResult(tx->assertThat(catalogMapper.artist(artist).imageUrl()).isNull());
        }
    }
    @Test void ext20ManualPhotoDryRunApplyAndRepeatPreserveUuidPreferenceAndDoNotFetchImages() {
        String external="reviewed-"+UUID.randomUUID();UUID uuid=UUID.randomUUID();AtomicInteger calls=new AtomicInteger();
        var http=new ProviderHttp((uri,agent)->{calls.incrementAndGet();throw new java.io.IOException("manual path must stay offline");},ms->{},()->0L);
        var adapter=new ReviewedCatalogAdapter(new SafeCatalogLinks("","covers.example.test"),new AudioDbClient(http,false,"123",""));
        var image=new ArtistImageReview("REVIEWED_EXTERNAL",external,PHOTO,REVIEW);
        var row=new ReviewedCatalogManifest.ArtistInput(external,uuid,"Reviewed artist",REVIEW,List.of(),null,image);
        var input=new ReviewedCatalogManifest("NON_COMMERCIAL_DEVELOPMENT","MANUAL_REVIEWED",List.of(row),List.of());
        assertThat(writer.execute(adapter.prepare(input),false).inserts()).isEqualTo(1);assertThat(artists.existsById(uuid)).isFalse();
        writer.execute(adapter.prepare(input),true);var account=user("fixture-only-password");jdbc.update("insert into user_artists(user_id,artist_id,weight) values (?,?,3)",account.getId(),uuid);
        assertThat(artists.findById(uuid).orElseThrow().getImageUrl()).isEqualTo(PHOTO);
        var repeat=writer.execute(adapter.prepare(input),true);assertThat(repeat.inserts()).isZero();assertThat(repeat.updates()).isZero();
        var noPhoto=new ReviewedCatalogManifest("NON_COMMERCIAL_DEVELOPMENT","MANUAL_REVIEWED",List.of(new ReviewedCatalogManifest.ArtistInput(external,uuid,"Reviewed artist",REVIEW,List.of(),null)),List.of());
        writer.execute(adapter.prepare(noPhoto),true);assertThat(artists.findById(uuid).orElseThrow().getImageUrl()).isEqualTo(PHOTO);
        assertThat(jdbc.queryForObject("select weight from user_artists where user_id=? and artist_id=?",Integer.class,account.getId(),uuid)).isEqualTo(3);assertThat(calls.get()).isZero();
        var changed=new ReviewedCatalogManifest("NON_COMMERCIAL_DEVELOPMENT","MANUAL_REVIEWED",List.of(new ReviewedCatalogManifest.ArtistInput(external,uuid,"Reviewed artist",REVIEW,List.of(),null,new ArtistImageReview("REVIEWED_EXTERNAL",external,"https://covers.example.test/new.jpg",REVIEW))),List.of());
        assertThat(writer.execute(adapter.prepare(changed),false).updates()).isEqualTo(1);assertThat(artists.findById(uuid).orElseThrow().getImageUrl()).isEqualTo(PHOTO);
        assertThat(writer.execute(adapter.prepare(changed),true).updates()).isEqualTo(1);
    }
    @Test void ext20RightsIdentityAndExactHostAreIndependentRequiredGates() {
        var links=new SafeCatalogLinks("","covers.example.test");List<String> warnings=new ArrayList<>();
        assertThat(ArtistImageResolver.resolve(null,"artist",null,false,links,warnings::add)).isNull();
        assertThat(ArtistImageResolver.resolve(new ArtistImageReview("REVIEWED_EXTERNAL","artist",PHOTO,null),"artist",null,false,links,warnings::add)).isNull();
        assertThat(ArtistImageResolver.resolve(new ArtistImageReview("REVIEWED_EXTERNAL","someone-else",PHOTO,REVIEW),"artist",null,false,links,warnings::add)).isNull();
        assertThat(ArtistImageResolver.resolve(new ArtistImageReview("REVIEWED_EXTERNAL","artist","https://unapproved.example.test/a.jpg",REVIEW),"artist",null,false,links,warnings::add)).isNull();
        assertThat(warnings).containsExactly("ARTIST_IMAGE_RIGHTS_REVIEW_REQUIRED","ARTIST_IMAGE_IDENTITY_REVIEW_REQUIRED","ARTIST_IMAGE_HOST_REVIEW_REQUIRED");
    }
    @Test void ext20AudioDbThumbnailNeedsExplicitApprovalAndExactArtistCandidate() {
        var time=new java.util.concurrent.atomic.AtomicLong();var http=new ProviderHttp((uri,agent)->new ProviderHttp.Response(200,Map.of(),"{\"artists\":[{\"idArtist\":\"123456\",\"strArtist\":\"Artist\",\"strArtistThumb\":\""+PHOTO+"\",\"strCreativeCommons\":\"true\"}]}"),time::addAndGet,time::get);
        var data=new AudioDbClient(http,true,"123",ProviderDiagnosticsTest.AGENT).artist("123456");assertThat(data.imageUrl()).isEqualTo(PHOTO);
        var links=new SafeCatalogLinks("","covers.example.test");var image=new ArtistImageReview("THEAUDIODB","123456",PHOTO,REVIEW);
        assertThat(ArtistImageResolver.resolve(image,data.id(),data.imageUrl(),true,links,s->{})).isEqualTo(PHOTO);
        assertThat(ArtistImageResolver.resolve(image,data.id(),"https://covers.example.test/other.jpg",true,links,s->{})).isNull();
        assertThat(ArtistImageResolver.resolve(new ArtistImageReview("THEAUDIODB","123456",PHOTO,null),data.id(),data.imageUrl(),true,links,s->{})).isNull();
    }
    @Test void manualSeedAndPhotoPlansStayOfflineAfterBothMusicBrainzDiagnosticsReturn503() throws Exception {
        var calls=new AtomicInteger();var time=new java.util.concurrent.atomic.AtomicLong();
        var http=new ProviderHttp((uri,agent)->{calls.incrementAndGet();return new ProviderHttp.Response(503,Map.of(),"");},time::addAndGet,time::get);
        var diagnostics=new MusicBrainzClient(http,true,ProviderDiagnosticsTest.AGENT).diagnose();
        assertThat(diagnostics).hasSize(2).allSatisfy(d->{assertThat(d.httpStatus()).isEqualTo(503);assertThat(d.attempts()).isEqualTo(1);});
        assertThat(calls.get()).isEqualTo(2);
        // Enabled failing provider proves MANUAL_REVIEWED does not merely rely on a disabled flag.
        var adapter=new ReviewedCatalogAdapter(new SafeCatalogLinks("","upload.wikimedia.org"),new AudioDbClient(http,true,"123",ProviderDiagnosticsTest.AGENT));
        var metadata=mapper.readValue(Files.readString(Path.of("catalog/manual-seed-reviewed.json")),ReviewedCatalogManifest.class);
        var photos=mapper.readValue(Files.readString(Path.of("catalog/artist-photos-reviewed.json")),ReviewedCatalogManifest.class);
        var plan=adapter.prepare(metadata);var photoPlan=adapter.prepare(photos);
        assertThat(plan.providerFailure()).isFalse();assertThat(plan.reviews()).isEmpty();assertThat(plan.artists()).hasSize(7);assertThat(plan.tracks()).hasSize(50);
        assertThat(photoPlan.providerFailure()).isFalse();assertThat(photoPlan.reviews()).isEmpty();assertThat(photoPlan.artists()).hasSize(6).allSatisfy(a->assertThat(a.imageUrl()).startsWith("https://upload.wikimedia.org/"));
        assertThat(photoPlan.tracks()).isEmpty();assertThat(calls.get()).as("no provider calls for metadata or approved photo plans").isEqualTo(2);
    }
}
