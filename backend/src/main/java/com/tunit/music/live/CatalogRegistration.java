package com.tunit.music.live;

import com.tunit.music.*;
import com.tunit.common.error.*;
import jakarta.persistence.EntityManager;
import java.time.Clock;
import java.util.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import static com.tunit.music.live.LiveCatalogTypes.*;

/** Validated provider identity model, not an administrator manifest or invented Approval. */
@Service
public class CatalogRegistration {
    private final EntityManager em;private final JdbcTemplate jdbc;private final ArtistRepository artists;private final TrackRepository tracks;private final CatalogMapper mapper;private final Clock clock;private final ReviewedArtworkCatalog artwork;
    public CatalogRegistration(EntityManager em,JdbcTemplate jdbc,ArtistRepository artists,TrackRepository tracks,CatalogMapper mapper,Clock clock,ReviewedArtworkCatalog artwork){this.em=em;this.jdbc=jdbc;this.artists=artists;this.tracks=tracks;this.mapper=mapper;this.clock=clock;this.artwork=artwork;}
    private void lock(){jdbc.execute("set local lock_timeout='2s'");jdbc.execute("select pg_advisory_xact_lock(6076853402070925652)");}
    @Transactional(timeout=5)
    public ArtistSummary artist(Candidate c){lock();var a=artists.findBySourceAndExternalId(c.provider().name(),c.id()).orElseGet(()->{var row=new Artist(UUID.randomUUID(),c.name(),c.provider().name(),c.id());em.persist(row);return row;});em.flush();return mapper.artist(a);}
    @Transactional(timeout=5)
    public TrackSummary track(Candidate c){
        lock();var old=tracks.findBySourceAndExternalId(c.provider().name(),c.id());if(old.isPresent())return mapper.track(old.get());
        if(!c.selectable()||c.credits().isEmpty()||c.credits().stream().noneMatch(a->a.role()==ArtistRole.PRIMARY))throw new BusinessException(ErrorCode.CREDITS_REVIEW_REQUIRED);
        var t=new Track(UUID.randomUUID(),c.title(),c.provider().name(),c.id(),null,artwork.track(c),clock.instant());em.persist(t);
        for(var credit:c.credits()){
            var a=artists.findBySourceAndExternalId(c.provider().name(),credit.id()).orElseGet(()->{var value=new Artist(UUID.randomUUID(),credit.name(),c.provider().name(),credit.id());em.persist(value);return value;});
            em.persist(new TrackArtist(t,a,credit.role()));
        }
        em.flush();return mapper.track(t);
    }
}
