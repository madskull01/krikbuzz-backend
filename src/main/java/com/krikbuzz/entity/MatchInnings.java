package com.krikbuzz.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.krikbuzz.domain.InningsScore;
import com.krikbuzz.util.Ids;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.math.BigDecimal;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "match_innings", uniqueConstraints = @UniqueConstraint(
        name = "uk_match_innings_number", columnNames = {"match_id", "innings_number"}))
@Getter
@NoArgsConstructor
public class MatchInnings {

    @Id
    @Column(length = 36, columnDefinition = "CHAR(36)")
    private String id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JsonIgnore
    @JoinColumn(name = "match_id", nullable = false, columnDefinition = "CHAR(36)")
    private MatchEntity match;

    @Column(name = "innings_number", nullable = false)
    private int inningsNumber;

    @Column(name = "team_name", nullable = false, length = 100)
    private String teamName;

    @Column(name = "team_code", nullable = false, length = 12)
    private String teamCode;

    @Column(nullable = false)
    private int runs;

    @Column(nullable = false)
    private int wickets;

    @Column(nullable = false, length = 8)
    private String overs = "0.0";

    @Column(name = "run_rate", nullable = false, precision = 6, scale = 2)
    private BigDecimal runRate = BigDecimal.ZERO;

    @Column(name = "legal_balls", nullable = false)
    private int legalBalls;

    @Column(name = "batter_runs", nullable = false)
    private int batterRuns;

    @Column(name = "bowler_runs_conceded", nullable = false)
    private int bowlerRunsConceded;

    @Column(nullable = false)
    private int extras;

    @Column(name = "wide_runs", nullable = false)
    private int wideRuns;

    @Column(name = "no_ball_runs", nullable = false)
    private int noBallRuns;

    @Column(name = "bye_runs", nullable = false)
    private int byeRuns;

    @Column(name = "leg_bye_runs", nullable = false)
    private int legByeRuns;

    @Column(name = "penalty_runs", nullable = false)
    private int penaltyRuns;

    @Column
    private Integer target;

    public MatchInnings(int inningsNumber, String teamName, String teamCode, Integer target) {
        this.id = Ids.newId();
        this.inningsNumber = inningsNumber;
        this.teamName = teamName;
        this.teamCode = teamCode;
        this.target = target;
    }

    void setMatch(MatchEntity match) {
        this.match = match;
    }

    public InningsScore toScore() {
        return new InningsScore(
                inningsNumber,
                runs,
                wickets,
                legalBalls,
                batterRuns,
                bowlerRunsConceded,
                extras,
                wideRuns,
                noBallRuns,
                byeRuns,
                legByeRuns,
                penaltyRuns);
    }

    public void updateScore(InningsScore score) {
        if (score.inningsNumber() != inningsNumber) {
            throw new IllegalArgumentException("The score belongs to a different innings.");
        }
        runs = score.totalRuns();
        wickets = score.wickets();
        legalBalls = score.legalBalls();
        overs = score.overs();
        runRate = score.currentRunRate();
        batterRuns = score.batterRuns();
        bowlerRunsConceded = score.bowlerRunsConceded();
        extras = score.extras();
        wideRuns = score.wideRuns();
        noBallRuns = score.noBallRuns();
        byeRuns = score.byeRuns();
        legByeRuns = score.legByeRuns();
        penaltyRuns = score.penaltyRuns();
    }
}
