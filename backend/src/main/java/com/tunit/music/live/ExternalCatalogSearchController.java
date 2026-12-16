package com.tunit.music.live;

import com.tunit.auth.TunitPrincipal;
import com.tunit.music.*;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import static com.tunit.music.live.LiveCatalogTypes.*;

@RestController @RequestMapping("/api/v1/catalog")
public class ExternalCatalogSearchController {
    private final UnifiedCatalogSearchService search;private final CatalogResolveService resolve;
    public ExternalCatalogSearchController(UnifiedCatalogSearchService search,CatalogResolveService resolve){this.search=search;this.resolve=resolve;}
    @GetMapping("/search/artists")
    public ResponseEntity<SearchResponse> artists(@AuthenticationPrincipal TunitPrincipal user,@RequestParam String q,@RequestParam(defaultValue="20") int limit){return response(search.search(user,Kind.ARTIST,q,limit,null));}
    @GetMapping("/search/tracks")
    public ResponseEntity<SearchResponse> tracks(@AuthenticationPrincipal TunitPrincipal user,@RequestParam String q,@RequestParam(defaultValue="20") int limit,@RequestParam(required=false) String artist){return response(search.search(user,Kind.TRACK,q,limit,artist));}
    @PostMapping("/resolve/artists")
    public ArtistSummary artist(@AuthenticationPrincipal TunitPrincipal user,@Valid @RequestBody ResolveRequest body){return resolve.artist(user,body.candidateToken());}
    @PostMapping("/resolve/tracks")
    public TrackSummary track(@AuthenticationPrincipal TunitPrincipal user,@Valid @RequestBody ResolveRequest body){return resolve.track(user,body.candidateToken());}
    private ResponseEntity<SearchResponse> response(SearchResponse body){var response=ResponseEntity.ok();if(body.retryAfterSeconds()!=null)response.header("Retry-After",body.retryAfterSeconds().toString());return response.body(body);}
}
