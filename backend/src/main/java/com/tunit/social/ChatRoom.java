package com.tunit.social;
import com.tunit.common.persistence.UuidEntity;
import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;
@Entity @Table(name="chat_rooms")
public class ChatRoom extends UuidEntity {
    @Column(name="connection_key", nullable=false) private UUID connectionKey;
    @Column(name="created_at", nullable=false) private Instant createdAt;
    @Column(name="user_a_id", nullable=false) private UUID userAId;
    @Column(name="user_b_id", nullable=false) private UUID userBId;
    protected ChatRoom() {}
    public ChatRoom(UUID id, UUID connectionKey, UUID userAId, UUID userBId, Instant createdAt) {
        super(id); this.connectionKey=connectionKey; this.userAId=userAId;this.userBId=userBId; this.createdAt=createdAt;
    }
    public UUID getConnectionKey() { return connectionKey; }
    public Instant getCreatedAt() { return createdAt; }
}
