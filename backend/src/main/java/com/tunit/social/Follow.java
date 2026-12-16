package com.tunit.social;
import com.tunit.common.persistence.UuidEntity;
import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;
@Entity @Table(name="follows")
public class Follow extends UuidEntity {
    @Column(name="follower_id", nullable=false) private UUID followerId;
    @Column(name="followed_id", nullable=false) private UUID followedId;
    @Column(name="created_at", nullable=false) private Instant createdAt;
    protected Follow() {}
    public Follow(UUID id, UUID followerId, UUID followedId, Instant createdAt) {
        super(id); this.followerId=followerId; this.followedId=followedId; this.createdAt=createdAt;
    }
    public UUID getFollowerId() { return followerId; }
    public UUID getFollowedId() { return followedId; }
    public Instant getCreatedAt() { return createdAt; }
}
