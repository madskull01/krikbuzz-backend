package com.krikbuzz.websocket;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.krikbuzz.entity.BallEvent;
import com.krikbuzz.enums.ExtraType;
import com.krikbuzz.dto.ChatMessageResponse;
import com.krikbuzz.repository.BallEventRepository;
import com.krikbuzz.repository.MatchRepository;
import java.net.URI;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageRequest;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;

class MatchWebSocketHandlerTest {

    private static final PageRequest FIRST_REPLAY_PAGE = PageRequest.of(0, 500);

    private final BallEventRepository ballEventRepository = mock(BallEventRepository.class);
    private final MatchRepository matchRepository = mock(MatchRepository.class);
    private final ObjectMapper objectMapper = new ObjectMapper().findAndRegisterModules();
    private final MatchWebSocketHandler handler = new MatchWebSocketHandler(
            ballEventRepository,
            matchRepository,
            objectMapper);

    @Test
    void replaysAfterSinceAndPublishesFlatEventsOnlyToTheSubscribedMatch() throws Exception {
        WebSocketSession demoSession = session("demo", 100);
        WebSocketSession otherSession = session("other", 0);
        BallEvent replayedEvent = ballEvent(101, "16.1", 4, false, "Beautiful cover drive for four!");
        BallEvent liveEvent = ballEvent(102, "16.2", 0, true, "The batter is out.");

        when(matchRepository.existsById("demo")).thenReturn(true);
        when(matchRepository.existsById("other")).thenReturn(true);
        when(ballEventRepository.findPageByMatch_IdAndSequenceNumberGreaterThanOrderBySequenceNumberAsc(
                "demo", 100, FIRST_REPLAY_PAGE)).thenReturn(List.of(replayedEvent));
        when(ballEventRepository.findPageByMatch_IdAndSequenceNumberGreaterThanOrderBySequenceNumberAsc(
                "demo", 101, FIRST_REPLAY_PAGE)).thenReturn(List.of(), List.of(liveEvent));
        when(ballEventRepository.findPageByMatch_IdAndSequenceNumberGreaterThanOrderBySequenceNumberAsc(
                "demo", 102, FIRST_REPLAY_PAGE)).thenReturn(List.of());
        when(ballEventRepository.findPageByMatch_IdAndSequenceNumberGreaterThanOrderBySequenceNumberAsc(
                "other", 0, FIRST_REPLAY_PAGE)).thenReturn(List.of());

        handler.afterConnectionEstablished(demoSession);
        handler.afterConnectionEstablished(otherSession);
        handler.publish("demo", liveEvent);
        handler.publishChat(
                "demo",
                new ChatMessageResponse("chat-1", "Fan", "Great match!", Instant.parse("2026-12-21T00:00:00Z")));

        var messages = org.mockito.ArgumentCaptor.forClass(TextMessage.class);
        verify(demoSession, times(3)).sendMessage(messages.capture());
        verify(otherSession, never()).sendMessage(org.mockito.ArgumentMatchers.any());

        JsonNode replay = objectMapper.readTree(messages.getAllValues().get(0).getPayload());
        assertEquals("ball", replay.path("type").asText());
        assertEquals(101, replay.path("seq").asLong());
        assertEquals("demo", replay.path("matchId").asText());
        assertEquals(1, replay.path("innings").asInt());
        assertEquals(16, replay.path("over").asInt());
        assertEquals(1, replay.path("ball").asInt());
        assertEquals(4, replay.path("runs").asInt());
        assertFalse(replay.path("wicket").asBoolean());
        assertEquals("Beautiful cover drive for four!", replay.path("commentary").asText());
        assertTrue(replay.path("legalBall").asBoolean());

        JsonNode chat = objectMapper.readTree(messages.getAllValues().get(2).getPayload());
        assertEquals("chat", chat.path("type").asText());
        assertEquals("Great match!", chat.path("text").asText());
        assertEquals("demo", chat.path("matchId").asText());

        handler.afterConnectionClosed(demoSession, CloseStatus.NORMAL);
        handler.publish("demo", ballEvent(103, "16.3", 1, false, "Single."));
        verify(demoSession, times(3)).sendMessage(org.mockito.ArgumentMatchers.any());
    }

    private WebSocketSession session(String matchId, long since) {
        WebSocketSession session = mock(WebSocketSession.class);
        when(session.getUri()).thenReturn(URI.create(
                "ws://localhost/ws?matchId=" + matchId + "&since=" + since));
        when(session.getAttributes()).thenReturn(new HashMap<>());
        when(session.isOpen()).thenReturn(true);
        return session;
    }

    private BallEvent ballEvent(long seq, String over, int runs, boolean wicket, String commentary) {
        return new BallEvent(
                null,
                seq,
                1,
                over,
                "Batter",
                "Bowler",
                runs,
                0,
                runs,
                wicket,
                ExtraType.NONE,
                "LEGAL",
                true,
                commentary);
    }
}
