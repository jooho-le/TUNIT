package com.tunit.music.live;
import com.tunit.music.importing.ProviderHttp;
import java.net.URI;
import java.io.IOException;
@FunctionalInterface
public interface LiveProviderTransport {
    ProviderHttp.Response get(URI uri,String agent,int timeoutMs) throws IOException,InterruptedException;
}
