package com.tunit.music.live;

import com.tunit.music.ArtistRole;
import java.util.*;

public final class LiveCatalogTypes {
    private LiveCatalogTypes() {}
    public enum Kind { ARTIST, TRACK }
    public enum Provider { MUSICBRAINZ, THEAUDIODB }
    public enum ProviderStatus { OK, UNAVAILABLE, RATE_LIMITED, DISABLED, UNSUPPORTED_QUERY }
    public enum SearchStatus { COMPLETE, LOCAL_ONLY, PARTIAL, EXTERNAL_UNAVAILABLE, RATE_LIMITED }
    public enum ExternalStatus { NOT_QUERIED, OK, UNAVAILABLE, RATE_LIMITED, DISABLED }
    public enum ImageStatus { APPROVED, UNREVIEWED, UNAVAILABLE }
    public record ArtistName(String name) {}
    public record ProviderState(Provider provider, ProviderStatus status) {}
    public record Item(Kind kind, String origin, UUID catalogId, String provider, String providerId,
        String candidateToken, String title, String name, List<ArtistName> artists, String album, String version,
        String imageUrl, String artworkUrl, List<String> genreNames, boolean selectable, String reason, ImageStatus imageStatus) {}
    public record SearchResponse(String query, Kind kind, List<Item> items, SearchStatus status,
        ExternalStatus externalStatus, boolean hasMore, List<ProviderState> providerStatuses, Integer retryAfterSeconds) {}
    public record ResolveRequest(@jakarta.validation.constraints.NotBlank @jakarta.validation.constraints.Size(max=128) String candidateToken) {}
    /** Trusted server-side identification only. No unreviewed URLs or raw provider payloads are retained. */
    public record Credit(String id,String name,ArtistRole role) {}
    /** Explicit provider cross-references, never guessed from artist/title text. */
    public record RecordingLink(String recordingId,String artistId,String releaseGroupId) {}
    public record Candidate(Provider provider,Kind kind,String id,String name,String title,List<Credit> credits,
        String albumId,String album,String version,boolean selectable,String reason,boolean unreviewedImage,RecordingLink recordingLink) {
        public Candidate { credits=credits==null?List.of():List.copyOf(credits); }
        public Candidate(Provider provider,Kind kind,String id,String name,String title,List<Credit> credits,
            String albumId,String album,String version,boolean selectable,String reason,boolean unreviewedImage){
            this(provider,kind,id,name,title,credits,albumId,album,version,selectable,reason,unreviewedImage,null);
        }
        public String key(){return provider+":"+kind+":"+id;}
    }
    public record ProviderResult(Provider provider,ProviderStatus status,List<Candidate> candidates,boolean hasMore,int retryAfterSeconds) {
        public ProviderResult { candidates=List.copyOf(candidates); }
        public static ProviderResult state(Provider p,ProviderStatus s){return new ProviderResult(p,s,List.of(),false,0);}
    }
}
