package com.tunit.music.importing;

import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.*;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/** No genres/tags subquery: only core identification and release linkage are read. */
public final class MusicBrainzClient {
    public record ArtistData(UUID mbid, String name) {}
    public record RecordingData(UUID mbid, String title, List<ArtistData> credits, Set<UUID> releases, Set<UUID> releaseGroups, Map<UUID, UUID> releaseGroupByRelease) {}
    private final ProviderHttp http;
    private final String agent;
    private final boolean enabled;
    private final JsonMapper json = JsonMapper.builder().build();
    public MusicBrainzClient(ProviderHttp http, boolean enabled, String agent) { this.http = http; this.enabled = enabled; this.agent = agent == null ? "" : agent; }
    public String agent() { check(); return agent; }
    private void check() {
        if (!enabled) throw new ProviderHttp.Failure("MUSICBRAINZ_DISABLED");
        validateAgent(agent);
    }
    public static void validateAgent(String agent) {
        if (agent.length() > 300 || agent.contains("\n") || agent.contains("\r") || !agent.matches("TUNIT/[^ ]+ \\([^()]+\\)")
            || agent.contains("REAL-CONTACT") || agent.contains("example.") || !(agent.contains("@") || agent.contains("https://")))
            throw new ProviderHttp.Failure("MUSICBRAINZ_CONTACT_REQUIRED");
        String contact=agent.substring(agent.indexOf('(')+1,agent.length()-1).strip();
        boolean email=contact.matches("[^\\s@]+@[^\\s@]+\\.[^\\s@]+");
        boolean url=false;
        try {var uri=URI.create(contact);url="https".equals(uri.getScheme()) && uri.getHost()!=null && uri.getUserInfo()==null;} catch(IllegalArgumentException ignored) {}
        if(!email&&!url) throw new ProviderHttp.Failure("MUSICBRAINZ_CONTACT_REQUIRED");
    }
    public List<ProviderHttp.Diagnostic> diagnose() {
        check();
        return List.of(http.inspect("SEARCH_ARTIST",URI.create("https://musicbrainz.org/ws/2/artist/?fmt=json&limit=1&query=BTS"),agent),
            http.inspect("LOOKUP_ARTIST",URI.create("https://musicbrainz.org/ws/2/artist/b10bbbfc-cf9e-42e0-be17-e2c3e1d2600d?fmt=json"),agent));
    }
    public ArtistData artist(UUID id) {
        var root = lookup("artist", id, "");
        return new ArtistData(id(root.path("id").asText()), required(root, "name", 200));
    }
    public RecordingData recording(UUID id) {
        var root = lookup("recording", id, "&inc=artist-credits%2Breleases%2Brelease-groups");
        List<ArtistData> artists = new ArrayList<>();
        for (var credit : root.path("artist-credit")) {
            var artist = credit.path("artist");
            artists.add(new ArtistData(id(artist.path("id").asText()), required(artist, "name", 200)));
        }
        if (artists.isEmpty() || artists.size() > 50 || artists.stream().map(ArtistData::mbid).distinct().count() != artists.size()) throw new ProviderHttp.Failure("RECORDING_CREDITS_REVIEW_REQUIRED");
        Set<UUID> releases = new HashSet<>(), groups = new HashSet<>();
        Map<UUID, UUID> groupByRelease = new HashMap<>();
        for (var release : root.path("releases")) {
            releases.add(id(release.path("id").asText()));
            if (release.path("release-group").has("id")) {
                UUID group = id(release.path("release-group").path("id").asText());
                groups.add(group); groupByRelease.put(id(release.path("id").asText()), group);
            }
        }
        for (var group : root.path("release-groups")) groups.add(id(group.path("id").asText()));
        return new RecordingData(id(root.path("id").asText()), required(root, "title", 255), List.copyOf(artists), Set.copyOf(releases), Set.copyOf(groups), Map.copyOf(groupByRelease));
    }
    /** Search returns review candidates only; importer accepts exact MBIDs, never search ranking. */
    public JsonNode search(String kind, String query) {
        if (!Set.of("artist", "recording").contains(kind) || !ImportManifest.text(query) || query.length() > 200) throw new IllegalArgumentException("SEARCH_INPUT");
        return get(URI.create("https://musicbrainz.org/ws/2/" + kind + "/?fmt=json&limit=20&query=" + URLEncoder.encode(query, StandardCharsets.UTF_8)));
    }
    private JsonNode lookup(String kind, UUID id, String suffix) {
        if (id == null) throw new ProviderHttp.Failure("MBID_REQUIRED");
        var root = get(URI.create("https://musicbrainz.org/ws/2/" + kind + "/" + id + "?fmt=json" + suffix));
        if (!id.equals(id(root.path("id").asText()))) throw new ProviderHttp.Failure("PROVIDER_ID_MISMATCH");
        return root;
    }
    private JsonNode get(URI uri) {
        check(); var response = http.get(uri, agent);
        if (response.status() == 404) throw new ProviderHttp.Failure("MBID_NOT_FOUND");
        try { return json.readTree(response.body()); } catch (RuntimeException e) { throw new ProviderHttp.Failure("PROVIDER_INVALID_JSON"); }
    }
    static UUID id(String value) {
        if (value == null || !value.matches("[0-9a-fA-F]{8}(-[0-9a-fA-F]{4}){3}-[0-9a-fA-F]{12}")) throw new ProviderHttp.Failure("PROVIDER_INVALID_MBID");
        return UUID.fromString(value);
    }
    static String required(JsonNode root, String name, int max) {
        var node = root.path(name);
        if (!node.isString() || node.asText().isBlank() || node.asText().codePointCount(0,node.asText().length()) > max) throw new ProviderHttp.Failure("PROVIDER_INVALID_FIELD");
        return node.asText();
    }
}
