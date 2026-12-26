package com.krikbuzz.entity;

import com.krikbuzz.enums.MatchStatus;
import com.krikbuzz.util.Ids;
import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.OneToMany;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.time.Instant;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "matches", indexes = @Index(name = "idx_matches_status_start", columnList = "status, starts_at"))
@Getter
@NoArgsConstructor
public class MatchEntity {

    @Id
    @Column(length = 36, columnDefinition = "CHAR(36)")
    private String id;

    @Column(nullable = false, length = 160)
    private String competition;

    @Column(name = "match_name", nullable = false, length = 160)
    private String matchName;

    @Column(nullable = false, length = 200)
    private String venue;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 24)
    private MatchStatus status;

    @Column(name = "home_team_name", nullable = false, length = 100)
    private String homeTeamName;

    @Column(name = "home_team_code", nullable = false, length = 12)
    private String homeTeamCode;

    @Column(name = "away_team_name", nullable = false, length = 100)
    private String awayTeamName;

    @Column(name = "away_team_code", nullable = false, length = 12)
    private String awayTeamCode;

    @Column(name = "team1", nullable = false, length = 100)
    private String team1;

    @Column(name = "team2", nullable = false, length = 100)
    private String team2;

    @Column(name = "starts_at")
    private Instant startsAt;

    @Column(name = "current_innings_number", nullable = false)
    private int currentInningsNumber = 1;

    @Column(name = "total_runs", nullable = false)
    private int totalRuns;

    @Column(nullable = false)
    private int wickets;

    @Column(name = "legal_balls", nullable = false)
    private int legalBalls;

    @Column(name = "current_over", nullable = false, length = 12)
    private String currentOver = "0.0";

    @Column(name = "current_run_rate", nullable = false, precision = 6, scale = 2)
    private BigDecimal currentRunRate = BigDecimal.ZERO;

    @Column(name = "last_sequence_number", nullable = false)
    private long lastSequenceNumber;

    @Column(name = "winner_team_code", length = 12)
    private String winnerTeamCode;

    @Version
    private long version;

    @JsonIgnore
    @OneToMany(mappedBy = "match", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    private List<MatchInnings> innings = new ArrayList<>();

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    public MatchEntity(
            String competition,
            String venue,
            MatchStatus status,
            String homeTeamName,
            String homeTeamCode,
            String awayTeamName,
            String awayTeamCode,
            Instant startsAt) {
        this.id = Ids.newId();
        this.competition = competition;
        this.matchName = competition;
        this.venue = venue;
        this.status = status;
        this.homeTeamName = homeTeamName;
        this.team1 = homeTeamName;
        this.homeTeamCode = homeTeamCode;
        this.awayTeamName = awayTeamName;
        this.team2 = awayTeamName;
        this.awayTeamCode = awayTeamCode;
        this.startsAt = startsAt;
    }

    public void addInnings(MatchInnings matchInnings) {
        innings.add(matchInnings);
        matchInnings.setMatch(this);
    }

    public boolean containsTeamCode(String code) {
        return homeTeamCode.equalsIgnoreCase(code) || awayTeamCode.equalsIgnoreCase(code);
    }

    public void advanceInnings(int inningsNumber) {
        currentInningsNumber = inningsNumber;
        totalRuns = 0;
        wickets = 0;
        legalBalls = 0;
        currentOver = "0.0";
        currentRunRate = BigDecimal.ZERO;
    }

    public int getCurrentInnings() {
        return currentInningsNumber;
    }

    public void updateCurrentScore(MatchInnings innings, long sequenceNumber) {
        currentInningsNumber = innings.getInningsNumber();
        totalRuns = innings.getRuns();
        wickets = innings.getWickets();
        legalBalls = innings.getLegalBalls();
        currentOver = innings.getOvers();
        currentRunRate = innings.getRunRate();
        lastSequenceNumber = sequenceNumber;
    }

    public void markLive() {
        status = MatchStatus.LIVE;
    }

    @PrePersist
    void onCreate() {
        Instant now = Instant.now();
        createdAt = now;
        updatedAt = now;
    }

    @PreUpdate
    void onUpdate() {
        updatedAt = Instant.now();
    }
}
