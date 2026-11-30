package com.tunit.music.importing;

import java.nio.*;
import java.nio.channels.*;
import java.nio.file.*;
import java.nio.file.attribute.PosixFilePermissions;
import java.time.Clock;
import java.time.Duration;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Map;
import java.util.List;
import java.util.Set;

/** One host's file budget coordinates web JVMs and the existing CLI on the same machine/user.
 * Multi-host shared-egress deployments must enable a single outbound worker or share this directory.
 * Fail closed on lock/filesystem errors; stores timestamps only, never queries or credentials. */
public final class SharedProviderBudget {
    private static final Object JVM_LOCK=new Object();
    private final Path directory;private final Clock clock;
    public SharedProviderBudget(){this(defaultDirectory(),Clock.systemUTC());}
    public SharedProviderBudget(Path directory,Clock clock){this.directory=directory;this.clock=clock;}
    private static Path defaultDirectory(){String configured=System.getenv("TUNIT_PROVIDER_BUDGET_DIRECTORY");return configured==null||configured.isBlank()?Path.of(System.getProperty("java.io.tmpdir"),"tunit-provider-budget-"+System.getProperty("user.name")):Path.of(configured);}
    public boolean take(String host){return update(host,false,0);}
    public void defer(String host,long until){update(host,true,until);}
    public void deferResponse(String host,ProviderHttp.Response response){
        if(response.status()!=429&&response.headers().keySet().stream().noneMatch(k->k.equalsIgnoreCase("Retry-After")))return;
        long delay=retryDelayMillis(response.headers(),clock),now=clock.millis();defer(host,delay>Long.MAX_VALUE-now?Long.MAX_VALUE:now+delay);
    }
    public static long retryDelayMillis(Map<String,List<String>> headers,Clock clock){
        String value=headers.entrySet().stream().filter(e->e.getKey().equalsIgnoreCase("Retry-After")).flatMap(e->e.getValue().stream()).findFirst().orElse("60");
        try{
            if(value.matches("[0-9]+"))return Math.max(1000,new java.math.BigInteger(value).multiply(java.math.BigInteger.valueOf(1000)).min(java.math.BigInteger.valueOf(Long.MAX_VALUE/2)).longValue());
            return Math.max(1000,Duration.between(clock.instant(),ZonedDateTime.parse(value,DateTimeFormatter.RFC_1123_DATE_TIME).toInstant()).toMillis());
        }catch(ArithmeticException overflow){return Long.MAX_VALUE/2;}catch(Exception invalid){return 60_000;}
    }
    private boolean update(String host,boolean defer,long until){
        if(!Set.of("musicbrainz.org","www.theaudiodb.com","coverartarchive.org").contains(host))return false;
        synchronized(JVM_LOCK){
            try {
                if(Files.isSymbolicLink(directory))return false;
                try{Files.createDirectory(directory,PosixFilePermissions.asFileAttribute(PosixFilePermissions.fromString("rwx------")));}catch(FileAlreadyExistsException exists){if(!Files.isDirectory(directory,LinkOption.NOFOLLOW_LINKS))return false;}
                Path file=directory.resolve(host+".budget");
                try(var channel=FileChannel.open(file,Set.of(StandardOpenOption.CREATE,StandardOpenOption.READ,StandardOpenOption.WRITE,LinkOption.NOFOLLOW_LINKS),PosixFilePermissions.asFileAttribute(PosixFilePermissions.fromString("rw-------")))){
                    try(var lock=channel.tryLock()){
                        if(lock==null)return false;
                        var data=ByteBuffer.allocate(8);channel.read(data);data.flip();long next=data.remaining()==8?data.getLong():0,now=clock.millis();
                        if(!defer&&next>now)return false;
                        long target=defer?Math.max(next,until):now+(host.equals("www.theaudiodb.com")?2100:1100);
                        data.clear().putLong(target).flip();channel.position(0);while(data.hasRemaining())channel.write(data);channel.truncate(8);channel.force(false);return true;
                    }
                }
            }catch(Exception failure){return false;}
        }
    }
}
