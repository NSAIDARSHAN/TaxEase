package com.taxease.repository;

import com.taxease.entity.AIConversation;
import com.taxease.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface AIConversationRepository extends JpaRepository<AIConversation, Long> {

    Optional<AIConversation> findByUuid(String uuid);

    Optional<AIConversation> findByUuidAndUser(String uuid, User user);

    List<AIConversation> findByUserOrderByCreatedAtDesc(User user);
}
