package com.tunit.music.importing;

import com.tunit.music.*;
import java.text.Normalizer;
import java.util.*;
import org.springframework.stereotype.Service;
import static com.tunit.music.importing.ImportManifest.*;
import static com.tunit.music.importing.CatalogImportService.Review;

/** Manual path performs zero remote calls. Other providers require exact IDs and explicit review. */
@Service
public class ReviewedCatalogAdapter {
    private final SafeCatalogLinks links;
    private final AudioDbClient audio;
    public ReviewedCatalogAdapter(SafeCatalogLinks links,AudioDbClient audio){this.links=links;this.audio=audio;}
    public CatalogData.Plan prepare(ReviewedCatalogManifest manifest) {
        boolean online=manifest.provider().equals("THEAUDIODB"),failed=false;
        List<Review> review=new ArrayList<>();Map<String,CatalogData.Artist> artists=new LinkedHashMap<>();List<CatalogData.Track> tracks=new ArrayList<>();Set<String> seen=new HashSet<>();
        for(var value:manifest.artists()) {
            String item="artist:"+value.externalId();
            if(!valid(value.externalId(),manifest.provider()) || !name(value.name(),200) || !approved(value.approval()) || !reuse(value.reuse()) || !seen.add(value.externalId())){review.add(new Review(item,"ARTIST_REVIEW_REQUIRED"));continue;}
            try {
                String candidate=null;
                if(online){var data=audio.artist(value.externalId());if(!same(data.name(),value.name())){review.add(new Review(item,"NAME_REVIEW_REQUIRED"));continue;}candidate=data.imageUrl();}
                String image=ArtistImageResolver.resolve(value.image(),value.externalId(),candidate,online,links,code->review.add(new Review(item,code)));
                artists.put(value.externalId(),new CatalogData.Artist(identity(manifest.provider(),value.externalId(),value.internalId(),value.reuse()),value.name(),list(value.genres()),image));
            }catch(ProviderHttp.Failure failure){review.add(new Review(item,failure.code,failure.diagnostic));failed|=!failure.code.equals("AUDIODB_NOT_FOUND");}
        }
        seen.clear();
        for(var value:manifest.tracks()) {
            String item="track:"+value.externalId();var declared=list(value.credits());
            if(!valid(value.externalId(),manifest.provider()) || !seen.add(value.externalId()) || !name(value.title(),255) || !text(value.version()) || !text(value.albumId()) || !value.creditsComplete() || !approved(value.approval()) || !reuse(value.reuse())
                || declared.isEmpty() || declared.size()>50 || declared.stream().noneMatch(c->c.role()==ArtistRole.PRIMARY)
                || declared.stream().map(ReviewedCatalogManifest.CreditInput::artistExternalId).distinct().count()!=declared.size()
                || declared.stream().anyMatch(c->c.role()==null || !artists.containsKey(c.artistExternalId()) || !same(artists.get(c.artistExternalId()).name(),c.expectedName()))) {review.add(new Review(item,"TRACK_VERSION_OR_CREDITS_REVIEW_REQUIRED"));continue;}
            try {
                String candidate=null;
                if(online){var data=audio.track(value.externalId());
                    if(!same(data.title(),value.title()) || !data.albumId().equals(value.albumId()) || declared.stream().noneMatch(c->c.role()==ArtistRole.PRIMARY && data.primaryArtistId().equals(c.artistExternalId()))){review.add(new Review(item,"TRACK_IDENTITY_REVIEW_REQUIRED"));continue;}
                    candidate=data.artworkUrl();
                }
                String artwork=null,external=null;
                if(value.artwork()!=null){var image=value.artwork();if(approved(image.approval()) && value.albumId().equals(image.albumId()))artwork=links.artwork(image.url());
                    if(online && !Objects.equals(artwork,links.artwork(candidate)))artwork=null;
                    if(artwork==null)review.add(new Review(item,"ARTWORK_RIGHTS_OR_ALBUM_REVIEW_REQUIRED"));}
                if(value.externalLink()!=null){if(approved(value.externalLink().approval()))external=links.external(value.externalLink().url());if(external==null)review.add(new Review(item,"EXTERNAL_LINK_REVIEW_REQUIRED"));}
                tracks.add(new CatalogData.Track(identity(manifest.provider(),value.externalId(),value.internalId(),value.reuse()),value.title(),declared.stream().map(c->new CatalogData.Credit(new CatalogData.Key(manifest.provider(),c.artistExternalId()),c.role())).toList(),list(value.genres()),artwork,external));
            }catch(ProviderHttp.Failure failure){review.add(new Review(item,failure.code,failure.diagnostic));failed|=!failure.code.equals("AUDIODB_NOT_FOUND");}
        }
        return new CatalogData.Plan(List.copyOf(artists.values()),List.copyOf(tracks),List.copyOf(review),failed);
    }
    private boolean valid(String id,String provider){return id!=null && id.length()<=255 && (provider.equals("THEAUDIODB")?id.matches("[1-9][0-9]{0,17}"):id.matches("[A-Za-z0-9][A-Za-z0-9._:/-]{0,254}"));}
    private boolean name(String value,int max){return text(value) && value.codePointCount(0,value.length())<=max;}
    private boolean approved(Approval value){return value!=null && value.valid();}
    private boolean reuse(CatalogData.Reuse value){try{return value==null || value.valid();}catch(RuntimeException e){return false;}}
    private boolean same(String a,String b){return a!=null && b!=null && Normalizer.normalize(a.strip(),Normalizer.Form.NFC).equalsIgnoreCase(Normalizer.normalize(b.strip(),Normalizer.Form.NFC));}
    private CatalogData.Identity identity(String source,String id,UUID uuid,CatalogData.Reuse reuse){return new CatalogData.Identity(new CatalogData.Key(source,id),uuid,reuse);}
}
