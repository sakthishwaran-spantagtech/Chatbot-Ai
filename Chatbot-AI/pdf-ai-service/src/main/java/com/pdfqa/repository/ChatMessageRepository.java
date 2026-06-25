package com.pdfqa.repository;

import com.pdfqa.entity.ChatMessageEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ChatMessageRepository extends JpaRepository<ChatMessageEntity, Long> {

    List<ChatMessageEntity> findBySessionIdOrderByCreatedAtAsc(String sessionId);

    List<ChatMessageEntity> findTop10BySessionIdOrderByCreatedAtDesc(String sessionId);
}
