package com.tunit.foundation;

import com.tunit.music.*;
import com.tunit.music.importing.*;
import com.tunit.taste.*;
import jakarta.persistence.EntityManager;
import java.io.*;
import java.nio.file.*;
import java.time.*;
import java.util.*;
import java.util.concurrent.atomic.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataAccessException;
import org.springframework.test.context.TestPropertySource;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;
import static com.tunit.music.importing.ImportManifest.*;

@TestPropertySource(properties={"app.catalog.external-hosts=open.spotify.com","app.catalog.artwork-hosts=covers.example.test"})
class ExternalMusicImportTest extends FoundationIntegrationTest {
    @Autowired ArtistRepository artists;
    @Autowired TrackRepository tracks;
    @Autowired TrackArtistRepository credits;
    @Autowired ArtistGenreRepository artistGenres;
    @Autowired TrackGenreRepository trackGenres;
    @Autowired TasteTagRepository tags;
    @Autowired PlatformTransactionManager transactions;
    @Autowired EntityManager em;
    @Autowired CatalogMapper catalogMapper;
    @TempDir Path temp;
    static final Approval REVIEW=new Approval(true,"fixture reviewer","fixture-only rights evidence",Instant.parse("2026-01-01T00:00:00Z"));
    static final class Fixture {
        final UUID a=UUID.randomUUID(), b=UUID.randomUUID(), r=UUID.randomUUID(), release=UUID.randomUUID(), group=UUID.randomUUID();
        final Map<String,ProviderHttp.Response> responses=new HashMap<>();
        final AtomicInteger requests=new AtomicInteger();
        Fixture(){
            responses.put("/ws/2/artist/"+a,new ProviderHttp.Response(200,Map.of(),"{\"id\":\""+a+"\",\"name\":\"한글 & Artist\",\"genres\":[{\"name\":\"FORBIDDEN_AUTO_IMPORT\"}]}"));
            responses.put("/ws/2/recording/"+r,new ProviderHttp.Response(200,Map.of(),recording(r,"봄 & 여름? 🎵")));
        }
        String recording(UUID id,String title){return "{\"id\":\""+id+"\",\"title\":\""+title+"\",\"artist-credit\":[{\"artist\":{\"id\":\""+a+"\",\"name\":\"한글 & Artist\"}},{\"artist\":{\"id\":\""+b+"\",\"name\":\"Featured Band\"}}],\"releases\":[{\"id\":\""+release+"\",\"release-group\":{\"id\":\""+group+"\"}}],\"genres\":[{\"name\":\"FORBIDDEN_AUTO_IMPORT\"}]}";}
        RecordingInput input(UUID id,String title,List<GenreReview> genres,ArtworkReview artwork){return new RecordingInput(id,title,List.of(new CreditInput(a,"한글 & Artist",ArtistRole.PRIMARY),new CreditInput(b,"Featured Band",ArtistRole.FEATURED)),REVIEW,genres,artwork,null);}
        RecordingInput input(){return input(r,"봄 & 여름? 🎵",List.of(),null);}
        ImportManifest manifest(){return new ImportManifest("NON_COMMERCIAL_DEVELOPMENT",List.of(new ArtistInput(a,"한글 & Artist",List.of())),List.of(input()));}
    }
    CatalogImportService service(Fixture f){return service(f,credits);}
    CatalogImportService service(Fixture f,TrackArtistRepository creditRepository){
        var time=new AtomicLong();
        var http=new ProviderHttp((uri,agent)->{f.requests.incrementAndGet();return f.responses.getOrDefault(uri.getPath(),new ProviderHttp.Response(404,Map.of(),""));},time::addAndGet,time::get);
        var music=new MusicBrainzClient(http,true,ExternalMusicProviderTest.AGENT);
        var links=new SafeCatalogLinks("open.spotify.com","covers.example.test");
        return new CatalogImportService(music,new ArtworkResolver(http,music,links,false,"123"),links,artists,tracks,creditRepository,tags,artistGenres,trackGenres,em,jdbc,transactions,Clock.systemUTC());
    }
    @Test void ext04DryRunReadsButDoesNotInsertOrMigrate() {
        var f=new Fixture();var service=service(f);int migrations=jdbc.queryForObject("select count(*) from flyway_schema_history",Integer.class);
        var report=service.execute(service.prepare(f.manifest()),false);
        assertThat(report.applied()).isFalse();assertThat(report.inserts()).isEqualTo(3);
        assertThat(artists.findBySourceAndExternalId("MUSICBRAINZ",f.a.toString())).isEmpty();
        assertThat(tracks.findBySourceAndExternalId("MUSICBRAINZ",f.r.toString())).isEmpty();
        assertThat(jdbc.queryForObject("select count(*) from flyway_schema_history",Integer.class)).isEqualTo(migrations);
    }
    @Test void ext05TwoCommitsReuseInternalIdsAndKeepUserPreferenceAndCredits() {
        var f=new Fixture();var service=service(f);var plan=service.prepare(f.manifest());
        assertThat(service.execute(plan,true).inserts()).isEqualTo(3);
        var track=tracks.findBySourceAndExternalId("MUSICBRAINZ",f.r.toString()).orElseThrow();
        var artist=artists.findBySourceAndExternalId("MUSICBRAINZ",f.a.toString()).orElseThrow();
        var user=user("test-only-password");
        jdbc.update("insert into user_tracks(user_id,track_id,weight) values (?,?,4)",user.getId(),track.getId());
        jdbc.update("insert into user_artists(user_id,artist_id,weight) values (?,?,2)",user.getId(),artist.getId());
        var second=service.execute(service.prepare(f.manifest()),true);
        assertThat(second.inserts()).isZero();assertThat(second.updates()).isZero();assertThat(second.skips()).isEqualTo(3);
        assertThat(second.relationshipInserts()).isZero();
        assertThat(tracks.findBySourceAndExternalId("MUSICBRAINZ",f.r.toString()).orElseThrow().getId()).isEqualTo(track.getId());
        assertThat(artists.findBySourceAndExternalId("MUSICBRAINZ",f.a.toString()).orElseThrow().getId()).isEqualTo(artist.getId());
        assertThat(jdbc.queryForObject("select weight from user_tracks where user_id=? and track_id=?",Integer.class,user.getId(),track.getId())).isEqualTo(4);
        assertThat(jdbc.queryForObject("select count(*) from track_artists where track_id=?",Integer.class,track.getId())).isEqualTo(2);
        assertThat(jdbc.queryForObject("select artist_role from track_artists where track_id=? and artist_id=?",String.class,track.getId(),artists.findBySourceAndExternalId("MUSICBRAINZ",f.b.toString()).orElseThrow().getId())).isEqualTo("FEATURED");
    }
    @Test void ext02DistinctRecordingMbidsWithTheSameTitleRemainDistinct() {
        var f=new Fixture();UUID other=UUID.randomUUID();f.responses.put("/ws/2/recording/"+other,new ProviderHttp.Response(200,Map.of(),f.recording(other,"봄 & 여름? 🎵")));
        var input=new ImportManifest("NON_COMMERCIAL_DEVELOPMENT",List.of(),List.of(f.input(),f.input(other,"봄 & 여름? 🎵",List.of(),null)));
        var service=service(f);assertThat(service.execute(service.prepare(input),true).inserts()).isEqualTo(4);
        assertThat(tracks.findBySourceAndExternalId("MUSICBRAINZ",f.r.toString()).orElseThrow().getId()).isNotEqualTo(tracks.findBySourceAndExternalId("MUSICBRAINZ",other.toString()).orElseThrow().getId());
    }
    @Test void ext02RemasterOrArtistNameMismatchIsReviewedRatherThanMerged() {
        var f=new Fixture();var service=service(f);
        var input=new ImportManifest("NON_COMMERCIAL_DEVELOPMENT",List.of(new ArtistInput(f.a,"다른 동명 아티스트",List.of())),List.of(f.input(f.r,"봄 & 여름? 🎵 - Remaster",List.of(),null)));
        var report=service.execute(service.prepare(input),true);
        assertThat(report.inserts()).isZero();assertThat(report.reviews()).extracting(CatalogImportService.Review::code).contains("NAME_REVIEW_REQUIRED","RECORDING_IDENTITY_REVIEW_REQUIRED");
    }
    @Test void ext06MissingMbidAndUnreviewedCreditsCannotCreateSyntheticRecords() {
        var f=new Fixture();var service=service(f);
        var bad=new RecordingInput(null,"missing",List.of(),null,List.of(),null,null);
        var input=new ImportManifest("NON_COMMERCIAL_DEVELOPMENT",List.of(new ArtistInput(null,"missing",List.of())),List.of(bad));
        var report=service.execute(service.prepare(input),true);assertThat(report.inserts()).isZero();assertThat(report.reviews()).hasSize(2);assertThat(f.requests.get()).isZero();
    }
    @Test void ext07OnlyReviewedExistingGenreIsLinkedAndProviderGenresAreIgnored() {
        var f=new Fixture();var genre=tags.saveAndFlush(new TasteTag(UUID.randomUUID(),"Genre "+UUID.randomUUID(),TagType.GENRE,true));
        var mood=tags.saveAndFlush(new TasteTag(UUID.randomUUID(),"Mood "+UUID.randomUUID(),TagType.MOOD,true));
        var reviews=List.of(new GenreReview(genre.getId(),"MANUAL_REVIEW",null,null,false,REVIEW),new GenreReview(mood.getId(),"MANUAL_REVIEW",null,null,false,REVIEW),new GenreReview(genre.getId(),"MUSICBRAINZ_SUPPLEMENTARY",null,null,false,REVIEW));
        var input=new ImportManifest("NON_COMMERCIAL_DEVELOPMENT",List.of(new ArtistInput(f.a,"한글 & Artist",reviews)),List.of(f.input()));
        var service=service(f);var report=service.execute(service.prepare(input),true);
        UUID artist=artists.findBySourceAndExternalId("MUSICBRAINZ",f.a.toString()).orElseThrow().getId();
        assertThat(jdbc.queryForList("select tag_id from artist_genres where artist_id=?",UUID.class,artist)).containsExactly(genre.getId());
        assertThat(report.reviews()).filteredOn(r->r.code().equals("GENRE_RIGHTS_OR_TYPE_REVIEW_REQUIRED")).hasSize(2);
        assertThat(jdbc.queryForObject("select count(*) from taste_tags where name='FORBIDDEN_AUTO_IMPORT'",Integer.class)).isZero();
    }
    @Test void ext08MissingRightsStoresNullWithoutRequestingArtwork() {
        var f=new Fixture();var review=new ArtworkReview("COVER_ART_ARCHIVE",f.release,null,"https://covers.example.test/front-250.jpg",null);
        var input=new ImportManifest("NON_COMMERCIAL_DEVELOPMENT",List.of(),List.of(f.input(f.r,"봄 & 여름? 🎵",List.of(),review)));
        var service=service(f);var report=service.execute(service.prepare(input),true);
        assertThat(tracks.findBySourceAndExternalId("MUSICBRAINZ",f.r.toString()).orElseThrow().getArtworkUrl()).isNull();
        assertThat(f.requests.get()).isEqualTo(1);assertThat(report.reviews()).extracting(CatalogImportService.Review::code).contains("ARTWORK_RIGHTS_REVIEW_REQUIRED");
    }
    @Test void ext08ReviewedCoverSurvivesMapperAndRepeatImportWithoutDuplicateStorage() {
        var f=new Fixture();f.responses.put("/release/"+f.release,new ProviderHttp.Response(200,Map.of(),"{\"release\":\"https://musicbrainz.org/release/"+f.release+"\",\"images\":[{\"front\":true,\"thumbnails\":{\"250\":\"https://covers.example.test/front-250.jpg\"}}]}"));
        var cover=new ArtworkReview("COVER_ART_ARCHIVE",f.release,null,"https://covers.example.test/front-250.jpg",REVIEW);
        var value=f.input(f.r,"봄 & 여름? 🎵",List.of(),cover);
        var input=new ImportManifest("NON_COMMERCIAL_DEVELOPMENT",List.of(),List.of(new RecordingInput(value.mbid(),value.expectedTitle(),value.credits(),value.creditsApproval(),value.genres(),value.artwork(),new LinkReview("https://open.spotify.com/track/reviewed",REVIEW))));
        var service=service(f);service.execute(service.prepare(input),true);
        var stored=tracks.findBySourceAndExternalId("MUSICBRAINZ",f.r.toString()).orElseThrow();
        new TransactionTemplate(transactions).executeWithoutResult(status->{var dto=catalogMapper.track(stored);assertThat(dto.artworkUrl()).isEqualTo("https://covers.example.test/front-250.jpg");assertThat(dto.externalUrl()).isEqualTo("https://open.spotify.com/track/reviewed");});
        assertThat(service.execute(service.prepare(input),true).inserts()).isZero();
    }
    @Test void ext05DatabaseFailureRollsBackEveryCatalogWrite() {
        var f=new Fixture();var broken=mock(TrackArtistRepository.class);var calls=new AtomicInteger();
        when(broken.existsById(any())).thenAnswer(invocation->{calls.incrementAndGet();jdbc.execute("select 1/0");return false;});
        var service=service(f,broken);var plan=service.prepare(f.manifest());
        assertThatThrownBy(()->service.execute(plan,true)).isInstanceOf(DataAccessException.class);
        assertThat(calls.get()).isEqualTo(1);assertThat(artists.findBySourceAndExternalId("MUSICBRAINZ",f.a.toString())).isEmpty();assertThat(tracks.findBySourceAndExternalId("MUSICBRAINZ",f.r.toString())).isEmpty();
    }
    @Test void ext03ProviderFailurePreventsAnyApplyEvenIfAnArtistWasFetched() {
        var f=new Fixture();f.responses.put("/ws/2/recording/"+f.r,new ProviderHttp.Response(503,Map.of(),"not logged"));
        var service=service(f);var plan=service.prepare(f.manifest());assertThat(plan.providerFailure()).isTrue();
        assertThatThrownBy(()->service.execute(plan,true)).hasMessage("IMPORT_PROVIDER_FAILURE_NO_WRITES");
        assertThat(artists.findBySourceAndExternalId("MUSICBRAINZ",f.a.toString())).isEmpty();
    }
    @Test void ext05ExistingV1IndexesProtectConcurrentExternalIdentitiesAndAllowNullIds() {
        var f=new Fixture();var service=service(f);service.execute(service.prepare(f.manifest()),true);
        assertThatThrownBy(()->jdbc.update("insert into artists(id,name,source,external_id) values (?,'duplicate','MUSICBRAINZ',?)",UUID.randomUUID(),f.a.toString())).isInstanceOf(DataAccessException.class);
        assertThatThrownBy(()->jdbc.update("insert into tracks(id,title,source,external_id) values (?,'duplicate','MUSICBRAINZ',?)",UUID.randomUUID(),f.r.toString())).isInstanceOf(DataAccessException.class);
        jdbc.update("insert into artists(id,name,source) values (?,'local','TEST'),(?,'local','TEST')",UUID.randomUUID(),UUID.randomUUID());
        assertThat(jdbc.queryForObject("select count(*) from tracks where source='MUSICBRAINZ' and external_id=?",Integer.class,f.r.toString())).isEqualTo(1);
    }
    @Test void ext05ReadOnlyAuditReportsLegacyDuplicatesWithoutDeletingThem() throws Exception {
        String sql=Files.readString(Path.of("catalog/audit-duplicates.sql"));
        UUID a=UUID.randomUUID(),b=UUID.randomUUID();String external="duplicate-"+UUID.randomUUID();
        new TransactionTemplate(transactions).executeWithoutResult(status->{
            // Only this rollback-only test transaction simulates a legacy DB without its V1 index.
            jdbc.execute("drop index uq_artist_external");
            jdbc.update("insert into artists(id,name,source,external_id) values (?,'one','TEST',?),(?,'two','TEST',?)",a,external,b,external);
            assertThat(jdbc.queryForList(sql)).anySatisfy(row->{assertThat(row.get("external_id")).isEqualTo(external);assertThat(((Number)row.get("copies")).intValue()).isEqualTo(2);});
            assertThat(jdbc.queryForObject("select count(*) from artists where external_id=?",Integer.class,external)).isEqualTo(2);
            status.setRollbackOnly();
        });
        assertThat(jdbc.queryForObject("select count(*) from pg_indexes where schemaname='public' and indexname in ('uq_artist_external','uq_track_external')",Integer.class)).isEqualTo(2);
    }
    @Test void ext05ConcurrentAppliesCreateOneCatalogIdentityAndNoDuplicateRelations() throws Exception {
        var f=new Fixture();var service=service(f);var plan=service.prepare(f.manifest());
        var ready=new java.util.concurrent.CountDownLatch(1);
        try(var workers=java.util.concurrent.Executors.newFixedThreadPool(2)) {
            java.util.concurrent.Callable<CatalogImportService.Report> action=()->{ready.await();return service.execute(plan,true);};
            var first=workers.submit(action);var second=workers.submit(action);ready.countDown();
            var reports=List.of(first.get(15,java.util.concurrent.TimeUnit.SECONDS),second.get(15,java.util.concurrent.TimeUnit.SECONDS));
            assertThat(reports).extracting(CatalogImportService.Report::inserts).containsExactlyInAnyOrder(3,0);
            assertThat(reports).extracting(CatalogImportService.Report::relationshipInserts).containsExactlyInAnyOrder(2,0);
        }
        UUID id=tracks.findBySourceAndExternalId("MUSICBRAINZ",f.r.toString()).orElseThrow().getId();
        assertThat(jdbc.queryForObject("select count(*) from track_artists where track_id=?",Integer.class,id)).isEqualTo(2);
    }
    @Test void ext07DryRunReportsOnlyNewReviewedRelationshipsAndRepeatIsANoop() {
        var f=new Fixture();var service=service(f);service.execute(service.prepare(f.manifest()),true);
        var genre=tags.saveAndFlush(new TasteTag(UUID.randomUUID(),"Reviewed "+UUID.randomUUID(),TagType.GENRE,true));
        var input=new ImportManifest("NON_COMMERCIAL_DEVELOPMENT",List.of(new ArtistInput(f.a,"한글 & Artist",List.of(new GenreReview(genre.getId(),"MANUAL_REVIEW",null,null,false,REVIEW)))),List.of(f.input()));
        var plan=service.prepare(input);assertThat(service.execute(plan,false).relationshipInserts()).isEqualTo(1);
        UUID id=artists.findBySourceAndExternalId("MUSICBRAINZ",f.a.toString()).orElseThrow().getId();
        assertThat(jdbc.queryForObject("select count(*) from artist_genres where artist_id=?",Integer.class,id)).isZero();
        assertThat(service.execute(plan,true).relationshipInserts()).isEqualTo(1);
        assertThat(service.execute(plan,true).relationshipInserts()).isZero();
    }
    @Test void ext04RealNonWebCliDefaultsToDryRunAndDoesNotMigrate() throws Exception {
        Path file=temp.resolve("empty.json");Files.writeString(file,"{\"usage\":\"NON_COMMERCIAL_DEVELOPMENT\",\"artists\":[],\"recordings\":[]}");
        int migrations=jdbc.queryForObject("select count(*) from flyway_schema_history",Integer.class);
        String old=System.getProperty("spring.profiles.active");System.setProperty("spring.profiles.active","test");
        var out=new ByteArrayOutputStream();var err=new ByteArrayOutputStream();
        try {assertThat(CatalogImportCli.run(new String[]{"--manifest",file.toString()},new PrintStream(out),new PrintStream(err))).as(err.toString()).isZero();}
        finally {if(old==null)System.clearProperty("spring.profiles.active");else System.setProperty("spring.profiles.active",old);}
        assertThat(out.toString()).contains("\"applied\":false","\"inserts\":0");assertThat(jdbc.queryForObject("select count(*) from flyway_schema_history",Integer.class)).isEqualTo(migrations);
    }
    @Test void ext04CliReportsDisabledProviderFailureWithoutApplyingPartialData() throws Exception {
        var f=new Fixture();Path file=temp.resolve("disabled.json");Files.writeString(file,mapper.writeValueAsString(f.manifest()));
        String oldProfile=System.getProperty("spring.profiles.active"),oldEnabled=System.getProperty("app.musicbrainz.enabled");
        System.setProperty("spring.profiles.active","test");System.setProperty("app.musicbrainz.enabled","false");
        var out=new ByteArrayOutputStream();var err=new ByteArrayOutputStream();
        try {assertThat(CatalogImportCli.run(new String[]{"--manifest",file.toString(),"--apply"},new PrintStream(out),new PrintStream(err))).isEqualTo(2);}
        finally {
            if(oldProfile==null)System.clearProperty("spring.profiles.active");else System.setProperty("spring.profiles.active",oldProfile);
            if(oldEnabled==null)System.clearProperty("app.musicbrainz.enabled");else System.setProperty("app.musicbrainz.enabled",oldEnabled);
        }
        assertThat(out.toString()).contains("\"applied\":false","MUSICBRAINZ_DISABLED");assertThat(err.toString()).contains("IMPORT_PROVIDER_FAILURE_NO_WRITES");
        assertThat(artists.findBySourceAndExternalId("MUSICBRAINZ",f.a.toString())).isEmpty();
    }
}
