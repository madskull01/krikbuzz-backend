package com.krikbuzz.simulator;

import com.krikbuzz.exception.ApiException;
import jakarta.annotation.PreDestroy;
import java.util.concurrent.atomic.AtomicBoolean;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "krikbuzz.simulator.enabled", havingValue = "true", matchIfMissing = true)
public class DemoMatchSimulationScheduler {

    private static final Logger log = LoggerFactory.getLogger(DemoMatchSimulationScheduler.class);
    private static final String DEMO_MATCH_ID = "demo";
    private final MatchBallSimulator simulator;
    private final AtomicBoolean shuttingDown = new AtomicBoolean();

    public DemoMatchSimulationScheduler(MatchBallSimulator simulator) {
        this.simulator = simulator;
    }

    @Scheduled(fixedRate = 3_000, initialDelay = 1_000)
    public void simulateDemoMatch() {
        if (shuttingDown.get()) {
            return;
        }
        try {
            simulator.simulateNextBall(DEMO_MATCH_ID);
        } catch (ApiException exception) {
            log.warn("Demo simulation tick was rejected: {}", exception.getMessage());
        }
    }

    @PreDestroy
    void stop() {
        shuttingDown.set(true);
    }
}
