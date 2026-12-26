package com.krikbuzz.controller;

import com.krikbuzz.dto.BallEventResponse;
import com.krikbuzz.dto.IngestBallRequest;
import com.krikbuzz.simulator.MatchBallSimulator;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/matches/{matchId}/simulate")
public class MatchSimulationController {

    private final MatchBallSimulator simulator;

    public MatchSimulationController(MatchBallSimulator simulator) {
        this.simulator = simulator;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public BallEventResponse simulate(
            @PathVariable String matchId,
            @Valid @RequestBody(required = false) IngestBallRequest request) {
        return request == null
                ? simulator.simulateNextBall(matchId)
                : simulator.submitBall(matchId, request);
    }
}
