package com.krikbuzz.service;

import com.krikbuzz.entity.Prediction;
import com.krikbuzz.repository.BallEventRepository;
import com.krikbuzz.repository.PredictionRepository;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PredictionScoringService {

    private static final List<String> BUCKETS = List.of("0-5", "6-10", "11+");

    private final BallEventRepository ballEventRepository;
    private final PredictionRepository predictionRepository;

    public PredictionScoringService(
            BallEventRepository ballEventRepository,
            PredictionRepository predictionRepository) {
        this.ballEventRepository = ballEventRepository;
        this.predictionRepository = predictionRepository;
    }

    @Transactional
    public void scoreCompletedOver(String matchId, int innings, int over) {
        int runs = ballEventRepository.findAllByMatch_IdAndInningsNumberAndOverNumber(matchId, innings, over)
                .stream()
                .mapToInt(event -> event.getTotalRuns())
                .sum();
        int actualBucket = bucketIndex(runs);

        for (Prediction prediction : predictionRepository.findAllByMatch_IdAndInningsAndOverNumber(
                matchId,
                innings,
                over)) {
            int predictedBucket = BUCKETS.indexOf(prediction.getBucket());
            int bucketDistance = Math.abs(predictedBucket - actualBucket);
            prediction.score(bucketDistance == 0 ? 10 : bucketDistance == 1 ? 3 : 0);
        }
    }

    private int bucketIndex(int runs) {
        if (runs <= 5) {
            return 0;
        }
        return runs <= 10 ? 1 : 2;
    }
}
