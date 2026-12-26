package com.krikbuzz.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.krikbuzz.domain.CricketDelivery;
import com.krikbuzz.domain.InningsScore;
import com.krikbuzz.enums.ExtraType;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class CricketScoringServiceTest {

    private final CricketScoringService scoringService = new CricketScoringService();

    @Test
    void totalRunsIncludeBatterRunsAndExtrasAndRunRateUsesLegalOvers() {
        InningsScore score = scoringService.startInnings(1);
        score = scoringService.applyDelivery(
                score,
                new CricketDelivery(2, 1, false, ExtraType.NO_BALL, null));
        score = scoringService.applyDelivery(
                score,
                new CricketDelivery(3, 0, false, ExtraType.NONE, null));

        assertEquals(6, score.totalRuns());
        assertEquals(5, score.batterRuns());
        assertEquals(1, score.extras());
        assertEquals(1, score.legalBalls());
        assertEquals("0.1", score.overs());
        assertEquals(new BigDecimal("36.00"), score.currentRunRate());
    }

    @Test
    void wideDoesNotCountAsLegalAndIsChargedToBowler() {
        InningsScore score = scoringService.applyDelivery(
                scoringService.startInnings(1),
                new CricketDelivery(0, 1, false, ExtraType.WIDE, true));

        assertEquals(1, score.totalRuns());
        assertEquals(0, score.legalBalls());
        assertEquals("0.0", score.overs());
        assertEquals(1, score.wideRuns());
        assertEquals(1, score.bowlerRunsConceded());
        assertEquals(BigDecimal.valueOf(0, 2), score.currentRunRate());
    }

    @Test
    void noBallDoesNotCountAsLegalAndBatterRunsAreChargedToBowler() {
        InningsScore score = scoringService.applyDelivery(
                scoringService.startInnings(1),
                new CricketDelivery(4, 1, false, ExtraType.NO_BALL, true));

        assertEquals(5, score.totalRuns());
        assertEquals(4, score.batterRuns());
        assertEquals(1, score.noBallRuns());
        assertEquals(0, score.legalBalls());
        assertEquals(5, score.bowlerRunsConceded());
    }

    @Test
    void byesAndLegByesCountAsLegalButAreNotChargedToBowler() {
        InningsScore score = scoringService.startInnings(1);
        score = scoringService.applyDelivery(
                score,
                new CricketDelivery(0, 2, false, ExtraType.BYE, false));
        score = scoringService.applyDelivery(
                score,
                new CricketDelivery(0, 1, false, ExtraType.LEG_BYE, false));

        assertEquals(3, score.totalRuns());
        assertEquals(3, score.extras());
        assertEquals(2, score.legalBalls());
        assertEquals("0.2", score.overs());
        assertEquals(2, score.byeRuns());
        assertEquals(1, score.legByeRuns());
        assertEquals(0, score.bowlerRunsConceded());
    }

    @Test
    void legalBallsAdvanceOversAndRunRateIsRoundedToTwoDecimals() {
        InningsScore score = scoringService.startInnings(1);
        for (int ball = 0; ball < 3; ball++) {
            score = scoringService.applyDelivery(
                    score,
                    new CricketDelivery(ball == 0 ? 1 : 0, 0, false, ExtraType.NONE, null));
        }

        assertEquals(3, score.legalBalls());
        assertEquals("0.3", score.overs());
        assertEquals(new BigDecimal("2.00"), score.currentRunRate());

        for (int ball = 0; ball < 3; ball++) {
            score = scoringService.applyDelivery(
                    score,
                    new CricketDelivery(0, 0, false, ExtraType.NONE, null));
        }
        assertEquals(6, score.legalBalls());
        assertEquals("1.0", score.overs());
    }

    @Test
    void wicketsAreTrackedAndAnAllOutInningsCannotContinue() {
        InningsScore score = scoringService.startInnings(1);
        for (int wicket = 0; wicket < 10; wicket++) {
            score = scoringService.applyDelivery(
                    score,
                    new CricketDelivery(0, 0, true, ExtraType.NONE, null));
        }

        assertEquals(10, score.wickets());
        InningsScore allOut = score;
        assertThrows(
                IllegalStateException.class,
                () -> scoringService.applyDelivery(
                        allOut,
                        new CricketDelivery(1, 0, false, ExtraType.NONE, null)));
    }

    @Test
    void startingANewInningsResetsEveryScore() {
        InningsScore firstInnings = scoringService.applyDelivery(
                scoringService.startInnings(1),
                new CricketDelivery(4, 0, true, ExtraType.NONE, null));

        InningsScore secondInnings = scoringService.startInnings(2);

        assertEquals(1, firstInnings.inningsNumber());
        assertEquals(2, secondInnings.inningsNumber());
        assertEquals(0, secondInnings.totalRuns());
        assertEquals(0, secondInnings.wickets());
        assertEquals(0, secondInnings.legalBalls());
        assertEquals(0, secondInnings.batterRuns());
        assertEquals(0, secondInnings.bowlerRunsConceded());
        assertEquals(0, secondInnings.extras());
        assertEquals(new BigDecimal("0.00"), secondInnings.currentRunRate());
    }
}
