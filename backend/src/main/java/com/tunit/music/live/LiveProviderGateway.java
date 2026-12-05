package com.tunit.music.live;

import com.tunit.music.importing.*;
import java.net.URI;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.*;
import java.util.function.Function;
import org.springframework.stereotype.Component;
import static com.tunit.music.live.LiveCatalogTypes.*;

/** No sleeping/retries on request threads. Single-flight, bounded cache, shared outbound slots, circuits. */
@Component
public class LiveProviderGateway {
    private final LiveProviderTransport transport;private final SharedProviderBudget budget;private final LiveCatalogProperties config;private final Clock clock;
    private final BoundedExpiryCache<String,ProviderResult> cache;
    private final ConcurrentHashMap<String,CompletableFuture<ProviderResult>> flights=new ConcurrentHashMap<>();
    private static final class Circuit {int failures;long until;}
    private final EnumMap<Provider,Circuit> circuits=new EnumMap<>(Provider.class);
    private final org.slf4j.Logger log=org.slf4j.LoggerFactory.getLogger(getClass());
    private final EnumMap<Provider,Long> nextWarning=new EnumMap<>(Provider.class);
    public LiveProviderGateway(LiveProviderTransport transport,SharedProviderBudget budget,LiveCatalogProperties config,Clock clock){this.transport=transport;this.budget=budget;this.config=config;this.clock=clock;cache=new BoundedExpiryCache<>(clock,config.getCacheCapacity());for(var p:Provider.values())circuits.put(p,new Circuit());}
    public boolean cached(Provider provider,String key){return cache.get(provider+":"+CandidateTokenStore.hash(key))!=null;}
    public ProviderResult cachedResult(Provider provider,String key){return cache.get(provider+":"+CandidateTokenStore.hash(key));}
    public ProviderResult request(Provider provider,String key,URI uri,String agent,long deadline,Function<String,ProviderResult> parse){
        String hashed=provider+":"+CandidateTokenStore.hash(key);var hit=cache.get(hashed);if(hit!=null){diagnostic(provider,hit.status(),"SEARCH","HIT",0,null,null,0);return hit;}
        var own=new CompletableFuture<ProviderResult>();var prior=flights.putIfAbsent(hashed,own);
        if(prior!=null){try{return prior.get(Math.max(1,deadline-System.nanoTime()),TimeUnit.NANOSECONDS);}catch(InterruptedException e){Thread.currentThread().interrupt();return ProviderResult.state(provider,ProviderStatus.UNAVAILABLE);}catch(Exception e){return ProviderResult.state(provider,ProviderStatus.UNAVAILABLE);}}
        long started=System.nanoTime();int calls=0;Integer httpStatus=null;String failure=null;ProviderResult result;
        try{
            if(flights.size()>100){result=limited(provider,1);own.complete(result);flights.remove(hashed,own);return result;}
            ProviderHttp.validateEndpoint(uri);MusicBrainzClient.validateAgent(agent);
            var circuit=circuits.get(provider);
            synchronized(circuit){if(circuit.until>clock.millis()){result=limitedOrUnavailable(provider,circuit);diagnostic(provider,result.status(),"SEARCH","SKIP",0,null,"CIRCUIT_OPEN",0);own.complete(result);flights.remove(hashed,own);return result;}}
            int timeout=(int)Math.min(config.getProviderTimeoutMs(),(deadline-System.nanoTime())/1_000_000);
            if(timeout<1){result=ProviderResult.state(provider,ProviderStatus.UNAVAILABLE);}
            else if(!budget.take(uri.getHost()))result=limited(provider,3);
            else{
                calls=1;var response=transport.get(uri,agent,timeout);httpStatus=response.status();
                if(response.status()==200){result=parse.apply(response.body());synchronized(circuit){circuit.failures=0;circuit.until=0;}}
                else if(response.status()==429){long delay=retryMillis(response.headers());long until=saturatedAdd(clock.millis(),delay);budget.defer(uri.getHost(),until);synchronized(circuit){circuit.failures=-1;circuit.until=until;}result=limited(provider,(int)Math.min(Integer.MAX_VALUE,(delay+999)/1000));}
                else {
                    failed(circuit,response.headers(),uri.getHost());
                    boolean deferred=response.headers().keySet().stream().anyMatch(k->k.equalsIgnoreCase("Retry-After"));
                    result=new ProviderResult(provider,ProviderStatus.UNAVAILABLE,List.of(),false,deferred?(int)Math.min(Integer.MAX_VALUE,(retryMillis(response.headers())+999)/1000):0);
                }
            }
        }catch(InterruptedException e){Thread.currentThread().interrupt();result=ProviderResult.state(provider,ProviderStatus.UNAVAILABLE);failed(circuits.get(provider),Map.of(),uri.getHost());}
        catch(Exception invalid){failure=invalid.getClass().getSimpleName();result=ProviderResult.state(provider,ProviderStatus.UNAVAILABLE);failed(circuits.get(provider),Map.of(),uri.getHost());}
        try{
            long ttl=result.status()==ProviderStatus.OK?config.getCacheTtlSeconds()*1000L:config.getNegativeTtlSeconds()*1000L;
            if(result.status()==ProviderStatus.RATE_LIMITED&&result.retryAfterSeconds()>0)ttl=Math.min(ttl,result.retryAfterSeconds()*1000L);
            cache.put(hashed,result,ttl);own.complete(result);
            String operation=uri.getPath().endsWith("/")||uri.getPath().contains("search")?"SEARCH":"LOOKUP";
            diagnostic(provider,result.status(),operation,"MISS",calls,httpStatus,failure,(System.nanoTime()-started)/1_000_000);
            return result;
        }finally{flights.remove(hashed,own);}
    }
    private void diagnostic(Provider provider,ProviderStatus status,String operation,String cache,int calls,Integer httpStatus,String failure,long latency) {
        boolean warning=status==ProviderStatus.UNAVAILABLE||status==ProviderStatus.RATE_LIMITED;
        if(warning) synchronized(nextWarning) {
            long now=clock.millis();if(nextWarning.getOrDefault(provider,0L)>now)return;nextWarning.put(provider,now+30_000);
        }
        var event=warning?log.atWarn():log.atInfo();
        event.log("liveCatalog provider={} operation={} cache={} status={} calls={} httpStatus={} failure={} latencyMs={}",provider,operation,cache,status,calls,httpStatus,failure,latency);
    }
    private ProviderResult limited(Provider p,int seconds){return new ProviderResult(p,ProviderStatus.RATE_LIMITED,List.of(),false,seconds);}
    private ProviderResult limitedOrUnavailable(Provider p,Circuit c){int remaining=(int)Math.min(Integer.MAX_VALUE,Math.max(1,(c.until-clock.millis()+999)/1000));return c.failures<0?limited(p,remaining):new ProviderResult(p,ProviderStatus.UNAVAILABLE,List.of(),false,remaining);}
    private void failed(Circuit c,Map<String,List<String>> headers,String host){synchronized(c){if(++c.failures>=3)c.until=Math.max(c.until,clock.millis()+30_000);if(headers.keySet().stream().anyMatch(k->k.equalsIgnoreCase("Retry-After"))){long until=saturatedAdd(clock.millis(),retryMillis(headers));c.until=Math.max(c.until,until);budget.defer(host,until);}}}
    private long retryMillis(Map<String,List<String>> headers){
        return SharedProviderBudget.retryDelayMillis(headers,clock);
    }
    private long saturatedAdd(long a,long b){return b>Long.MAX_VALUE-a?Long.MAX_VALUE:a+b;}
}
