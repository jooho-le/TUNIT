package com.tunit.music.importing;

import com.tunit.music.*;
import com.tunit.taste.*;
import jakarta.persistence.EntityManager;
import java.text.Normalizer;
import java.time.Clock;
import java.util.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import static com.tunit.music.importing.ImportManifest.*;

/** Explicit administrator calls only; network fetches finish before the DB write transaction. */
@Service
public class CatalogImportService {
    public record Review(String item, String code, String diagnostic) {
        public Review(String item, String code) { this(item,code,null); }
    }
    public record ArtistPlan(MusicBrainzClient.ArtistData data, List<GenreReview> genres, String imageUrl) {
        public ArtistPlan(MusicBrainzClient.ArtistData data,List<GenreReview> genres){this(data,genres,null);}
    }
    public record TrackPlan(MusicBrainzClient.RecordingData data, RecordingInput input, String artworkUrl, String externalUrl) {}
    public record Plan(List<ArtistPlan> artists, List<TrackPlan> tracks, List<Review> reviews, boolean providerFailure) {}
    public record Report(boolean applied, int inserts, int updates, int skips, int relationshipInserts, int reviewCount, List<Review> reviews) {}
    private final MusicBrainzClient music;
    private final ArtworkResolver artwork;
    private final SafeCatalogLinks links;
    private final CatalogWriter writer;
    public CatalogImportService(MusicBrainzClient music, ArtworkResolver artwork, SafeCatalogLinks links, ArtistRepository artists,
        TrackRepository tracks, TrackArtistRepository credits, TasteTagRepository tags, ArtistGenreRepository artistGenres,
        TrackGenreRepository trackGenres, EntityManager em, JdbcTemplate jdbc, PlatformTransactionManager transactions, Clock clock) {
        this.music=music; this.artwork=artwork; this.links=links;
        this.writer=new CatalogWriter(artists,tracks,credits,tags,artistGenres,trackGenres,em,jdbc,transactions,clock);
    }
    public Plan prepare(ImportManifest input) {
        List<Review> review=new ArrayList<>(); Map<UUID,ArtistPlan> artistPlans=new LinkedHashMap<>(); List<TrackPlan> trackPlans=new ArrayList<>();
        Set<UUID> seen=new HashSet<>(); boolean failed=false;
        for(var value:input.artists()) {
            String item="artist:"+value.mbid();
            if(value.mbid()==null || !text(value.expectedName()) || !seen.add(value.mbid())) { review.add(new Review(item,"REVIEW_REQUIRED")); continue; }
            try {
                var data=music.artist(value.mbid());
                if(!same(data.name(),value.expectedName())) { review.add(new Review(item,"NAME_REVIEW_REQUIRED")); continue; }
                String image=ArtistImageResolver.resolve(value.image(),data.mbid().toString(),null,false,links,code->review.add(new Review(item,code)));
                artistPlans.put(data.mbid(),new ArtistPlan(data,List.copyOf(list(value.genres())),image));
            } catch(ProviderHttp.Failure failure) { review.add(new Review(item,failure.code,failure.diagnostic)); failed|=!failure.code.equals("MBID_NOT_FOUND"); }
        }
        seen.clear();
        for(var value:input.recordings()) {
            String item="recording:"+value.mbid();
            if(value.mbid()==null || !text(value.expectedTitle()) || !seen.add(value.mbid()) || value.creditsApproval()==null || !value.creditsApproval().valid()) {
                review.add(new Review(item,"IDENTITY_OR_CREDITS_REVIEW_REQUIRED")); continue;
            }
            try {
                var data=music.recording(value.mbid()); var declared=list(value.credits());
                if(!same(data.title(),value.expectedTitle()) || declared.isEmpty() || declared.size()!=data.credits().size()
                    || declared.stream().anyMatch(c -> c.mbid()==null || c.role()==null || data.credits().stream().noneMatch(a -> a.mbid().equals(c.mbid()) && same(a.name(),c.expectedName())))
                    || declared.stream().map(CreditInput::mbid).distinct().count()!=declared.size()
                    || declared.stream().noneMatch(c -> c.role()==ArtistRole.PRIMARY)) { review.add(new Review(item,"RECORDING_IDENTITY_REVIEW_REQUIRED")); continue; }
                if(data.credits().stream().anyMatch(a -> artistPlans.containsKey(a.mbid()) && !same(artistPlans.get(a.mbid()).data().name(),a.name()))) {
                    review.add(new Review(item,"ARTIST_IDENTITY_REVIEW_REQUIRED")); continue;
                }
                String image=artwork.resolve(value.artwork(),data,code -> review.add(new Review(item,code)));
                String external=null;
                if(value.externalLink()!=null) {
                    if(value.externalLink().approval()!=null && value.externalLink().approval().valid()) external=links.external(value.externalLink().url());
                    if(external==null) review.add(new Review(item,"EXTERNAL_LINK_REVIEW_REQUIRED"));
                }
                for(var artist:data.credits()) artistPlans.putIfAbsent(artist.mbid(),new ArtistPlan(artist,List.of()));
                trackPlans.add(new TrackPlan(data,value,image,external));
            } catch(ProviderHttp.Failure failure) { review.add(new Review(item,failure.code,failure.diagnostic)); failed|=!failure.code.equals("MBID_NOT_FOUND"); }
        }
        return new Plan(List.copyOf(artistPlans.values()),List.copyOf(trackPlans),List.copyOf(review),failed);
    }
    public Report execute(Plan plan, boolean apply) {
        var normalizedArtists=plan.artists().stream().map(a -> new CatalogData.Artist(
            identity(a.data().mbid()),a.data().name(),a.genres(),a.imageUrl())).toList();
        var normalizedTracks=plan.tracks().stream().map(t -> new CatalogData.Track(identity(t.data().mbid()),t.data().title(),
            t.input().credits().stream().map(c -> new CatalogData.Credit(key(c.mbid()),c.role())).toList(),
            t.input().genres(),t.artworkUrl(),t.externalUrl())).toList();
        return writer.execute(new CatalogData.Plan(normalizedArtists,normalizedTracks,plan.reviews(),plan.providerFailure()),apply);
    }
    private static CatalogData.Key key(UUID mbid) { return new CatalogData.Key("MUSICBRAINZ",mbid.toString()); }
    private static CatalogData.Identity identity(UUID mbid) { return new CatalogData.Identity(key(mbid),null,null); }
    private static boolean same(String a,String b) {return a!=null && b!=null && Normalizer.normalize(a.strip(),Normalizer.Form.NFC).equalsIgnoreCase(Normalizer.normalize(b.strip(),Normalizer.Form.NFC));}
}
