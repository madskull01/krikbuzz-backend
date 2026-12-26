package com.krikbuzz.controller;

import com.krikbuzz.dto.AskMatchRequest;
import com.krikbuzz.dto.AskMatchResponse;
import com.krikbuzz.service.AskMatchService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/matches/{matchId}/ask")
public class AskMatchController {

    private final AskMatchService askMatchService;

    public AskMatchController(AskMatchService askMatchService) {
        this.askMatchService = askMatchService;
    }

    @PostMapping
    public AskMatchResponse ask(
            @PathVariable String matchId,
            @Valid @RequestBody AskMatchRequest request) {
        return askMatchService.ask(matchId, request.question());
    }
}
