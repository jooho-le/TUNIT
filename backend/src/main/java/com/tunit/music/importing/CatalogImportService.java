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
import org.springframework.transaction.support.TransactionTemplate;
import static com.tunit.music.importing.ImportManifest.*;

/** Explicit administrator calls only; network fetches finish before the DB write transaction. */
@Service
public class CatalogImportService {
    public record Review(String item, String code) {}
    public record ArtistPlan(MusicBrainzClient.ArtistData data, List<GenreReview> genres) {}
    public record TrackPlan(MusicBrainzClient.RecordingData data, RecordingInput input, String artworkUrl, String externalUrl) {}
    public record Plan(List<ArtistPlan> artists, List<TrackPlan> tracks, List<Review> reviews, boolean providerFailure) {}
    public record Report(boolean applied, int inserts, int updates, int skips, int relationshipInserts, int reviewCount, List<Review> reviews) {}
    private final MusicBrainzClient music;
    private final ArtworkResolver artwork;
    private final SafeCatalogLinks links;
    private final ArtistRepository artists;
    private final TrackRepository tracks;
    private final TrackArtistRepository credits;
    private final TasteTagRepository tags;
    private final ArtistGenreRepository artistGenres;
    private final TrackGenreRepository trackGenres;
    private final EntityManager em;
    private final JdbcTemplate jdbc;
    private final PlatformTransactionManager transactions;
    private final Clock clock;
    public CatalogImportService(MusicBrainzClient music, ArtworkResolver artwork, SafeCatalogLinks links, ArtistRepository artists,
        TrackRepository tracks, TrackArtistRepository credits, TasteTagRepository tags, ArtistGenreRepository artistGenres,
        TrackGenreRepository trackGenres, EntityManager em, JdbcTemplate jdbc, PlatformTransactionManager transactions, Clock clock) {
        this.music=music; this.artwork=artwork; this.links=links; this.artists=artists; this.tracks=tracks; this.credits=credits;
        this.tags=tags; this.artistGenres=artistGenres; this.trackGenres=trackGenres; this.em=em; this.jdbc=jdbc; this.transactions=transactions; this.clock=clock;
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
                artistPlans.put(data.mbid(),new ArtistPlan(data,List.copyOf(list(value.genres()))));
            } catch(ProviderHttp.Failure failure) { review.add(new Review(item,failure.code)); failed|=!failure.code.equals("MBID_NOT_FOUND"); }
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
            } catch(ProviderHttp.Failure failure) { review.add(new Review(item,failure.code)); failed|=!failure.code.equals("MBID_NOT_FOUND"); }
        }
        return new Plan(List.copyOf(artistPlans.values()),List.copyOf(trackPlans),List.copyOf(review),failed);
    }
    public Report execute(Plan plan, boolean apply) {
        if(apply && plan.providerFailure()) throw new IllegalStateException("IMPORT_PROVIDER_FAILURE_NO_WRITES");
        var tx=new TransactionTemplate(transactions); tx.setReadOnly(!apply); tx.setTimeout(30);
        return tx.execute(status -> {
            if(apply) {
                jdbc.execute("set local lock_timeout='10s'");
                jdbc.execute("select pg_advisory_xact_lock(6076853402070925652)");
            }
            List<Review> review=new ArrayList<>(plan.reviews()); int inserted=0,updated=0,skipped=0,relationshipInserts=0;
            Map<UUID,Artist> entities=new HashMap<>();
            for(var value:plan.artists()) {
                var data=value.data(); var existing=artists.findBySourceAndExternalId("MUSICBRAINZ",data.mbid().toString());
                Artist entity=existing.orElse(null);
                boolean change=entity==null || !entity.getName().equals(data.name());
                if(entity==null) { inserted++; if(apply) {entity=new Artist(UUID.randomUUID(),data.name(),"MUSICBRAINZ",data.mbid().toString());em.persist(entity);} }
                else if(change) {updated++;if(apply) entity.rename(data.name());} else skipped++;
                if(entity!=null) entities.put(data.mbid(),entity);
                for(var tag:reviewedGenres(value.genres(),"artist:"+data.mbid(),review)) {
                    if(entity==null || !artistGenres.existsById(new ArtistGenreId(entity.getId(),tag.getId()))) {
                        relationshipInserts++;if(apply) em.persist(new ArtistGenre(entity,tag));
                    }
                }
            }
            for(var value:plan.tracks()) {
                var data=value.data(); Track entity=tracks.findBySourceAndExternalId("MUSICBRAINZ",data.mbid().toString()).orElse(null);
                if(entity!=null) {
                    var old=credits.findById_TrackId(entity.getId());
                    if(old.stream().anyMatch(c -> !"MUSICBRAINZ".equals(c.getArtist().getSource()) || value.input().credits().stream().noneMatch(n -> n.mbid().toString().equals(c.getArtist().getExternalId()) && n.role()==c.getArtistRole()))) {
                        review.add(new Review("recording:"+data.mbid(),"EXISTING_CREDITS_REVIEW_REQUIRED")); skipped++;continue;
                    }
                }
                var genreValues=reviewedGenres(list(value.input().genres()),"recording:"+data.mbid(),review);
                if(entity==null) {inserted++; if(apply) {entity=new Track(UUID.randomUUID(),data.title(),"MUSICBRAINZ",data.mbid().toString(),value.externalUrl(),value.artworkUrl(),clock.instant());em.persist(entity);} }
                else {
                    boolean change=!entity.getTitle().equals(data.title()) || value.artworkUrl()!=null && !value.artworkUrl().equals(entity.getArtworkUrl()) || value.externalUrl()!=null && !value.externalUrl().equals(entity.getExternalUrl());
                    if(change) {updated++;if(apply) entity.updateImportedMetadata(data.title(),value.externalUrl(),value.artworkUrl());} else skipped++;
                }
                for(var c:value.input().credits()) {
                    var artist=entities.get(c.mbid());
                    if(entity==null || artist==null || !credits.existsById(new TrackArtistId(entity.getId(),artist.getId()))) {
                        relationshipInserts++;if(apply) em.persist(new TrackArtist(entity,artist,c.role()));
                    }
                }
                for(var tag:genreValues) if(entity==null || !trackGenres.existsById(new TrackGenreId(entity.getId(),tag.getId()))) {
                    relationshipInserts++;if(apply) em.persist(new TrackGenre(entity,tag));
                }
            }
            if(apply) em.flush();
            return new Report(apply,inserted,updated,skipped,relationshipInserts,review.size(),List.copyOf(review));
        });
    }
    private List<TasteTag> reviewedGenres(List<GenreReview> values,String item,List<Review> review) {
        List<TasteTag> result=new ArrayList<>();
        for(var value:list(values)) {
            boolean manual="MANUAL_REVIEW".equals(value.source());
            boolean supplementary="MUSICBRAINZ_SUPPLEMENTARY".equals(value.source()) && "CC-BY-NC-SA-3.0".equals(value.license()) && text(value.attribution()) && value.shareAlikeAcknowledged();
            var tag=value.tagId()==null?Optional.<TasteTag>empty():tags.findById(value.tagId());
            if(value.approval()==null || !value.approval().valid() || (!manual&&!supplementary) || tag.isEmpty() || !tag.get().isActive() || tag.get().getType()!=TagType.GENRE) {
                review.add(new Review(item,"GENRE_RIGHTS_OR_TYPE_REVIEW_REQUIRED"));continue;
            }
            if(result.stream().noneMatch(t -> t.getId().equals(tag.get().getId()))) result.add(tag.get());
        }
        return result;
    }
    private static boolean same(String a,String b) {return a!=null && b!=null && Normalizer.normalize(a.strip(),Normalizer.Form.NFC).equalsIgnoreCase(Normalizer.normalize(b.strip(),Normalizer.Form.NFC));}
}
