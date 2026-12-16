package com.tunit.music.importing;

import java.net.URI;
import java.util.*;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/** Optional metadata provider, independent of MusicBrainz and the artwork-only flag. */
public final class AudioDbClient {
    public record ArtistData(String id,String name,String imageUrl) {}
    public record TrackData(String id,String title,String albumId,String primaryArtistId,String artworkUrl) {}
    private final ProviderHttp http;
    private final boolean enabled;
    private final String key,agent;
    private final JsonMapper json=JsonMapper.builder().build();
    public AudioDbClient(ProviderHttp http,boolean enabled,String key,String agent){this.http=http;this.enabled=enabled;this.key=key;this.agent=agent==null?"":agent;}
    public ArtistData artist(String id){var row=lookup("artist.php?i=",id,"artists","idArtist");return new ArtistData(id,MusicBrainzClient.required(row,"strArtist",200),row.path("strArtistThumb").asText());}
    public TrackData track(String id){var row=lookup("track.php?h=",id,"track","idTrack");return new TrackData(id,MusicBrainzClient.required(row,"strTrack",255),numeric(row.path("idAlbum").asText()),numeric(row.path("idArtist").asText()),row.path("strTrackThumb").asText());}
    private JsonNode lookup(String endpoint,String id,String array,String idField){
        if(!enabled)throw new ProviderHttp.Failure("THEAUDIODB_METADATA_DISABLED");
        if(key==null || !key.matches("[A-Za-z0-9_-]{1,128}"))throw new ProviderHttp.Failure("THEAUDIODB_CONFIG_REQUIRED");
        try{MusicBrainzClient.validateAgent(agent);}catch(ProviderHttp.Failure invalid){throw new ProviderHttp.Failure("THEAUDIODB_CONTACT_REQUIRED");}
        numeric(id);
        var response=http.get(URI.create("https://www.theaudiodb.com/api/v1/json/"+key+"/"+endpoint+id),agent);
        if(response.status()==404)throw new ProviderHttp.Failure("AUDIODB_NOT_FOUND");
        JsonNode root;
        try{root=json.readTree(response.body());}catch(RuntimeException e){throw new ProviderHttp.Failure("PROVIDER_INVALID_JSON");}
        var rows=root.path(array);
        if(!rows.isArray() || rows.size()==0)throw new ProviderHttp.Failure("AUDIODB_NOT_FOUND");
        if(rows.size()!=1 || !id.equals(rows.get(0).path(idField).asText()))throw new ProviderHttp.Failure("PROVIDER_ID_MISMATCH");
        return rows.get(0);
    }
    private String numeric(String id){if(id==null || !id.matches("[1-9][0-9]{0,17}"))throw new ProviderHttp.Failure("AUDIODB_ID_REQUIRED");return id;}
}
