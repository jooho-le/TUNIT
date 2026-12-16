package com.tunit.music.importing;

import com.tunit.music.ArtistRole;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** Administrator declarations, not a claim that the application grants usage rights. */
public record ImportManifest(String usage, List<ArtistInput> artists, List<RecordingInput> recordings) {
    public ImportManifest {
        artists = artists == null ? List.of() : List.copyOf(artists);
        recordings = recordings == null ? List.of() : List.copyOf(recordings);
        if (!"NON_COMMERCIAL_DEVELOPMENT".equals(usage) || artists.size() > 200 || recordings.size() > 100)
            throw new IllegalArgumentException("MANIFEST_USAGE_OR_SIZE");
    }
    public record Approval(boolean approved, String reviewer, String reference, Instant reviewedAt) {
        public boolean valid() { return approved && text(reviewer) && text(reference) && reviewedAt != null && !reviewedAt.isAfter(Instant.now()); }
    }
    public record GenreReview(UUID tagId, String source, String license, String attribution,
                              boolean shareAlikeAcknowledged, Approval approval) {}
    public record ArtistImageReview(String provider, String artistExternalId, String url, Approval approval) {}
    public record ArtistInput(UUID mbid, String expectedName, List<GenreReview> genres, ArtistImageReview image) {
        public ArtistInput(UUID mbid,String expectedName,List<GenreReview> genres){this(mbid,expectedName,genres,null);}
    }
    public record CreditInput(UUID mbid, String expectedName, ArtistRole role) {}
    public record ArtworkReview(String provider, UUID releaseMbid, UUID releaseGroupMbid,
                                String approvedUrl, Approval approval) {}
    public record LinkReview(String url, Approval approval) {}
    public record RecordingInput(UUID mbid, String expectedTitle, List<CreditInput> credits,
                                  Approval creditsApproval, List<GenreReview> genres,
                                  ArtworkReview artwork, LinkReview externalLink) {}
    public static boolean text(String value) { return value != null && !value.isBlank() && value.length() <= 2000; }
    public static <T> List<T> list(List<T> values) { return values == null ? List.of() : values; }
}
