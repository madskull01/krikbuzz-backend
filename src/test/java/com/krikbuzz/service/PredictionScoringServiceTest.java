package com.krikbuzz.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.krikbuzz.entity.AppUser;
import com.krikbuzz.entity.BallEvent;
import com.krikbuzz.entity.MatchEntity;
import com.krikbuzz.entity.Prediction;
import com.krikbuzz.enums.ExtraType;
import com.krikbuzz.enums.MatchStatus;
import com.krikbuzz.enums.UserRole;
import com.krikbuzz.repository.BallEventRepository;
import com.krikbuzz.repository.PredictionRepository;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;

class PredictionScoringServiceTest {

    private final BallEventRepository ballEventRepository = mock(BallEventRepository.class);
    private final PredictionRepository predictionRepository = mock(PredictionRepository.class);
    private final PredictionScoringService service =
            new PredictionScoringService(ballEventRepository, predictionRepository);

    @Test
    void awardsTenForExactBucketThreeForAdjacentAndZeroForDistantBucket() {
        MatchEntity match = new MatchEntity(
                "Test match",
                "Test ground",
                MatchStatus.LIVE,
                "Home",
                "HOM",
                "Away",
                "AWY",
                Instant.now());
        AppUser user = new AppUser("Fan", "fan@example.test", "hash", UserRole.FAN);
        Prediction exact = new Prediction(match, user, 1, 0, "0-5");
        Prediction adjacent = new Prediction(match, user, 1, 0, "6-10");
        Prediction distant = new Prediction(match, user, 1, 0, "11+");
        when(ballEventRepository.findAllByMatch_IdAndInningsNumberAndOverNumber("match", 1, 0))
                .thenReturn(List.of(ball(4)));
        when(predictionRepository.findAllByMatch_IdAndInningsAndOverNumber("match", 1, 0))
                .thenReturn(List.of(exact, adjacent, distant));

        service.scoreCompletedOver("match", 1, 0);

        assertEquals(10, exact.getPoints());
        assertEquals(3, adjacent.getPoints());
        assertEquals(0, distant.getPoints());
        assertTrue(exact.isScored());
    }

    private BallEvent ball(int runs) {
        return new BallEvent(
                null,
                1,
                1,
                "0.1",
                runs,
                false,
                "LEGAL",
                true,
                "Test delivery.");
    }
}
