package com.krikbuzz.websocket;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.krikbuzz.dto.ChatMessageResponse;
import com.krikbuzz.entity.BallEvent;
import com.krikbuzz.repository.BallEventRepository;
import com.krikbuzz.repository.MatchRepository;
import com.krikbuzz.util.WebSocketQuery;
import java.io.IOException;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArraySet;
import java.util.concurrent.locks.ReentrantLock;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;

@Component
public class MatchWebSocketHandler extends TextWebSocketHandler {

    private static final Logger log = LoggerFactory.getLogger(MatchWebSocketHandler.class);
    private static final String MATCH_ID_ATTRIBUTE = "matchId";
    private static final String LAST_SEQUENCE_ATTRIBUTE = "lastSequence";
    private static final int REPLAY_PAGE_SIZE = 500;

    private final Map<String, CopyOnWriteArraySet<WebSocketSession>> sessionsByMatch = new ConcurrentHashMap<>();
    private final Map<String, ReentrantLock> matchLocks = new ConcurrentHashMap<>();
    private final BallEventRepository ballEventRepository;
    private final MatchRepository matchRepository;
    private final ObjectMapper objectMapper;

    public MatchWebSocketHandler(
            BallEventRepository ballEventRepository,
            MatchRepository matchRepository,
            ObjectMapper objectMapper) {
        this.ballEventRepository = ballEventRepository;
        this.matchRepository = matchRepository;
        this.objectMapper = objectMapper;
    }

    @Override
    public void afterConnectionEstablished(WebSocketSession session) throws IOException {
        String matchId;
        long since;
        try {
            matchId = WebSocketQuery.get(session.getUri(), "matchId");
            since = WebSocketQuery.getNonNegativeLong(session.getUri(), "since", 0);
        } catch (IllegalArgumentException exception) {
            session.close(CloseStatus.BAD_DATA.withReason("A valid matchId and since are required."));
            return;
        }
        if (!matchRepository.existsById(matchId)) {
            session.close(new CloseStatus(4404, "Match not found."));
            return;
        }

        session.getAttributes().put(MATCH_ID_ATTRIBUTE, matchId);
        session.getAttributes().put(LAST_SEQUENCE_ATTRIBUTE, since);

        ReentrantLock matchLock = lockFor(matchId);
        matchLock.lock();
        try {
            sessionsByMatch.computeIfAbsent(matchId, ignored -> new CopyOnWriteArraySet<>()).add(session);
            synchronized (session) {
                sendPendingEvents(session, matchId, Long.MAX_VALUE);
            }
        } catch (IOException exception) {
            log.warn("Could not replay match events for WebSocket match {}", matchId, exception);
            removeSessionLocked(session);
            closeSession(session, CloseStatus.SERVER_ERROR);
        } catch (RuntimeException exception) {
            log.error("Could not initialize WebSocket stream for match {}", matchId, exception);
            removeSessionLocked(session);
            closeSession(session, CloseStatus.SERVER_ERROR);
        } finally {
            matchLock.unlock();
        }
    }

    @Override
    protected void handleTextMessage(WebSocketSession session, TextMessage message) throws IOException {
        if ("ping".equalsIgnoreCase(message.getPayload().trim())) {
            synchronized (session) {
                if (session.isOpen()) {
                    session.sendMessage(new TextMessage("{\"type\":\"pong\"}"));
                }
            }
        }
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
        removeSession(session);
    }

    @Override
    public void handleTransportError(WebSocketSession session, Throwable exception) throws IOException {
        log.warn("Match WebSocket transport error.", exception);
        removeSession(session);
        closeSession(session, CloseStatus.SERVER_ERROR);
    }

    public void publish(String matchId, BallEvent event) {
        ReentrantLock matchLock = lockFor(matchId);
        matchLock.lock();
        try {
            var sessions = sessionsByMatch.get(matchId);
            if (sessions == null || sessions.isEmpty()) {
                return;
            }

            for (WebSocketSession session : sessions) {
                synchronized (session) {
                    if (!session.isOpen()) {
                        removeSessionLocked(session);
                        continue;
                    }
                    try {
                        sendPendingEvents(session, matchId, event.getSequenceNumber());
                    } catch (IOException exception) {
                        log.warn("Could not publish match events to a WebSocket session.", exception);
                        removeSessionLocked(session);
                        closeSession(session, CloseStatus.SERVER_ERROR);
                    }
                }
            }
        } finally {
            matchLock.unlock();
        }
    }

