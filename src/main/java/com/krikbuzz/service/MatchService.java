package com.krikbuzz.service;

import com.krikbuzz.dto.BallEventResponse;
import com.krikbuzz.dto.CreateMatchRequest;
import com.krikbuzz.dto.IngestBallRequest;
import com.krikbuzz.dto.MatchBallsResponse;
import com.krikbuzz.dto.MatchResponse;
import com.krikbuzz.ai.BallCommentaryInput;
import com.krikbuzz.entity.BallEvent;
import com.krikbuzz.entity.MatchEntity;
import com.krikbuzz.entity.MatchInnings;
import com.krikbuzz.domain.CricketDelivery;
import com.krikbuzz.domain.InningsScore;
import com.krikbuzz.enums.ExtraType;
import com.krikbuzz.enums.MatchStatus;
import com.krikbuzz.exception.ApiException;
import com.krikbuzz.repository.BallEventRepository;
import com.krikbuzz.repository.MatchInningsRepository;
import com.krikbuzz.repository.MatchRepository;
import com.krikbuzz.websocket.MatchWebSocketHandler;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.core.task.TaskRejectedException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Service
public class MatchService {

    private static final Logger log = LoggerFactory.getLogger(MatchService.class);
    private static final Set<String> BALL_TYPES = Set.of(
            "LEGAL",
            "WIDE",
            "NO_BALL",
            "BYE",
            "LEG_BYE",
            "WICKET",
            "PENALTY");

    private final MatchRepository matchRepository;
    private final MatchInningsRepository inningsRepository;
    private final BallEventRepository ballEventRepository;
    private final MatchWebSocketHandler webSocketHandler;
    private final CricketScoringService scoringService;
    private final PredictionScoringService predictionScoringService;
    private final BallCommentaryService ballCommentaryService;

    public MatchService(
            MatchRepository matchRepository,
            MatchInningsRepository inningsRepository,
            BallEventRepository ballEventRepository,
            MatchWebSocketHandler webSocketHandler,
            CricketScoringService scoringService,
            PredictionScoringService predictionScoringService,
            BallCommentaryService ballCommentaryService) {
        this.matchRepository = matchRepository;
        this.inningsRepository = inningsRepository;
        this.ballEventRepository = ballEventRepository;
        this.webSocketHandler = webSocketHandler;
        this.scoringService = scoringService;
        this.predictionScoringService = predictionScoringService;
        this.ballCommentaryService = ballCommentaryService;
    }

    @Transactional(readOnly = true)
    public List<MatchResponse> getMatches() {
        List<MatchEntity> matches = matchRepository.findAllByOrderByStartsAtAsc();
        if (matches.isEmpty()) {
            return List.of();
        }
        List<String> matchIds = matches.stream().map(MatchEntity::getId).toList();
        Map<String, Long> lastSequences = ballEventRepository.findLastSequences(matchIds).stream()
                .collect(Collectors.toMap(
                        BallEventRepository.LastSequenceRow::getMatchId,
                        row -> row.getLastSequence() == null ? 0L : row.getLastSequence()));
        return matches.stream()
                .map(match -> MatchResponse.from(match, lastSequences.getOrDefault(match.getId(), 0L)))
                .toList();
    }

    @Transactional(readOnly = true)
    public MatchResponse getMatch(String matchId) {
        MatchEntity match = findMatchWithInnings(matchId);
        long sequence = ballEventRepository.findFirstByMatch_IdOrderBySequenceNumberDesc(matchId)
                .map(BallEvent::getSequenceNumber)
                .orElse(0L);
        return MatchResponse.from(match, sequence);
    }

    @Transactional(readOnly = true)
    public MatchBallsResponse getBalls(String matchId, long since, int limit) {
        requireMatch(matchId);
        List<BallEvent> events = ballEventRepository
                .findPageByMatch_IdAndSequenceNumberGreaterThanOrderBySequenceNumberAsc(
                        matchId,
                        since,
                        PageRequest.of(0, limit));
        return MatchBallsResponse.from(events);
    }

    @Transactional(readOnly = true)
    public SimulationProgress getSimulationProgress(String matchId) {
        MatchEntity match = findMatchWithInnings(matchId);
        MatchInnings currentInnings = match.getInnings().stream()
                .filter(innings -> innings.getInningsNumber() == match.getCurrentInningsNumber())
                .findFirst()
                .orElseThrow(() -> new ApiException(HttpStatus.CONFLICT, "The match has no current innings."));
        return new SimulationProgress(
                match.getCurrentInningsNumber(),
                currentInnings.getTeamCode(),
                match.getHomeTeamCode(),
                match.getAwayTeamCode(),
                currentInnings.getRuns(),
                currentInnings.getWickets(),
                currentInnings.getLegalBalls(),
                match.getStatus().name());
    }

