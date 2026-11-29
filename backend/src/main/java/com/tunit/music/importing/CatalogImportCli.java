package com.tunit.music.importing;

import com.tunit.music.SafeCatalogLinks;
import java.io.PrintStream;
import java.nio.channels.*;
import java.nio.file.*;
import java.time.Clock;
import java.util.*;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.persistence.autoconfigure.EntityScan;
import org.springframework.context.annotation.*;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.json.JsonMapper;

/** A short-lived, non-web process. It exposes no administrator HTTP endpoint. */
public final class CatalogImportCli {
    private CatalogImportCli() {}
    public static int run(String[] args, PrintStream out, PrintStream error) {
        var json=JsonMapper.builder().enable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES).build();
        try {
            if(args.length==0 || Arrays.asList(args).contains("--help")) {
                out.println("Usage: import-music.sh --manifest FILE [--dry-run|--apply]\n       import-music.sh --search-artist QUERY | --search-recording QUERY\nDefault: dry-run; writes only with --apply. Use a dedicated development PostgreSQL. No .env file is auto-loaded.");return 0;
            }
            String manifest=null,search=null,kind=null;boolean apply=false,mode=false;
            for(int i=0;i<args.length;i++) {
                switch(args[i]) {
                    case "--manifest" -> {if(manifest!=null || i+1==args.length) throw new IllegalArgumentException("CLI_ARGUMENTS");manifest=args[++i];}
                    case "--apply","--dry-run" -> {if(mode) throw new IllegalArgumentException("CLI_ARGUMENTS");apply=args[i].equals("--apply");mode=true;}
                    case "--search-artist","--search-recording" -> {if(search!=null || i+1==args.length) throw new IllegalArgumentException("CLI_ARGUMENTS");kind=args[i].substring("--search-".length());search=args[++i];}
                    default -> throw new IllegalArgumentException("CLI_ARGUMENTS");
                }
            }
            if((manifest==null)==(search==null) || search!=null && mode) throw new IllegalArgumentException("CLI_ARGUMENTS");
            Path lockPath=Path.of(System.getProperty("java.io.tmpdir"),"tunit-catalog-import-"+System.getProperty("user.name")+".lock");
            try(var channel=FileChannel.open(lockPath,StandardOpenOption.CREATE,StandardOpenOption.WRITE,LinkOption.NOFOLLOW_LINKS)) {
                FileLock lock=channel.tryLock();if(lock==null) throw new IllegalStateException("IMPORT_ALREADY_RUNNING");
                try(lock) {
                    if(search!=null) {
                        try(var http=new ProviderHttp()) {
                            var music=new MusicBrainzClient(http,Boolean.parseBoolean(System.getenv("MUSICBRAINZ_ENABLED")),System.getenv("MUSICBRAINZ_USER_AGENT"));
                            var root=music.search(kind,search);List<Map<String,String>> candidates=new ArrayList<>();
                            for(var candidate:root.path(kind.equals("artist")?"artists":"recordings")) candidates.add(Map.of("mbid",candidate.path("id").asText(),"name",candidate.path(kind.equals("artist")?"name":"title").asText(),"status","REVIEW_REQUIRED"));
                            out.println(json.writeValueAsString(candidates));return 0;
                        }
                    }
                    Path file=Path.of(manifest);
                    byte[] data;
                    try(var stream=Files.newInputStream(file)){data=stream.readNBytes(2_097_153);}
                    if(data.length>2_097_152) throw new IllegalArgumentException("MANIFEST_TOO_LARGE");
                    ImportManifest input=json.readValue(data,ImportManifest.class);
                    var app=new SpringApplication(ImportContext.class);app.setWebApplicationType(WebApplicationType.NONE);app.setAdditionalProfiles("catalog-import");
                    // CLI args override application.yml: dry-run must not migrate a database on startup.
                    // Only this separate CLI suppresses framework exception payloads; summaries/codes remain visible.
                    try(var context=app.run("--spring.main.web-application-type=none","--spring.flyway.enabled="+apply,"--spring.jpa.hibernate.ddl-auto=validate","--spring.main.banner-mode=off","--logging.level.root=OFF")) {
                        var service=context.getBean(CatalogImportService.class);var plan=service.prepare(input);
                        if(apply && plan.providerFailure()) {
                            out.println(json.writeValueAsString(new CatalogImportService.Report(false,0,0,0,0,plan.reviews().size(),plan.reviews())));
                            error.println("IMPORT_PROVIDER_FAILURE_NO_WRITES");return 2;
                        }
                        var report=service.execute(plan,apply);
                        out.println(json.writeValueAsString(report));
                        return plan.providerFailure()?2:0;
                    }
                }
            }
        } catch(ProviderHttp.Failure failure) {error.println(failure.code);return 2;}
        catch(org.springframework.dao.DataAccessException failure) {error.println("IMPORT_DATABASE_FAILURE_NO_CATALOG_WRITES");return 2;}
        catch(Exception failure) {error.println("IMPORT_FAILED: check manifest, configuration, reviewed identities and database report; no exception payload is printed.");return 2;}
    }
    @Configuration(proxyBeanMethods=false)
    @Profile("catalog-import")
    @EnableAutoConfiguration
    @EntityScan(basePackages="com.tunit")
    @EnableJpaRepositories(basePackages="com.tunit")
    @Import({ProviderConfig.class,SafeCatalogLinks.class,CatalogImportService.class})
    public static class ImportContext {
        @Bean Clock importClock() {return Clock.systemUTC();}
    }
}
