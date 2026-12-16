package com.tunit;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class TunitApplication {
    public static void main(String[] args) {
        if (args.length > 0 && args[0].equals("--catalog-import")) {
            int status = com.tunit.music.importing.CatalogImportCli.run(java.util.Arrays.copyOfRange(args, 1, args.length), System.out, System.err);
            if (status != 0) System.exit(status);
            return;
        }
        var application=new SpringApplication(TunitApplication.class);
        application.addInitializers(context -> com.tunit.config.ProductionEnvironment.validate(context.getEnvironment()));
        application.addListeners((org.springframework.context.ApplicationListener<org.springframework.boot.context.event.ApplicationFailedEvent>) event ->
            org.slf4j.LoggerFactory.getLogger(com.tunit.common.logging.LifecycleLog.class).error("lifecycle state=FAILED exceptionType={}",event.getException().getClass().getSimpleName()));
        application.run(args);
    }
}
