package com.tunit.foundation;
import com.tunit.auth.TunitPrincipal;
import com.tunit.user.TunitUser;
import java.util.*;
import java.util.concurrent.*;
import org.junit.jupiter.api.*;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import tools.jackson.databind.JsonNode;
import static org.assertj.core.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class SocialWorkflowTest extends FoundationIntegrationTest {
 TunitUser a,b,c;UUID connection,track;
 @BeforeEach void setup(){
  jdbc.execute("TRUNCATE users,artists,tracks,taste_tags CASCADE");a=user("test-password");b=user("test-password");c=user("test-password");
  for(var u:List.of(a,b,c))jdbc.update("insert into taste_profiles(user_id,status,is_public,comparison_consent) values (?,'COMPLETE',true,true)",u.getId());
  UUID request=UUID.randomUUID();connection=UUID.randomUUID();track=UUID.randomUUID();
  jdbc.update("insert into interest_requests(id,sender_id,recipient_id,status,resolved_at) values (?,?,?,'ACCEPTED',now())",request,a.getId(),b.getId());
  jdbc.update("insert into connections(id,user_a_id,user_b_id,accepted_request_id) values (?,least(?::uuid,?::uuid),greatest(?::uuid,?::uuid),?)",connection,a.getId(),b.getId(),a.getId(),b.getId(),request);
  jdbc.update("insert into tracks(id,title,source) values (?,'검증 곡','TEST')",track);
 }
 MockHttpServletRequestBuilder as(MockHttpServletRequestBuilder r,TunitUser u){return r.with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user(new TunitPrincipal(u))).with(csrf());}
 JsonNode json(MockHttpServletRequestBuilder r,TunitUser u,int status)throws Exception{var result=mvc.perform(as(r,u)).andExpect(status().is(status)).andReturn().getResponse();return result.getContentAsString().isEmpty()?null:mapper.readTree(result.getContentAsString());}
 MockHttpServletRequestBuilder body(MockHttpServletRequestBuilder r,String content){return r.contentType("application/json").content(content);}
 String text(String body){return "{\"body\":\""+body+"\"}";}
 int count(String table){return jdbc.queryForObject("select count(*) from "+table,Integer.class);}
 String cp(){return "/api/v1/connections/"+connection;}
 String createPostId(TunitUser u,String body)throws Exception{return json(body(post("/api/v1/posts"),text(body)),u,201).get("id").asText();}
 String msg(UUID key,String body){return "{\"clientMessageId\":\""+key+"\",\"body\":\""+body+"\"}";}
 @Test void followsAreIdempotentAndHidePrivateProfilesButCanBeRemoved()throws Exception{
  String path="/api/v1/follows/"+b.getId();json(put(path),a,200);json(put(path),a,200);assertThat(count("follows")).isEqualTo(1);
  assertThat(json(get(path),a,200).get("followed").asBoolean()).isTrue();assertThat(json(get("/api/v1/follows"),b,200).get("items")).isEmpty();
  jdbc.update("update taste_profiles set is_public=false where user_id=?",b.getId());json(put(path),a,404);
  assertThat(json(get("/api/v1/follows"),a,200).get("items")).isEmpty();json(delete(path),a,200);assertThat(count("follows")).isZero();
  json(put("/api/v1/follows/"+a.getId()),a,400);
 }
 @Test void readsNeverCreateRoomsOrPlaylistsAndRejectNonParties()throws Exception{
  json(get(cp()+"/messages"),a,200);json(get(cp()+"/playlist"),b,200);assertThat(count("chat_rooms")).isZero();assertThat(count("playlists")).isZero();
  json(get(cp()+"/messages"),c,403);json(get(cp()+"/playlist"),c,403);json(body(post(cp()+"/messages"),msg(UUID.randomUUID(),"no")),c,403);
 }
 @Test void messageRetriesPersistOneRowAndPayloadMismatchIsRejected()throws Exception{
  UUID key=UUID.randomUUID();var first=json(body(post(cp()+"/messages"),msg(key,"hello")),a,201);
  assertThat(json(body(post(cp()+"/messages"),msg(key,"hello")),a,201).get("id")).isEqualTo(first.get("id"));
  json(body(post(cp()+"/messages"),msg(key,"changed")),a,409);assertThat(count("messages")).isEqualTo(1);
  var rows=json(get(cp()+"/messages"),b,200);assertThat(rows.get("items").get(0).get("body").asText()).isEqualTo("hello");assertThat(rows.toString()).doesNotContain("password",a.getEmail());
 }
 @Test void connectionRemovalPreservesHistoriesAndReconnectionDoesNotRevealOldConversation()throws Exception{
  json(body(post(cp()+"/messages"),msg(UUID.randomUUID(),"history")),a,201);json(put(cp()+"/playlist/tracks/"+track),b,200);
  json(delete(cp()),a,204);assertThat(count("messages")).isEqualTo(1);assertThat(count("playlist_tracks")).isEqualTo(1);
  for(var u:List.of(a,b)){json(get(cp()+"/messages"),u,404);json(get(cp()+"/playlist"),u,404);json(body(post(cp()+"/messages"),msg(UUID.randomUUID(),"denied")),u,404);}
  UUID next=UUID.randomUUID();jdbc.update("insert into connections(id,user_a_id,user_b_id,accepted_request_id) select ?,least(?::uuid,?::uuid),greatest(?::uuid,?::uuid),id from interest_requests limit 1",next,a.getId(),b.getId(),a.getId(),b.getId());
  assertThat(json(get("/api/v1/connections/"+next+"/messages"),a,200).get("items")).isEmpty();
 }
 @Test void playlistBothPartiesCanRenameAddAndRemoveWithNoDuplicates()throws Exception{
  json(body(patch(cp()+"/playlist"),"{\"title\":\"둘의 음악\"}"),a,200);
  json(put(cp()+"/playlist/tracks/"+track),a,200);var list=json(put(cp()+"/playlist/tracks/"+track),b,200);
  assertThat(list.get("tracks").size()).isEqualTo(1);assertThat(list.get("title").asText()).isEqualTo("둘의 음악");assertThat(list.get("tracks").get(0).get("track").get("id").asText()).isEqualTo(track.toString());
  json(delete(cp()+"/playlist/tracks/"+track),b,200);assertThat(count("playlist_tracks")).isZero();json(put(cp()+"/playlist/tracks/"+UUID.randomUUID()),a,404);
 }
 @Test void playlistLimitRejects101stWithoutPartialChanges()throws Exception{
  json(put(cp()+"/playlist/tracks/"+track),a,200);UUID list=jdbc.queryForObject("select id from playlists",UUID.class);
  for(int i=0;i<99;i++){UUID t=UUID.randomUUID();jdbc.update("insert into tracks(id,title,source) values (?,'limit','TEST')",t);jdbc.update("insert into playlist_tracks(id,playlist_id,track_id,added_by,created_at) values (?,?,?,?,now())",UUID.randomUUID(),list,t,a.getId());}
  UUID extra=UUID.randomUUID();jdbc.update("insert into tracks(id,title,source) values (?,'extra','TEST')",extra);
  assertThat(json(put(cp()+"/playlist/tracks/"+extra),b,409).get("code").asText()).isEqualTo("PLAYLIST_FULL");assertThat(count("playlist_tracks")).isEqualTo(100);
  json(put(cp()+"/playlist/tracks/"+track),a,200);
 }
 @Test void feedCrudAuthorOnlyPrivacyAndCascadeAreEnforced()throws Exception{
  String id=createPostId(a,"original");json(body(patch("/api/v1/posts/"+id),text("spoof")),b,403);json(delete("/api/v1/posts/"+id),c,403);
  json(body(patch("/api/v1/posts/"+id),"{\"body\":\"edited\",\"trackId\":\""+track+"\"}"),a,200);
  json(put("/api/v1/posts/"+id+"/likes"),b,200);json(body(post("/api/v1/posts/"+id+"/comments"),text("reply")),b,201);
  jdbc.update("update taste_profiles set is_public=false where user_id=?",a.getId());json(get("/api/v1/posts/"+id),b,404);json(put("/api/v1/posts/"+id+"/likes"),b,404);json(get("/api/v1/posts/"+id+"/comments"),b,404);
  assertThat(json(get("/api/v1/posts"),b,200).get("items")).isEmpty();assertThat(json(get("/api/v1/posts"),a,200).get("items").size()).isEqualTo(1);
  json(delete("/api/v1/posts/"+id),a,204);assertThat(count("posts")).isZero();assertThat(count("post_likes")).isZero();assertThat(count("post_comments")).isZero();
 }
 @Test void followingFilterAndLikeRetriesUseRealRecords()throws Exception{
  createPostId(a,"own");String id=createPostId(b,"public");createPostId(c,"other");json(put("/api/v1/follows/"+b.getId()),a,200);
  var feed=json(get("/api/v1/posts").param("following","true"),a,200);assertThat(feed.get("items").size()).isEqualTo(1);assertThat(feed.get("items").get(0).get("id").asText()).isEqualTo(id);
  json(put("/api/v1/posts/"+id+"/likes"),a,200);assertThat(json(put("/api/v1/posts/"+id+"/likes"),a,200).get("likeCount").asInt()).isEqualTo(1);
  json(delete("/api/v1/posts/"+id+"/likes"),a,200);json(delete("/api/v1/posts/"+id+"/likes"),a,200);assertThat(count("post_likes")).isZero();
 }
 @Test void commentsCannotBeEditedByOtherWritersOrMovedAcrossPosts()throws Exception{
  String id=createPostId(a,"one"),other=createPostId(a,"two");var comment=json(body(post("/api/v1/posts/"+id+"/comments"),text("reply")),b,201).get("id").asText();
  String path="/api/v1/posts/"+id+"/comments/"+comment;
  json(body(patch(path),text("spoof")),a,403);json(delete(path),c,403);json(body(patch("/api/v1/posts/"+other+"/comments/"+comment),text("move")),b,404);
  json(body(patch(path),text("edited")),b,200);assertThat(json(get("/api/v1/posts/"+id+"/comments"),a,200).get("items").get(0).get("body").asText()).isEqualTo("edited");json(delete(path),b,204);
 }
 @Test void boundariesSpoofingAndCsrfAreRejected()throws Exception{
  for(String value:List.of(" ","x".repeat(1001)))json(body(post("/api/v1/posts"),text(value)),a,400);
  json(body(post(cp()+"/messages"),msg(UUID.randomUUID(),"x".repeat(2001))),a,400);
  json(body(post("/api/v1/posts"),"{\"body\":\"spoof\",\"authorId\":\""+b.getId()+"\"}"),a,400);
  String id=createPostId(a,"valid");json(body(post("/api/v1/posts/"+id+"/comments"),text("x".repeat(501))),a,400);
  json(get("/api/v1/posts").param("size","51"),a,400);json(get(cp()+"/messages").param("page","-1"),a,400);
  mvc.perform(body(post("/api/v1/posts"),text("no csrf")).with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user(new TunitPrincipal(a)))).andExpect(status().isForbidden());
  mvc.perform(get("/api/v1/posts")).andExpect(status().isUnauthorized());assertThat(count("posts")).isEqualTo(1);
 }
 @Test void concurrentDuplicateMessagesAndPlaylistWritesProduceSingleRows()throws Exception{
  UUID key=UUID.randomUUID();race(()->mvc.perform(as(body(post(cp()+"/messages"),msg(key,"retry")),a)).andReturn().getResponse().getStatus(),201);
  assertThat(count("messages")).isEqualTo(1);race(()->mvc.perform(as(put(cp()+"/playlist/tracks/"+track),a)).andReturn().getResponse().getStatus(),200);assertThat(count("playlist_tracks")).isEqualTo(1);
 }
 void race(Callable<Integer> action,int expected)throws Exception{var pool=Executors.newFixedThreadPool(2);var gate=new CyclicBarrier(2);try{Callable<Integer> run=()->{gate.await(5,TimeUnit.SECONDS);return action.call();};var x=pool.submit(run);var y=pool.submit(run);assertThat(x.get(15,TimeUnit.SECONDS)).isEqualTo(expected);assertThat(y.get(15,TimeUnit.SECONDS)).isEqualTo(expected);}finally{pool.shutdownNow();}}
 @Test void insertionFailureRollsBackRoomCreationAndLeavesConnectionUntouched()throws Exception{
  jdbc.execute("CREATE FUNCTION social_fail() RETURNS trigger LANGUAGE plpgsql AS $$ BEGIN RAISE EXCEPTION 'injected' USING ERRCODE='23514'; END $$");jdbc.execute("CREATE TRIGGER social_fail BEFORE INSERT ON messages FOR EACH ROW EXECUTE FUNCTION social_fail()");
  try{json(body(post(cp()+"/messages"),msg(UUID.randomUUID(),"rollback")),a,500);assertThat(count("chat_rooms")).isZero();assertThat(count("connections")).isEqualTo(1);}finally{jdbc.execute("DROP TRIGGER social_fail ON messages");jdbc.execute("DROP FUNCTION social_fail()");}
 }
}
