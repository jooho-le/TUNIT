package com.tunit.foundation;

import com.tunit.music.SafeCatalogLinks;
import com.tunit.music.importing.*;
import java.io.IOException;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.atomic.*;
import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.*;

class ExternalMusicProviderTest {
    static final String AGENT="TUNIT/0.1 (https://github.com/jooho-le/TUNIT)";
    static final UUID A=UUID.fromString("10000000-0000-4000-8000-000000000001"), R=UUID.fromString("20000000-0000-4000-8000-000000000001"),
        RELEASE=UUID.fromString("30000000-0000-4000-8000-000000000001"), GROUP=UUID.fromString("40000000-0000-4000-8000-000000000001");
    static String fixture(String file) throws Exception {try(var in=ExternalMusicProviderTest.class.getResourceAsStream("/external-music/"+file+".json")){return new String(in.readAllBytes(),StandardCharsets.UTF_8);}}
    static ProviderHttp.Response response(int status,String body){return new ProviderHttp.Response(status,Map.of(),body);}
    static ProviderHttp fake(ProviderHttp.Exchange exchange){var time=new AtomicLong();return new ProviderHttp(exchange,time::addAndGet,time::get);}
    static ImportManifest.Approval approved(){return new ImportManifest.Approval(true,"test reviewer","test fixture rights record",Instant.parse("2026-01-01T00:00:00Z"));}
    static MusicBrainzClient.RecordingData recording(){return new MusicBrainzClient.RecordingData(R,"fixture",List.of(new MusicBrainzClient.ArtistData(A,"fixture")),Set.of(RELEASE),Set.of(GROUP),Map.of(RELEASE,GROUP));}
    static ImportManifest.ArtworkReview cover(ImportManifest.Approval approval){return new ImportManifest.ArtworkReview("COVER_ART_ARCHIVE",RELEASE,null,"https://covers.example.test/front-250.jpg",approval);}

