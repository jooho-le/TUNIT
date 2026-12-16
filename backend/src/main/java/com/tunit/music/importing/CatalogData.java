package com.tunit.music.importing;

import com.tunit.music.ArtistRole;
import java.util.*;
import static com.tunit.music.importing.ImportManifest.*;

/** Provider-independent reviewed data. A local UUID is never a provider identifier. */
public final class CatalogData {
    private CatalogData() {}
    public record Key(String source, String externalId) {
        public Key {
            if (!Set.of("MUSICBRAINZ", "THEAUDIODB", "MANUAL_REVIEWED").contains(source)
                || !text(externalId) || externalId.length() > 255) throw new IllegalArgumentException("CATALOG_IDENTITY_REQUIRED");
            if (source.equals("MUSICBRAINZ")) MusicBrainzClient.id(externalId);
            if (source.equals("THEAUDIODB") && !externalId.matches("[1-9][0-9]{0,17}")) throw new IllegalArgumentException("AUDIODB_ID_REQUIRED");
        }
        @Override public String toString() { return source + ":" + externalId; }
    }
    public record Reuse(String source, String externalId, UUID internalId, Approval approval) {
        public boolean valid() {
            if(internalId==null || approval==null || !approval.valid())return false;
            new Key(source,externalId);return true;
        }
    }
    public record Identity(Key key, UUID internalId, Reuse reuse) {}
    public record Artist(Identity identity, String name, List<GenreReview> genres, String imageUrl) {
        public Artist(Identity identity,String name,List<GenreReview> genres){this(identity,name,genres,null);}
    }
    public record Credit(Key artist, ArtistRole role) {}
    public record Track(Identity identity, String title, List<Credit> credits, List<GenreReview> genres, String artworkUrl, String externalUrl) {}
    public record Plan(List<Artist> artists, List<Track> tracks, List<CatalogImportService.Review> reviews, boolean providerFailure) {}
}
