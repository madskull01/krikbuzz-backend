package com.krikbuzz.service;

import com.krikbuzz.dto.ChatMessageResponse;
import com.krikbuzz.dto.ChatRequest;
import com.krikbuzz.entity.ChatMessage;
import com.krikbuzz.exception.ApiException;
import com.krikbuzz.repository.UserRepository;
import com.krikbuzz.repository.ChatMessageRepository;
import com.krikbuzz.repository.MatchRepository;
import com.krikbuzz.security.UserPrincipal;
import com.krikbuzz.websocket.MatchWebSocketHandler;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

@Service
public class ChatService {

    private final ChatMessageRepository chatRepository;
    private final MatchRepository matchRepository;
    private final UserRepository userRepository;
    private final ChatRateLimiter rateLimiter;
    private final ChatModerationService moderationService;
    private final MatchWebSocketHandler webSocketHandler;

    public ChatService(
            ChatMessageRepository chatRepository,
            MatchRepository matchRepository,
            UserRepository userRepository,
            ChatRateLimiter rateLimiter,
            ChatModerationService moderationService,
            MatchWebSocketHandler webSocketHandler) {
        this.chatRepository = chatRepository;
        this.matchRepository = matchRepository;
        this.userRepository = userRepository;
        this.rateLimiter = rateLimiter;
        this.moderationService = moderationService;
        this.webSocketHandler = webSocketHandler;
    }

    @Transactional
    public ChatMessageResponse send(String matchId, ChatRequest request, UserPrincipal principal) {
        var match = matchRepository.findById(matchId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Match not found."));
        var user = userRepository.findById(principal.id())
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "User account is unavailable."));
        rateLimiter.check(matchId, principal.id());
        moderationService.validate(request.text());
        ChatMessage message = chatRepository.save(new ChatMessage(match, user, request.text().trim()));
        ChatMessageResponse response = ChatMessageResponse.from(message);
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                webSocketHandler.publishChat(matchId, response);
            }
        });
        return response;
    }
}
