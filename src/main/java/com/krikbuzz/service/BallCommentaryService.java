package com.krikbuzz.service;

import com.krikbuzz.ai.BallCommentaryInput;
import com.krikbuzz.ai.GeminiApiClient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

@Service
public class BallCommentaryService {

    private static final Logger log = LoggerFactory.getLogger(BallCommentaryService.class);
    private final GeminiApiClient geminiApiClient;
    private final CommentaryPersistenceService persistenceService;

    public BallCommentaryService(
            GeminiApiClient geminiApiClient,
            CommentaryPersistenceService persistenceService) {
        this.geminiApiClient = geminiApiClient;
        this.persistenceService = persistenceService;
    }

    @Async("aiTaskExecutor")
    public void generateAndSave(BallCommentaryInput ball) {
        String commentary;
        try {
            commentary = geminiApiClient.generate("""
                    Write one concise, factual cricket commentary line based only on these structured ball facts.
                    Do not infer player identities, match context, or facts not listed.
                    innings=%d, over=%d, ball=%d, totalRuns=%d, wicket=%s, legalBall=%s, ballType=%s
                    """.formatted(
                    ball.innings(),
                    ball.over(),
                    ball.ball(),
                    ball.runs(),
                    ball.wicket(),
                    ball.legalBall(),
                    ball.ballType()))
                    .map(this::singleLine)
                    .filter(text -> !text.isBlank())
                    .orElseGet(() -> fallback(ball));
        } catch (IllegalStateException exception) {
            log.warn("AI commentary generation failed for match {} sequence {}.",
                    ball.matchId(), ball.sequence(), exception);
            commentary = fallback(ball);
        }
        persistenceService.saveAndPublish(ball.matchId(), ball.sequence(), commentary);
    }

    private String singleLine(String text) {
        return text.replaceAll("\\s+", " ").trim();
    }

    private String fallback(BallCommentaryInput ball) {
        if (ball.wicket()) {
            return "Wicket on delivery %d of over %d.".formatted(ball.ball(), ball.over());
        }
        if (ball.runs() == 0) {
            return "A dot ball; no runs added.";
        }
        if (ball.runs() == 4) {
            return "Four runs from the delivery.";
        }
        if (ball.runs() == 6) {
            return "Six runs from the delivery.";
        }
        return "%d run%s from the delivery."
                .formatted(ball.runs(), ball.runs() == 1 ? "" : "s");
    }
}
