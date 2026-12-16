package com.tunit.social;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
public interface PostCommentRepository extends JpaRepository<PostComment,UUID> {}
