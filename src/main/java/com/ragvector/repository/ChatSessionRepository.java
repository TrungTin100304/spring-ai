package com.ragvector.repository;

import com.ragvector.entity.ChatSession;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ChatSessionRepository extends JpaRepository<ChatSession, Long> {

    List<ChatSession> findByUserId(String userId);

    Optional<ChatSession> findTopByUserIdOrderByCreatedAtDesc(String userId);
}
