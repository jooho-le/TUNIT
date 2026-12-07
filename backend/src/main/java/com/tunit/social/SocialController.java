package com.tunit.social;
import com.tunit.auth.TunitPrincipal;
import com.tunit.common.api.PageResponse;
import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import static com.tunit.social.SocialDtos.*;
@RestController @RequestMapping("/api/v1")
public class SocialController {
 private final SocialService service;
 public SocialController(SocialService service) { this.service=service; }
 @GetMapping("/follows")
 public PageResponse<FollowSummary> following(@AuthenticationPrincipal TunitPrincipal p,@RequestParam(defaultValue="0") int page,@RequestParam(defaultValue="20") int size) { return service.following(p,page,size); }
 @GetMapping("/follows/{userId}")
 public FollowState followState(@AuthenticationPrincipal TunitPrincipal p,@PathVariable UUID userId) { return service.followState(p,userId); }
 @PutMapping("/follows/{userId}")
 public FollowState follow(@AuthenticationPrincipal TunitPrincipal p,@PathVariable UUID userId) { return service.follow(p,userId,true); }
 @DeleteMapping("/follows/{userId}")
 public FollowState unfollow(@AuthenticationPrincipal TunitPrincipal p,@PathVariable UUID userId) { return service.follow(p,userId,false); }
 @GetMapping("/connections/{connectionId}/messages")
 public PageResponse<MessageSummary> messages(@AuthenticationPrincipal TunitPrincipal p,@PathVariable UUID connectionId,@RequestParam(defaultValue="0") int page,@RequestParam(defaultValue="20") int size) { return service.messages(p,connectionId,page,size); }
 @PostMapping("/connections/{connectionId}/messages") @ResponseStatus(HttpStatus.CREATED)
 public MessageSummary send(@AuthenticationPrincipal TunitPrincipal p,@PathVariable UUID connectionId,@Valid @RequestBody MessageInput input) { return service.send(p,connectionId,input); }
 @GetMapping("/connections/{connectionId}/playlist")
 public PlaylistSummary playlist(@AuthenticationPrincipal TunitPrincipal p,@PathVariable UUID connectionId) { return service.getPlaylist(p,connectionId); }
 @PatchMapping("/connections/{connectionId}/playlist")
 public PlaylistSummary renamePlaylist(@AuthenticationPrincipal TunitPrincipal p,@PathVariable UUID connectionId,@Valid @RequestBody PlaylistTitle input) { return service.renamePlaylist(p,connectionId,input); }
 @PutMapping("/connections/{connectionId}/playlist/tracks/{trackId}")
 public PlaylistSummary addTrack(@AuthenticationPrincipal TunitPrincipal p,@PathVariable UUID connectionId,@PathVariable UUID trackId) { return service.playlistTrack(p,connectionId,trackId,true); }
 @DeleteMapping("/connections/{connectionId}/playlist/tracks/{trackId}")
 public PlaylistSummary removeTrack(@AuthenticationPrincipal TunitPrincipal p,@PathVariable UUID connectionId,@PathVariable UUID trackId) { return service.playlistTrack(p,connectionId,trackId,false); }
 @GetMapping("/posts")
 public PageResponse<PostSummary> feed(@AuthenticationPrincipal TunitPrincipal p,@RequestParam(defaultValue="false") boolean following,@RequestParam(defaultValue="0") int page,@RequestParam(defaultValue="20") int size) { return service.feed(p,following,page,size); }
 @PostMapping("/posts") @ResponseStatus(HttpStatus.CREATED)
 public PostSummary createPost(@AuthenticationPrincipal TunitPrincipal p,@Valid @RequestBody PostInput input) { return service.createPost(p,input); }
 @GetMapping("/posts/{postId}")
 public PostSummary post(@AuthenticationPrincipal TunitPrincipal p,@PathVariable UUID postId) { return service.getPost(p,postId); }
 @PatchMapping("/posts/{postId}")
 public PostSummary editPost(@AuthenticationPrincipal TunitPrincipal p,@PathVariable UUID postId,@Valid @RequestBody PostInput input) { return service.editPost(p,postId,input); }
 @DeleteMapping("/posts/{postId}") @ResponseStatus(HttpStatus.NO_CONTENT)
 public void deletePost(@AuthenticationPrincipal TunitPrincipal p,@PathVariable UUID postId) { service.deletePost(p,postId); }
 @PutMapping("/posts/{postId}/likes")
 public PostSummary like(@AuthenticationPrincipal TunitPrincipal p,@PathVariable UUID postId) { return service.like(p,postId,true); }
 @DeleteMapping("/posts/{postId}/likes")
 public PostSummary unlike(@AuthenticationPrincipal TunitPrincipal p,@PathVariable UUID postId) { return service.like(p,postId,false); }
 @GetMapping("/posts/{postId}/comments")
 public PageResponse<CommentSummary> comments(@AuthenticationPrincipal TunitPrincipal p,@PathVariable UUID postId,@RequestParam(defaultValue="0") int page,@RequestParam(defaultValue="20") int size) { return service.comments(p,postId,page,size); }
 @PostMapping("/posts/{postId}/comments") @ResponseStatus(HttpStatus.CREATED)
 public CommentSummary addComment(@AuthenticationPrincipal TunitPrincipal p,@PathVariable UUID postId,@Valid @RequestBody CommentInput input) { return service.addComment(p,postId,input); }
 @PatchMapping("/posts/{postId}/comments/{commentId}")
 public CommentSummary editComment(@AuthenticationPrincipal TunitPrincipal p,@PathVariable UUID postId,@PathVariable UUID commentId,@Valid @RequestBody CommentInput input) { return service.editComment(p,postId,commentId,input); }
 @DeleteMapping("/posts/{postId}/comments/{commentId}") @ResponseStatus(HttpStatus.NO_CONTENT)
 public void deleteComment(@AuthenticationPrincipal TunitPrincipal p,@PathVariable UUID postId,@PathVariable UUID commentId) { service.deleteComment(p,postId,commentId); }
}
