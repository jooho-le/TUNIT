package com.tunit.foundation;

import com.tunit.config.ProductionEnvironment;
import com.tunit.common.error.ApiErrorResponse;
import com.tunit.music.live.*;
import java.time.*;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.springframework.mock.env.MockEnvironment;
import static org.assertj.core.api.Assertions.*;

class OperationsPolicyTest {
    @Test void productionRejectsMissingOrInsecureSettingsWithoutPrintingValues() {
        var env=new MockEnvironment();env.setActiveProfiles("prod");
        env.withProperty("DB_URL","jdbc:postgresql://localhost/test?password=PRIVATE_CANARY")
            .withProperty("DB_USERNAME","test").withProperty("DB_PASSWORD","PRIVATE_CANARY")
            .withProperty("APP_PUBLIC_URL","http://local.test").withProperty("SESSION_COOKIE_SECURE","false");
        assertThatThrownBy(()->ProductionEnvironment.validate(env)).hasMessageContaining("DB_URL","APP_PUBLIC_URL","SESSION_COOKIE_SECURE").hasMessageNotContaining("PRIVATE_CANARY");
        env.withProperty("DB_URL","jdbc:postgresql://localhost/test").withProperty("APP_PUBLIC_URL","https://service.example.test").withProperty("SESSION_COOKIE_SECURE","true");
        assertThatCode(()->ProductionEnvironment.validate(env)).doesNotThrowAnyException();
    }
    @Test void logPathsDropUnknownSegmentsAndPersonalIdentifiers() {
        assertThat(ApiErrorResponse.logPath("/api/v1/PRIVATE_SEARCH?q=PRIVATE_QUERY")).isEqualTo("/api/unmatched");
        assertThat(ApiErrorResponse.logPath("/api/v1/matches/PRIVATE_USER")).isEqualTo("/api/v1/matches/{id}");
        assertThat(ApiErrorResponse.logPath("/api/v1/invitations/PRIVATE_TOKEN/complete")).isEqualTo("/api/v1/invitations/{token}/complete");
    }
    @Test void slidingMinuteRetryIsComputedInsteadOfAlwaysTenSeconds() {
        var clock=new LiveSearchFixture.MutableClock();var budget=new UserSearchBudget(clock,new LiveCatalogProperties());var user=UUID.randomUUID();
        assertThat(budget.take(user)).isTrue();assertThat(budget.take(user)).isTrue();
        assertThat(budget.acquire(user).retryAfterSeconds()).isEqualTo(10);
        for(int i=0;i<4;i++){clock.advance(10);assertThat(budget.take(user)).isTrue();}
        assertThat(budget.acquire(user).allowed()).isFalse();
        assertThat(budget.acquire(user).retryAfterSeconds()).isEqualTo(20);
        clock.advance(20);assertThat(budget.take(user)).isTrue();
    }
    @Test void normalizedUnicodeAndDbBoundsAreDifferentContracts() {
        assertThat(LiveQuery.normalize("  ＣＯＬＤ　ＰＬＡＹ  ",2)).isEqualTo("cold play");
        assertThatThrownBy(()->LiveQuery.normalize("ab\u200b",2)).isInstanceOf(com.tunit.common.error.BusinessException.class);
        assertThat(LiveQuery.normalize("🎵".repeat(100),2)).hasSize(200);
        assertThatThrownBy(()->LiveQuery.normalize("🎵".repeat(101),2)).isInstanceOf(com.tunit.common.error.BusinessException.class);
        assertThat(com.tunit.common.api.QueryBounds.query("🎵".repeat(255))).hasSize(510);
        assertThatThrownBy(()->com.tunit.common.api.QueryBounds.query("a".repeat(256))).isInstanceOf(com.tunit.common.error.BusinessException.class);
        assertThatThrownBy(()->com.tunit.common.api.QueryBounds.page(Integer.MAX_VALUE,50,org.springframework.data.domain.Sort.unsorted())).isInstanceOf(com.tunit.common.error.BusinessException.class);
    }
}
