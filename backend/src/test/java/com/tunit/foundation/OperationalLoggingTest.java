package com.tunit.foundation;

import ch.qos.logback.classic.*;
import ch.qos.logback.classic.encoder.PatternLayoutEncoder;
import ch.qos.logback.core.rolling.*;
import ch.qos.logback.core.util.FileSize;
import com.tunit.common.logging.OperationalLogFilter;
import java.nio.file.*;
import java.time.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.assertj.core.api.Assertions.*;

class OperationalLoggingTest {
    @TempDir Path directory;
    @Test void realRollingAppenderLimitsArchivesAndNeverWritesUnknownLoggerOrExceptionPayload() throws Exception {
        var context=new LoggerContext();context.setMDCAdapter(new ch.qos.logback.classic.util.LogbackMDCAdapter());context.start();
        var appender=new RollingFileAppender<ch.qos.logback.classic.spi.ILoggingEvent>();appender.setContext(context);appender.setName("test-only");appender.setFile(directory.resolve("application.log").toString());
        var filter=new OperationalLogFilter();filter.start();appender.addFilter(filter);
        var encoder=new PatternLayoutEncoder();encoder.setContext(context);encoder.setPattern("%d{ISO8601,UTC} %msg%n%nopex");encoder.start();appender.setEncoder(encoder);
        var rolling=new SizeAndTimeBasedRollingPolicy<ch.qos.logback.classic.spi.ILoggingEvent>();rolling.setContext(context);rolling.setParent(appender);
        rolling.setFileNamePattern(directory.resolve("application.%d{yyyy-MM-dd,UTC}.%i.log.gz").toString());rolling.setMaxFileSize(FileSize.valueOf("1KB"));rolling.setMaxHistory(14);rolling.setTotalSizeCap(FileSize.valueOf("4KB"));rolling.setCleanHistoryOnStart(true);rolling.start();appender.setRollingPolicy(rolling);appender.start();
        var logger=context.getLogger("com.tunit.common.api.ApiRequestLogFilter");logger.setLevel(Level.INFO);logger.setAdditive(false);logger.addAppender(appender);
        var blocked=context.getLogger("unreviewed.framework");blocked.setLevel(Level.DEBUG);blocked.addAppender(appender);blocked.error("PRIVATE_SQL_BODY_COOKIE_CANARY");
        for(int i=0;i<500;i++)logger.info("requestId=00000000-0000-4000-8000-000000000001 method=GET path=/api/unmatched status=200 durationMs={} errorCode=null",i);
        logger.error("API failure exceptionType=RuntimeException",new IllegalStateException("PRIVATE_EXCEPTION_CANARY"));
        Thread.sleep(700);
        appender.stop();rolling.stop();
        // Compression and retention are asynchronous. Check the cap after the real
        // retention pass completes, not after an arbitrary sleep racing its last archive.
        rolling.getTimeBasedFileNamingAndTriggeringPolicy().getArchiveRemover()
            .cleanAsynchronously(Instant.now()).get(5,java.util.concurrent.TimeUnit.SECONDS);
        context.stop();
        long archived;
        try(var paths=Files.list(directory)){archived=paths.filter(p->p.toString().endsWith(".gz")).mapToLong(p->{try{return Files.size(p);}catch(Exception e){throw new RuntimeException(e);}}).sum();}
        assertThat(archived).isLessThanOrEqualTo(4096);
        String active=Files.readString(directory.resolve("application.log"));assertThat(active).doesNotContain("PRIVATE_EXCEPTION_CANARY","PRIVATE_SQL_BODY_COOKIE_CANARY").contains("exceptionType=RuntimeException");
    }
}
