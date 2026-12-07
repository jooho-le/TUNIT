package com.tunit.social;
import com.tunit.common.persistence.UuidEntity;
import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;
@Entity @Table(name="post_likes")
public class PostLike extends UuidEntity {
    @Column(name="post_id", nullable=false) private UUID postId;
    @Column(name="user_id", nullable=false) private UUID userId;
    @Column(name="created_at", nullable=false) private Instant createdAt;
    protected PostLike() {}
    public PostLike(UUID id, UUID postId, UUID userId, Instant createdAt) {
        super(id); this.postId=postId; this.userId=userId; this.createdAt=createdAt;
    }
    public UUID getPostId() { return postId; }
    public UUID getUserId() { return userId; }
    public Instant getCreatedAt() { return createdAt; }
}
