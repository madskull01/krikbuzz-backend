package com.krikbuzz.service;

import com.krikbuzz.entity.Commentary;
import com.krikbuzz.exception.ApiException;
import com.krikbuzz.repository.CommentaryRepository;
import com.krikbuzz.repository.MatchRepository;
import com.krikbuzz.websocket.MatchWebSocketHandler;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

@Service
public class CommentaryPersistenceService {

    private final CommentaryRepository commentaryRepository;
    private final MatchRepository matchRepository;
    private final MatchWebSocketHandler webSocketHandler;

    public CommentaryPersistenceService(
            CommentaryRepository commentaryRepository,
            MatchRepository matchRepository,
            MatchWebSocketHandler webSocketHandler) {
        this.commentaryRepository = commentaryRepository;
        this.matchRepository = matchRepository;
        this.webSocketHandler = webSocketHandler;
    }

    @Transactional
    public void saveAndPublish(String matchId, long sequence, String text) {
        var match = matchRepository.findById(matchId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Match not found."));
        commentaryRepository.save(new Commentary(match, sequence, text));
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                webSocketHandler.publishCommentary(matchId, sequence, text);
            }
        });
    }
}
