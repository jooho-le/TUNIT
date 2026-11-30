package com.tunit.music.importing;

import com.tunit.music.SafeCatalogLinks;
import java.net.URI;
import java.nio.file.*;
import java.util.*;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.json.JsonMapper;

/** Administrator evidence only. A provider's successful response is never a rights approval. */
public record ReviewedArtworkManifest(int schemaVersion,String usage,String metadataReference,List<Album> albums) {
    public ReviewedArtworkManifest {
        albums=albums==null?List.of():List.copyOf(albums);
        if(schemaVersion!=1||!"NON_COMMERCIAL_DEVELOPMENT".equals(usage)||albums.size()>100||!text(metadataReference))throw new IllegalArgumentException("ARTWORK_MANIFEST_INVALID");
        Set<String> groups=new HashSet<>();Set<UUID> tracks=new HashSet<>();
        for(var a:albums){
            if(a==null||!text(a.albumId())||!groups.add(a.albumId())||a.tracks()==null||a.tracks().size()>100)throw new IllegalArgumentException("ARTWORK_MANIFEST_INVALID");
            for(var t:a.tracks())if(t==null||t.internalId()==null||!tracks.add(t.internalId())||!text(t.source())||!text(t.externalId())||!text(t.title()))throw new IllegalArgumentException("ARTWORK_BINDING_INVALID");
        }
        if(tracks.size()>500)throw new IllegalArgumentException("ARTWORK_MANIFEST_TOO_LARGE");
    }
    public record Rights(String status,String usage,String license,String permissionReference,String attribution,boolean attributionRequired,ImportManifest.Approval approval) {}
    public record TrackBinding(UUID internalId,String source,String externalId,String title) {}
    public record ExternalBinding(String source,String recordingId,String releaseId,String title,String version) {}
    public record Album(String albumId,String title,String version,String provider,String providerAlbumId,
        UUID releaseMbid,UUID releaseGroupMbid,boolean front,String identityReference,String url,Rights rights,
        List<TrackBinding> tracks,List<ExternalBinding> externalBindings) {
        public Album {tracks=tracks==null?List.of():List.copyOf(tracks);externalBindings=externalBindings==null?List.of():List.copyOf(externalBindings);if(externalBindings.size()>100)throw new IllegalArgumentException("ARTWORK_BINDING_INVALID");}
        public String rejection(SafeCatalogLinks links){
            if(!front||!text(title)||!text(version)||!https(identityReference)||!text(providerAlbumId))return "ARTWORK_ALBUM_IDENTITY_REVIEW_REQUIRED";
            boolean providerOk=switch(Objects.toString(provider,"")){
                case "THEAUDIODB" -> providerAlbumId.matches("[1-9][0-9]{0,17}")&&releaseGroupMbid!=null;
                case "COVER_ART_ARCHIVE" -> releaseMbid!=null&&providerAlbumId.equals(releaseMbid.toString());
                case "WIKIMEDIA_COMMONS" -> identityReference.startsWith("https://commons.wikimedia.org/wiki/File:");
                case "AUTHORIZED_DIRECT" -> true;
                default -> false;
            };
            if(!providerOk)return "ARTWORK_PROVIDER_ALBUM_ID_REQUIRED";
            if(rights==null||!"APPROVED".equals(rights.status())||!"NON_COMMERCIAL_DEVELOPMENT".equals(rights.usage())
                ||!text(rights.license())||!https(rights.permissionReference())||!text(rights.attribution())||rights.approval()==null||!rights.approval().valid())return "ARTWORK_RIGHTS_REVIEW_REQUIRED";
            // Current public DTO has no attribution field. Do not silently violate a display obligation.
            if(rights.attributionRequired())return "ARTWORK_ATTRIBUTION_UI_REQUIRED";
            return links.artwork(url)==null?"ARTWORK_HOST_REVIEW_REQUIRED":null;
        }
    }
    public static ReviewedArtworkManifest read(Path path) throws java.io.IOException {
        if(!Files.isRegularFile(path,LinkOption.NOFOLLOW_LINKS))throw new IllegalArgumentException("ARTWORK_MANIFEST_NOT_REGULAR");
        byte[] bytes;try(var in=Files.newInputStream(path,LinkOption.NOFOLLOW_LINKS)){bytes=in.readNBytes(2_097_153);}
        if(bytes.length>2_097_152)throw new IllegalArgumentException("ARTWORK_MANIFEST_TOO_LARGE");
        return JsonMapper.builder().enable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES).build().readValue(bytes,ReviewedArtworkManifest.class);
    }
    private static boolean text(String s){return ImportManifest.text(s);}
    private static boolean https(String s){try{var u=URI.create(s);return "https".equals(u.getScheme())&&u.getHost()!=null&&u.getUserInfo()==null;}catch(RuntimeException e){return false;}}
}