    public void publishChat(String matchId, ChatMessageResponse chatMessage) {
        ReentrantLock matchLock = lockFor(matchId);
        matchLock.lock();
        try {
            var sessions = sessionsByMatch.get(matchId);
            if (sessions == null || sessions.isEmpty()) {
                return;
            }

            MatchChatMessage message = MatchChatMessage.from(matchId, chatMessage);
            for (WebSocketSession session : sessions) {
                synchronized (session) {
                    if (!session.isOpen()) {
                        removeSessionLocked(session);
                        continue;
                    }
                    try {
                        session.sendMessage(new TextMessage(objectMapper.writeValueAsString(message)));
                    } catch (IOException exception) {
                        log.warn("Could not publish chat to a WebSocket session.", exception);
                        removeSessionLocked(session);
                        closeSession(session, CloseStatus.SERVER_ERROR);
                    }
                }
            }
        } finally {
            matchLock.unlock();
        }
    }

    public void publishCommentary(String matchId, long sequence, String commentary) {
        ReentrantLock matchLock = lockFor(matchId);
        matchLock.lock();
        try {
            var sessions = sessionsByMatch.get(matchId);
            if (sessions == null || sessions.isEmpty()) {
                return;
            }

            MatchCommentaryMessage message =
                    new MatchCommentaryMessage("commentary", sequence, matchId, commentary);
            for (WebSocketSession session : sessions) {
                synchronized (session) {
                    if (!session.isOpen()) {
                        removeSessionLocked(session);
                        continue;
                    }
                    try {
                        session.sendMessage(new TextMessage(objectMapper.writeValueAsString(message)));
                    } catch (IOException exception) {
                        log.warn("Could not publish AI commentary to a WebSocket session.", exception);
                        removeSessionLocked(session);
                        closeSession(session, CloseStatus.SERVER_ERROR);
                    }
                }
            }
        } finally {
            matchLock.unlock();
        }
    }

    private void sendPendingEvents(WebSocketSession session, String matchId, long throughSequence)
            throws IOException {
        while (session.isOpen()) {
            long lastSequence = lastSequence(session);
            var events = ballEventRepository
                    .findPageByMatch_IdAndSequenceNumberGreaterThanOrderBySequenceNumberAsc(
                            matchId,
                            lastSequence,
                            PageRequest.of(0, REPLAY_PAGE_SIZE));
            if (events.isEmpty()) {
                return;
            }

            boolean sentEvent = false;
            for (BallEvent event : events) {
                if (event.getSequenceNumber() > throughSequence) {
                    return;
                }
                sendEvent(session, matchId, event);
                sentEvent = true;
            }
            if (!sentEvent) {
                return;
            }
        }
    }

    private void sendEvent(WebSocketSession session, String matchId, BallEvent event) throws IOException {
        MatchBallMessage message = MatchBallMessage.from(matchId, event);
        session.sendMessage(new TextMessage(objectMapper.writeValueAsString(message)));
        session.getAttributes().put(LAST_SEQUENCE_ATTRIBUTE, event.getSequenceNumber());
    }

    private long lastSequence(WebSocketSession session) {
        return (long) session.getAttributes().getOrDefault(LAST_SEQUENCE_ATTRIBUTE, 0L);
    }

    private ReentrantLock lockFor(String matchId) {
        return matchLocks.computeIfAbsent(matchId, ignored -> new ReentrantLock());
    }

    private void removeSession(WebSocketSession session) {
        Object matchId = session.getAttributes().get(MATCH_ID_ATTRIBUTE);
        if (matchId instanceof String id) {
            ReentrantLock matchLock = lockFor(id);
            matchLock.lock();
            try {
                removeSessionLocked(session);
            } finally {
                matchLock.unlock();
            }
        }
    }

    private void removeSessionLocked(WebSocketSession session) {
        Object matchId = session.getAttributes().get(MATCH_ID_ATTRIBUTE);
        if (matchId instanceof String id) {
            var sessions = sessionsByMatch.get(id);
            if (sessions != null) {
                sessions.remove(session);
                if (sessions.isEmpty()) {
                    sessionsByMatch.remove(id, sessions);
                }
            }
        }
    }

    private void closeSession(WebSocketSession session, CloseStatus status) {
        if (session.isOpen()) {
            try {
                session.close(status);
            } catch (IOException exception) {
                log.debug("Could not close a WebSocket session.", exception);
            }
        }
    }
}
