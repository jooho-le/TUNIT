package com.tunit.foundation;

import com.tunit.config.*;
import java.time.*;
import org.junit.jupiter.api.Test;
import org.springframework.mock.env.MockEnvironment;
import static org.assertj.core.api.Assertions.*;

class AssessmentHttpPolicyTest {
    final Instant now = Instant.parse("2026-12-07T00:00:00Z");
    final Clock clock = Clock.fixed(now, ZoneOffset.UTC);
    MockEnvironment configured() {
        var env = new MockEnvironment(); env.setActiveProfiles("assessment-http");
        return env.withProperty("ASSESSMENT_HTTP_ENABLED", "true").withProperty("APP_PUBLIC_URL", AssessmentHttpPolicy.ORIGIN)
            .withProperty("SESSION_COOKIE_SECURE", "false").withProperty("DB_URL", "jdbc:postgresql://127.0.0.1:5432/tunit_assessment")
            .withProperty("DB_USERNAME", "tunit_assessment").withProperty("DB_PASSWORD", "PRIVATE_TEST_CANARY")
            .withProperty("server.port", "8081").withProperty("server.address", "127.0.0.1")
            .withProperty("server.servlet.session.cookie.name", AssessmentHttpPolicy.COOKIE)
            .withProperty("server.servlet.session.cookie.secure", "false").withProperty("server.servlet.session.cookie.http-only", "true")
            .withProperty("server.servlet.session.cookie.same-site", "lax").withProperty("ASSESSMENT_HTTP_EXPIRES_AT", now.plusSeconds(86400).toString());
    }
    @Test void onlyExactAssessmentOriginAndSyntheticEmailsArePermitted() {
        var policy = new AssessmentHttpPolicy(configured(), clock);
        assertThat(policy.allowsPublicUrl(AssessmentHttpPolicy.ORIGIN)).isTrue();
        assertThat(policy.allowsPublicUrl("http://s.jedutools.io:23108")).isFalse();
        assertThat(policy.allowsPublicUrl("http://s.jedutools.io:23107.evil.test")).isFalse();
        assertThat(policy.allowsRequest("s.jedutools.io:23107", AssessmentHttpPolicy.ORIGIN)).isTrue();
        assertThat(policy.allowsRequest("s.jedutools.io:23108", null)).isFalse();
        assertThat(policy.allowsRequest("s.jedutools.io:23107", "http://s.jedutools.io:23108")).isFalse();
        assertThatCode(() -> policy.requireSyntheticEmail("grader@example.test")).doesNotThrowAnyException();
        assertThatThrownBy(() -> policy.requireSyntheticEmail("real@example.com")).isInstanceOf(com.tunit.common.error.BusinessException.class);
    }
    @Test void expiredEnvironmentClosesAnAlreadyRunningSessionWithoutATimer() {
        var env = configured();
        class MovingClock extends Clock {
            Instant value = now;
            public Instant instant() { return value; }
            public ZoneId getZone() { return ZoneOffset.UTC; }
            public Clock withZone(ZoneId zone) { return this; }
        }
        var moving = new MovingClock(); var policy = new AssessmentHttpPolicy(env, moving);
        assertThat(policy.open()).isTrue(); moving.value = now.plusSeconds(86400);
        assertThat(policy.open()).isFalse();
        assertThat(policy.allowsRequest("s.jedutools.io:23107", null)).isFalse();
    }
    @Test void insecureOrProductionDatabaseConfigurationsFailClosedWithoutValues() {
        for (var key : new String[]{"ASSESSMENT_HTTP_ENABLED", "DB_URL", "DB_USERNAME", "server.address", "server.servlet.session.cookie.http-only", "APP_PUBLIC_URL"}) {
            var env = configured().withProperty(key, "PRIVATE_TEST_CANARY");
            assertThatThrownBy(() -> new AssessmentHttpPolicy(env, clock)).hasMessageContaining(key).hasMessageNotContaining("PRIVATE_TEST_CANARY");
        }
    }
    @Test void prodCannotBeCombinedWithAssessmentOrDowngraded() {
        var env = configured(); env.setActiveProfiles("prod", "assessment-http");
        assertThatThrownBy(() -> new AssessmentHttpPolicy(env, clock)).hasMessageContaining("SPRING_PROFILES_ACTIVE");
        env.setActiveProfiles("prod");
        assertThatThrownBy(() -> ProductionEnvironment.validate(env)).hasMessageContaining("APP_PUBLIC_URL", "SESSION_COOKIE_SECURE");
    }
    @Test void missingExpiredOrUnboundedWindowsAreRejected() {
        for (var expiry : new String[]{"", "not-a-date", now.toString(), now.plus(Duration.ofDays(32)).toString()})
            assertThatThrownBy(() -> new AssessmentHttpPolicy(configured().withProperty("ASSESSMENT_HTTP_EXPIRES_AT", expiry), clock)).hasMessageContaining("ASSESSMENT_HTTP_EXPIRES_AT");
    }
    @Test void ordinaryProfilesKeepExistingUrlAndEmailPolicies() {
        var env = new MockEnvironment(); env.setActiveProfiles("test");
        var policy = new AssessmentHttpPolicy(env, clock);
        assertThat(policy.allowsPublicUrl(AssessmentHttpPolicy.ORIGIN)).isFalse();
        assertThat(policy.allowsPublicUrl("https://example.test")).isTrue();
        assertThat(policy.allowsPublicUrl("http://localhost:5173")).isTrue();
        assertThatCode(() -> policy.requireSyntheticEmail("ordinary@example.com")).doesNotThrowAnyException();
    }
}
