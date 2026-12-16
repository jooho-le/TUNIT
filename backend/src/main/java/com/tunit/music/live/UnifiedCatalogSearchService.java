package com.tunit.music.live;

import com.tunit.auth.TunitPrincipal;
import com.tunit.music.ReviewedArtworkCatalog;
import com.tunit.common.error.*;
import java.util.*;
import org.springframework.stereotype.Service;
import static com.tunit.music.live.LiveCatalogTypes.*;

@Service
public class UnifiedCatalogSearchService {
    private final LocalCatalogAccess local;private final LiveCatalogProperties config;private final MusicProviderSearchAdapter providers;private final CandidateTokenStore tokens;private final UserSearchBudget users;private final ReviewedArtworkCatalog artwork;
    public UnifiedCatalogSearchService(LocalCatalogAccess local,LiveCatalogProperties config,MusicProviderSearchAdapter providers,CandidateTokenStore tokens,UserSearchBudget users,ReviewedArtworkCatalog artwork){this.local=local;this.config=config;this.providers=providers;this.tokens=tokens;this.users=users;this.artwork=artwork;}
    public SearchResponse search(TunitPrincipal principal,Kind kind,String query,int limit,String artist){
        UUID user=local.authenticate(principal);String q=LiveQuery.normalize(query,config.getMinQueryLength());String a=kind==Kind.TRACK&&artist!=null?LiveQuery.normalize(artist,2):null;
        if(limit<1||limit>config.getResultLimit())throw new BusinessException(ErrorCode.INVALID_INPUT);
        var found=local.search(kind,q,limit);if(found.items().size()>=limit)return new SearchResponse(q,kind,found.items(),SearchStatus.LOCAL_ONLY,ExternalStatus.NOT_QUERIED,found.hasMore(),List.of(),null);
        if(!config.isEnabled()||!providers.enabled(Provider.MUSICBRAINZ)&&!providers.enabled(Provider.THEAUDIODB))return new SearchResponse(q,kind,found.items(),SearchStatus.LOCAL_ONLY,ExternalStatus.DISABLED,found.hasMore(),List.of(),null);
        int remaining=limit-found.items().size();
        Set<UUID> localIds=new HashSet<>();found.items().forEach(i->localIds.add(i.catalogId()));
        if(!providers.cached(kind,q,a,remaining,c->usable(c,localIds))){
            var permit=users.acquire(user);
            if(!permit.allowed())return new SearchResponse(q,kind,found.items(),SearchStatus.RATE_LIMITED,ExternalStatus.RATE_LIMITED,found.hasMore(),List.of(),permit.retryAfterSeconds());
        }
        long deadline=System.nanoTime()+config.getRequestBudgetMs()*1_000_000L;List<ProviderResult> replies=new ArrayList<>();
        var mb=providers.search(Provider.MUSICBRAINZ,kind,q,a,remaining,deadline);replies.add(mb);
        if(mb.status()!=ProviderStatus.OK||mb.candidates().stream().filter(c->usable(c,localIds)).count()<remaining){
            var audio=providers.search(Provider.THEAUDIODB,kind,q,a,remaining,deadline);
            replies.add(kind==Kind.TRACK?providers.verifyAudioRecording(audio,deadline):audio);
        }
        LinkedHashMap<String,Item> merged=new LinkedHashMap<>();for(var item:found.items())merged.put("LOCAL:"+item.catalogId(),item);
        for(var result:replies)for(var c:result.candidates()){
            Item existing=local.existing(c);if(existing!=null){merged.putIfAbsent("LOCAL:"+existing.catalogId(),existing);continue;}
            String token=c.selectable()?tokens.issue(user,c):null;
            String cover=artwork.track(c);
            var item=new Item(c.kind(),"EXTERNAL",null,c.provider().name(),c.id(),token,c.title(),c.name(),c.credits().stream().map(cr->new ArtistName(cr.name())).toList(),c.album(),c.version(),null,cover,List.of(),c.selectable(),c.reason(),cover!=null?ImageStatus.APPROVED:c.kind()==Kind.TRACK||c.unreviewedImage()?ImageStatus.UNREVIEWED:ImageStatus.UNAVAILABLE);
            merged.merge(c.key(),item,(old,next)->!old.selectable()&&next.selectable()?next:old);
        }
        boolean ok=replies.stream().anyMatch(r->r.status()==ProviderStatus.OK),failed=replies.stream().anyMatch(r->r.status()==ProviderStatus.UNAVAILABLE),rate=replies.stream().anyMatch(r->r.status()==ProviderStatus.RATE_LIMITED),unsupported=replies.stream().anyMatch(r->r.status()==ProviderStatus.UNSUPPORTED_QUERY);
        SearchStatus status=ok?(failed||rate?SearchStatus.PARTIAL:SearchStatus.COMPLETE):rate?SearchStatus.RATE_LIMITED:unsupported?(failed?SearchStatus.PARTIAL:SearchStatus.LOCAL_ONLY):failed?SearchStatus.EXTERNAL_UNAVAILABLE:SearchStatus.LOCAL_ONLY;
        ExternalStatus external=ok?ExternalStatus.OK:rate?ExternalStatus.RATE_LIMITED:failed?ExternalStatus.UNAVAILABLE:ExternalStatus.NOT_QUERIED;
        int retry=replies.stream().mapToInt(ProviderResult::retryAfterSeconds).max().orElse(0);
        org.slf4j.LoggerFactory.getLogger(getClass()).info("liveCatalog kind={} status={} externalStatus={} fallback={} items={}",kind,status,external,replies.size()>1,Math.min(limit,merged.size()));
        return new SearchResponse(q,kind,merged.values().stream().sorted(Comparator.comparingInt(i->i.origin().equals("LOCAL")?0:i.selectable()?1:2)).limit(limit).toList(),status,external,found.hasMore()||merged.size()>limit||replies.stream().anyMatch(ProviderResult::hasMore),replies.stream().map(r->new ProviderState(r.provider(),r.status())).toList(),retry>0?retry:null);
    }
    private boolean usable(Candidate c,Set<UUID> localIds){var existing=local.existing(c);return existing==null?c.selectable():!localIds.contains(existing.catalogId());}
}
