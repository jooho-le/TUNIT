package com.tunit.social;
import com.tunit.common.persistence.UuidEntity;
import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;
@Entity @Table(name="playlist_tracks")
public class PlaylistTrack extends UuidEntity {
    @Column(name="playlist_id", nullable=false) private UUID playlistId;
    @Column(name="track_id", nullable=false) private UUID trackId;
    @Column(name="added_by", nullable=false) private UUID addedBy;
    @Column(name="created_at", nullable=false) private Instant createdAt;
    protected PlaylistTrack() {}
    public PlaylistTrack(UUID id, UUID playlistId, UUID trackId, UUID addedBy, Instant createdAt) {
        super(id); this.playlistId=playlistId; this.trackId=trackId; this.addedBy=addedBy; this.createdAt=createdAt;
    }
    public UUID getPlaylistId() { return playlistId; }
    public UUID getTrackId() { return trackId; }
    public UUID getAddedBy() { return addedBy; }
    public Instant getCreatedAt() { return createdAt; }
}
