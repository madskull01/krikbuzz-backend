package com.krikbuzz.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.krikbuzz.util.Ids;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Index;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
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
        name = "predictions",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_prediction_match_user_over",
                columnNames = {"match_id", "user_id", "innings_number", "over_number"}),
        indexes = {
            @Index(name = "idx_prediction_match_team", columnList = "match_id, selected_team_code"),
            @Index(name = "idx_prediction_match_context", columnList = "match_id, innings_number, over_number")
        })
@Getter
@NoArgsConstructor
public class Prediction {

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

    @Column(name = "selected_team_code", length = 12)
    private String selectedTeamCode;

    @Column(name = "innings_number", nullable = false)
    private int innings;

    @Column(name = "over_number", nullable = false)
    private int overNumber;

    @Column(nullable = false, length = 32)
    private String bucket;

    @Column(nullable = false)
    private int points;

    @Column(nullable = false)
    private boolean scored;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    public Prediction(
            MatchEntity match,
            AppUser user,
            String selectedTeamCode,
            int innings,
            int overNumber,
            String bucket,
            int points,
            boolean scored) {
        this.id = Ids.newId();
        this.match = match;
        this.user = user;
        this.selectedTeamCode = selectedTeamCode;
        this.innings = innings;
        this.overNumber = overNumber;
        this.bucket = bucket;
        this.points = points;
        this.scored = scored;
    }

    public Prediction(MatchEntity match, AppUser user, int innings, int overNumber, String bucket) {
        this(match, user, null, innings, overNumber, bucket, 0, false);
    }

    public void score(int points) {
        this.points = points;
        this.scored = true;
    }

    @PrePersist
    void onCreate() {
        createdAt = Instant.now();
    }
}
