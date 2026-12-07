package com.tunit.social;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
public interface SharedPlaylistRepository extends JpaRepository<SharedPlaylist,UUID> {}
