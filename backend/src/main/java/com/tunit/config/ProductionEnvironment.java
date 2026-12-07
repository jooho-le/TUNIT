package com.tunit.config;

import java.net.URI;
import java.util.*;
import org.springframework.core.env.Environment;

/** Fail with variable names only; values and provider credentials never enter diagnostics. */
public final class ProductionEnvironment {
    private ProductionEnvironment() {}
    public static void validate(Environment env) {
        AssessmentHttpPolicy.validateConfiguration(env, java.time.Clock.systemUTC());
        if(!Arrays.asList(env.getActiveProfiles()).contains("prod")) return;
        var invalid=new ArrayList<String>();
        for(String key:List.of("DB_URL","DB_USERNAME","DB_PASSWORD")) if(env.getProperty(key,"").isBlank()) invalid.add(key);
        String db=env.getProperty("DB_URL","");
        if(!db.isBlank() && (!db.startsWith("jdbc:postgresql://") || db.matches("(?i).*password=.*"))) invalid.add("DB_URL");
        try {
            URI url=URI.create(env.getProperty("APP_PUBLIC_URL",""));
            if(!"https".equals(url.getScheme()) || url.getHost()==null || url.getUserInfo()!=null || url.getRawQuery()!=null || url.getFragment()!=null) invalid.add("APP_PUBLIC_URL");
        } catch(IllegalArgumentException ignored) { invalid.add("APP_PUBLIC_URL"); }
        if(!"true".equalsIgnoreCase(env.getProperty("SESSION_COOKIE_SECURE","true"))) invalid.add("SESSION_COOKIE_SECURE");
        if(!invalid.isEmpty()) {
            String keys=String.join(",",new LinkedHashSet<>(invalid));
            org.slf4j.LoggerFactory.getLogger(com.tunit.common.logging.LifecycleLog.class).error("lifecycle state=CONFIG_INVALID keys={}",keys);
            throw new IllegalStateException("TUNIT_CONFIGURATION_INVALID: "+keys);
        }
    }
}
