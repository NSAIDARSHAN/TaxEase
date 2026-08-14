package com.taxease.repository;

import com.taxease.entity.AIConversation;
import com.taxease.entity.AIMessage;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface AIMessageRepository extends JpaRepository<AIMessage, Long> {

    List<AIMessage> findByConversationOrderBySequenceNumberAsc(AIConversation conversation);
}
