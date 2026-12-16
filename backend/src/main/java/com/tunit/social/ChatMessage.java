package com.tunit.social;
import com.tunit.common.persistence.UuidEntity;
import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;
@Entity @Table(name="messages")
public class ChatMessage extends UuidEntity {
    @Column(name="room_id", nullable=false) private UUID roomId;
    @Column(name="sender_id", nullable=false) private UUID senderId;
    @Column(name="client_message_id", nullable=false) private UUID clientMessageId;
    @Column(name="body", nullable=false, length=2000) private String body;
    @Column(name="created_at", nullable=false) private Instant createdAt;
    protected ChatMessage() {}
    public ChatMessage(UUID id, UUID roomId, UUID senderId, UUID clientMessageId, String body, Instant createdAt) {
        super(id); this.roomId=roomId; this.senderId=senderId; this.clientMessageId=clientMessageId; this.body=body; this.createdAt=createdAt;
    }
    public UUID getRoomId() { return roomId; }
    public UUID getSenderId() { return senderId; }
    public UUID getClientMessageId() { return clientMessageId; }
    public String getBody() { return body; }
    public Instant getCreatedAt() { return createdAt; }
}
