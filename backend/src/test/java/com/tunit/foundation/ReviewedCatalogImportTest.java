package com.tunit.foundation;

import com.tunit.music.*;
import com.tunit.music.importing.*;
import com.tunit.taste.*;
import jakarta.persistence.EntityManager;
import java.io.*;
import java.nio.file.*;
import java.time.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataAccessException;
import org.springframework.transaction.PlatformTransactionManager;
import static com.tunit.music.importing.ImportManifest.*;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

class ReviewedCatalogImportTest extends FoundationIntegrationTest {
    @Autowired CatalogWriter writer;
    @Autowired ArtistRepository artists;
    @Autowired TrackRepository tracks;
    @Autowired TrackArtistRepository credits;
    @Autowired TasteTagRepository tags;
    @Autowired ArtistGenreRepository artistGenres;
    @Autowired TrackGenreRepository trackGenres;
    @Autowired EntityManager em;
    @Autowired PlatformTransactionManager transactions;
    @TempDir Path temp;
    static final Approval APPROVED=new Approval(true,"fixture reviewer","fixture-only reviewed source",Instant.parse("2026-01-01T00:00:00Z"));
    static final class Fixture {
        final String a="artist-"+UUID.randomUUID(),r="track-"+UUID.randomUUID();
        final UUID artistId=UUID.randomUUID(),trackId=UUID.randomUUID();
        final AtomicInteger requests=new AtomicInteger();
        ReviewedCatalogAdapter adapter(){
            var time=new AtomicLong();var http=new ProviderHttp((uri,agent)->{requests.incrementAndGet();throw new IOException("offline fixture must not call any provider");},time::addAndGet,time::get);
            return new ReviewedCatalogAdapter(new SafeCatalogLinks("open.spotify.com","covers.example.test"),new AudioDbClient(http,true,"123",ProviderDiagnosticsTest.AGENT));
        }
        ReviewedCatalogManifest manifest(){return new ReviewedCatalogManifest("NON_COMMERCIAL_DEVELOPMENT","MANUAL_REVIEWED",List.of(artist(null,List.of())),List.of(track(null,List.of(),true,APPROVED)));}
        ReviewedCatalogManifest.ArtistInput artist(CatalogData.Reuse reuse,List<GenreReview> genres){return new ReviewedCatalogManifest.ArtistInput(a,reuse==null?artistId:reuse.internalId(),"한글 Artist",APPROVED,genres,reuse);}
        ReviewedCatalogManifest.TrackInput track(CatalogData.Reuse reuse,List<GenreReview> genres,boolean complete,Approval approval){return new ReviewedCatalogManifest.TrackInput(r,reuse==null?trackId:reuse.internalId(),"Same song","Original studio album 2020","album-2020",complete,List.of(new ReviewedCatalogManifest.CreditInput(a,"한글 Artist",ArtistRole.PRIMARY)),approval,genres,null,null,reuse);}
    }
    @Test void offlineDryRunAndTwoAppliesPreserveInternalIdsPreferencesAndMakeZeroRequests() {
        var f=new Fixture();var plan=f.adapter().prepare(f.manifest());int migrations=jdbc.queryForObject("select count(*) from flyway_schema_history",Integer.class);
        assertThat(writer.execute(plan,false).inserts()).isEqualTo(2);assertThat(tracks.existsById(f.trackId)).isFalse();
        assertThat(writer.execute(plan,true).inserts()).isEqualTo(2);var user=user("test-only-password");
        jdbc.update("insert into user_tracks(user_id,track_id,weight) values (?,?,3)",user.getId(),f.trackId);
        jdbc.update("insert into user_artists(user_id,artist_id,weight) values (?,?,2)",user.getId(),f.artistId);
        var repeated=writer.execute(f.adapter().prepare(f.manifest()),true);
        assertThat(repeated.inserts()).isZero();assertThat(repeated.updates()).isZero();assertThat(repeated.relationshipInserts()).isZero();
        assertThat(jdbc.queryForObject("select weight from user_tracks where user_id=? and track_id=?",Integer.class,user.getId(),f.trackId)).isEqualTo(3);
        assertThat(jdbc.queryForObject("select weight from user_artists where user_id=? and artist_id=?",Integer.class,user.getId(),f.artistId)).isEqualTo(2);
        assertThat(jdbc.queryForObject("select count(*) from flyway_schema_history",Integer.class)).isEqualTo(migrations);assertThat(f.requests.get()).isZero();
    }
    @Test void missingReviewVersionOrCompleteCreditsNeverCreatesATrack() {
        var f=new Fixture();var input=new ReviewedCatalogManifest("NON_COMMERCIAL_DEVELOPMENT","MANUAL_REVIEWED",List.of(f.artist(null,List.of())),List.of(f.track(null,List.of(),false,APPROVED)));
        var report=writer.execute(f.adapter().prepare(input),true);
        assertThat(tracks.existsById(f.trackId)).isFalse();assertThat(report.reviews()).extracting(CatalogImportService.Review::code).contains("TRACK_VERSION_OR_CREDITS_REVIEW_REQUIRED");assertThat(f.requests.get()).isZero();
        var unapproved=new ReviewedCatalogManifest("NON_COMMERCIAL_DEVELOPMENT","MANUAL_REVIEWED",input.artists(),List.of(f.track(null,List.of(),true,null)));
        assertThat(f.adapter().prepare(unapproved).tracks()).isEmpty();
    }
    @Test void requestedUuidCollisionDoesNotOverwriteAnotherSourceOrWriteAnyNewArtist() {
        var f=new Fixture();tracks.saveAndFlush(new Track(f.trackId,"Existing","MUSICBRAINZ",UUID.randomUUID().toString(),null,null,Instant.now()));
        assertThatThrownBy(()->writer.execute(f.adapter().prepare(f.manifest()),true)).hasMessage("CATALOG_IDENTITY_CONFLICT_NO_WRITES");
        assertThat(artists.existsById(f.artistId)).isFalse();assertThat(tracks.findById(f.trackId).orElseThrow().getSource()).isEqualTo("MUSICBRAINZ");
    }
    @Test void explicitReviewedReuseKeepsMusicBrainzIdentityAndUserForeignKeys() {
        var f=new Fixture();String a=UUID.randomUUID().toString(),r=UUID.randomUUID().toString();
        var artist=artists.saveAndFlush(new Artist(f.artistId,"한글 Artist","MUSICBRAINZ",a));var track=tracks.saveAndFlush(new Track(f.trackId,"Same song","MUSICBRAINZ",r,null,null,Instant.now()));credits.saveAndFlush(new TrackArtist(track,artist,ArtistRole.PRIMARY));
        var user=user("test-only-password");jdbc.update("insert into user_tracks(user_id,track_id) values (?,?)",user.getId(),f.trackId);
        var input=new ReviewedCatalogManifest("NON_COMMERCIAL_DEVELOPMENT","MANUAL_REVIEWED",List.of(f.artist(new CatalogData.Reuse("MUSICBRAINZ",a,f.artistId,APPROVED),List.of())),List.of(f.track(new CatalogData.Reuse("MUSICBRAINZ",r,f.trackId,APPROVED),List.of(),true,APPROVED)));
        var report=writer.execute(f.adapter().prepare(input),true);
        assertThat(report.inserts()).isZero();assertThat(report.relationshipInserts()).isZero();assertThat(tracks.findById(f.trackId).orElseThrow().getExternalId()).isEqualTo(r);
        assertThat(tracks.findBySourceAndExternalId("MANUAL_REVIEWED",f.r)).isEmpty();assertThat(jdbc.queryForObject("select count(*) from user_tracks where user_id=? and track_id=?",Integer.class,user.getId(),f.trackId)).isEqualTo(1);
        var wrong=new ReviewedCatalogManifest("NON_COMMERCIAL_DEVELOPMENT","MANUAL_REVIEWED",List.of(f.artist(new CatalogData.Reuse("MUSICBRAINZ",UUID.randomUUID().toString(),f.artistId,APPROVED),List.of())),input.tracks());
        assertThatThrownBy(()->writer.execute(f.adapter().prepare(wrong),true)).hasMessage("CATALOG_IDENTITY_CONFLICT_NO_WRITES");
    }
    @Test void genresRequireApprovedExistingGenreAndUnreviewedImagesRemainNull() {
        var f=new Fixture();var genre=tags.saveAndFlush(new TasteTag(UUID.randomUUID(),"Manual Genre "+UUID.randomUUID(),TagType.GENRE,true));var mood=tags.saveAndFlush(new TasteTag(UUID.randomUUID(),"Manual Mood "+UUID.randomUUID(),TagType.MOOD,true));
        var genres=List.of(new GenreReview(genre.getId(),"MANUAL_REVIEW",null,null,false,APPROVED),new GenreReview(mood.getId(),"MANUAL_REVIEW",null,null,false,APPROVED));
        var original=f.track(null,genres,true,APPROVED);
        var track=new ReviewedCatalogManifest.TrackInput(original.externalId(),original.internalId(),original.title(),original.version(),original.albumId(),true,original.credits(),APPROVED,genres,new ReviewedCatalogManifest.ImageReview("https://covers.example.test/front.jpg",original.albumId(),null),null,null);
        var input=new ReviewedCatalogManifest("NON_COMMERCIAL_DEVELOPMENT","MANUAL_REVIEWED",List.of(f.artist(null,List.of())),List.of(track));var result=writer.execute(f.adapter().prepare(input),true);
        assertThat(tracks.findById(f.trackId).orElseThrow().getArtworkUrl()).isNull();assertThat(jdbc.queryForList("select tag_id from track_genres where track_id=?",UUID.class,f.trackId)).containsExactly(genre.getId());
        assertThat(result.reviews()).extracting(CatalogImportService.Review::code).contains("ARTWORK_RIGHTS_OR_ALBUM_REVIEW_REQUIRED","GENRE_RIGHTS_OR_TYPE_REVIEW_REQUIRED");assertThat(f.requests.get()).isZero();
    }
    @Test void providerSwitchWithSameTitleKeepsSeparateSourceIdentitiesWithoutAutomaticMerging() {
        var f=new Fixture();writer.execute(f.adapter().prepare(f.manifest()),true);var second=new Fixture();writer.execute(second.adapter().prepare(second.manifest()),true);
        assertThat(tracks.findById(f.trackId)).isPresent();assertThat(tracks.findById(second.trackId)).isPresent();assertThat(f.trackId).isNotEqualTo(second.trackId);
    }
    @Test void audioDbMetadataUsesOwnIdsAndRequiresReviewedAlbumAndFullCredits() {
        var time=new AtomicLong();List<String> paths=new ArrayList<>();
        var http=new ProviderHttp((uri,agent)->{paths.add(uri.toString());String body=uri.getPath().endsWith("artist.php")?"{\"artists\":[{\"idArtist\":\"123456\",\"strArtist\":\"Provider Artist\"}]}":"{\"track\":[{\"idTrack\":\"98765432\",\"strTrack\":\"Provider Song\",\"idAlbum\":\"1234567\",\"idArtist\":\"123456\",\"strMusicBrainzID\":\"\",\"strGenre\":\"IGNORED\"}]}";return new ProviderHttp.Response(200,Map.of(),body);},time::addAndGet,time::get);
        var adapter=new ReviewedCatalogAdapter(new SafeCatalogLinks("",""),new AudioDbClient(http,true,"123",ProviderDiagnosticsTest.AGENT));
        UUID artist=UUID.randomUUID(),track=UUID.randomUUID();
        var input=new ReviewedCatalogManifest("NON_COMMERCIAL_DEVELOPMENT","THEAUDIODB",List.of(new ReviewedCatalogManifest.ArtistInput("123456",artist,"Provider Artist",APPROVED,List.of(),null)),List.of(new ReviewedCatalogManifest.TrackInput("98765432",track,"Provider Song","Original album version","1234567",true,List.of(new ReviewedCatalogManifest.CreditInput("123456","Provider Artist",ArtistRole.PRIMARY)),APPROVED,List.of(),null,null,null)));
        var plan=adapter.prepare(input);assertThat(plan.providerFailure()).isFalse();assertThat(plan.reviews()).isEmpty();writer.execute(plan,true);
        assertThat(tracks.findById(track).orElseThrow().getSource()).isEqualTo("THEAUDIODB");assertThat(tracks.findById(track).orElseThrow().getExternalId()).isEqualTo("98765432");assertThat(paths).hasSize(2).allMatch(p->p.startsWith("https://www.theaudiodb.com/"));assertThat(time.get()).isGreaterThanOrEqualTo(2100);
        var wrong=input.tracks().getFirst();var mismatch=new ReviewedCatalogManifest("NON_COMMERCIAL_DEVELOPMENT","THEAUDIODB",input.artists(),List.of(new ReviewedCatalogManifest.TrackInput(wrong.externalId(),track,wrong.title(),wrong.version(),"9999999",true,wrong.credits(),APPROVED,List.of(),null,null,null)));
        assertThat(adapter.prepare(mismatch).tracks()).isEmpty();
    }
    @Test void databaseFailureRollsBackAllOfflineWrites() {
        var f=new Fixture();var broken=mock(TrackArtistRepository.class);when(broken.existsById(any())).thenAnswer(invocation->{jdbc.execute("select 1/0");return false;});
        // Existing track forces the relationship check after a newly reviewed artist was persisted.
        tracks.saveAndFlush(new Track(f.trackId,"Same song","MANUAL_REVIEWED",f.r,null,null,Instant.now()));when(broken.findById_TrackId(f.trackId)).thenReturn(List.of());
        var isolated=new CatalogWriter(artists,tracks,broken,tags,artistGenres,trackGenres,em,jdbc,transactions,Clock.systemUTC());
        assertThatThrownBy(()->isolated.execute(f.adapter().prepare(f.manifest()),true)).isInstanceOf(DataAccessException.class);assertThat(artists.existsById(f.artistId)).isFalse();
    }
    @Test void concurrentOfflineAppliesAreSerializedAndCreateOneIdentity() throws Exception {
        var f=new Fixture();var plan=f.adapter().prepare(f.manifest());var pool=Executors.newFixedThreadPool(2);
        try{var tasks=pool.invokeAll(List.<Callable<CatalogImportService.Report>>of(()->writer.execute(plan,true),()->writer.execute(plan,true)));int inserts=0;for(var result:tasks)inserts+=result.get(15,TimeUnit.SECONDS).inserts();assertThat(inserts).isEqualTo(2);}finally{pool.shutdownNow();}
        assertThat(jdbc.queryForObject("select count(*) from track_artists where track_id=?",Integer.class,f.trackId)).isEqualTo(1);
    }
    @Test void realNonWebCliImportsReviewedSeedOfflineAndRepeatsWithoutDuplicates() throws Exception {
        Path seed=Path.of("catalog/manual-seed-reviewed.json");var manifest=mapper.readValue(Files.readString(seed),ReviewedCatalogManifest.class);
        assertThat(manifest.tracks()).hasSizeBetween(50,100);assertThat(manifest.artists()).hasSizeGreaterThanOrEqualTo(5);
        assertThat(manifest.tracks()).anyMatch(t->t.credits().stream().anyMatch(c->c.role()==ArtistRole.FEATURED));
        int migrations=jdbc.queryForObject("select count(*) from flyway_schema_history",Integer.class);
        String before=System.getProperty("spring.profiles.active"),beforeHosts=System.getProperty("app.catalog.artwork-hosts");System.setProperty("spring.profiles.active","test");
        try {
            var dry=runCli(seed,false);assertThat(dry).contains("\"applied\":false");
            for(var t:manifest.tracks())assertThat(tracks.existsById(t.internalId())).isFalse();
            assertThat(runCli(seed,true)).contains("\"applied\":true");assertThat(runCli(seed,true)).contains("\"inserts\":0","\"relationshipInserts\":0");
            var account=user("fixture-only-password");var artistId=manifest.artists().getFirst().internalId();var trackId=manifest.tracks().getFirst().internalId();
            jdbc.update("insert into user_artists(user_id,artist_id,weight) values (?,?,4)",account.getId(),artistId);
            jdbc.update("insert into user_tracks(user_id,track_id) values (?,?)",account.getId(),trackId);
            Path photoFile=Path.of("catalog/artist-photos-reviewed.json");var photos=mapper.readValue(Files.readString(photoFile),ReviewedCatalogManifest.class);
            System.setProperty("app.catalog.artwork-hosts","upload.wikimedia.org");
            assertThat(runCli(photoFile,false)).contains("\"applied\":false","\"inserts\":0","\"updates\":6");
            for(var a:manifest.artists())assertThat(artists.findById(a.internalId()).orElseThrow().getImageUrl()).isNull();
            assertThat(runCli(photoFile,true)).contains("\"applied\":true","\"inserts\":0","\"updates\":6","\"reviewCount\":0");
            assertThat(runCli(photoFile,true)).contains("\"inserts\":0","\"updates\":0","\"relationshipInserts\":0");
            assertThat(runCli(seed,true)).contains("\"inserts\":0","\"updates\":0","\"relationshipInserts\":0");
            for(var a:manifest.artists()) {
                var actual=artists.findById(a.internalId()).orElseThrow();var approved=photos.artists().stream().filter(p->p.internalId().equals(a.internalId())).findFirst();
                assertThat(actual.getSource()).isEqualTo("MANUAL_REVIEWED");assertThat(actual.getExternalId()).isEqualTo(a.externalId());
                assertThat(actual.getImageUrl()).isEqualTo(approved.map(p->p.image().url()).orElse(null));
            }
            assertThat(jdbc.queryForObject("select weight from user_artists where user_id=? and artist_id=?",Integer.class,account.getId(),artistId)).isEqualTo(4);
            assertThat(jdbc.queryForObject("select count(*) from user_tracks where user_id=? and track_id=?",Integer.class,account.getId(),trackId)).isEqualTo(1);
        }finally{
            if(before==null)System.clearProperty("spring.profiles.active");else System.setProperty("spring.profiles.active",before);
            if(beforeHosts==null)System.clearProperty("app.catalog.artwork-hosts");else System.setProperty("app.catalog.artwork-hosts",beforeHosts);
        }
        int missingImage=0,missingGenre=0,found=0;
        for(var t:manifest.tracks()){
            Track saved=tracks.findById(t.internalId()).orElseThrow();assertThat(saved.getSource()).isEqualTo("MANUAL_REVIEWED");assertThat(saved.getTitle()).isEqualTo(t.title());
            assertThat(jdbc.queryForObject("select count(*) from track_artists where track_id=?",Integer.class,saved.getId())).isEqualTo(t.credits().size());
            for(var c:t.credits()) {
                UUID artistId=manifest.artists().stream().filter(a->a.externalId().equals(c.artistExternalId())).findFirst().orElseThrow().internalId();
                assertThat(jdbc.queryForObject("select artist_role from track_artists where track_id=? and artist_id=?",String.class,saved.getId(),artistId)).isEqualTo(c.role().name());
            }
            if(saved.getArtworkUrl()==null)missingImage++;
            if(jdbc.queryForObject("select count(*) from track_genres where track_id=?",Integer.class,saved.getId())==0)missingGenre++;
            if(!tracks.search("%"+t.title().replace("!","!!").replace("%","!%").replace("_","!_")+"%",org.springframework.data.domain.PageRequest.of(0,50)).isEmpty())found++;
        }
        assertThat(found).isEqualTo(manifest.tracks().size());assertThat(missingImage).isEqualTo(manifest.tracks().size());assertThat(missingGenre).isEqualTo(manifest.tracks().size());
        assertThat(jdbc.queryForObject("select count(*) from flyway_schema_history",Integer.class)).isEqualTo(migrations);
        long photoCount=manifest.artists().stream().filter(a->artists.findById(a.internalId()).orElseThrow().getImageUrl()!=null).count();assertThat(photoCount).isEqualTo(6);
        Path report=Path.of("build/reports/manual-seed-quality.json");Files.createDirectories(report.getParent());Files.writeString(report,mapper.writeValueAsString(Map.of("tracks",manifest.tracks().size(),"artists",manifest.artists().size(),"artistPhotos",photoCount,"targetMinimum",50,"dbSearchFound",found,"missingArtwork",missingImage,"missingGenre",missingGenre,"externalCalls",0,"database","temporary-test-only")));
    }
    private String runCli(Path file,boolean apply){var out=new ByteArrayOutputStream();var err=new ByteArrayOutputStream();String[] args=apply?new String[]{"--manual-manifest",file.toString(),"--apply"}:new String[]{"--manual-manifest",file.toString()};assertThat(CatalogImportCli.run(args,new PrintStream(out),new PrintStream(err))).as(err.toString()).isZero();return out.toString();}
}