    @Transactional
    public MatchResponse createMatch(CreateMatchRequest request) {
        String homeCode = normalizeTeamCode(request.homeTeamCode());
        String awayCode = normalizeTeamCode(request.awayTeamCode());
        String firstBattingCode = normalizeTeamCode(request.firstBattingTeamCode());
        if (homeCode.equals(awayCode)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "The two team codes must be different.");
        }
        if (!homeCode.equals(firstBattingCode) && !awayCode.equals(firstBattingCode)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "The first batting team must be one of the match teams.");
        }

        MatchEntity match = new MatchEntity(
                request.competition().trim(),
                request.venue().trim(),
                MatchStatus.LIVE,
                request.homeTeamName().trim(),
                homeCode,
                request.awayTeamName().trim(),
                awayCode,
                request.startsAt());
        String teamName = homeCode.equals(firstBattingCode)
                ? request.homeTeamName().trim()
                : request.awayTeamName().trim();
        match.addInnings(new MatchInnings(1, teamName, firstBattingCode, null));
        return MatchResponse.from(matchRepository.save(match), 0);
    }

    @Transactional
    public BallEventResponse ingestBall(String matchId, IngestBallRequest request) {
        return ingestBallInternal(matchId, request, false);
    }

    @Transactional
    public BallEventResponse ingestSimulatedBall(String matchId, IngestBallRequest request) {
        return ingestBallInternal(matchId, request, true);
    }

    private BallEventResponse ingestBallInternal(
            String matchId,
            IngestBallRequest request,
            boolean allowRepeatedBattingTeam) {
        MatchEntity match = matchRepository.findLockedById(matchId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Match not found."));
        if (match.getStatus() == MatchStatus.COMPLETED || match.getStatus() == MatchStatus.ABANDONED) {
            throw new ApiException(HttpStatus.CONFLICT, "A completed or abandoned match cannot receive ball events.");
        }

        int inningsNumber = request.inningsNumber();
        MatchInnings innings = inningsRepository.findByMatch_IdAndInningsNumber(matchId, inningsNumber)
                .orElseGet(() -> createNextInnings(match, request, allowRepeatedBattingTeam));
        if (inningsNumber != match.getCurrentInningsNumber()) {
            throw new ApiException(HttpStatus.CONFLICT, "Ball events must target the current innings.");
        }

        String ballType = normalizeBallType(request);
        if (!BALL_TYPES.contains(ballType)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "The ball type is not supported.");
        }
        ExtraType extraType = request.extraType() == null
                ? ExtraType.fromBallType(ballType)
                : request.extraType();
        CricketDelivery delivery = createDelivery(request, extraType);
        String overLabel = deliveryOverLabel(innings.getLegalBalls(), delivery.isLegalDelivery());
        long sequence = ballEventRepository.findFirstByMatch_IdOrderBySequenceNumberDesc(matchId)
                .map(BallEvent::getSequenceNumber)
                .orElse(0L) + 1L;

        InningsScore score;
        try {
            score = scoringService.applyDelivery(innings.toScore(), delivery);
        } catch (IllegalStateException exception) {
            throw new ApiException(HttpStatus.CONFLICT, exception.getMessage());
        }
        innings.updateScore(score);
        match.markLive();
        match.updateCurrentScore(innings, sequence);
        BallEvent event = ballEventRepository.save(new BallEvent(
                match,
                sequence,
                inningsNumber,
                overLabel,
                request.batter(),
                request.bowler(),
                delivery.batterRuns(),
                delivery.extraRuns(),
                delivery.totalRuns(),
                request.wicket(),
                delivery.extraType(),
                ballType,
                delivery.isLegalDelivery(),
                request.commentary().trim()));
        if (delivery.isLegalDelivery() && score.legalBalls() > 0 && score.legalBalls() % 6 == 0) {
            ballEventRepository.flush();
            predictionScoringService.scoreCompletedOver(matchId, inningsNumber, score.legalBalls() / 6 - 1);
        }
        BallEventResponse response = BallEventResponse.from(event, innings);
        BallCommentaryInput commentaryInput = BallCommentaryInput.from(matchId, event);
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                webSocketHandler.publish(matchId, event);
                try {
                    ballCommentaryService.generateAndSave(commentaryInput);
                } catch (TaskRejectedException exception) {
                    log.error("AI commentary queue is full for match {} sequence {}.",
                            matchId, event.getSequenceNumber(), exception);
                }
            }
        });
        return response;
    }

    private MatchInnings createNextInnings(
            MatchEntity match,
            IngestBallRequest request,
            boolean allowRepeatedBattingTeam) {
        int nextInningsNumber = match.getCurrentInningsNumber() + 1;
        if (request.inningsNumber() != nextInningsNumber) {
            throw new ApiException(HttpStatus.NOT_FOUND, "Match innings not found.");
        }
        String teamCode = request.teamCode() == null ? "" : normalizeTeamCode(request.teamCode());
        if (!match.containsTeamCode(teamCode)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "The innings team must be one of the match teams.");
        }
        if (!allowRepeatedBattingTeam
                && match.getInnings().stream().anyMatch(innings -> innings.getTeamCode().equals(teamCode))) {
            throw new ApiException(HttpStatus.CONFLICT, "A team cannot bat twice before the opposing innings.");
        }

        String teamName = match.getHomeTeamCode().equals(teamCode)
                ? match.getHomeTeamName()
                : match.getAwayTeamName();
        int target = match.getInnings().stream()
                .filter(innings -> innings.getInningsNumber() == match.getCurrentInningsNumber())
                .mapToInt(MatchInnings::getRuns)
                .findFirst()
                .orElse(0) + 1;
        MatchInnings innings = new MatchInnings(nextInningsNumber, teamName, teamCode, target);
        // The match cascades to its innings. Saving here too would merge a second copy
        // (the id is preassigned) and fail with NonUniqueObjectException.
        match.addInnings(innings);
        match.advanceInnings(nextInningsNumber);
        return innings;
    }

    private MatchEntity requireMatch(String matchId) {
        return matchRepository.findById(matchId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Match not found."));
    }

    private MatchEntity findMatchWithInnings(String matchId) {
        return matchRepository.findWithInningsById(matchId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Match not found."));
    }

    private String normalizeTeamCode(String code) {
        return code.trim().toUpperCase(Locale.ROOT);
    }

    private String normalizeBallType(IngestBallRequest request) {
        if (request.extraType() != null && request.extraType() != ExtraType.NONE) {
            return request.extraType().name();
        }
        if (request.ballType() == null || request.ballType().isBlank()) {
            return request.wicket() ? "WICKET" : "LEGAL";
        }

        String ballType = request.ballType().trim().toUpperCase(Locale.ROOT);
        if (request.extraType() == ExtraType.NONE && ExtraType.fromBallType(ballType) != ExtraType.NONE) {
            return request.wicket() ? "WICKET" : "LEGAL";
        }
        return ballType;
    }

    private String deliveryOverLabel(int legalBallsBeforeDelivery, boolean legalDelivery) {
        int overNumber = legalBallsBeforeDelivery / 6;
        int ballNumber = legalBallsBeforeDelivery % 6 + (legalDelivery ? 1 : 0);
        return overNumber + "." + ballNumber;
    }

    private CricketDelivery createDelivery(IngestBallRequest request, ExtraType extraType) {
        int batterRuns;
        int extraRuns;
        int totalRuns;
        if (request.runs() != null) {
            totalRuns = request.runs();
            batterRuns = request.batterRuns() != null
                    ? request.batterRuns()
                    : request.extraRuns() != null || extraType != ExtraType.NONE
                            ? totalRuns - (request.extraRuns() == null ? totalRuns : request.extraRuns())
                            : totalRuns;
            extraRuns = request.extraRuns() == null ? totalRuns - batterRuns : request.extraRuns();
        } else {
            batterRuns = request.batterRuns() == null ? 0 : request.batterRuns();
            extraRuns = request.extraRuns() == null ? 0 : request.extraRuns();
            totalRuns = batterRuns + extraRuns;
        }

        if (batterRuns < 0 || extraRuns < 0 || batterRuns + extraRuns != totalRuns) {
            throw new ApiException(
                    HttpStatus.BAD_REQUEST,
                    "Total runs must equal batter runs plus extra runs.");
        }

        try {
            return new CricketDelivery(
                    batterRuns,
                    extraRuns,
                    request.wicket(),
                    extraType,
                    request.legalBall());
        } catch (IllegalArgumentException exception) {
            throw new ApiException(HttpStatus.BAD_REQUEST, exception.getMessage());
        }
    }

    public record SimulationProgress(
            int inningsNumber,
            String battingTeamCode,
            String homeTeamCode,
            String awayTeamCode,
            int runs,
            int wickets,
            int legalBalls,
            String status) {

        public String opposingTeamCode() {
            return battingTeamCode.equals(homeTeamCode) ? awayTeamCode : homeTeamCode;
        }
    }
}
