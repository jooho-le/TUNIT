package com.tunit.common.logging;

import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.filter.Filter;
import ch.qos.logback.core.spi.FilterReply;
import java.util.Set;

/** Production output is an allowlist of reviewed metadata emitters, never arbitrary framework messages. */
public final class OperationalLogFilter extends Filter<ILoggingEvent> {
    private static final Set<String> ALLOWED=Set.of(
        "com.tunit.common.api.ApiRequestLogFilter", "com.tunit.common.error.ApiExceptionHandler",
        "com.tunit.music.live.LiveProviderGateway", "com.tunit.music.live.UnifiedCatalogSearchService",
        "com.tunit.common.logging.LifecycleLog", "com.tunit.music.importing.CatalogImportCli");
    @Override public FilterReply decide(ILoggingEvent event) {
        return ALLOWED.contains(event.getLoggerName())?FilterReply.NEUTRAL:FilterReply.DENY;
    }
}
