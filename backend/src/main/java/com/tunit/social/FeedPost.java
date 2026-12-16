package com.tunit.social;
import com.tunit.common.persistence.UuidEntity;
import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;
@Entity @Table(name="posts")
public class FeedPost extends UuidEntity {
    @Column(name="author_id", nullable=false) private UUID authorId;
    @Column(name="body", nullable=false, length=1000) private String body;
    @Column(name="track_id", nullable=true) private UUID trackId;
    @Column(name="created_at", nullable=false) private Instant createdAt;
    @Column(name="updated_at", nullable=false) private Instant updatedAt;
    protected FeedPost() {}
    public FeedPost(UUID id, UUID authorId, String body, UUID trackId, Instant createdAt, Instant updatedAt) {
        super(id); this.authorId=authorId; this.body=body; this.trackId=trackId; this.createdAt=createdAt; this.updatedAt=updatedAt;
    }
    public UUID getAuthorId() { return authorId; }
    public String getBody() { return body; }
    public UUID getTrackId() { return trackId; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public void edit(String body, UUID trackId, Instant now) { this.body=body; this.trackId=trackId; this.updatedAt=now; }
}
