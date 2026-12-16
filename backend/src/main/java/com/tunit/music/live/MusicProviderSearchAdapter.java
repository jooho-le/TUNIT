package com.tunit.music.live;

import com.tunit.music.ArtistRole;
import com.tunit.music.importing.MusicBrainzClient;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import static com.tunit.music.live.LiveCatalogTypes.*;

@Component
public class MusicProviderSearchAdapter {
    private final LiveCatalogProperties config;private final LiveProviderGateway gateway;private final String mbAgent,audioAgent,audioKey;
    private final JsonMapper json=JsonMapper.builder().build();
    public MusicProviderSearchAdapter(LiveCatalogProperties config,LiveProviderGateway gateway,
        @Value("${app.musicbrainz.user-agent:}") String mbAgent,@Value("${app.theaudiodb.user-agent:}") String audioAgent,
        @Value("${app.theaudiodb.v1-key:123}") String audioKey){this.config=config;this.gateway=gateway;this.mbAgent=mbAgent;this.audioAgent=audioAgent;this.audioKey=audioKey;}
    public boolean enabled(Provider p){
        if(!config.isEnabled()||!(p==Provider.MUSICBRAINZ?config.isMusicbrainzEnabled():config.isTheaudiodbEnabled()))return false;
        try{MusicBrainzClient.validateAgent(p==Provider.MUSICBRAINZ?mbAgent:audioAgent);}catch(RuntimeException invalid){return false;}
        return p!=Provider.THEAUDIODB||audioKey.matches("[A-Za-z0-9_-]{1,128}");
    }
    private String key(Kind kind,String query,String artist,int limit){return "v2-credit-links:"+kind+":"+query+":"+artist+":"+limit;}
    public boolean cached(Kind kind,String query,String artist,int limit,java.util.function.Predicate<Candidate> usable){
        String k=key(kind,query,artist,limit);
        if(enabled(Provider.MUSICBRAINZ)){var mb=gateway.cachedResult(Provider.MUSICBRAINZ,k);if(mb==null)return false;if(mb.status()==ProviderStatus.OK&&mb.candidates().stream().filter(usable).count()>=limit)return true;}
        if(!enabled(Provider.THEAUDIODB)||kind==Kind.TRACK&&artist==null)return true;
        var audio=gateway.cachedResult(Provider.THEAUDIODB,k);if(audio==null)return false;
        var linked=audio.candidates().stream().filter(c->c.recordingLink()!=null).findFirst();
        return !enabled(Provider.MUSICBRAINZ)||linked.isEmpty()||gateway.cached(Provider.MUSICBRAINZ,linkKey(linked.get()));
    }
    /** At most one additional exact Recording request, within the existing shared budget/deadline.
     * The AudioDB row stays blocked; a proven link yields a canonical MUSICBRAINZ candidate.
     * This never relabels AudioDB artist IDs as MusicBrainz IDs or infers missing participants. */
    public ProviderResult verifyAudioRecording(ProviderResult audio,long deadline){
        if(audio.provider()!=Provider.THEAUDIODB||audio.status()!=ProviderStatus.OK||!enabled(Provider.MUSICBRAINZ))return audio;
        var linked=audio.candidates().stream().filter(c->c.kind()==Kind.TRACK&&c.recordingLink()!=null).findFirst();
        if(linked.isEmpty())return audio;
        var c=linked.get();var link=c.recordingLink();
        var proof=gateway.request(Provider.MUSICBRAINZ,linkKey(c),recordingUri(link.recordingId()),mbAgent,deadline,body->{
            var row=json.readTree(body);String release=null;
            var releases=row.path("releases");if(releases.isArray())for(var r:releases)
                if(link.releaseGroupId().equals(r.path("release-group").path("id").asText())&&validId(Provider.MUSICBRAINZ,r.path("id").asText())){release=r.path("id").asText();break;}
            var actual=parseCandidate(Provider.MUSICBRAINZ,Kind.TRACK,row,release);
            boolean verified=release!=null&&actual!=null&&actual.selectable()&&link.recordingId().equals(actual.id())
                &&Objects.equals(c.title(),actual.title())&&release.equals(actual.albumId())
                &&actual.credits().stream().anyMatch(cr->cr.role()==ArtistRole.PRIMARY&&link.artistId().equals(cr.id()));
            return new ProviderResult(Provider.MUSICBRAINZ,ProviderStatus.OK,verified?List.of(actual):List.of(),false,0);
        });
        if(proof.candidates().isEmpty())return audio;
        var candidates=new ArrayList<>(audio.candidates());candidates.addAll(proof.candidates());
        return new ProviderResult(audio.provider(),audio.status(),candidates,audio.hasMore(),audio.retryAfterSeconds());
    }
    private String linkKey(Candidate c){return "credits-link:"+c.recordingLink()+":"+c.title();}
    private URI recordingUri(String id){return URI.create("https://musicbrainz.org/ws/2/recording/"+id+"?fmt=json&inc=artist-credits%2Breleases%2Brelease-groups");}
    public ProviderResult search(Provider p,Kind kind,String query,String artist,int limit,long deadline){
        if(!enabled(p))return ProviderResult.state(p,ProviderStatus.DISABLED);
        if(p==Provider.THEAUDIODB&&kind==Kind.TRACK&&artist==null)return ProviderResult.state(p,ProviderStatus.UNSUPPORTED_QUERY);
        String uri;
        if(p==Provider.MUSICBRAINZ){String expression=(kind==Kind.ARTIST?"artist:":"recording:")+quote(query)+(kind==Kind.TRACK&&artist!=null?" AND artist:"+quote(artist):"");uri="https://musicbrainz.org/ws/2/"+(kind==Kind.ARTIST?"artist":"recording")+"/?fmt=json&limit="+limit+"&query="+encode(expression);}
        else uri="https://www.theaudiodb.com/api/v1/json/"+audioKey+"/"+(kind==Kind.ARTIST?"search.php?s="+encode(query):"searchtrack.php?s="+encode(artist)+"&t="+encode(query));
        return gateway.request(p,key(kind,query,artist,limit),URI.create(uri),p==Provider.MUSICBRAINZ?mbAgent:audioAgent,deadline,body->parseSearch(p,kind,body,limit));
    }
    public ProviderResult lookup(Candidate candidate,long deadline){
        Provider p=candidate.provider();if(!enabled(p))return ProviderResult.state(p,ProviderStatus.DISABLED);
        if(!validId(p,candidate.id()))return ProviderResult.state(p,ProviderStatus.UNAVAILABLE);
        String path=p==Provider.MUSICBRAINZ?"https://musicbrainz.org/ws/2/"+(candidate.kind()==Kind.ARTIST?"artist/":"recording/")+candidate.id()+"?fmt=json"+(candidate.kind()==Kind.TRACK?"&inc=artist-credits%2Breleases%2Brelease-groups":"")
            :"https://www.theaudiodb.com/api/v1/json/"+audioKey+"/"+(candidate.kind()==Kind.ARTIST?"artist.php?i=":"track.php?h=")+candidate.id();
        return gateway.request(p,"lookup:"+candidate.key()+":"+candidate.albumId(),URI.create(path),p==Provider.MUSICBRAINZ?mbAgent:audioAgent,deadline,body->{
            var root=json.readTree(body);JsonNode row=root;
            if(p==Provider.THEAUDIODB){var rows=root.path(candidate.kind()==Kind.ARTIST?"artists":"track");if(!rows.isArray()||rows.size()!=1)throw new IllegalArgumentException();row=rows.get(0);}
            var actual=parseCandidate(p,candidate.kind(),row,candidate.albumId());
            return new ProviderResult(p,ProviderStatus.OK,actual==null?List.of():List.of(actual),false,0);
        });
    }
    private ProviderResult parseSearch(Provider p,Kind kind,String body,int limit){
        var root=json.readTree(body);var rows=root.path(p==Provider.MUSICBRAINZ?(kind==Kind.ARTIST?"artists":"recordings"):(kind==Kind.ARTIST?"artists":"track"));
        if(!rows.isArray()&&!rows.isNull())throw new IllegalArgumentException();
        if(p==Provider.MUSICBRAINZ&&!rows.isArray())throw new IllegalArgumentException();
        Map<String,Candidate> unique=new LinkedHashMap<>();int read=0;
        if(rows.isArray())for(var row:rows){if(read++>=20)break;var c=parseCandidate(p,kind,row,null);if(c!=null)unique.putIfAbsent(c.key(),c);if(unique.size()>=limit)break;}
        boolean more=rows.isArray()&&rows.size()>limit||p==Provider.MUSICBRAINZ&&root.path("count").asLong()>limit;
        return new ProviderResult(p,ProviderStatus.OK,List.copyOf(unique.values()),more,0);
    }
    private Candidate parseCandidate(Provider p,Kind kind,JsonNode row,String preferredAlbum){
        String id=row.path(p==Provider.MUSICBRAINZ?"id":kind==Kind.ARTIST?"idArtist":"idTrack").asText();if(!validId(p,id))return null;
        if(p==Provider.MUSICBRAINZ)id=UUID.fromString(id).toString();
        String label=field(row,p==Provider.MUSICBRAINZ?(kind==Kind.ARTIST?"name":"title"):(kind==Kind.ARTIST?"strArtist":"strTrack"),kind==Kind.ARTIST?200:255);
        boolean image=p==Provider.THEAUDIODB&&!row.path(kind==Kind.ARTIST?"strArtistThumb":"strTrackThumb").asText("").isBlank();
        if(kind==Kind.ARTIST)return new Candidate(p,kind,id,label,null,List.of(),null,null,null,label!=null,label==null?"IDENTITY_REVIEW_REQUIRED":null,image);
        List<Credit> credits=new ArrayList<>();String albumId=null,album=null,version=null;boolean validCredits=true;
        if(p==Provider.MUSICBRAINZ){
            var values=row.path("artist-credit");if(!values.isArray()||values.isEmpty()||values.size()>50)validCredits=false;
            boolean featured=false;
            if(values.isArray())for(var value:values){var a=value.path("artist");String aid=a.path("id").asText(),name=field(a,"name",200);if(!validId(p,aid)||name==null){validCredits=false;break;}credits.add(new Credit(UUID.fromString(aid).toString(),name,featured?ArtistRole.FEATURED:ArtistRole.PRIMARY));String join=value.path("joinphrase").asText("").toLowerCase(Locale.ROOT);featured=join.matches(".*\\b(feat|featuring|ft)\\b.*");}
            var releases=row.path("releases");if(releases.isArray())for(var r:releases){String rid=r.path("id").asText(),title=field(r,"title",255);if(validId(p,rid)&&title!=null&&(albumId==null||rid.equals(preferredAlbum))){albumId=rid;album=title;if(rid.equals(preferredAlbum))break;}}
            version=field(row,"disambiguation",255);
        }else{
            String aid=row.path("idArtist").asText(),name=field(row,"strArtist",200);if(validId(p,aid)&&name!=null)credits.add(new Credit(aid,name,ArtistRole.PRIMARY));
            albumId=row.path("idAlbum").asText();if(!validId(p,albumId))albumId=null;album=field(row,"strAlbum",255);validCredits=false; // V1 idArtist does not prove complete credits.
        }
        if(credits.isEmpty()||credits.stream().map(Credit::id).distinct().count()!=credits.size())validCredits=false;
        boolean identity=label!=null&&albumId!=null;
        String reason=!identity?"IDENTITY_REVIEW_REQUIRED":!validCredits?"CREDITS_REVIEW_REQUIRED":null;
        RecordingLink link=null;
        if(p==Provider.THEAUDIODB&&label!=null&&albumId!=null){
            String recording=row.path("strMusicBrainzID").asText(),artist=row.path("strMusicBrainzArtistID").asText(),group=row.path("strMusicBrainzAlbumID").asText();
            if(validId(Provider.MUSICBRAINZ,recording)&&validId(Provider.MUSICBRAINZ,artist)&&validId(Provider.MUSICBRAINZ,group))
                link=new RecordingLink(UUID.fromString(recording).toString(),UUID.fromString(artist).toString(),UUID.fromString(group).toString());
        }
        return new Candidate(p,kind,id,null,label,credits,albumId,album,version,reason==null,reason,image,link);
    }
    public static boolean validId(Provider p,String id){return id!=null&&(p==Provider.MUSICBRAINZ?id.matches("[0-9a-fA-F]{8}(-[0-9a-fA-F]{4}){3}-[0-9a-fA-F]{12}"):id.matches("[1-9][0-9]{0,17}"));}
    private String field(JsonNode node,String key,int maximum){var v=node.path(key);if(!v.isString())return null;String text=v.asText().strip();return text.isEmpty()||text.codePointCount(0,text.length())>maximum||text.codePoints().anyMatch(Character::isISOControl)?null:text;}
    private String quote(String s){return "\""+s.replace("\\","\\\\").replace("\"","\\\"")+"\"";}
    private String encode(String s){return URLEncoder.encode(s,StandardCharsets.UTF_8);}
}
