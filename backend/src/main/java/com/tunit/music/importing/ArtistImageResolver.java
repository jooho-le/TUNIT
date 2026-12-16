package com.tunit.music.importing;

import com.tunit.music.SafeCatalogLinks;
import java.util.Objects;
import java.util.function.Consumer;

/** Image access is not a rights grant. Only explicit reviewed, identity-matched HTTPS URLs pass. */
public final class ArtistImageResolver {
    private ArtistImageResolver() {}
    public static String resolve(ImportManifest.ArtistImageReview image,String expectedId,String providerCandidate,
        boolean audioDb,SafeCatalogLinks links,Consumer<String> report) {
        if(image==null)return null;
        if(image.approval()==null || !image.approval().valid())return missing(report,"ARTIST_IMAGE_RIGHTS_REVIEW_REQUIRED");
        if(!Objects.equals(expectedId,image.artistExternalId()))return missing(report,"ARTIST_IMAGE_IDENTITY_REVIEW_REQUIRED");
        String safe=links.artwork(image.url());
        if(safe==null)return missing(report,"ARTIST_IMAGE_HOST_REVIEW_REQUIRED");
        if("REVIEWED_EXTERNAL".equals(image.provider()))return safe;
        if("THEAUDIODB".equals(image.provider()) && audioDb && safe.equals(links.artwork(providerCandidate)))return safe;
        return missing(report,"ARTIST_IMAGE_PROVIDER_REVIEW_REQUIRED");
    }
    private static String missing(Consumer<String> report,String code){report.accept(code);return null;}
}
