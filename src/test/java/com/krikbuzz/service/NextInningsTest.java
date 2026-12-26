package com.krikbuzz.service;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.krikbuzz.dto.CreateMatchRequest;
import com.krikbuzz.dto.IngestBallRequest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest
@ActiveProfiles("test")
class NextInningsTest {

    @Autowired
    private MatchService matchService;

    @Test
    void firstBallOfNextInningsCreatesTheInnings() {
        String matchId = matchService.createMatch(new CreateMatchRequest(
                "Cup", "Ground", "Home", "HOM", "Away", "AWY", "HOM", null)).id();

        matchService.ingestSimulatedBall(matchId, new IngestBallRequest(
                2, 1, false, "LEGAL", true, "AWY", null, "One run.", 1, 0, null, "Batter", "Bowler"));

        assertEquals(2, matchService.getSimulationProgress(matchId).inningsNumber());
        assertEquals(1, matchService.getSimulationProgress(matchId).legalBalls());
    }
}
