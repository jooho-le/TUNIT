package com.tunit.music.importing;

import com.tunit.music.SafeCatalogLinks;
import java.util.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import static com.tunit.music.importing.ReviewedArtworkManifest.*;
import static com.tunit.music.importing.CatalogImportService.Review;

/** Existing rows only; writes exactly artwork_url under the existing catalog writer's lock. */
@Service
public class ArtworkEnrichmentService {
    public record Report(boolean applied,int inserts,int updates,int skips,int albumGroups,int approvedGroups,int reviewCount,List<Review> reviews) {}
    private record Target(UUID id,String previous,String approved) {}
    private final JdbcTemplate jdbc;private final PlatformTransactionManager transactions;private final SafeCatalogLinks links;
    public ArtworkEnrichmentService(JdbcTemplate jdbc,PlatformTransactionManager transactions,SafeCatalogLinks links){this.jdbc=jdbc;this.transactions=transactions;this.links=links;}
    public Report execute(ReviewedArtworkManifest manifest,boolean apply){
        var tx=new TransactionTemplate(transactions);tx.setReadOnly(!apply);tx.setTimeout(30);
        return tx.execute(status->{
            if(apply){jdbc.execute("set local lock_timeout='10s'");jdbc.execute("select pg_advisory_xact_lock(6076853402070925652)");}
            List<Target> targets=new ArrayList<>();List<Review> reviews=new ArrayList<>();int skips=0,approved=0;
            // Validate every identity before any UPDATE, including unapproved groups.
            for(var album:manifest.albums()){
                String rejected=album.rejection(links);if(rejected==null)approved++;else reviews.add(new Review("album:"+album.albumId(),rejected));
                for(var binding:album.tracks()){
                    var rows=jdbc.queryForList("select source,external_id,title,artwork_url from tracks where id=?"+(apply?" for update":""),binding.internalId());
                    if(rows.size()!=1)throw new CatalogWriter.IdentityConflict();var row=rows.getFirst();
                    if(!binding.source().equals(row.get("source"))||!binding.externalId().equals(row.get("external_id"))||!binding.title().equals(row.get("title")))throw new CatalogWriter.IdentityConflict();
                    String old=(String)row.get("artwork_url");
                    if(rejected!=null||Objects.equals(old,album.url())){skips++;continue;}
                    if(old!=null&&!old.isBlank()){reviews.add(new Review("track:"+binding.internalId(),"EXISTING_ARTWORK_PRESERVED"));skips++;continue;}
                    targets.add(new Target(binding.internalId(),old,links.artwork(album.url())));
                }
            }
            if(apply)for(var target:targets){int count=jdbc.update("update tracks set artwork_url=? where id=? and artwork_url is not distinct from ?",target.approved(),target.id(),target.previous());if(count!=1)throw new CatalogWriter.IdentityConflict();}
            return new Report(apply,0,targets.size(),skips,manifest.albums().size(),approved,reviews.size(),List.copyOf(reviews));
        });
    }
}
