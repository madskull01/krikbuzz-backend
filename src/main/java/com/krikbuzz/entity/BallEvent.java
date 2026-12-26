package com.krikbuzz.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.krikbuzz.enums.ExtraType;
import com.krikbuzz.util.Ids;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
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
@Table(name = "ball_events", uniqueConstraints = @UniqueConstraint(
        name = "uk_ball_match_sequence", columnNames = {"match_id", "sequence_number"}))
@Getter
@NoArgsConstructor
public class BallEvent {

    @Id
    @Column(length = 36, columnDefinition = "CHAR(36)")
    private String id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JsonIgnore
    @JoinColumn(name = "match_id", nullable = false, columnDefinition = "CHAR(36)")
    private MatchEntity match;

    @Column(name = "sequence_number", nullable = false)
    private long sequenceNumber;

    @Column(name = "innings_number", nullable = false)
    private int inningsNumber;

    @Column(name = "over_number", nullable = false)
    private int overNumber;

    @Column(name = "ball_number", nullable = false)
    private int ballNumber;

    @Column(name = "over_label", nullable = false, length = 12)
    private String overLabel;

    @Column(length = 100)
    private String batter;

    @Column(length = 100)
    private String bowler;

    @Column(name = "batter_runs", nullable = false)
    private int batterRuns;

    @Column(name = "extra_runs", nullable = false)
    private int extraRuns;

    @Column(name = "total_runs", nullable = false)
    private int totalRuns;

    @Column(name = "runs_scored", nullable = false)
    private int runsScored;

    @Column(name = "is_wicket", nullable = false)
    private boolean wicket;

    @Column(name = "ball_type", nullable = false, length = 24)
    private String ballType;

    @Enumerated(EnumType.STRING)
    @Column(name = "extra_type", nullable = false, length = 24)
    private ExtraType extraType;

    @Column(name = "legal_ball", nullable = false)
    private boolean legalBall;

    @Column(nullable = false, length = 500)
    private String commentary;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    public BallEvent(
            MatchEntity match,
            long sequenceNumber,
            int inningsNumber,
            String overLabel,
            int runsScored,
            boolean wicket,
            String ballType,
            boolean legalBall,
            String commentary) {
        this(
                match,
                sequenceNumber,
                inningsNumber,
                overLabel,
                null,
                null,
                runsScored,
                0,
                runsScored,
                wicket,
                ExtraType.fromBallType(ballType),
                ballType,
                legalBall,
                commentary);
    }

    public BallEvent(
            MatchEntity match,
            long sequenceNumber,
            int inningsNumber,
            String overLabel,
            String batter,
            String bowler,
            int batterRuns,
            int extraRuns,
            int totalRuns,
            boolean wicket,
            ExtraType extraType,
            String ballType,
            boolean legalBall,
            String commentary) {
        this.id = Ids.newId();
        this.match = match;
        this.sequenceNumber = sequenceNumber;
        this.inningsNumber = inningsNumber;
        this.overLabel = overLabel;
        this.overNumber = parseOverComponent(overLabel, 0);
        this.ballNumber = parseOverComponent(overLabel, 1);
        this.batter = batter;
        this.bowler = bowler;
        this.batterRuns = batterRuns;
        this.extraRuns = extraRuns;
        this.totalRuns = totalRuns;
        this.runsScored = totalRuns;
        this.wicket = wicket;
        this.extraType = extraType;
        this.ballType = ballType;
        this.legalBall = legalBall;
        this.commentary = commentary;
    }

    public int getInnings() {
        return inningsNumber;
    }

    private static int parseOverComponent(String overLabel, int component) {
        String[] parts = overLabel.split("\\.", -1);
        return parts.length > component ? Integer.parseInt(parts[component]) : 0;
    }

    @PrePersist
    void onCreate() {
        createdAt = Instant.now();
    }
}