    @Test void ext01MapsCoreFixtureAndDistinctReleaseIdsWithoutImportingGenres() throws Exception {
        var artist=fixture("artist");var track=fixture("recording");
        var client=new MusicBrainzClient(fake((uri,agent)->response(200,uri.getPath().contains("/artist/")?artist:track)),true,AGENT);
        assertThat(client.artist(A).name()).isEqualTo("한글 아티스트 & Band");
        var data=client.recording(R);
        assertThat(data.title()).isEqualTo("봄 & 여름? (Live)");assertThat(data.credits()).hasSize(2);
        assertThat(data.releaseGroupByRelease()).containsEntry(RELEASE,GROUP);assertThat(data.releases()).doesNotContain(R);
    }
    @Test void ext02DoesNotAcceptProviderIdentityMismatchOrMissingCredits() {
        var client=new MusicBrainzClient(fake((uri,agent)->response(200,"{\"id\":\""+UUID.randomUUID()+"\",\"name\":\"same name\"}")),true,AGENT);
        assertThatThrownBy(()->client.artist(A)).hasMessage("PROVIDER_ID_MISMATCH");
        var empty=new MusicBrainzClient(fake((uri,agent)->response(200,"{\"id\":\""+R+"\",\"title\":\"same title\"}")),true,AGENT);
        assertThatThrownBy(()->empty.recording(R)).hasMessage("RECORDING_CREDITS_REVIEW_REQUIRED");
    }
    @Test void ext03IdentifiesClientAndLimitsRetriesAndEveryRequest() {
        var time=new AtomicLong();List<Long> calls=new ArrayList<>();var count=new AtomicInteger();
        var http=new ProviderHttp((uri,agent)->{assertThat(agent).isEqualTo(AGENT);calls.add(time.get());int n=count.incrementAndGet();if(n==1)return response(503,"");if(n==2)throw new IOException("not printed");return response(200,"{}");},time::addAndGet,time::get);
        http.get(URI.create("https://musicbrainz.org/ws/2/artist/"+A),AGENT);
        http.get(URI.create("https://musicbrainz.org/ws/2/artist/"+A),AGENT);
        assertThat(calls).hasSize(4);for(int i=1;i<calls.size();i++)assertThat(calls.get(i)-calls.get(i-1)).isGreaterThanOrEqualTo(1100);
        var attempts=new AtomicInteger();
        assertThatThrownBy(()->fake((uri,agent)->{attempts.incrementAndGet();return response(503,"private body");}).get(URI.create("https://musicbrainz.org/ws/2/artist/"+A),AGENT)).hasMessage("PROVIDER_UNAVAILABLE");
        assertThat(attempts.get()).isEqualTo(3);
    }
    @Test void ext03DisabledAndPlaceholderContactNeverReachNetwork() {
        var calls=new AtomicInteger();var http=fake((uri,agent)->{calls.incrementAndGet();return response(200,"{}");});
        assertThatThrownBy(()->new MusicBrainzClient(http,false,AGENT).artist(A)).hasMessage("MUSICBRAINZ_DISABLED");
        for(String agent:List.of("","Java/21","TUNIT/0.1 (REAL-CONTACT-EMAIL-OR-URL)","TUNIT/0.1 (https://example.test)","TUNIT/0.1 (https://)","TUNIT/0.1 (not@contact)"))
            assertThatThrownBy(()->new MusicBrainzClient(http,true,agent).artist(A)).hasMessage("MUSICBRAINZ_CONTACT_REQUIRED");
        assertThat(calls.get()).isZero();
    }
    @Test void ext08UnapprovedArtworkOrRecordingUsedAsReleaseMakesNoRequest() {
        var calls=new AtomicInteger();var http=fake((uri,agent)->{calls.incrementAndGet();return response(200,"{}");});
        var resolver=new ArtworkResolver(http,new MusicBrainzClient(http,true,AGENT),new SafeCatalogLinks("","covers.example.test"),false,"123");
        List<String> review=new ArrayList<>();
        assertThat(resolver.resolve(cover(null),recording(),review::add)).isNull();
        assertThat(resolver.resolve(new ImportManifest.ArtworkReview("COVER_ART_ARCHIVE",R,null,"https://covers.example.test/front-250.jpg",approved()),recording(),review::add)).isNull();
        assertThat(calls.get()).isZero();assertThat(review).contains("ARTWORK_RIGHTS_REVIEW_REQUIRED","ARTWORK_RELEASE_MISMATCH");
    }
    @Test void ext08Metadata404AndNonAllowlistedThumbnailUseNoArtwork() {
        var http=fake((uri,agent)->response(404,""));List<String> review=new ArrayList<>();
        var resolver=new ArtworkResolver(http,new MusicBrainzClient(http,true,AGENT),new SafeCatalogLinks("","covers.example.test"),false,"123");
        assertThat(resolver.resolve(cover(approved()),recording(),review::add)).isNull();assertThat(review).contains("ARTWORK_NOT_FOUND");
        var blocked=new ArtworkResolver(http,new MusicBrainzClient(http,true,AGENT),new SafeCatalogLinks("",""),false,"123");
        assertThat(blocked.resolve(cover(approved()),recording(),review::add)).isNull();assertThat(review).contains("ARTWORK_HOST_REVIEW_REQUIRED");
    }
    @Test void ext08OnlyReviewedExactReleaseAndFrontThumbnailCanBeStored() {
        String body="{\"release\":\"https://musicbrainz.org/release/"+RELEASE+"\",\"images\":[{\"front\":true,\"approved\":false,\"thumbnails\":{\"250\":\"https://covers.example.test/front-250.jpg\"}}]}";
        var http=fake((uri,agent)->{assertThat(uri.getPath()).isEqualTo("/release/"+RELEASE);return response(200,body);});
        var resolver=new ArtworkResolver(http,new MusicBrainzClient(http,true,AGENT),new SafeCatalogLinks("","covers.example.test"),false,"123");
        assertThat(resolver.resolve(cover(approved()),recording(),s->{})).isEqualTo("https://covers.example.test/front-250.jpg");
        // CAA's community 'approved' field neither grants nor replaces the separate manifest rights gate.
    }
    @Test void ext09AudioDbOffNeverFetchesAnd429WaitsWithBoundedRetry() {
        var time=new AtomicLong();var calls=new AtomicInteger();List<Long> waits=new ArrayList<>();
        var http=new ProviderHttp((uri,agent)->calls.incrementAndGet()==1?response(429,""):response(200,"{\"album\":null}"),ms->{waits.add(ms);time.addAndGet(ms);},time::get);
        var music=new MusicBrainzClient(http,true,AGENT);
        var review=new ImportManifest.ArtworkReview("THEAUDIODB",RELEASE,GROUP,"https://covers.example.test/front-250.jpg",approved());
        List<String> warnings=new ArrayList<>();
        assertThat(new ArtworkResolver(http,music,new SafeCatalogLinks("","covers.example.test"),false,"123").resolve(review,recording(),warnings::add)).isNull();
        assertThat(calls.get()).isZero();
        assertThat(new ArtworkResolver(http,music,new SafeCatalogLinks("","covers.example.test"),true,"123").resolve(review,recording(),warnings::add)).isNull();
        assertThat(calls.get()).isEqualTo(2);assertThat(waits).contains(60_000L);assertThat(warnings).contains("THEAUDIODB_DISABLED","ARTWORK_CANDIDATE_REVIEW_REQUIRED");
    }
    @Test void ext09UnknownHostAndRedirectAreRejectedWithoutFollowing() {
        var calls=new AtomicInteger();var http=fake((uri,agent)->{calls.incrementAndGet();return new ProviderHttp.Response(302,Map.of("Location",List.of("https://private.example.test/secret")),"");});
        assertThatThrownBy(()->http.get(URI.create("https://musicbrainz.org.evil.test/ws/2/artist"),AGENT)).hasMessage("PROVIDER_HOST_REJECTED");
        assertThat(calls.get()).isZero();
        assertThatThrownBy(()->http.get(URI.create("https://musicbrainz.org/ws/2/artist"),AGENT)).hasMessage("PROVIDER_HTTP_ERROR");assertThat(calls.get()).isEqualTo(1);
    }
    @Test void ext09AudioDbRequiresExactReleaseGroupArtistAndReviewedThumbnail() {
        String data="{\"album\":[{\"strMusicBrainzID\":\""+GROUP+"\",\"strMusicBrainzArtistID\":\""+A+"\",\"strAlbumThumb\":\"https://covers.example.test/front-250.jpg\"}]}";
        var http=fake((uri,agent)->response(200,data));
        var resolver=new ArtworkResolver(http,new MusicBrainzClient(http,true,AGENT),new SafeCatalogLinks("","covers.example.test"),true,"123");
        var review=new ImportManifest.ArtworkReview("THEAUDIODB",RELEASE,GROUP,"https://covers.example.test/front-250.jpg",approved());
        assertThat(resolver.resolve(review,recording(),s->{})).isEqualTo(review.approvedUrl());
        var wrong=new ImportManifest.ArtworkReview("THEAUDIODB",RELEASE,UUID.randomUUID(),review.approvedUrl(),approved());
        assertThat(resolver.resolve(wrong,recording(),s->{})).isNull();
    }
    @Test void ext03ClosingDrainsTheRateSlotBeforeTheCliLockIsReleased() {
        var time=new AtomicLong();var http=new ProviderHttp((uri,agent)->response(200,"{}"),time::addAndGet,time::get);
        http.get(URI.create("https://musicbrainz.org/ws/2/artist"),AGENT);http.close();
        assertThat(time.get()).isEqualTo(1100);
    }
    @Test void ext04CliNeverEchoesMalformedManifestOrUnknownArguments() throws Exception {
        var out=new java.io.ByteArrayOutputStream();var err=new java.io.ByteArrayOutputStream();
        assertThat(CatalogImportCli.run(new String[]{"--unknown","fixture-secret-never-print"},new java.io.PrintStream(out),new java.io.PrintStream(err))).isEqualTo(2);
        assertThat(out.toString()+err).doesNotContain("fixture-secret-never-print");
        var file=java.nio.file.Files.createTempFile("tunit-import-invalid-",".json");
        try {
            java.nio.file.Files.writeString(file,"{\"usage\":\"NON_COMMERCIAL_DEVELOPMENT\",\"secret\":\"fixture-secret-never-print\"}");
            assertThat(CatalogImportCli.run(new String[]{"--manifest",file.toString()},new java.io.PrintStream(out),new java.io.PrintStream(err))).isEqualTo(2);
            assertThat(out.toString()+err).doesNotContain("fixture-secret-never-print");
        } finally {java.nio.file.Files.deleteIfExists(file);}
    }
}
