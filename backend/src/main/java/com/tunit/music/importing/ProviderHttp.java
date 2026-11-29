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
        public Failure(String code) { super(code); this.code = code; }
    }
    private final Exchange exchange;
    private final Pause pause;
    private final LongSupplier millis;
    private final Map<String, Long> next = new HashMap<>();
    public ProviderHttp() { this(jdk(), Thread::sleep, () -> System.nanoTime() / 1_000_000); }
    public ProviderHttp(Exchange exchange, Pause pause, LongSupplier millis) { this.exchange = exchange; this.pause = pause; this.millis = millis; }
    public synchronized Response get(URI uri, String agent) {
        String host = uri.getHost();
        if (!"https".equals(uri.getScheme()) || uri.getUserInfo() != null || uri.getPort() != -1
            || !Set.of("musicbrainz.org", "coverartarchive.org", "www.theaudiodb.com").contains(host)) throw new Failure("PROVIDER_HOST_REJECTED");
        long interval = "www.theaudiodb.com".equals(host) ? 2100 : 1100;
        for (int attempt = 0; attempt < 3; attempt++) {
            try {
                long wait = Math.max(0, next.getOrDefault(host, millis.getAsLong()) - millis.getAsLong());
                if (wait > 0) pause.sleep(wait);
                next.put(host, millis.getAsLong() + interval);
                Response response = exchange.get(uri, agent);
                if (response.status() == 200 || response.status() == 404) return response;
                if (response.status() != 429 && response.status() != 503 && response.status() != 502 && response.status() != 504)
                    throw new Failure("PROVIDER_HTTP_ERROR");
                if (attempt == 2) throw new Failure("PROVIDER_UNAVAILABLE");
                long backoff = response.status() == 429 ? 60_000 : 1100L * (1L << attempt);
                // Honor Retry-After only within this bounded CLI operation; larger requests are deferred.
                String after = response.headers().entrySet().stream().filter(e -> e.getKey().equalsIgnoreCase("Retry-After"))
                    .flatMap(e -> e.getValue().stream()).findFirst().orElse("");
                if (after.matches("\\d+")) {
                    long seconds;
                    try { seconds = Long.parseLong(after); } catch (NumberFormatException e) { throw new Failure("PROVIDER_RETRY_LATER"); }
                    if (seconds > 60) throw new Failure("PROVIDER_RETRY_LATER");
                    backoff = Math.max(backoff, seconds * 1000);
                } else if (!after.isEmpty()) throw new Failure("PROVIDER_RETRY_LATER");
                pause.sleep(backoff);
            } catch (IOException error) {
                if (attempt == 2) throw new Failure("PROVIDER_UNAVAILABLE");
                try { pause.sleep(1100L * (1L << attempt)); } catch (InterruptedException e) { Thread.currentThread().interrupt(); throw new Failure("PROVIDER_INTERRUPTED"); }
            } catch (InterruptedException error) { Thread.currentThread().interrupt(); throw new Failure("PROVIDER_INTERRUPTED"); }
        }
        throw new Failure("PROVIDER_UNAVAILABLE");
    }
    /** Drain the last rate slot while the CLI process lock is still held, including consecutive runs. */
    @Override public synchronized void close() {
        long now=millis.getAsLong();
        long wait=Math.max(0,next.values().stream().mapToLong(Long::longValue).max().orElse(now)-now);
        if(wait>0) try {pause.sleep(wait);} catch(InterruptedException e){Thread.currentThread().interrupt();throw new Failure("PROVIDER_INTERRUPTED");}
    }
    private static Exchange jdk() {
        var client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).followRedirects(HttpClient.Redirect.NEVER).build();
        return (uri, agent) -> {
            var request = HttpRequest.newBuilder(uri).timeout(Duration.ofSeconds(10)).header("Accept", "application/json")
                .header("User-Agent", agent).GET().build();
            var pending = client.sendAsync(request, info -> new BoundedBody());
            try {
                var response = pending.get(10, TimeUnit.SECONDS);
                return new Response(response.statusCode(), response.headers().map(), response.body());
            } catch (TimeoutException timeout) { pending.cancel(true); throw new IOException("PROVIDER_TIMEOUT"); }
            catch (ExecutionException failure) {
                if (failure.getCause() instanceof Failure known) throw known;
                throw new IOException("PROVIDER_IO");
            } catch (InterruptedException interrupted) { pending.cancel(true); throw interrupted; }
        };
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
