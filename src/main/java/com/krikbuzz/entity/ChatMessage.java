package com.krikbuzz.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.krikbuzz.enums.ModerationStatus;
import com.krikbuzz.util.Ids;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import java.time.Instant;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(
        name = "chat_messages",
        indexes = {
            @Index(name = "idx_chat_match_created", columnList = "match_id, created_at"),
            @Index(name = "idx_chat_moderation_status", columnList = "moderation_status")
        })
@Getter
@NoArgsConstructor
public class ChatMessage {

    @Id
    @Column(length = 36, columnDefinition = "CHAR(36)")
    private String id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JsonIgnore
    @JoinColumn(name = "match_id", nullable = false, columnDefinition = "CHAR(36)")
    private MatchEntity match;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JsonIgnore
    @JoinColumn(name = "user_id", nullable = false, columnDefinition = "CHAR(36)")
    private AppUser user;

    @Column(nullable = false, length = 500)
    private String message;

    @Enumerated(EnumType.STRING)
    @Column(name = "moderation_status", nullable = false, length = 20)
    private ModerationStatus moderationStatus = ModerationStatus.APPROVED;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    public ChatMessage(MatchEntity match, AppUser user, String message) {
        this.id = Ids.newId();
        this.match = match;
        this.user = user;
        this.message = message;
    }

    @PrePersist
    void onCreate() {
        createdAt = Instant.now();
    }
}
