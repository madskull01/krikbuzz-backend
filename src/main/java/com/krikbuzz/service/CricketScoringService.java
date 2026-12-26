package com.krikbuzz.service;

import com.krikbuzz.domain.CricketDelivery;
import com.krikbuzz.domain.InningsScore;
import org.springframework.stereotype.Service;

@Service
public class CricketScoringService {

    public InningsScore startInnings(int inningsNumber) {
        return InningsScore.empty(inningsNumber);
    }

    public InningsScore applyDelivery(InningsScore score, CricketDelivery delivery) {
        if (score == null || delivery == null) {
            throw new IllegalArgumentException("An innings score and delivery are required.");
        }
        if (score.wickets() == 10) {
            throw new IllegalStateException("The innings is complete.");
        }

        int extras = score.extras() + delivery.extraRuns();
        int wideRuns = score.wideRuns();
        int noBallRuns = score.noBallRuns();
        int byeRuns = score.byeRuns();
        int legByeRuns = score.legByeRuns();
        int penaltyRuns = score.penaltyRuns();

        switch (delivery.extraType()) {
            case WIDE -> wideRuns += delivery.extraRuns();
            case NO_BALL -> noBallRuns += delivery.extraRuns();
            case BYE -> byeRuns += delivery.extraRuns();
            case LEG_BYE -> legByeRuns += delivery.extraRuns();
            case PENALTY -> penaltyRuns += delivery.extraRuns();
            case NONE -> {
            }
        }

        return new InningsScore(
                score.inningsNumber(),
                score.totalRuns() + delivery.totalRuns(),
                score.wickets() + (delivery.wicket() ? 1 : 0),
                score.legalBalls() + (delivery.isLegalDelivery() ? 1 : 0),
                score.batterRuns() + delivery.batterRuns(),
                score.bowlerRunsConceded() + delivery.bowlerRunsConceded(),
                extras,
                wideRuns,
                noBallRuns,
                byeRuns,
                legByeRuns,
                penaltyRuns);
    }
}
