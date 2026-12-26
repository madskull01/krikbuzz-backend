package com.krikbuzz.controller;

import com.krikbuzz.dto.MatchBallsResponse;
import com.krikbuzz.dto.MatchResponse;
import com.krikbuzz.service.MatchService;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.util.List;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/matches")
@Validated
public class MatchController {

    private static final int DEFAULT_BALL_LIMIT = 500;
    private static final int MAX_BALL_LIMIT = 1000;

    private final MatchService matchService;

    public MatchController(MatchService matchService) {
        this.matchService = matchService;
    }

    @GetMapping
    public List<MatchResponse> getMatches() {
        return matchService.getMatches();
    }

    @GetMapping("/{matchId}")
    public MatchResponse getMatch(@PathVariable String matchId) {
        return matchService.getMatch(matchId);
    }

    @GetMapping("/{matchId}/balls")
    public MatchBallsResponse getBalls(
            @PathVariable String matchId,
            @RequestParam(defaultValue = "0") @Min(0) long since,
            @RequestParam(defaultValue = "" + DEFAULT_BALL_LIMIT) @Min(1) @Max(MAX_BALL_LIMIT) int limit) {
        return matchService.getBalls(matchId, since, limit);
    }
}
