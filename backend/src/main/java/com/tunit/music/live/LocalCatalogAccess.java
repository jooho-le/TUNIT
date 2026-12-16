package com.tunit.music.live;

import com.tunit.auth.*;
import com.tunit.music.*;
import java.util.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.data.domain.*;
import static com.tunit.music.live.LiveCatalogTypes.*;

/** Every transaction ends before any provider I/O begins. */
@Service @Transactional(readOnly=true)
public class LocalCatalogAccess {
    private final CurrentUser current;private final ArtistRepository artists;private final TrackRepository tracks;private final CatalogMapper mapper;
    public LocalCatalogAccess(CurrentUser current,ArtistRepository artists,TrackRepository tracks,CatalogMapper mapper){this.current=current;this.artists=artists;this.tracks=tracks;this.mapper=mapper;}
    public UUID authenticate(TunitPrincipal principal){return current.read(principal).getId();}
    public record LocalPage(List<Item> items,boolean hasMore) {}
    public LocalPage search(Kind kind,String q,int limit){
        var page=PageRequest.of(0,limit,Sort.by(kind==Kind.ARTIST?"name":"title","id"));
        if(kind==Kind.ARTIST){var rows=artists.findByNameContainingIgnoreCase(q,page);return new LocalPage(rows.stream().map(a->item(mapper.artist(a),a.getSource(),a.getExternalId())).toList(),rows.hasNext());}
        String escaped=q.replace("!","!!").replace("%","!%").replace("_","!_");var rows=tracks.search("%"+escaped+"%",page);return new LocalPage(rows.stream().map(t->item(mapper.track(t),t.getSource(),t.getExternalId())).toList(),rows.hasNext());
    }
    public Item existing(Candidate c){
        if(c.kind()==Kind.ARTIST)return artists.findBySourceAndExternalId(c.provider().name(),c.id()).map(a->item(mapper.artist(a),a.getSource(),a.getExternalId())).orElse(null);
        return tracks.findBySourceAndExternalId(c.provider().name(),c.id()).map(t->item(mapper.track(t),t.getSource(),t.getExternalId())).orElse(null);
    }
    public ArtistSummary artist(Candidate c){return artists.findBySourceAndExternalId(c.provider().name(),c.id()).map(mapper::artist).orElse(null);}
    public TrackSummary track(Candidate c){return tracks.findBySourceAndExternalId(c.provider().name(),c.id()).map(mapper::track).orElse(null);}
    private Item item(ArtistSummary a,String source,String external){return new Item(Kind.ARTIST,"LOCAL",a.id(),source,external,null,null,a.name(),List.of(),null,null,a.imageUrl(),null,a.genres().stream().map(TagSummary::name).toList(),true,null,a.imageUrl()==null?ImageStatus.UNAVAILABLE:ImageStatus.APPROVED);}
    private Item item(TrackSummary t,String source,String external){return new Item(Kind.TRACK,"LOCAL",t.id(),source,external,null,t.title(),null,t.artists().stream().map(a->new ArtistName(a.name())).toList(),null,null,null,t.artworkUrl(),t.genres().stream().map(TagSummary::name).toList(),true,null,t.artworkUrl()==null?ImageStatus.UNAVAILABLE:ImageStatus.APPROVED);}
}
