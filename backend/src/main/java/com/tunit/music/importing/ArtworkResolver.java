package com.tunit.music.importing;

import com.tunit.music.SafeCatalogLinks;
import java.net.URI;
import java.util.*;
import java.util.function.Consumer;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/** Fetches JSON metadata only. Metadata approval and copyright permission are separate gates. */
public final class ArtworkResolver {
    private final ProviderHttp http;
    private final MusicBrainzClient music;
    private final SafeCatalogLinks links;
    private final boolean audioEnabled;
    private final String audioKey;
    private final JsonMapper json = JsonMapper.builder().build();
    public ArtworkResolver(ProviderHttp http, MusicBrainzClient music, SafeCatalogLinks links, boolean audioEnabled, String audioKey) {
        this.http = http; this.music = music; this.links = links; this.audioEnabled = audioEnabled; this.audioKey = audioKey;
    }
    public String resolve(ImportManifest.ArtworkReview review, MusicBrainzClient.RecordingData recording, Consumer<String> report) {
        if (review == null) return null;
        if (review.approval() == null || !review.approval().valid()) return missing(report, "ARTWORK_RIGHTS_REVIEW_REQUIRED");
        String approved = links.artwork(review.approvedUrl());
        if (approved == null) return missing(report, "ARTWORK_HOST_REVIEW_REQUIRED");
        if (review.releaseMbid() == null || !recording.releases().contains(review.releaseMbid())) return missing(report, "ARTWORK_RELEASE_MISMATCH");
        if (review.releaseGroupMbid() != null && !review.releaseGroupMbid().equals(recording.releaseGroupByRelease().get(review.releaseMbid())))
            return missing(report, "ARTWORK_RELEASE_GROUP_MISMATCH");
        try {
            if ("COVER_ART_ARCHIVE".equals(review.provider())) {
                String resource = review.releaseGroupMbid() == null ? "release/" + review.releaseMbid() : "release-group/" + review.releaseGroupMbid();
                JsonNode root = metadata(URI.create("https://coverartarchive.org/" + resource));
                if (root == null) return missing(report, "ARTWORK_NOT_FOUND");
                URI release = URI.create(root.path("release").asText());
                if (!"musicbrainz.org".equals(release.getHost()) || !release.getPath().equals("/release/" + review.releaseMbid()))
                    return missing(report, "ARTWORK_RELEASE_MISMATCH");
                var candidates = new ArrayList<String>();
                for (var image : root.path("images")) if (image.path("front").asBoolean()) {
                    String url = links.artwork(image.path("thumbnails").path("250").asText());
                    if (approved.equals(url)) candidates.add(url);
                }
                return candidates.size() == 1 ? approved : missing(report, "ARTWORK_CANDIDATE_REVIEW_REQUIRED");
            }
            if ("THEAUDIODB".equals(review.provider())) {
                if (!audioEnabled) return missing(report, "THEAUDIODB_DISABLED");
                if (audioKey == null || !audioKey.matches("[A-Za-z0-9_-]{1,128}") || review.releaseGroupMbid() == null)
                    return missing(report, "THEAUDIODB_CONFIG_OR_GROUP_REQUIRED");
                JsonNode root = metadata(URI.create("https://www.theaudiodb.com/api/v1/json/" + audioKey + "/album-mb.php?i=" + review.releaseGroupMbid()));
                if (root == null) return missing(report, "ARTWORK_NOT_FOUND");
                List<String> candidates = new ArrayList<>();
                for (var album : root.path("album")) {
                    if (!review.releaseGroupMbid().toString().equalsIgnoreCase(album.path("strMusicBrainzID").asText())) continue;
                    String artistId = album.path("strMusicBrainzArtistID").asText();
                    if (recording.credits().stream().noneMatch(a -> a.mbid().toString().equalsIgnoreCase(artistId))) continue;
                    String url = links.artwork(album.path("strAlbumThumb").asText());
                    if (approved.equals(url)) candidates.add(url);
                }
                return candidates.size() == 1 ? approved : missing(report, "ARTWORK_CANDIDATE_REVIEW_REQUIRED");
            }
            return missing(report, "ARTWORK_PROVIDER_REVIEW_REQUIRED");
        } catch (ProviderHttp.Failure failure) { return missing(report, "ARTWORK_" + failure.code); }
        catch (RuntimeException invalid) { return missing(report, "ARTWORK_INVALID_METADATA"); }
    }
    private JsonNode metadata(URI uri) {
        var response = http.get(uri, music.agent());
        return response.status() == 404 ? null : json.readTree(response.body());
    }
    private String missing(Consumer<String> report, String code) { report.accept(code); return null; }
}
