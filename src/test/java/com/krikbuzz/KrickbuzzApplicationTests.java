package com.krikbuzz;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.krikbuzz.entity.AppUser;
import com.krikbuzz.enums.ExtraType;
import com.krikbuzz.enums.UserRole;
import com.krikbuzz.repository.BallEventRepository;
import com.krikbuzz.repository.MatchRepository;
import com.krikbuzz.repository.UserRepository;
import com.krikbuzz.service.AdminAccountBootstrap;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class KrickbuzzApplicationTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private MatchRepository matchRepository;

    @Autowired
    private BallEventRepository ballEventRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private AdminAccountBootstrap adminAccountBootstrap;

    @Test
    void adminBootstrapCreatesAdminAndPromotesExistingAccountWithoutChangingPassword() {
        String existingEmail = uniqueEmail("bootstrap-existing");
        String existingPasswordHash = passwordEncoder.encode("original-password-123");
        userRepository.saveAndFlush(new AppUser(
                "Existing Fan", existingEmail, existingPasswordHash, UserRole.FAN));

        adminAccountBootstrap.provision("Bootstrap Admin", existingEmail.toUpperCase(), "new-password-123");

        AppUser promoted = userRepository.findByEmail(existingEmail).orElseThrow();
        assertEquals(UserRole.ADMIN, promoted.getRole());
        assertTrue(passwordEncoder.matches("original-password-123", promoted.getPasswordHash()));
        assertFalse(passwordEncoder.matches("new-password-123", promoted.getPasswordHash()));

        String newAdminEmail = uniqueEmail("bootstrap-new");
        adminAccountBootstrap.provision("New Admin", newAdminEmail, "secure-password-123");
        AppUser created = userRepository.findByEmail(newAdminEmail).orElseThrow();
        assertEquals(UserRole.ADMIN, created.getRole());
        assertTrue(passwordEncoder.matches("secure-password-123", created.getPasswordHash()));

        adminAccountBootstrap.provision("New Admin", newAdminEmail, "replacement-password-123");
        AppUser unchanged = userRepository.findByEmail(newAdminEmail).orElseThrow();
        assertTrue(passwordEncoder.matches("secure-password-123", unchanged.getPasswordHash()));
        assertFalse(passwordEncoder.matches("replacement-password-123", unchanged.getPasswordHash()));
    }

    @Test
    void signupReturnsFanJwtAndPublicMatchListIsAvailable() throws Exception {
        String email = uniqueEmail("fan");
        MvcResult signupResult = mockMvc.perform(post("/api/auth/signup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Test Fan","email":"%s","password":"secure-password-123"}
                                """.formatted(email)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.user.email").value(email))
                .andExpect(jsonPath("$.user.role").value("FAN"))
                .andExpect(jsonPath("$.user.passwordHash").doesNotExist())
                .andReturn();

        AppUser createdUser = userRepository.findByEmail(email).orElseThrow();
        assertNotEquals("secure-password-123", createdUser.getPasswordHash());
        assertTrue(passwordEncoder.matches("secure-password-123", createdUser.getPasswordHash()));

        String token = objectMapper.readTree(signupResult.getResponse().getContentAsString())
                .path("token")
                .asText();

        mockMvc.perform(get("/api/matches"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray());
        mockMvc.perform(get("/api/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ok"));
        mockMvc.perform(options("/api/matches")
                        .header("Origin", "http://localhost:5173")
                        .header("Access-Control-Request-Method", "GET"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", "http://localhost:5173"));

        mockMvc.perform(get("/api/admin/matches")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden());
    }

    @Test
    void duplicateSignupReturnsConflict() throws Exception {
        String email = uniqueEmail("duplicate");
        String request = """
                {"name":"Test Fan","email":"%s","password":"secure-password-123"}
                """.formatted(email);

        mockMvc.perform(post("/api/auth/signup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/auth/signup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request))
                .andExpect(status().isConflict());
    }

    @Test
    void fanCanLoginAndInvalidCredentialsAreUnauthorized() throws Exception {
        String email = uniqueEmail("login");
        mockMvc.perform(post("/api/auth/signup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Login Fan","email":"%s","password":"secure-password-123"}
                                """.formatted(email)))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"%s","password":"secure-password-123"}
                                """.formatted(email)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.user.name").value("Login Fan"))
                .andExpect(jsonPath("$.user.email").value(email))
                .andExpect(jsonPath("$.user.role").value("FAN"))
                .andExpect(jsonPath("$.user.passwordHash").doesNotExist());

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"%s","password":"incorrect-password"}
                                """.formatted(email)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void loginValidationErrorsAreBadRequest() throws Exception {
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"invalid-email","password":""}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.validationErrors").isMap());
    }

    @Test
    void validationErrorsAreReturnedAsBadRequest() throws Exception {
        mockMvc.perform(post("/api/auth/signup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"","email":"not-an-email","password":"short"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.validationErrors").isMap());
    }

    @Test
    void adminCanCreateMatchAndIngestBallForLiveScore() throws Exception {
        String email = uniqueEmail("admin");
        userRepository.saveAndFlush(new AppUser(
                "Test Admin",
                email,
                passwordEncoder.encode("secure-password-123"),
                UserRole.ADMIN));

        MvcResult loginResult = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"%s","password":"secure-password-123"}
                                """.formatted(email)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.user.role").value("ADMIN"))
                .andReturn();
        String token = objectMapper.readTree(loginResult.getResponse().getContentAsString())
                .path("token")
                .asText();

        MvcResult matchResult = mockMvc.perform(post("/api/admin/matches")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "competition":"Test series",
                                  "venue":"Test ground",
                                  "homeTeamName":"Home XI",
                                  "homeTeamCode":"HOM",
                                  "awayTeamName":"Away XI",
                                  "awayTeamCode":"AWY",
                                  "firstBattingTeamCode":"HOM"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.innings[0].team.shortName").value("HOM"))
                .andReturn();
        JsonNode match = objectMapper.readTree(matchResult.getResponse().getContentAsString());
        String matchId = match.path("id").asText();

        String fanEmail = uniqueEmail("match-fan");
        MvcResult fanSignup = mockMvc.perform(post("/api/auth/signup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Match Fan","email":"%s","password":"secure-password-123"}
                                """.formatted(fanEmail)))
                .andExpect(status().isCreated())
                .andReturn();
        String fanToken = objectMapper.readTree(fanSignup.getResponse().getContentAsString())
                .path("token")
                .asText();

        String prediction = """
                {"innings":1,"over":0,"bucket":"6-10"}
                """;
        mockMvc.perform(post("/api/matches/{matchId}/predictions", matchId)
                        .header("Authorization", "Bearer " + fanToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(prediction))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.innings").value(1))
                .andExpect(jsonPath("$.over").value(0))
                .andExpect(jsonPath("$.bucket").value("6-10"));
        mockMvc.perform(post("/api/matches/{matchId}/predictions", matchId)
                        .header("Authorization", "Bearer " + fanToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(prediction))
                .andExpect(status().isConflict());

        mockMvc.perform(post("/api/admin/matches/{matchId}/balls", matchId)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "inningsNumber":1,
                                  "runs":4,
                                  "wicket":false,
                                  "ballType":"LEGAL",
                                  "legalBall":true,
                                  "commentary":"Driven to the boundary."
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.seq").value(1))
                .andExpect(jsonPath("$.score.runs").value(4))
                .andExpect(jsonPath("$.ball.summary").value("Driven to the boundary."));

        mockMvc.perform(post("/api/matches/{matchId}/ask", matchId)
                        .header("Authorization", "Bearer " + fanToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"question":"What's the score?"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.answer").value("Home XI have 4/0 after 0.1 overs."));

        mockMvc.perform(post("/api/matches/{matchId}/ask", matchId)
                        .header("Authorization", "Bearer " + fanToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"question":"What will happen tomorrow?"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.answer").value(
                        "I can answer about the stored score, run rate, target, or batter-run totals. The match data does not support this question."));

        mockMvc.perform(post("/api/matches/{matchId}/predictions", matchId)
                        .header("Authorization", "Bearer " + fanToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"innings":1,"over":0,"bucket":"0-5"}
                                """))
                .andExpect(status().isConflict());

        mockMvc.perform(get("/api/matches/{matchId}", matchId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.innings[0].runs").value(4))
                .andExpect(jsonPath("$.lastSequence").value(1));
        mockMvc.perform(get("/api/matches/{matchId}/balls", matchId)
                        .param("since", "0")
                        .param("limit", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.balls.length()").value(1))
                .andExpect(jsonPath("$.balls[0].seq").value(1))
                .andExpect(jsonPath("$.balls[0].innings").value(1))
                .andExpect(jsonPath("$.balls[0].over").value(0))
                .andExpect(jsonPath("$.balls[0].ball").value(1))
                .andExpect(jsonPath("$.balls[0].runs").value(4))
                .andExpect(jsonPath("$.balls[0].wicket").value(false));
        mockMvc.perform(get("/api/matches/{matchId}/balls", matchId)
                        .param("since", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.balls").isEmpty());
        mockMvc.perform(get("/api/matches/{matchId}/balls", matchId)
                        .param("since", "-1"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/matches/{matchId}/balls", matchId)
                        .param("limit", "1001"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/matches/{matchId}/leaderboard", matchId))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/matches/{matchId}/chat", matchId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"message":"Great match!"}
                                """))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(post("/api/matches/{matchId}/chat", matchId)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"text":"Admin message"}
                                """))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/matches/{matchId}/chat", matchId)
                        .header("Authorization", "Bearer " + fanToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"text":"Great match!"}
                                """))
                .andExpect(status().isCreated());
        mockMvc.perform(post("/api/matches/{matchId}/chat", matchId)
                        .header("Authorization", "Bearer " + fanToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"text":"You are an idiot."}
                                """))
                .andExpect(status().isUnprocessableEntity());

        String simulatedBall = """
                {
                  "inningsNumber":1,
                  "runs":1,
                  "wicket":false,
                  "ballType":"LEGAL",
                  "legalBall":true,
                  "commentary":"Single run."
                }
                """;
        mockMvc.perform(post("/api/matches/{matchId}/simulate", matchId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(simulatedBall))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(post("/api/matches/{matchId}/simulate", matchId)
                        .header("Authorization", "Bearer " + fanToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(simulatedBall))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/matches/{matchId}/simulate", matchId)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(simulatedBall))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.seq").value(2));

        mockMvc.perform(get("/api/matches/{matchId}/balls", matchId)
                        .param("since", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.balls.length()").value(1))
                .andExpect(jsonPath("$.balls[0].seq").value(2));
        mockMvc.perform(get("/api/matches/{matchId}/balls", matchId)
                        .param("since", "0")
                        .param("limit", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.balls.length()").value(2))
                .andExpect(jsonPath("$.balls[0].seq").value(1))
                .andExpect(jsonPath("$.balls[1].seq").value(2));

        var persistedMatch = matchRepository.findById(matchId).orElseThrow();
        assertEquals("Test series", persistedMatch.getMatchName());
        assertEquals("Home XI", persistedMatch.getTeam1());
        assertEquals("Away XI", persistedMatch.getTeam2());
        assertEquals(5, persistedMatch.getTotalRuns());
        assertEquals(2, persistedMatch.getLegalBalls());
        assertEquals("0.2", persistedMatch.getCurrentOver());
        assertEquals(2, persistedMatch.getLastSequenceNumber());

        var persistedBall = ballEventRepository
                .findFirstByMatch_IdOrderBySequenceNumberDesc(matchId)
                .orElseThrow();
        assertEquals(0, persistedBall.getOverNumber());
        assertEquals(2, persistedBall.getBallNumber());
        assertEquals(1, persistedBall.getBatterRuns());
        assertEquals(0, persistedBall.getExtraRuns());
        assertEquals(1, persistedBall.getTotalRuns());

        mockMvc.perform(post("/api/matches/{matchId}/simulate", matchId)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.seq").value(3));
        while (matchRepository.findById(matchId).orElseThrow().getLegalBalls() < 6) {
            mockMvc.perform(post("/api/admin/matches/{matchId}/balls", matchId)
                            .header("Authorization", "Bearer " + token)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {
                                      "inningsNumber":1,
                                      "runs":1,
                                      "wicket":false,
                                      "ballType":"LEGAL",
                                      "legalBall":true,
                                      "commentary":"Single run."
                                    }
                                    """))
                    .andExpect(status().isCreated());
        }
        var sixthLegalBall = ballEventRepository.findAllByMatch_IdOrderBySequenceNumberAsc(matchId).stream()
                .filter(event -> event.getInningsNumber() == 1 && event.isLegalBall())
                .skip(5)
                .findFirst()
                .orElseThrow();
        assertEquals("0.6", sixthLegalBall.getOverLabel());
        assertEquals(0, sixthLegalBall.getOverNumber());
        assertEquals(6, sixthLegalBall.getBallNumber());
        assertEquals(ExtraType.NONE, persistedBall.getExtraType());
    }

    @Test
    void unknownMatchReadEndpointsReturnNotFound() throws Exception {
        String missingMatchId = UUID.randomUUID().toString();

        mockMvc.perform(get("/api/matches/{matchId}", missingMatchId))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/api/matches/{matchId}/balls", missingMatchId))
                .andExpect(status().isNotFound());
    }

    private String uniqueEmail(String prefix) {
        return prefix + "-" + UUID.randomUUID() + "@example.test";
    }
}
