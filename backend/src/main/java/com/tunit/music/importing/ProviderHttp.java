package com.tunit.music.importing;

import java.io.*;
import java.net.URI;
import java.net.http.*;
import java.time.Duration;
import java.util.*;
import java.util.function.LongSupplier;
import java.nio.ByteBuffer;
import java.util.concurrent.*;

/** Fixed provider hosts only; no implicit redirects, unbounded body, or URL/body logging. */
public final class ProviderHttp implements AutoCloseable {
    public record Response(int status, Map<String, List<String>> headers, String body) {}
    @FunctionalInterface public interface Exchange { Response get(URI uri, String agent) throws IOException, InterruptedException; }
    @FunctionalInterface public interface Pause { void sleep(long millis) throws InterruptedException; }
    public static final class Failure extends RuntimeException {
        public final String code;
        public final String diagnostic;
        public final Integer httpStatus;
        public final int attempts;
        public Failure(String code) { this(code,code,null,0); }
        public Failure(String code,String diagnostic,Integer httpStatus,int attempts) {
            super(code);this.code=code;this.diagnostic=diagnostic;this.httpStatus=httpStatus;this.attempts=attempts;
        }
    }
    public record Diagnostic(String operation, Integer httpStatus, String diagnostic, int attempts) {}
    private final Exchange exchange;
    private final Pause pause;
    private final LongSupplier millis;
    private final SharedProviderBudget shared;
    private final Map<String, Long> next = new HashMap<>();
    public ProviderHttp() { this(jdk(), Thread::sleep, () -> System.nanoTime() / 1_000_000, new SharedProviderBudget()); }
    public ProviderHttp(Exchange exchange, Pause pause, LongSupplier millis) { this(exchange,pause,millis,null); }
    public ProviderHttp(Exchange exchange, Pause pause, LongSupplier millis, SharedProviderBudget shared) { this.exchange = exchange; this.pause = pause; this.millis = millis; this.shared=shared; }
    public Response get(URI uri, String agent) { return request(uri,agent,3); }
    /** A diagnostic is one request, never the normal three-attempt collection policy. */
    public Diagnostic inspect(String operation,URI uri,String agent) {
        try { var result=request(uri,agent,1);return new Diagnostic(operation,result.status(),"HTTP_"+result.status(),1); }
        catch(Failure failure){return new Diagnostic(operation,failure.httpStatus,failure.diagnostic,failure.attempts);}
    }
    private synchronized Response request(URI uri, String agent,int attempts) {
        String host = uri.getHost();
        validateEndpoint(uri);
        long interval = "www.theaudiodb.com".equals(host) ? 2100 : 1100;
        for (int attempt = 0; attempt < attempts; attempt++) {
            try {
                long wait = Math.max(0, next.getOrDefault(host, millis.getAsLong()) - millis.getAsLong());
                if (wait > 0) pause.sleep(wait);
                if(shared!=null){boolean acquired=false;for(int slot=0;slot<3;slot++){if(shared.take(host)){acquired=true;break;}pause.sleep(interval);}if(!acquired)throw new Failure("PROVIDER_BUDGET_BUSY");}
                next.put(host, millis.getAsLong() + interval);
                Response response = exchange.get(uri, agent);
                if(shared!=null && response.status()!=200 && response.status()!=404)shared.deferResponse(host,response);
                if (response.status() == 200 || response.status() == 404) return response;
                if (response.status() != 429 && response.status() != 503 && response.status() != 502 && response.status() != 504)
                    throw new Failure("PROVIDER_HTTP_ERROR","HTTP_"+response.status(),response.status(),attempt+1);
                if (attempt == attempts-1) throw new Failure("PROVIDER_UNAVAILABLE","HTTP_"+response.status(),response.status(),attempt+1);
                long backoff = response.status() == 429 ? 60_000 : 1100L * (1L << attempt);
                // Honor Retry-After only within this bounded CLI operation; larger requests are deferred.
                String after = response.headers().entrySet().stream().filter(e -> e.getKey().equalsIgnoreCase("Retry-After"))
                    .flatMap(e -> e.getValue().stream()).findFirst().orElse("");
                if (after.matches("\\d+")) {
                    long seconds;
                    try { seconds = Long.parseLong(after); } catch (NumberFormatException e) { throw new Failure("PROVIDER_RETRY_LATER","HTTP_"+response.status(),response.status(),attempt+1); }
                    if (seconds > 60) throw new Failure("PROVIDER_RETRY_LATER","HTTP_"+response.status(),response.status(),attempt+1);
                    backoff = Math.max(backoff, seconds * 1000);
                } else if (!after.isEmpty()) throw new Failure("PROVIDER_RETRY_LATER","HTTP_"+response.status(),response.status(),attempt+1);
                pause.sleep(backoff);
            } catch (IOException error) {
                if (attempt == attempts-1) throw new Failure("PROVIDER_UNAVAILABLE",ioDiagnostic(error),null,attempt+1);
                try { pause.sleep(1100L * (1L << attempt)); } catch (InterruptedException e) { Thread.currentThread().interrupt(); throw new Failure("PROVIDER_INTERRUPTED"); }
            } catch (InterruptedException error) { Thread.currentThread().interrupt(); throw new Failure("PROVIDER_INTERRUPTED"); }
        }
        throw new Failure("PROVIDER_UNAVAILABLE");
    }
    private static String ioDiagnostic(Throwable error) {
        String fallback="IO_FAILURE";
        for(int depth=0;error!=null && depth<8;depth++,error=error.getCause()) {
            if(error instanceof java.net.UnknownHostException || error instanceof java.nio.channels.UnresolvedAddressException)return "DNS_FAILURE";
            if(error instanceof javax.net.ssl.SSLException)return "TLS_FAILURE";
            if(error instanceof java.net.http.HttpTimeoutException || error instanceof java.net.SocketTimeoutException || error instanceof TimeoutException)return "TIMEOUT";
            if(error instanceof java.net.ConnectException)fallback="CONNECT_FAILURE";
        }
        return fallback;
    }
    /** Drain the last rate slot while the CLI process lock is still held, including consecutive runs. */
    @Override public synchronized void close() {
        long now=millis.getAsLong();
        long wait=Math.max(0,next.values().stream().mapToLong(Long::longValue).max().orElse(now)-now);
        if(wait>0) try {pause.sleep(wait);} catch(InterruptedException e){Thread.currentThread().interrupt();throw new Failure("PROVIDER_INTERRUPTED");}
    }
    public static void validateEndpoint(URI uri) {
        if (!"https".equals(uri.getScheme()) || uri.getUserInfo() != null || uri.getPort() != -1 || uri.getFragment()!=null
            || !Set.of("musicbrainz.org", "coverartarchive.org", "www.theaudiodb.com").contains(uri.getHost())) throw new Failure("PROVIDER_HOST_REJECTED");
    }
    private static Exchange jdk() { return jdk(Duration.ofSeconds(10)); }
    /** Same bounded HTTPS transport, with a separate timeout and no collection backoff for web callers. */
    public static Exchange jdk(Duration timeout) {
        var client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).followRedirects(HttpClient.Redirect.NEVER).build();
        return (uri, agent) -> getOnce(client,uri,agent,timeout);
    }
    public static Response getOnce(HttpClient client,URI uri,String agent,Duration timeout) throws IOException,InterruptedException {
            validateEndpoint(uri);
            var request = HttpRequest.newBuilder(uri).timeout(timeout).header("Accept", "application/json")
                .header("User-Agent", agent).GET().build();
            var pending = client.sendAsync(request, info -> new BoundedBody());
            try {
                var response = pending.get(timeout.toMillis(), TimeUnit.MILLISECONDS);
                return new Response(response.statusCode(), response.headers().map(), response.body());
            } catch (TimeoutException expired) { pending.cancel(true); throw new IOException("PROVIDER_TIMEOUT",expired); }
            catch (ExecutionException failure) {
                if (failure.getCause() instanceof Failure known) throw known;
                throw new IOException("PROVIDER_IO",failure.getCause());
            } catch (InterruptedException interrupted) { pending.cancel(true); throw interrupted; }
    }
    private static final class BoundedBody implements HttpResponse.BodySubscriber<String> {
        private final CompletableFuture<String> result=new CompletableFuture<>();
        private final ByteArrayOutputStream bytes=new ByteArrayOutputStream();
        private Flow.Subscription subscription;
        public CompletionStage<String> getBody(){return result;}
        public void onSubscribe(Flow.Subscription value){subscription=value;value.request(1);}
        public void onNext(List<ByteBuffer> buffers){
            for(var buffer:buffers){
                if(buffer.remaining()>1_048_576-bytes.size()){subscription.cancel();result.completeExceptionally(new Failure("PROVIDER_RESPONSE_TOO_LARGE"));return;}
                byte[] value=new byte[buffer.remaining()];buffer.get(value);bytes.writeBytes(value);
            }
            subscription.request(1);
        }
        public void onError(Throwable failure){result.completeExceptionally(failure);}
        public void onComplete(){result.complete(bytes.toString(java.nio.charset.StandardCharsets.UTF_8));}
    }
}
