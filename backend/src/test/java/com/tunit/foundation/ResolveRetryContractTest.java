package com.tunit.foundation;
import org.junit.jupiter.api.Test;
import static com.tunit.music.live.LiveCatalogTypes.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.assertj.core.api.Assertions.*;
class ResolveRetryContractTest extends LiveSearchFixture {
    @Test void resolveReturnsRetryAfterAndRateCacheExpiresAtThatTime() throws Exception {
        var token=artistToken();when(budget.take(anyString())).thenReturn(false);
        resolve(Kind.ARTIST,token).andExpect(status().isServiceUnavailable()).andExpect(header().string("Retry-After","3"));
        clock.advance(3);when(budget.take(anyString())).thenReturn(true);
        resolve(Kind.ARTIST,token).andExpect(status().isOk());
        assertThat(artists.findBySourceAndExternalId("MUSICBRAINZ",aid)).isPresent();
    }
}
