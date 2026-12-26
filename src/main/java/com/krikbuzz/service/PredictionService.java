package com.krikbuzz.service;

import com.krikbuzz.dto.LeaderboardEntry;
import com.krikbuzz.dto.PredictionRequest;
import com.krikbuzz.dto.PredictionResponse;
import com.krikbuzz.entity.MatchEntity;
import com.krikbuzz.entity.MatchInnings;
import com.krikbuzz.entity.Prediction;
import com.krikbuzz.enums.MatchStatus;
import com.krikbuzz.exception.ApiException;
import com.krikbuzz.repository.BallEventRepository;
import com.krikbuzz.repository.UserRepository;
import com.krikbuzz.repository.MatchRepository;
import com.krikbuzz.repository.PredictionRepository;
import com.krikbuzz.security.UserPrincipal;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PredictionService {

    private final PredictionRepository predictionRepository;
    private final BallEventRepository ballEventRepository;
    private final MatchRepository matchRepository;
    private final UserRepository userRepository;

    public PredictionService(
            PredictionRepository predictionRepository,
            BallEventRepository ballEventRepository,
            MatchRepository matchRepository,
            UserRepository userRepository) {
        this.predictionRepository = predictionRepository;
        this.ballEventRepository = ballEventRepository;
        this.matchRepository = matchRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public PredictionResponse submit(String matchId, PredictionRequest request, UserPrincipal principal) {
        MatchEntity match = matchRepository.findLockedById(matchId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Match not found."));
        if (match.getStatus() == MatchStatus.COMPLETED || match.getStatus() == MatchStatus.ABANDONED) {
            throw new ApiException(HttpStatus.CONFLICT, "Predictions are closed for this match.");
        }
        if (request.innings() != match.getCurrentInningsNumber()) {
            throw new ApiException(HttpStatus.CONFLICT, "Predictions are only open for the current innings.");
        }
        MatchInnings innings = match.getInnings().stream()
                .filter(item -> item.getInningsNumber() == request.innings())
                .findFirst()
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Match innings not found."));
        int currentOver = innings.getLegalBalls() / 6;
        if (request.over() != currentOver) {
            throw new ApiException(HttpStatus.CONFLICT, "Predictions are only open for the next unstarted over.");
        }
        if (ballEventRepository.existsByMatch_IdAndInningsNumberAndOverNumber(
                matchId,
                request.innings(),
                request.over())) {
            throw new ApiException(HttpStatus.CONFLICT, "Predictions are locked once the over starts.");
        }
        if (predictionRepository.existsByMatch_IdAndUser_IdAndInningsAndOverNumber(
                matchId,
                principal.id(),
                request.innings(),
                request.over())) {
            throw new ApiException(HttpStatus.CONFLICT, "You have already predicted this over.");
        }

        var user = userRepository.findById(principal.id())
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "User account is unavailable."));
        Prediction prediction = predictionRepository.save(
                new Prediction(match, user, request.innings(), request.over(), request.bucket()));
        return new PredictionResponse(
                prediction.getId(),
                matchId,
                request.innings(),
                request.over(),
                request.bucket(),
                "Your prediction has been recorded.");
    }

    @Transactional(readOnly = true)
    public List<LeaderboardEntry> getLeaderboard(String matchId) {
        if (!matchRepository.existsById(matchId)) {
            throw new ApiException(HttpStatus.NOT_FOUND, "Match not found.");
        }
        List<PredictionRepository.LeaderboardRow> rows = predictionRepository.findLeaderboardByMatchId(matchId);
        return java.util.stream.IntStream.range(0, rows.size())
                .mapToObj(index -> {
                    var row = rows.get(index);
                    return new LeaderboardEntry(index + 1, row.getUserId(), row.getName(), row.getPoints());
                })
                .toList();
    }
}
