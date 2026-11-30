package com.tunit.foundation;

import com.tunit.music.*;
import com.tunit.music.importing.*;
import java.io.*;
import java.nio.file.*;
import java.time.*;
import java.util.*;
import java.util.concurrent.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.PlatformTransactionManager;
import static com.tunit.music.importing.ReviewedArtworkManifest.*;
import static com.tunit.music.importing.ImportManifest.*;
import static com.tunit.music.live.LiveCatalogTypes.*;
import static org.assertj.core.api.Assertions.*;

/** Image rights/URLs below are explicit fixtures, NOT approval for a real album. */
class ArtworkEnrichmentTest extends FoundationIntegrationTest {
    @Autowired TrackRepository tracks;@Autowired ArtistRepository artists;@Autowired PlatformTransactionManager transactions;
    @TempDir Path temp;
    final SafeCatalogLinks links=new SafeCatalogLinks("","reviewed.example.test");
    final String url="https://reviewed.example.test/fixture-front.jpg";
    static final Approval FIXTURE=new Approval(true,"fixture reviewer","fixture-only permission; not a real license",Instant.parse("2026-01-01T00:00:00Z"));
    Track row(){return tracks.saveAndFlush(new Track(UUID.randomUUID(),"Fixture Song","MANUAL_REVIEWED","fixture-"+UUID.randomUUID(),"https://music.youtube.com/search?q=fixture",null,Instant.now()));}
    Rights rights(){return new Rights("APPROVED","NON_COMMERCIAL_DEVELOPMENT","EXPLICIT-PERMISSION","https://reviewed.example.test/fixture-permission","Fixture author; no real image",false,FIXTURE);}
    Album album(Track row,Rights rights,String image){return new Album("fixture-album","Fixture Album","Original fixture edition","AUTHORIZED_DIRECT","fixture-album-id",null,null,true,"https://reviewed.example.test/fixture-album",image,rights,List.of(new TrackBinding(row.getId(),row.getSource(),row.getExternalId(),row.getTitle())),List.of());}
    ReviewedArtworkManifest manifest(Album... a){return new ReviewedArtworkManifest(1,"NON_COMMERCIAL_DEVELOPMENT","fixture-only identities",List.of(a));}
    ArtworkEnrichmentService service(){return new ArtworkEnrichmentService(jdbc,transactions,links);}
    Path write(ReviewedArtworkManifest m) throws Exception {var file=temp.resolve(UUID.randomUUID()+".json");Files.writeString(file,mapper.writeValueAsString(m));return file;}
    @Test void ART01_02_03SevenAlbumsFiftyExactSeedBindingsAndZeroInventedApprovals() throws Exception {
        var m=ReviewedArtworkManifest.read(Path.of("catalog/artwork-enrichment-reviewed.json"));var seed=mapper.readValue(Files.readString(Path.of("catalog/manual-seed-reviewed.json")),ReviewedCatalogManifest.class);
        assertThat(m.albums()).hasSize(7);var bindings=m.albums().stream().flatMap(a->a.tracks().stream()).toList();assertThat(bindings).hasSize(50);
        for(var t:seed.tracks())assertThat(bindings).contains(new TrackBinding(t.internalId(),"MANUAL_REVIEWED",t.externalId(),t.title()));
        assertThat(m.albums()).allMatch(a->a.rights().approval()==null&&a.url()==null&&a.rejection(links)!=null);
    }
    @Test void ART04_05_FALL21DryRunAndTwoAppliesChangeOnlyArtworkAndPreservePreferences(){
        var t=row();var a=artists.saveAndFlush(new Artist(UUID.randomUUID(),"Fixture Artist","MANUAL_REVIEWED",UUID.randomUUID().toString()));var user=user("fixture-only-password");
        jdbc.update("insert into track_artists(track_id,artist_id,artist_role) values (?,?,'PRIMARY')",t.getId(),a.getId());jdbc.update("insert into user_tracks(user_id,track_id,weight) values (?,?,3)",user.getId(),t.getId());
        var before=jdbc.queryForMap("select id,title,source,external_id,external_url,created_at from tracks where id=?",t.getId());var input=manifest(album(t,rights(),url));
        assertThat(service().execute(input,false).updates()).isEqualTo(1);assertThat(jdbc.queryForObject("select artwork_url from tracks where id=?",String.class,t.getId())).isNull();
        assertThat(service().execute(input,true).updates()).isEqualTo(1);var repeated=service().execute(input,true);assertThat(repeated.updates()).isZero();assertThat(repeated.inserts()).isZero();
        assertThat(jdbc.queryForMap("select id,title,source,external_id,external_url,created_at from tracks where id=?",t.getId())).isEqualTo(before);
        assertThat(jdbc.queryForObject("select weight from user_tracks where user_id=? and track_id=?",Integer.class,user.getId(),t.getId())).isEqualTo(3);
        assertThat(jdbc.queryForObject("select artist_role from track_artists where track_id=? and artist_id=?",String.class,t.getId(),a.getId())).isEqualTo("PRIMARY");
    }
    @Test void ART03UnapprovedOrUnmetAttributionIsNeverApplied(){
        var t=row();for(var r:List.of(new Rights("UNREVIEWED","NON_COMMERCIAL_DEVELOPMENT",null,null,null,false,null),new Rights("APPROVED","NON_COMMERCIAL_DEVELOPMENT","license",null,"author",false,FIXTURE),new Rights("APPROVED","NON_COMMERCIAL_DEVELOPMENT","CC-BY-4.0","https://reviewed.example.test/license","author",true,FIXTURE))){
            var result=service().execute(manifest(album(t,r,url)),true);assertThat(result.updates()).isZero();assertThat(result.reviewCount()).isEqualTo(1);
        }assertThat(jdbc.queryForObject("select artwork_url from tracks where id=?",String.class,t.getId())).isNull();
    }
    @Test void ART06_FALL22OnlyExactHttpsHostsAreAllowed(){
        var t=row();for(var image:List.of("http://reviewed.example.test/front.jpg","https://reviewed.example.test.evil/front.jpg","https://user@reviewed.example.test/front.jpg","https://reviewed.example.test:444/front.jpg"))assertThat(service().execute(manifest(album(t,rights(),image)),true).updates()).isZero();
        assertThat(links.artwork(url)).isEqualTo(url);assertThat(new SafeCatalogLinks("","").artwork(url)).isNull();
    }
    @Test void ART04AnyIdentityConflictAbortsAllUpdatesBeforeDml(){
        var first=row();var second=row();var bad=new Album("other","Fixture Album","Fixture edition","AUTHORIZED_DIRECT","fixture-album",null,null,true,"https://reviewed.example.test/source",url,rights(),List.of(new TrackBinding(second.getId(),second.getSource(),second.getExternalId(),"Different recording")),List.of());
        assertThatThrownBy(()->service().execute(manifest(album(first,rights(),url),bad),true)).isInstanceOf(CatalogWriter.IdentityConflict.class);
        assertThat(jdbc.queryForObject("select artwork_url from tracks where id=?",String.class,first.getId())).isNull();
        tracks.deleteById(second.getId());assertThatThrownBy(()->service().execute(manifest(bad),true)).isInstanceOf(CatalogWriter.IdentityConflict.class);
    }
    @Test void FALL21ExistingApprovedArtworkIsNotOverwrittenOrCleared(){
        var t=row();jdbc.update("update tracks set artwork_url=? where id=?","https://reviewed.example.test/existing.jpg",t.getId());
        var r=service().execute(manifest(album(t,rights(),url)),true);assertThat(r.updates()).isZero();assertThat(r.reviews()).extracting(CatalogImportService.Review::code).contains("EXISTING_ARTWORK_PRESERVED");
        service().execute(manifest(album(t,null,null)),true);assertThat(jdbc.queryForObject("select artwork_url from tracks where id=?",String.class,t.getId())).endsWith("/existing.jpg");
    }
    @Test void FALL19RecordingReleaseAndAudioAlbumIdsAreNotInterchangeable(){
        var t=row();var release=UUID.randomUUID();var wrong=new Album("album","Fixture","Original","COVER_ART_ARCHIVE",UUID.randomUUID().toString(),release,UUID.randomUUID(),true,"https://reviewed.example.test/source",url,rights(),List.of(new TrackBinding(t.getId(),t.getSource(),t.getExternalId(),t.getTitle())),List.of());
        assertThat(service().execute(manifest(wrong),true).updates()).isZero();assertThat(wrong.rejection(links)).isEqualTo("ARTWORK_PROVIDER_ALBUM_ID_REQUIRED");
    }
    @Test void ART05ConcurrentAppliesAreSerialized() throws Exception {
        var input=manifest(album(row(),rights(),url));var pool=Executors.newFixedThreadPool(2);
        try{var results=pool.invokeAll(List.<Callable<ArtworkEnrichmentService.Report>>of(()->service().execute(input,true),()->service().execute(input,true)));assertThat(results.get(0).get().updates()+results.get(1).get().updates()).isEqualTo(1);}finally{pool.shutdownNow();}
    }
    @Test void ART07RegistryMatchesExactRecordingReleaseTitleAndVersionOnly() throws Exception {
        var recording=UUID.randomUUID().toString();var release=UUID.randomUUID();var binding=new ExternalBinding("MUSICBRAINZ",recording,release.toString(),"Fixture Song","original");
        var a=new Album("album","Fixture Album","Original","AUTHORIZED_DIRECT","fixture",release,null,true,"https://reviewed.example.test/source",url,rights(),List.of(),List.of(binding));var catalog=new ReviewedArtworkCatalog(write(manifest(a)).toString(),links);
        var c=new Candidate(Provider.MUSICBRAINZ,Kind.TRACK,recording,null,"Fixture Song",List.of(),release.toString(),"Fixture Album","original",true,null,false);assertThat(catalog.track(c)).isEqualTo(url);
        for(var mismatch:List.of(new Candidate(c.provider(),c.kind(),UUID.randomUUID().toString(),null,c.title(),c.credits(),c.albumId(),c.album(),c.version(),true,null,false),new Candidate(c.provider(),c.kind(),c.id(),null,c.title(),c.credits(),UUID.randomUUID().toString(),c.album(),c.version(),true,null,false),new Candidate(c.provider(),c.kind(),c.id(),null,c.title(),c.credits(),c.albumId(),c.album(),"remaster",true,null,false)))assertThat(catalog.track(mismatch)).isNull();
    }
    @Test void ART07AmbiguousOrCorruptRegistryFailsClosed() throws Exception {
        var release=UUID.randomUUID();String id=UUID.randomUUID().toString();var b=new ExternalBinding("MUSICBRAINZ",id,release.toString(),"Fixture","original");
        var a=new Album("a","Fixture","Original","AUTHORIZED_DIRECT","fixture",release,null,true,"https://reviewed.example.test/source",url,rights(),List.of(),List.of(b));var a2=new Album("b",a.title(),a.version(),a.provider(),a.providerAlbumId(),release,null,true,a.identityReference(),url,rights(),List.of(),List.of(b));
        var c=new Candidate(Provider.MUSICBRAINZ,Kind.TRACK,id,null,"Fixture",List.of(),release.toString(),"Fixture","original",true,null,false);
        assertThat(new ReviewedArtworkCatalog(write(manifest(a,a2)).toString(),links).track(c)).isNull();
        var file=temp.resolve("invalid.json");Files.writeString(file,"{\"untrusted\":true}");assertThat(new ReviewedArtworkCatalog(file.toString(),links).track(c)).isNull();assertThat(new ReviewedArtworkCatalog("",links).track(c)).isNull();
    }
    @Test void ART04CliRouteIsExplicitAndDefaultsToDryRun() throws Exception {
        String old=System.getProperty("spring.profiles.active"),hosts=System.getProperty("app.catalog.artwork-hosts");
        System.setProperty("spring.profiles.active","test");System.setProperty("app.catalog.artwork-hosts","reviewed.example.test");var t=row();var file=write(manifest(album(t,rights(),url)));
        try{for(boolean apply:List.of(false,true,true)){var out=new ByteArrayOutputStream();var err=new ByteArrayOutputStream();var args=apply?new String[]{"--artwork-manifest",file.toString(),"--apply"}:new String[]{"--artwork-manifest",file.toString()};assertThat(CatalogImportCli.run(args,new PrintStream(out),new PrintStream(err))).as(err.toString()).isZero();var r=mapper.readTree(out.toString());assertThat(r.path("inserts").asInt()).isZero();if(!apply)assertThat(jdbc.queryForObject("select artwork_url from tracks where id=?",String.class,t.getId())).isNull();}}
        finally{if(old==null)System.clearProperty("spring.profiles.active");else System.setProperty("spring.profiles.active",old);if(hosts==null)System.clearProperty("app.catalog.artwork-hosts");else System.setProperty("app.catalog.artwork-hosts",hosts);}
    }
    @Test void FALL18ProviderFaultsAreSeparateFromMissingRightsAndNeverBecomeApprovals(){
        var release=UUID.randomUUID();var recording=new MusicBrainzClient.RecordingData(UUID.randomUUID(),"Fixture Song",List.of(),Set.of(release),Set.of(),Map.of());
        for(String scenario:List.of("DNS","TLS","404","503","429")){
            var http=new ProviderHttp((uri,agent)->{if(scenario.equals("DNS"))throw new java.net.UnknownHostException("fixture host");if(scenario.equals("TLS"))throw new javax.net.ssl.SSLHandshakeException("fixture TLS");return new ProviderHttp.Response(Integer.parseInt(scenario),Map.of(),"");},ms->{},()->0L);
            var resolver=new ArtworkResolver(http,new MusicBrainzClient(http,true,"TUNIT/0.1 (https://github.com/jooho-le/TUNIT)"),links,false,"123");List<String> codes=new ArrayList<>();
            assertThat(resolver.resolve(new ArtworkReview("COVER_ART_ARCHIVE",release,null,url,FIXTURE),recording,codes::add)).isNull();
            assertThat(codes).contains(scenario.equals("404")?"ARTWORK_NOT_FOUND":"ARTWORK_PROVIDER_UNAVAILABLE");
            codes.clear();resolver.resolve(new ArtworkReview("COVER_ART_ARCHIVE",release,null,url,null),recording,codes::add);assertThat(codes).containsExactly("ARTWORK_RIGHTS_REVIEW_REQUIRED");
        }
    }
}
