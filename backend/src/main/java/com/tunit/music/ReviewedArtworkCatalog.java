package com.tunit.music;

import com.tunit.music.importing.ReviewedArtworkManifest;
import com.tunit.music.live.LiveCatalogTypes.Candidate;
import com.tunit.music.live.LiveCatalogTypes.Kind;
import java.nio.file.Path;
import java.util.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/** Immutable local review registry. No provider/image requests, writes, or periodic refresh. */
@Component
public class ReviewedArtworkCatalog {
    private final List<ReviewedArtworkManifest.Album> albums;private final SafeCatalogLinks links;
    public ReviewedArtworkCatalog(@Value("${app.catalog.artwork-manifest:}") String file,SafeCatalogLinks links){
        this.links=links;List<ReviewedArtworkManifest.Album> loaded=List.of();
        if(file!=null&&!file.isBlank())try{loaded=ReviewedArtworkManifest.read(Path.of(file)).albums();}
        catch(Exception invalid){org.slf4j.LoggerFactory.getLogger(getClass()).warn("Reviewed artwork registry disabled: invalid local manifest; metadata remains available");}
        albums=List.copyOf(loaded);
    }
    public String track(Candidate c){
        if(c.kind()!=Kind.TRACK||!c.selectable())return null;
        var matches=albums.stream().filter(a->a.rejection(links)==null).filter(a->a.externalBindings().stream().anyMatch(b->
            c.provider().name().equals(b.source())&&c.id().equals(b.recordingId())&&Objects.equals(c.albumId(),b.releaseId())
                &&(c.provider().name().equals("MUSICBRAINZ")?a.releaseMbid()!=null&&a.releaseMbid().toString().equals(b.releaseId()):"THEAUDIODB".equals(a.provider())&&a.providerAlbumId().equals(b.releaseId()))
                &&Objects.equals(c.title(),b.title())&&Objects.equals(c.version(),b.version()))).toList();
        return matches.size()==1?links.artwork(matches.getFirst().url()):null;
    }
}
