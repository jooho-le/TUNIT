package com.tunit.social;
import jakarta.validation.constraints.*;
import java.time.Instant;
import java.util.*;
import com.tunit.music.TrackSummary;
public final class SocialDtos {
 private SocialDtos() {}
 public record Person(UUID id,String nickname) {}
 public record FollowState(UUID userId,boolean followed) {}
 public record FollowSummary(UUID id,Person user,Instant createdAt) {}
 public record MessageInput(@NotNull UUID clientMessageId,@NotBlank @Size(max=2000) String body) {}
 public record MessageSummary(UUID id,UUID connectionId,Person sender,UUID clientMessageId,String body,Instant createdAt) {}
 public record PlaylistTitle(@NotBlank @Size(max=100) String title) {}
 public record PlaylistEntry(UUID id,TrackSummary track,Person addedBy,Instant createdAt) {}
 public record PlaylistSummary(UUID connectionId,String title,List<PlaylistEntry> tracks) {}
 public record PostInput(@NotBlank @Size(max=1000) String body,UUID trackId) {}
 public record PostSummary(UUID id,Person author,String body,TrackSummary track,long likeCount,long commentCount,boolean liked,Instant createdAt,Instant updatedAt) {}
 public record CommentInput(@NotBlank @Size(max=500) String body) {}
 public record CommentSummary(UUID id,UUID postId,Person author,String body,Instant createdAt,Instant updatedAt) {}
}
