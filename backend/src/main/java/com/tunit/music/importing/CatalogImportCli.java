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
    private static void audit(String runId,boolean apply,int inserts,int updates,int reviews) {
        org.slf4j.LoggerFactory.getLogger(CatalogImportCli.class).info("catalogImport runId={} action={} inserts={} updates={} reviewCount={}",runId,apply?"APPLY":"DRY_RUN",inserts,updates,reviews);
    }
    public static int run(String[] args, PrintStream out, PrintStream error) {
        String runId=UUID.randomUUID().toString();
        var json=JsonMapper.builder().enable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES).build();
        try {
            if(args.length==0 || Arrays.asList(args).contains("--help")) {
                out.println("Usage: import-music.sh --manifest FILE [--dry-run|--apply]\n       import-music.sh --manual-manifest FILE [--dry-run|--apply]\n       import-music.sh --audiodb-manifest FILE [--dry-run|--apply]\n       import-music.sh --diagnose-musicbrainz\n       import-music.sh --search-artist QUERY | --search-recording QUERY\nArtwork enrichment: --artwork-manifest FILE [--dry-run|--apply] (existing artwork_url only).\nDefault: dry-run; writes only with --apply. Manual mode makes no external requests. No .env file is auto-loaded.");return 0;
            }
            String manifest=null,manifestKind=null,search=null,kind=null;boolean apply=false,mode=false,diagnose=false;
            for(int i=0;i<args.length;i++) {
                switch(args[i]) {
                    case "--manifest","--manual-manifest","--audiodb-manifest","--artwork-manifest" -> {if(manifest!=null || i+1==args.length) throw new IllegalArgumentException("CLI_ARGUMENTS");manifestKind=args[i];manifest=args[++i];}
                    case "--diagnose-musicbrainz" -> {if(diagnose)throw new IllegalArgumentException("CLI_ARGUMENTS");diagnose=true;}
                    case "--apply","--dry-run" -> {if(mode) throw new IllegalArgumentException("CLI_ARGUMENTS");apply=args[i].equals("--apply");mode=true;}
                    case "--search-artist","--search-recording" -> {if(search!=null || i+1==args.length) throw new IllegalArgumentException("CLI_ARGUMENTS");kind=args[i].substring("--search-".length());search=args[++i];}
                    default -> throw new IllegalArgumentException("CLI_ARGUMENTS");
                }
            }
            if((manifest!=null?1:0)+(search!=null?1:0)+(diagnose?1:0)!=1 || (search!=null || diagnose) && mode) throw new IllegalArgumentException("CLI_ARGUMENTS");
            Path lockPath=Path.of(System.getProperty("java.io.tmpdir"),"tunit-catalog-import-"+System.getProperty("user.name")+".lock");
            try(var channel=FileChannel.open(lockPath,StandardOpenOption.CREATE,StandardOpenOption.WRITE,LinkOption.NOFOLLOW_LINKS)) {
                FileLock lock=channel.tryLock();if(lock==null) throw new IllegalStateException("IMPORT_ALREADY_RUNNING");
                try(lock) {
                    if(search!=null || diagnose) {
                        try(var http=new ProviderHttp()) {
                            var music=new MusicBrainzClient(http,Boolean.parseBoolean(System.getenv("MUSICBRAINZ_ENABLED")),System.getenv("MUSICBRAINZ_USER_AGENT"));
                            if(diagnose){var results=music.diagnose();out.println(json.writeValueAsString(results));return results.stream().allMatch(r->Objects.equals(r.httpStatus(),200))?0:2;}
                            var root=music.search(kind,search);List<Map<String,String>> candidates=new ArrayList<>();
                            for(var candidate:root.path(kind.equals("artist")?"artists":"recordings")) candidates.add(Map.of("mbid",candidate.path("id").asText(),"name",candidate.path(kind.equals("artist")?"name":"title").asText(),"status","REVIEW_REQUIRED"));
                            out.println(json.writeValueAsString(candidates));return 0;
                        }
                    }
                    Path file=Path.of(manifest);
                    byte[] data;
                    try(var stream=Files.newInputStream(file)){data=stream.readNBytes(2_097_153);}
                    if(data.length>2_097_152) throw new IllegalArgumentException("MANIFEST_TOO_LARGE");
                    Object input;
                    if("--artwork-manifest".equals(manifestKind))input=ReviewedArtworkManifest.read(file);
                    else if("--manifest".equals(manifestKind))input=json.readValue(data,ImportManifest.class);
                    else {
                        var reviewed=json.readValue(data,ReviewedCatalogManifest.class);
                        if(!reviewed.provider().equals("--manual-manifest".equals(manifestKind)?"MANUAL_REVIEWED":"THEAUDIODB"))throw new IllegalArgumentException("MANIFEST_ROUTE_PROVIDER_MISMATCH");
                        input=reviewed;
                    }
                    var app=new SpringApplication(ImportContext.class);app.setWebApplicationType(WebApplicationType.NONE);app.setAdditionalProfiles("catalog-import");
                    // CLI args override application.yml: dry-run must not migrate a database on startup.
                    // Only this separate CLI suppresses framework exception payloads; summaries/codes remain visible.
                    try(var context=app.run("--spring.main.web-application-type=none","--spring.flyway.enabled="+apply,"--spring.jpa.hibernate.ddl-auto=validate","--spring.main.banner-mode=off","--logging.level.root=OFF")) {
                        if(input instanceof ReviewedArtworkManifest artwork){var result=context.getBean(ArtworkEnrichmentService.class).execute(artwork,apply);audit(runId,apply,result.inserts(),result.updates(),result.reviewCount());out.println(json.writeValueAsString(result));return 0;}
                        boolean providerFailure;java.util.List<CatalogImportService.Review> reviews;CatalogImportService.Report report;
                        if(input instanceof ImportManifest original) {
                            var service=context.getBean(CatalogImportService.class);var plan=service.prepare(original);
                            providerFailure=plan.providerFailure();reviews=plan.reviews();
                            report=apply && providerFailure?null:service.execute(plan,apply);
                        } else {
                            var plan=context.getBean(ReviewedCatalogAdapter.class).prepare((ReviewedCatalogManifest)input);
                            providerFailure=plan.providerFailure();reviews=plan.reviews();
                            report=apply && providerFailure?null:context.getBean(CatalogWriter.class).execute(plan,apply);
                        }
                        if(report==null){audit(runId,apply,0,0,reviews.size());out.println(json.writeValueAsString(new CatalogImportService.Report(false,0,0,0,0,reviews.size(),reviews)));error.println("IMPORT_PROVIDER_FAILURE_NO_WRITES");return 2;}
                        audit(runId,apply,report.inserts(),report.updates(),report.reviewCount());
                        out.println(json.writeValueAsString(report));
                        return providerFailure?2:0;
                    }
                }
            }
        } catch(ProviderHttp.Failure failure) {error.println(failure.code);return 2;}
        catch(CatalogWriter.IdentityConflict failure){error.println("CATALOG_IDENTITY_CONFLICT_NO_WRITES");return 2;}
        catch(org.springframework.dao.DataAccessException failure) {error.println("IMPORT_DATABASE_FAILURE_NO_CATALOG_WRITES");return 2;}
        catch(Exception failure) {error.println("IMPORT_FAILED: check manifest, configuration, reviewed identities and database report; no exception payload is printed.");return 2;}
    }
    @Configuration(proxyBeanMethods=false)
    @Profile("catalog-import")
    @EnableAutoConfiguration
    @EntityScan(basePackages="com.tunit")
    @EnableJpaRepositories(basePackages="com.tunit")
    @Import({ProviderConfig.class,SafeCatalogLinks.class,CatalogImportService.class,CatalogWriter.class,ReviewedCatalogAdapter.class,ArtworkEnrichmentService.class})
    public static class ImportContext {
        @Bean Clock importClock() {return Clock.systemUTC();}
    }
}
