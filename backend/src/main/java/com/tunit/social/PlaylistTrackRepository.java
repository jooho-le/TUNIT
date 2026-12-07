package com.tunit.social;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
public interface PlaylistTrackRepository extends JpaRepository<PlaylistTrack,UUID> {}
