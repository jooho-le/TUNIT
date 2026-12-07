package com.tunit.social;
import com.tunit.common.persistence.UuidEntity;
import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;
@Entity @Table(name="playlists")
public class SharedPlaylist extends UuidEntity {
    @Column(name="connection_key", nullable=false) private UUID connectionKey;
    @Column(name="title", nullable=false, length=100) private String title;
    @Column(name="created_at", nullable=false) private Instant createdAt;
    @Column(name="updated_at", nullable=false) private Instant updatedAt;
    @Column(name="user_a_id", nullable=false) private UUID userAId;
    @Column(name="user_b_id", nullable=false) private UUID userBId;
    protected SharedPlaylist() {}
    public SharedPlaylist(UUID id, UUID connectionKey, UUID userAId, UUID userBId, String title, Instant createdAt, Instant updatedAt) {
        super(id); this.connectionKey=connectionKey; this.userAId=userAId;this.userBId=userBId; this.title=title; this.createdAt=createdAt; this.updatedAt=updatedAt;
    }
    public UUID getConnectionKey() { return connectionKey; }
    public String getTitle() { return title; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public void rename(String title, Instant now) { this.title=title; this.updatedAt=now; }
}
