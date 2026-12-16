package com.tunit.foundation;

import com.tunit.music.importing.*;
import java.io.IOException;
import java.net.*;
import java.util.*;
import java.util.concurrent.atomic.*;
import javax.net.ssl.SSLHandshakeException;
import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.*;

class ProviderDiagnosticsTest {
    static final String AGENT="TUNIT/0.1 (https://github.com/jooho-le/TUNIT)";
    static final URI URL=URI.create("https://musicbrainz.org/ws/2/artist/?query=BTS&fmt=json");
    @Test void httpFailuresKeepCompatibilityCodeButExposeOnlySafeStatusAndAttemptCount() {
        for(int status:List.of(429,502,503,504)) {
            var time=new AtomicLong();var calls=new AtomicInteger();
            var http=new ProviderHttp((uri,agent)->{calls.incrementAndGet();return new ProviderHttp.Response(status,Map.of(),"fixture-private-body");},time::addAndGet,time::get);
            var failure=catchThrowableOfType(()->http.get(URL,AGENT),ProviderHttp.Failure.class);
            assertThat(failure.code).isEqualTo("PROVIDER_UNAVAILABLE");assertThat(failure.diagnostic).isEqualTo("HTTP_"+status);
            assertThat(failure.httpStatus).isEqualTo(status);assertThat(failure.attempts).isEqualTo(3);assertThat(calls.get()).isEqualTo(3);
            assertThat(failure.toString()).doesNotContain("fixture-private-body",AGENT);
        }
    }
    @Test void differentiatesDnsTlsTimeoutConnectAndOtherIoWithoutExceptionPayloads() {
        Map<IOException,String> cases=new LinkedHashMap<>();
        cases.put(new UnknownHostException("fixture-secret-host"),"DNS_FAILURE");
        cases.put(new SSLHandshakeException("fixture-secret-certificate"),"TLS_FAILURE");
        cases.put(new java.net.http.HttpTimeoutException("fixture-secret-timeout"),"TIMEOUT");
        cases.put(new ConnectException("fixture-secret-address"),"CONNECT_FAILURE");
        cases.put(new IOException("fixture-secret-io"),"IO_FAILURE");
        var nested=new ConnectException("fixture-secret-wrapper");nested.initCause(new java.nio.channels.UnresolvedAddressException());cases.put(nested,"DNS_FAILURE");
        cases.forEach((error,expected)->{
            var time=new AtomicLong();var http=new ProviderHttp((uri,agent)->{throw error;},time::addAndGet,time::get);
            var result=http.inspect("LOOKUP",URL,AGENT);
            assertThat(result.diagnostic()).isEqualTo(expected);assertThat(result.attempts()).isEqualTo(1);assertThat(result.httpStatus()).isNull();
            assertThat(result.toString()).doesNotContain("fixture-secret",AGENT,URL.toString());
        });
    }
    @Test void diagnosticSeparatesSearchAndDirectLookupAndNeverRetries503() {
        var time=new AtomicLong();List<Long> times=new ArrayList<>();
        var http=new ProviderHttp((uri,agent)->{times.add(time.get());return new ProviderHttp.Response(uri.getQuery().contains("query=")?503:200,Map.of(),"ignored");},time::addAndGet,time::get);
        var result=new MusicBrainzClient(http,true,AGENT).diagnose();
        assertThat(times).containsExactly(0L,1100L);assertThat(result).extracting(ProviderHttp.Diagnostic::httpStatus).containsExactly(503,200);
        assertThat(result).allMatch(r->r.attempts()==1);assertThat(result).extracting(ProviderHttp.Diagnostic::operation).containsExactly("SEARCH_ARTIST","LOOKUP_ARTIST");
    }
    @Test void metadataProviderIsOffByDefaultAndDoesNotRequireMusicBrainzWhenEnabled() {
        var count=new AtomicInteger();var time=new AtomicLong();
        var http=new ProviderHttp((uri,agent)->{count.incrementAndGet();assertThat(uri.getHost()).isEqualTo("www.theaudiodb.com");return new ProviderHttp.Response(200,Map.of(),"{\"artists\":[{\"idArtist\":\"12345\",\"strArtist\":\"Artist\"}]}");},time::addAndGet,time::get);
        assertThatThrownBy(()->new AudioDbClient(http,false,"123",AGENT).artist("12345")).hasMessage("THEAUDIODB_METADATA_DISABLED");assertThat(count.get()).isZero();
        assertThat(new AudioDbClient(http,true,"123",AGENT).artist("12345").id()).isEqualTo("12345");assertThat(count.get()).isEqualTo(1);
    }
    @Test void metadataProviderRejectsWrongIdentityEmptyPayloadAndMalformedJson() {
        for(String body:List.of("{\"track\":null}","{\"track\":[{\"idTrack\":\"999\"}]}","fixture-invalid-json")) {
            var time=new AtomicLong();var client=new AudioDbClient(new ProviderHttp((uri,agent)->new ProviderHttp.Response(200,Map.of(),body),time::addAndGet,time::get),true,"123",AGENT);
            assertThatThrownBy(()->client.track("12345")).isInstanceOf(ProviderHttp.Failure.class).hasMessageNotContaining(body);
        }
    }
    @Test void manualCliRejectsAnotherProviderBeforeOpeningDatabaseOrNetwork() throws Exception {
        var file=java.nio.file.Files.createTempFile("tunit-manual-route-",".json");
        try{
            java.nio.file.Files.writeString(file,"{\"usage\":\"NON_COMMERCIAL_DEVELOPMENT\",\"provider\":\"THEAUDIODB\",\"artists\":[],\"tracks\":[]}");
            var out=new java.io.ByteArrayOutputStream();var err=new java.io.ByteArrayOutputStream();
            assertThat(CatalogImportCli.run(new String[]{"--manual-manifest",file.toString()},new java.io.PrintStream(out),new java.io.PrintStream(err))).isEqualTo(2);
            assertThat(out.toString()).isEmpty();assertThat(err.toString()).contains("IMPORT_FAILED");
        }finally{java.nio.file.Files.deleteIfExists(file);}
    }
}
