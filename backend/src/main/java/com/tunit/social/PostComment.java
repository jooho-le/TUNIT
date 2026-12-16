package com.tunit.social;
import com.tunit.common.persistence.UuidEntity;
import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;
@Entity @Table(name="post_comments")
public class PostComment extends UuidEntity {
    @Column(name="post_id", nullable=false) private UUID postId;
    @Column(name="author_id", nullable=false) private UUID authorId;
    @Column(name="body", nullable=false, length=500) private String body;
    @Column(name="created_at", nullable=false) private Instant createdAt;
    @Column(name="updated_at", nullable=false) private Instant updatedAt;
    protected PostComment() {}
    public PostComment(UUID id, UUID postId, UUID authorId, String body, Instant createdAt, Instant updatedAt) {
        super(id); this.postId=postId; this.authorId=authorId; this.body=body; this.createdAt=createdAt; this.updatedAt=updatedAt;
    }
    public UUID getPostId() { return postId; }
    public UUID getAuthorId() { return authorId; }
    public String getBody() { return body; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public void edit(String body, Instant now) { this.body=body; this.updatedAt=now; }
}
