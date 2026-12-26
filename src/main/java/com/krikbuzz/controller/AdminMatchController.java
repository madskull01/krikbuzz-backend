package com.krikbuzz.controller;

import com.krikbuzz.dto.BallEventResponse;
import com.krikbuzz.dto.CreateMatchRequest;
import com.krikbuzz.dto.IngestBallRequest;
import com.krikbuzz.dto.MatchResponse;
import com.krikbuzz.service.MatchService;
import jakarta.validation.Valid;
import java.net.URI;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

@RestController
@RequestMapping("/api/admin/matches")
public class AdminMatchController {

    private final MatchService matchService;

    public AdminMatchController(MatchService matchService) {
        this.matchService = matchService;
    }

    @PostMapping
    public ResponseEntity<MatchResponse> createMatch(@Valid @RequestBody CreateMatchRequest request) {
        MatchResponse match = matchService.createMatch(request);
        URI location = ServletUriComponentsBuilder.fromCurrentContextPath()
                .path("/api/matches/{matchId}")
                .buildAndExpand(match.id())
                .toUri();
        return ResponseEntity.created(location).body(match);
    }

    @PostMapping("/{matchId}/balls")
    @ResponseStatus(HttpStatus.CREATED)
    public BallEventResponse ingestBall(
            @PathVariable String matchId,
            @Valid @RequestBody IngestBallRequest request) {
        return matchService.ingestBall(matchId, request);
    }
}
