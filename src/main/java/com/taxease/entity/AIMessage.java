package com.taxease.entity;

import com.fasterxml.jackson.annotation.JsonBackReference;
import com.taxease.entity.enums.MessageRole;
import jakarta.persistence.*;
import lombok.*;

/**
 * AI Message Entity representing turns in an AI tax explanation session.
 */
@Entity
@Table(name = "ai_messages", indexes = {
        @Index(name = "idx_ai_messages_conv_seq", columnList = "conversation_id, sequence_number")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AIMessage extends BaseAuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "conversation_id", nullable = false, foreignKey = @ForeignKey(name = "fk_ai_messages_conv"))
    @JsonBackReference
    private AIConversation conversation;

    @Enumerated(EnumType.STRING)
    @Column(name = "sender_role", length = 20, nullable = false)
    private MessageRole senderRole;

    @Lob
    @Column(name = "content", columnDefinition = "LONGTEXT", nullable = false)
    private String content;

    @Column(name = "tokens_used")
    @Builder.Default
    private Integer tokensUsed = 0;

    @Column(name = "sequence_number", nullable = false)
    @Builder.Default
    private int sequenceNumber = 1;
}
