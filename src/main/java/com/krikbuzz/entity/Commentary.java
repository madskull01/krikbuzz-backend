package com.krikbuzz.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.krikbuzz.util.Ids;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.time.Instant;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(
        name = "commentary",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_commentary_match_sequence",
                columnNames = {"match_id", "ball_sequence"}),
        indexes = @Index(name = "idx_commentary_match_created", columnList = "match_id, created_at"))
@Getter
@NoArgsConstructor
public class Commentary {

    @Id
    @Column(length = 36, columnDefinition = "CHAR(36)")
    private String id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JsonIgnore
    @JoinColumn(name = "match_id", nullable = false, columnDefinition = "CHAR(36)")
    private MatchEntity match;

    @Column(name = "ball_sequence", nullable = false)
    private long ballSequence;

    @Column(name = "text", nullable = false, length = 1000)
    private String text;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    public Commentary(MatchEntity match, long ballSequence, String text) {
        this.id = Ids.newId();
        this.match = match;
        this.ballSequence = ballSequence;
        this.text = text;
    }

    @PrePersist
    void onCreate() {
        createdAt = Instant.now();
    }
}
