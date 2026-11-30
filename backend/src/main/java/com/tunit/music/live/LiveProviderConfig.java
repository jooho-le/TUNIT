package com.tunit.music.live;
import com.tunit.music.importing.*;
import java.net.http.HttpClient;
import java.time.Duration;
import org.springframework.context.annotation.*;
@Configuration(proxyBeanMethods=false)
public class LiveProviderConfig {
    @Bean SharedProviderBudget sharedProviderBudget(){return new SharedProviderBudget();}
    @Bean LiveProviderTransport liveProviderTransport(){
        var client=HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(3)).followRedirects(HttpClient.Redirect.NEVER).build();
        return (uri,agent,ms)->ProviderHttp.getOnce(client,uri,agent,Duration.ofMillis(ms));
    }
}
