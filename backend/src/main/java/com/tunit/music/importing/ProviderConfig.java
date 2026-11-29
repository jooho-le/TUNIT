package com.tunit.music.importing;

import com.tunit.music.SafeCatalogLinks;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.*;

@Configuration(proxyBeanMethods = false)
public class ProviderConfig {
    @Bean AudioDbClient audioDbClient(ProviderHttp http,@Value("${app.theaudiodb.metadata-enabled:false}") boolean enabled,
        @Value("${app.theaudiodb.v1-key:123}") String key,@Value("${app.theaudiodb.user-agent:}") String agent) {
        return new AudioDbClient(http,enabled,key,agent);
    }
    @Bean(destroyMethod = "close") ProviderHttp providerHttp() { return new ProviderHttp(); }
    @Bean MusicBrainzClient musicBrainzClient(ProviderHttp http, @Value("${app.musicbrainz.enabled:false}") boolean enabled,
                                             @Value("${app.musicbrainz.user-agent:}") String agent) {
        return new MusicBrainzClient(http, enabled, agent);
    }
    @Bean ArtworkResolver artworkResolver(ProviderHttp http, MusicBrainzClient music, SafeCatalogLinks links,
                                          @Value("${app.theaudiodb.enabled:false}") boolean enabled,
                                          @Value("${app.theaudiodb.v1-key:123}") String key) {
        return new ArtworkResolver(http, music, links, enabled, key);
    }
}
