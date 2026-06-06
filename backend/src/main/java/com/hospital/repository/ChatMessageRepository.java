package com.hospital.repository;

import com.hospital.entity.ChatMessage;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface ChatMessageRepository extends JpaRepository<ChatMessage, Long> {
    List<ChatMessage> findByPatientIdOrderByCreatedAtAsc(Long patientId);
    
    /** Get recent messages for context window (last N messages) */
    List<ChatMessage> findTop20ByPatientIdOrderByCreatedAtDesc(Long patientId);
}
