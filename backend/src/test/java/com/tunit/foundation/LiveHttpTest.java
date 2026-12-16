package com.tunit.foundation;

import com.tunit.taste.*;
import java.net.*;
import java.net.http.*;
import java.nio.file.*;
import java.time.Duration;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import tools.jackson.databind.JsonNode;
import static org.assertj.core.api.Assertions.*;

/** Real loopback HTTP + session/CSRF + PostgreSQL; only the third-party transport is a labelled fixture. */
@SpringBootTest(webEnvironment=SpringBootTest.WebEnvironment.RANDOM_PORT,properties="server.servlet.session.cookie.secure=false")
class LiveHttpTest extends LiveSearchFixture {
    @LocalServerPort int port;@Autowired TasteTagRepository tags;
    private final class Session implements AutoCloseable {
        final HttpClient client=HttpClient.newBuilder().cookieHandler(new CookieManager(null,CookiePolicy.ACCEPT_ALL)).connectTimeout(Duration.ofSeconds(2)).build();
        String csrf,header;
        JsonNode request(String method,String path,Object body,int expected) throws Exception {
            var builder=HttpRequest.newBuilder(URI.create("http://127.0.0.1:"+port+"/api/v1"+path)).timeout(Duration.ofSeconds(10));
            if(body!=null)builder.header("Content-Type","application/json");if(csrf!=null&&!method.equals("GET"))builder.header(header,csrf);
            builder.method(method,body==null?HttpRequest.BodyPublishers.noBody():HttpRequest.BodyPublishers.ofString(mapper.writeValueAsString(body)));
            var response=client.send(builder.build(),HttpResponse.BodyHandlers.ofString());assertThat(response.statusCode()).as("%s %s",method,path.split("\\?")[0]).isEqualTo(expected);return response.body().isBlank()?mapper.createObjectNode():mapper.readTree(response.body());
        }
        void csrf() throws Exception {var response=request("GET","/auth/csrf",null,200);csrf=response.path("token").asText();header=response.path("headerName").asText();}
        UUID signupLogin() throws Exception {String email=UUID.randomUUID()+"@example.test",password=UUID.randomUUID().toString();csrf();request("POST","/auth/signup",Map.of("email",email,"password",password,"nickname","HTTP fixture"),201);var user=request("POST","/auth/login",Map.of("email",email,"password",password),200);csrf();return UUID.fromString(user.path("id").asText());}
        public void close(){client.close();}
    }
    @Test void LIVE20_FALL17RealHttpSessionResolveTasteAndRecommendationWithoutTouchingDevelopmentDb() throws Exception {
        try(var session=new Session();var other=new Session()){
            session.request("GET","/catalog/search/artists?q=hello",null,401);session.request("POST","/catalog/resolve/artists",Map.of("candidateToken","forged"),403);
            UUID user=session.signupLogin();List<UUID> aa=new ArrayList<>(),tt=new ArrayList<>();
            for(int i=0;i<5;i++){
                aid=UUID.randomUUID().toString();clock.advance(20);long before=artists.count();
                var result=session.request("GET","/catalog/search/artists?q="+term+i,null,200);assertThat(artists.count()).isEqualTo(before);String token=result.path("items").get(0).path("candidateToken").asText();
                var resolved=session.request("POST","/catalog/resolve/artists",Map.of("candidateToken",token),200);UUID id=UUID.fromString(resolved.path("id").asText());aa.add(id);assertThat(session.request("POST","/catalog/resolve/artists",Map.of("candidateToken",token),200).path("id").asText()).isEqualTo(id.toString());
            }
            for(int i=0;i<10;i++){
                tid=UUID.randomUUID().toString();clock.advance(20);long before=tracks.count();var result=session.request("GET","/catalog/search/tracks?q="+term+i,null,200);assertThat(tracks.count()).isEqualTo(before);String token=result.path("items").get(0).path("candidateToken").asText();var resolved=session.request("POST","/catalog/resolve/tracks",Map.of("candidateToken",token),200);tt.add(UUID.fromString(resolved.path("id").asText()));
            }
            assertThat(jdbc.queryForObject("select count(*) from user_tracks where user_id=?",Integer.class,user)).isZero();
            var genre=tags.saveAndFlush(new TasteTag(UUID.randomUUID(),"[isolated HTTP fixture] genre "+UUID.randomUUID(),TagType.GENRE,true));var mood=tags.saveAndFlush(new TasteTag(UUID.randomUUID(),"[isolated HTTP fixture] mood "+UUID.randomUUID(),TagType.MOOD,true));var body=Map.of("artistIds",aa,"trackIds",tt,"tagIds",List.of(genre.getId(),mood.getId()));
            assertThat(session.request("PUT","/me/taste",body,200).path("tasteStatus").asText()).isEqualTo("COMPLETE");session.request("PATCH","/me/profile/settings",Map.of("isPublic",true),200);
            assertThat(session.request("GET","/me/taste",null,200).path("trackIds").size()).isEqualTo(10);
            UUID recipient=other.signupLogin();other.request("PUT","/me/taste",body,200);other.request("PATCH","/me/profile/settings",Map.of("isPublic",true),200);
            var matches=session.request("GET","/matches?size=50",null,200);boolean found=false;for(var item:matches.path("items"))if(item.path("userId").asText().equals(recipient.toString())){assertThat(item.path("similarityScore").asDouble()).isEqualTo(1d);found=true;}assertThat(found).isTrue();
            Path report=Path.of("build/reports/live-search-http.json");Files.createDirectories(report.getParent());Files.writeString(report,mapper.writeValueAsString(Map.of("http","PASS","sessionCsrf","PASS","database","temporary-postgresql-only","externalTransport","FIXTURE - NOT A LIVE PROVIDER","selectedArtists",5,"selectedTracks",10,"tasteStatus","COMPLETE","recommendationScore",1,"frontend","not-run/backend-only")));
        }
    }
}
