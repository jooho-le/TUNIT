package com.tunit.social;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
public interface ChatRoomRepository extends JpaRepository<ChatRoom,UUID> {}
