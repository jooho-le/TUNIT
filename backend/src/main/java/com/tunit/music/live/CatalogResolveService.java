package com.tunit.music.live;

import com.tunit.auth.TunitPrincipal;
import com.tunit.music.*;
import com.tunit.common.error.*;
import java.util.*;
import org.springframework.stereotype.Service;
import static com.tunit.music.live.LiveCatalogTypes.*;

@Service
public class CatalogResolveService {
    private final LocalCatalogAccess local;private final CandidateTokenStore tokens;private final MusicProviderSearchAdapter providers;private final CatalogRegistration registration;private final LiveCatalogProperties config;
    public CatalogResolveService(LocalCatalogAccess local,CandidateTokenStore tokens,MusicProviderSearchAdapter providers,CatalogRegistration registration,LiveCatalogProperties config){this.local=local;this.tokens=tokens;this.providers=providers;this.registration=registration;this.config=config;}
    public ArtistSummary artist(TunitPrincipal principal,String token){var c=tokens.require(local.authenticate(principal),Kind.ARTIST,token);var old=local.artist(c);if(old!=null)return old;return registration.artist(verify(c));}
    public TrackSummary track(TunitPrincipal principal,String token){var c=tokens.require(local.authenticate(principal),Kind.TRACK,token);var old=local.track(c);if(old!=null)return old;return registration.track(verify(c));}
    private Candidate verify(Candidate c){
        var result=providers.lookup(c,System.nanoTime()+config.getRequestBudgetMs()*1_000_000L);
        if(result.status()!=ProviderStatus.OK)throw new BusinessException(ErrorCode.EXTERNAL_PROVIDER_UNAVAILABLE,result.retryAfterSeconds());
        if(result.candidates().size()!=1)throw new BusinessException(ErrorCode.IDENTITY_REVIEW_REQUIRED);
        var actual=result.candidates().getFirst();
        if(!actual.id().equals(c.id())||!Objects.equals(c.name(),actual.name())||!Objects.equals(c.title(),actual.title())||!Objects.equals(c.albumId(),actual.albumId())||!Objects.equals(c.version(),actual.version())||!c.credits().equals(actual.credits()))throw new BusinessException(ErrorCode.IDENTITY_REVIEW_REQUIRED);
        if(!actual.selectable())throw new BusinessException(ErrorCode.CREDITS_REVIEW_REQUIRED);
        return actual;
    }
}
