package com.krikbuzz.service;

import com.krikbuzz.ai.MatchInsightService;
import com.krikbuzz.dto.AskMatchResponse;
import com.krikbuzz.exception.ApiException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AskMatchService {

    private final MatchService matchService;
    private final MatchInsightService insightService;

    public AskMatchService(MatchService matchService, MatchInsightService insightService) {
        this.matchService = matchService;
        this.insightService = insightService;
    }

    @Transactional(readOnly = true)
    public AskMatchResponse ask(String matchId, String question) {
        if (question == null || question.isBlank()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Question must not be blank.");
        }
        return new AskMatchResponse(
                insightService.answer(question.trim(), matchId, matchService.getMatch(matchId)));
    }
}
