package com.tunit.music.importing;

import com.tunit.music.*;
import com.tunit.taste.*;
import jakarta.persistence.EntityManager;
import java.time.Clock;
import java.util.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import static com.tunit.music.importing.ImportManifest.*;
import static com.tunit.music.importing.CatalogImportService.*;

/** Shared transaction only; adapters have already finished network access and identity review. */
@Service
public class CatalogWriter {
    public static final class IdentityConflict extends RuntimeException {
        public IdentityConflict(){super("CATALOG_IDENTITY_CONFLICT_NO_WRITES");}
    }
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
    public CatalogWriter(ArtistRepository artists, TrackRepository tracks, TrackArtistRepository credits, TasteTagRepository tags,
        ArtistGenreRepository artistGenres, TrackGenreRepository trackGenres, EntityManager em, JdbcTemplate jdbc,
        PlatformTransactionManager transactions, Clock clock) {
        this.artists=artists;this.tracks=tracks;this.credits=credits;this.tags=tags;this.artistGenres=artistGenres;
        this.trackGenres=trackGenres;this.em=em;this.jdbc=jdbc;this.transactions=transactions;this.clock=clock;
    }
    public Report execute(CatalogData.Plan plan, boolean apply) {
        if(apply && plan.providerFailure()) throw new IllegalStateException("IMPORT_PROVIDER_FAILURE_NO_WRITES");
        var tx=new TransactionTemplate(transactions);tx.setReadOnly(!apply);tx.setTimeout(30);
        return tx.execute(status -> {
            if(apply){jdbc.execute("set local lock_timeout='10s'");jdbc.execute("select pg_advisory_xact_lock(6076853402070925652)");}
            List<Review> review=new ArrayList<>(plan.reviews());
            Map<CatalogData.Key,Artist> resolvedArtists=new LinkedHashMap<>();Map<CatalogData.Key,Track> resolvedTracks=new LinkedHashMap<>();
            Set<UUID> artistIds=new HashSet<>(),trackIds=new HashSet<>();
            // Validate all requested IDs before any DML. Explicit reuse never changes stored source/external_id.
            for(var value:plan.artists()) {
                var id=value.identity();var target=id.reuse();
                Artist found=target==null?artists.findBySourceAndExternalId(id.key().source(),id.key().externalId()).orElse(null):artists.findById(target.internalId()).orElseThrow(()->conflict());
                check(id,found==null?null:found.getId(),found==null?null:found.getSource(),found==null?null:found.getExternalId());
                if(found==null){UUID uuid=id.internalId()==null?UUID.randomUUID():id.internalId();if(artists.existsById(uuid))throw conflict();found=new Artist(uuid,value.name(),id.key().source(),id.key().externalId());}
                if(!artistIds.add(found.getId()) || resolvedArtists.putIfAbsent(id.key(),found)!=null)throw conflict();
            }
            for(var value:plan.tracks()) {
                var id=value.identity();var target=id.reuse();
                Track found=target==null?tracks.findBySourceAndExternalId(id.key().source(),id.key().externalId()).orElse(null):tracks.findById(target.internalId()).orElseThrow(()->conflict());
                check(id,found==null?null:found.getId(),found==null?null:found.getSource(),found==null?null:found.getExternalId());
                if(found==null){UUID uuid=id.internalId()==null?UUID.randomUUID():id.internalId();if(tracks.existsById(uuid))throw conflict();found=new Track(uuid,value.title(),id.key().source(),id.key().externalId(),value.externalUrl(),value.artworkUrl(),clock.instant());}
                if(!trackIds.add(found.getId()) || resolvedTracks.putIfAbsent(id.key(),found)!=null)throw conflict();
                if(value.credits().isEmpty() || value.credits().stream().noneMatch(c->c.role()==ArtistRole.PRIMARY)
                    || value.credits().stream().map(CatalogData.Credit::artist).distinct().count()!=value.credits().size()
                    || value.credits().stream().anyMatch(c->c.role()==null || !resolvedArtists.containsKey(c.artist())))throw conflict();
            }
            int inserted=0,updated=0,skipped=0,relations=0;
            for(var value:plan.artists()) {
                var entity=resolvedArtists.get(value.identity().key());boolean fresh=!artists.existsById(entity.getId());
                if(fresh){inserted++;if(apply){entity.updateImportedImage(value.imageUrl());em.persist(entity);}}
                else if(!entity.getName().equals(value.name()) || value.imageUrl()!=null && !value.imageUrl().equals(entity.getImageUrl())){updated++;if(apply){entity.rename(value.name());entity.updateImportedImage(value.imageUrl());}}else skipped++;
                for(var tag:genres(value.genres(),value.identity().key().toString(),review))if(fresh || !artistGenres.existsById(new ArtistGenreId(entity.getId(),tag.getId()))){relations++;if(apply)em.persist(new ArtistGenre(entity,tag));}
            }
            for(var value:plan.tracks()) {
                var entity=resolvedTracks.get(value.identity().key());boolean fresh=!tracks.existsById(entity.getId());
                if(!fresh && credits.findById_TrackId(entity.getId()).stream().anyMatch(old->value.credits().stream().noneMatch(c->resolvedArtists.get(c.artist()).getId().equals(old.getArtist().getId()) && c.role()==old.getArtistRole()))){review.add(new Review(value.identity().key().toString(),"EXISTING_CREDITS_REVIEW_REQUIRED"));skipped++;continue;}
                if(fresh){inserted++;if(apply)em.persist(entity);}
                else if(!entity.getTitle().equals(value.title()) || value.artworkUrl()!=null && !value.artworkUrl().equals(entity.getArtworkUrl()) || value.externalUrl()!=null && !value.externalUrl().equals(entity.getExternalUrl())){updated++;if(apply)entity.updateImportedMetadata(value.title(),value.externalUrl(),value.artworkUrl());}else skipped++;
                for(var c:value.credits()) {
                    var artist=resolvedArtists.get(c.artist());
                    if(!credits.existsById(new TrackArtistId(entity.getId(),artist.getId()))){relations++;if(apply)em.persist(new TrackArtist(entity,artist,c.role()));}
                }
                for(var tag:genres(value.genres(),value.identity().key().toString(),review))if(fresh || !trackGenres.existsById(new TrackGenreId(entity.getId(),tag.getId()))){relations++;if(apply)em.persist(new TrackGenre(entity,tag));}
            }
            if(apply)em.flush();
            return new Report(apply,inserted,updated,skipped,relations,review.size(),List.copyOf(review));
        });
    }
    private void check(CatalogData.Identity id,UUID actual,String source,String externalId) {
        if(id.reuse()!=null && (!id.reuse().valid() || actual==null || !id.reuse().source().equals(source) || !id.reuse().externalId().equals(externalId)))throw conflict();
        if(id.internalId()!=null && actual!=null && !id.internalId().equals(actual))throw conflict();
    }
    private IdentityConflict conflict(){return new IdentityConflict();}
    private List<TasteTag> genres(List<GenreReview> values,String item,List<Review> review) {
        List<TasteTag> result=new ArrayList<>();
        for(var value:list(values)) {
            boolean manual="MANUAL_REVIEW".equals(value.source());
            boolean supplementary="MUSICBRAINZ_SUPPLEMENTARY".equals(value.source()) && "CC-BY-NC-SA-3.0".equals(value.license()) && text(value.attribution()) && value.shareAlikeAcknowledged();
            var tag=value.tagId()==null?Optional.<TasteTag>empty():tags.findById(value.tagId());
            if(value.approval()==null || !value.approval().valid() || (!manual&&!supplementary) || tag.isEmpty() || !tag.get().isActive() || tag.get().getType()!=TagType.GENRE){review.add(new Review(item,"GENRE_RIGHTS_OR_TYPE_REVIEW_REQUIRED"));continue;}
            if(result.stream().noneMatch(t->t.getId().equals(tag.get().getId())))result.add(tag.get());
        }
        return result;
    }
}
