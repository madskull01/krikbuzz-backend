package com.krikbuzz.simulator;

import com.krikbuzz.domain.CricketDelivery;
import com.krikbuzz.dto.BallEventResponse;
import com.krikbuzz.dto.IngestBallRequest;
import com.krikbuzz.enums.ExtraType;
import com.krikbuzz.exception.ApiException;
import com.krikbuzz.service.MatchService;
import jakarta.annotation.PreDestroy;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.locks.ReentrantLock;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

@Service
public class MatchBallSimulator {

    private static final int LEGAL_BALLS_PER_INNINGS = 120;
    private final ConcurrentHashMap<String, ReentrantLock> matchLocks = new ConcurrentHashMap<>();
    private final AtomicBoolean shuttingDown = new AtomicBoolean();
    private final MatchService matchService;

    public MatchBallSimulator(MatchService matchService) {
        this.matchService = matchService;
    }

    public BallEventResponse simulateNextBall(String matchId) {
        ReentrantLock lock = matchLocks.computeIfAbsent(matchId, ignored -> new ReentrantLock());
        if (!lock.tryLock()) {
            throw new ApiException(HttpStatus.CONFLICT, "A simulation is already processing this match.");
        }

        try {
            if (shuttingDown.get()) {
                throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "The simulator is shutting down.");
            }
            return generateAndPersistBall(matchId);
        } finally {
            lock.unlock();
        }
    }

    public BallEventResponse submitBall(String matchId, IngestBallRequest event) {
        return matchService.ingestSimulatedBall(matchId, event);
    }

    private BallEventResponse generateAndPersistBall(String matchId) {
        MatchService.SimulationProgress progress = matchService.getSimulationProgress(matchId);
        if (!"LIVE".equals(progress.status())) {
            throw new ApiException(HttpStatus.CONFLICT, "Only live matches can be simulated.");
        }

        boolean inningsComplete = progress.wickets() >= 10
                || progress.legalBalls() >= LEGAL_BALLS_PER_INNINGS;
        int inningsNumber = progress.inningsNumber() + (inningsComplete ? 1 : 0);
        String teamCode = inningsComplete ? progress.opposingTeamCode() : null;
        SimulatedDelivery simulated = nextDelivery();
        CricketDelivery delivery = simulated.delivery();

        IngestBallRequest request = new IngestBallRequest(
                inningsNumber,
                delivery.totalRuns(),
                delivery.wicket(),
                simulated.ballType(),
                delivery.isLegalDelivery(),
                teamCode,
                null,
                simulated.commentary(),
                delivery.batterRuns(),
                delivery.extraRuns(),
                delivery.extraType(),
                "Batter " + ThreadLocalRandom.current().nextInt(1, 12),
                "Bowler " + ThreadLocalRandom.current().nextInt(1, 6));
        return matchService.ingestSimulatedBall(matchId, request);
    }

    private SimulatedDelivery nextDelivery() {
        int roll = ThreadLocalRandom.current().nextInt(100);
        if (roll < 4) {
            int wides = ThreadLocalRandom.current().nextInt(1, 3);
            return new SimulatedDelivery(
                    new CricketDelivery(0, wides, false, ExtraType.WIDE, false),
                    "WIDE",
                    wides == 1 ? "Wide down the leg side." : "Wide outside off; the batters run two.");
        }
        if (roll < 7) {
            int batterRuns = randomBatterRuns();
            return new SimulatedDelivery(
                    new CricketDelivery(batterRuns, 1, false, ExtraType.NO_BALL, false),
                    "NO_BALL",
                    batterRuns == 0 ? "No-ball; the batter leaves it." : "No-ball, driven for %d.".formatted(batterRuns));
        }
        if (roll < 9) {
            int byes = ThreadLocalRandom.current().nextInt(1, 3);
            return new SimulatedDelivery(
                    new CricketDelivery(0, byes, false, ExtraType.BYE, true),
                    "BYE",
                    "The ball beats the keeper; %d bye.".formatted(byes));
        }
        if (roll < 11) {
            int legByes = ThreadLocalRandom.current().nextInt(1, 3);
            return new SimulatedDelivery(
                    new CricketDelivery(0, legByes, false, ExtraType.LEG_BYE, true),
                    "LEG_BYE",
                    "The ball deflects off the pads for %d leg-bye.".formatted(legByes));
        }
        if (roll < 15) {
            return new SimulatedDelivery(
                    new CricketDelivery(0, 0, true, ExtraType.NONE, true),
                    "WICKET",
                    "The batter is out!");
        }

        int runs = randomBatterRuns();
        String commentary = switch (runs) {
            case 0 -> "No run.";
            case 1 -> "Pushed into the gap for one.";
            case 2 -> "Good running; they come back for two.";
            case 3 -> "Three runs taken.";
            case 4 -> "Cracking shot, four!";
            case 6 -> "Launched over the boundary for six!";
            default -> "The batters run %d.".formatted(runs);
        };
        return new SimulatedDelivery(
                new CricketDelivery(runs, 0, false, ExtraType.NONE, true),
                "LEGAL",
                commentary);
    }

    private int randomBatterRuns() {
        int roll = ThreadLocalRandom.current().nextInt(100);
        if (roll < 30) {
            return 0;
        }
        if (roll < 65) {
            return 1;
        }
        if (roll < 78) {
            return 2;
        }
        if (roll < 80) {
            return 3;
        }
        if (roll < 93) {
            return 4;
        }
        return 6;
    }

    @PreDestroy
    void stop() {
        shuttingDown.set(true);
    }

    private record SimulatedDelivery(CricketDelivery delivery, String ballType, String commentary) {
    }
}
