package com.tunit.music.importing;

import com.tunit.music.ArtistRole;
import java.util.*;
import static com.tunit.music.importing.ImportManifest.*;

/** Separate schema: MANUAL_REVIEWED needs no MusicBrainz access; THEAUDIODB needs explicit opt-in. */
public record ReviewedCatalogManifest(String usage, String provider, List<ArtistInput> artists, List<TrackInput> tracks) {
    public ReviewedCatalogManifest {
        artists = artists == null ? List.of() : List.copyOf(artists);
        tracks = tracks == null ? List.of() : List.copyOf(tracks);
        if (!"NON_COMMERCIAL_DEVELOPMENT".equals(usage) || !Set.of("MANUAL_REVIEWED", "THEAUDIODB").contains(provider)
            || artists.size() > 200 || tracks.size() > 100) throw new IllegalArgumentException("MANIFEST_USAGE_PROVIDER_OR_SIZE");
    }
    public record ArtistInput(String externalId, UUID internalId, String name, Approval approval, List<GenreReview> genres, CatalogData.Reuse reuse, ArtistImageReview image) {
        public ArtistInput(String externalId,UUID internalId,String name,Approval approval,List<GenreReview> genres,CatalogData.Reuse reuse){this(externalId,internalId,name,approval,genres,reuse,null);}
    }
    public record CreditInput(String artistExternalId, String expectedName, ArtistRole role) {}
    public record ImageReview(String url, String albumId, Approval approval) {}
    public record TrackInput(String externalId, UUID internalId, String title, String version, String albumId,
        boolean creditsComplete, List<CreditInput> credits, Approval approval, List<GenreReview> genres,
        ImageReview artwork, LinkReview externalLink, CatalogData.Reuse reuse) {}
}
