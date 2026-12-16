package com.tunit.common.logging;

import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

@Component
public class LifecycleLog {
    @EventListener(ApplicationReadyEvent.class) public void ready() {
        LoggerFactory.getLogger(LifecycleLog.class).info("lifecycle state=READY");
    }
}
