package com.krikbuzz.controller;

import com.krikbuzz.dto.LeaderboardEntry;
import com.krikbuzz.dto.PredictionRequest;
import com.krikbuzz.dto.PredictionResponse;
import com.krikbuzz.security.UserPrincipal;
import com.krikbuzz.service.PredictionService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/matches/{matchId}")
public class PredictionController {

    private final PredictionService predictionService;

    public PredictionController(PredictionService predictionService) {
        this.predictionService = predictionService;
    }

    @PostMapping("/predictions")
    @ResponseStatus(HttpStatus.CREATED)
    public PredictionResponse submitPrediction(
            @PathVariable String matchId,
            @Valid @RequestBody PredictionRequest request,
            @AuthenticationPrincipal UserPrincipal principal) {
        return predictionService.submit(matchId, request, principal);
    }

    @GetMapping("/leaderboard")
    public List<LeaderboardEntry> getLeaderboard(@PathVariable String matchId) {
        return predictionService.getLeaderboard(matchId);
    }
}
