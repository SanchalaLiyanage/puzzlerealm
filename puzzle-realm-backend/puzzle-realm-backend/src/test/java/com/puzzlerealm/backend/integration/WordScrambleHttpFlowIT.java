package com.puzzlerealm.backend.integration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.puzzlerealm.backend.event.outbox.DomainEventDispatcher;
import com.puzzlerealm.backend.fishgame.client.FishGameApiClient;
import jakarta.servlet.http.Cookie;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;

/**
 * The public HTTP contract the React client depends on, exercised through the real security chain (session cookie,
 * double-submit CSRF cookie, ownership), the real controllers and a real PostgreSQL schema. No servlet container
 * is started, so this also runs where sockets are restricted.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.MOCK, properties = {
        "app.outbox.fixed-delay=PT1H", "app.security.rate-limit.authentication-per-minute=100" })
@AutoConfigureMockMvc
class WordScrambleHttpFlowIT {
    @DynamicPropertySource
    static void database(DynamicPropertyRegistry registry) {
        IntegrationFixtures.database(registry);
    }

    /** The external Fish API is never needed here; replacing it keeps the test hermetic. */
    @MockBean
    FishGameApiClient fishApi;
    @Autowired
    MockMvc mvc;
    @Autowired
    ObjectMapper json;
    @Autowired
    JdbcTemplate jdbc;
    @Autowired
    DomainEventDispatcher dispatcher;

    /** A browser stand-in: keeps the cookies the server sets and replays them, including the CSRF header. */
    private final class Browser {
        private final Map<String, Cookie> jar = new LinkedHashMap<>();
        /** MockMvc does not emit a JSESSIONID cookie, so the server-side session object is carried explicitly. */
        private org.springframework.mock.web.MockHttpSession session;

        MvcResult send(MockHttpServletRequestBuilder request, boolean withCsrf) throws Exception {
            jar.values().forEach(request::cookie);
            if (session != null)
                request.session(session);
            Cookie xsrf = jar.get("XSRF-TOKEN");
            if (withCsrf && xsrf != null)
                request.header("X-XSRF-TOKEN", xsrf.getValue());
            MvcResult result = mvc.perform(request).andReturn();
            for (Cookie cookie : result.getResponse().getCookies())
                jar.put(cookie.getName(), cookie);
            if (result.getRequest()
                    .getSession(false) instanceof org.springframework.mock.web.MockHttpSession current)
                session = current;
            return result;
        }

        MvcResult get(String url) throws Exception {
            return send(MockMvcRequestBuilders.get(url), false);
        }

        MvcResult post(String url, String body) throws Exception {
            return send(
                    MockMvcRequestBuilders.post(url).contentType(MediaType.APPLICATION_JSON).content(body),
                    true);
        }

        JsonNode body(MvcResult result) throws Exception {
            return json.readTree(result.getResponse().getContentAsString());
        }

        void signUp(String name) throws Exception {
            assertEquals(204, get("/api/v1/auth/csrf").getResponse().getStatus());
            assertNotNull(jar.get("XSRF-TOKEN"), "server must issue a readable CSRF cookie");
            String password = "correct horse battery staple";
            assertEquals(201,
                    post("/api/v1/auth/register", "{\"email\":\"" + name + "@example.test\",\"username\":\""
                            + name + "\",\"password\":\"" + password + "\"}").getResponse().getStatus());
            assertEquals(200,
                    post("/api/v1/auth/login",
                            "{\"identifier\":\"" + name + "\",\"password\":\"" + password + "\"}")
                            .getResponse().getStatus());
            get("/api/v1/auth/csrf");
        }
    }

    @AfterEach
    void cleanUp() {
        IntegrationFixtures.purgeUsers(jdbc, "http\\_it\\_%@example.test");
    }

    /** Absent or explicit null: production omits nulls (spring.jackson.default-property-inclusion=non_null), the test profile does not. */
    private static boolean absent(JsonNode node, String field) {
        return !node.hasNonNull(field);
    }

    private static String newName() {
        return "http_it_" + UUID.randomUUID().toString().replace("-", "").substring(0, 10);
    }

    @Test
    void playerCanCompleteAWordScrambleGameOverHttpAndTheContractNeverLeaksTheAnswer() throws Exception {
        Browser player = new Browser();
        assertEquals(401, new Browser().get("/api/v1/word-scramble/sessions/" + UUID.randomUUID() + "/round")
                .getResponse().getStatus(), "anonymous access is refused");
        player.signUp(newName());

        // CSRF is mandatory for state-changing calls.
        assertEquals(403,
                mvc.perform(post("/api/v1/game-sessions").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"gameType\":\"WORD_SCRAMBLE\",\"difficulty\":\"EASY\"}")
                        .cookie(player.jar.values().toArray(Cookie[]::new)).session(player.session))
                        .andReturn().getResponse().getStatus());

        MvcResult created = player.post("/api/v1/game-sessions",
                "{\"gameType\":\"WORD_SCRAMBLE\",\"difficulty\":\"EASY\"}");
        assertEquals(201, created.getResponse().getStatus());
        String sessionId = player.body(created).get("id").asText();
        assertEquals("WORD_SCRAMBLE", player.body(created).get("gameType").asText());
        String answer = jdbc.queryForObject(
                "select p.answer from word_scramble_puzzles p join game_rounds r on r.id=p.game_round_id where r.game_session_id = ?::uuid",
                String.class, sessionId);

        String roundUrl = "/api/v1/word-scramble/sessions/" + sessionId + "/round";
        MvcResult roundResult = player.get(roundUrl);
        JsonNode round = player.body(roundResult);
        assertEquals(200, roundResult.getResponse().getStatus());
        for (String field : new String[] { "roundId", "scrambledLetters", "wordLength", "difficulty",
                "maxAttempts", "attemptsUsed", "remainingAttempts", "deadlineAt", "serverTime", "status" }) {
            assertTrue(round.has(field), "round response is missing " + field);
        }
        assertEquals(5, round.get("maxAttempts").asInt());
        assertEquals(answer.length(), round.get("wordLength").asInt());
        assertFalse(roundResult.getResponse().getContentAsString().contains(answer),
                "active round must not contain the answer");
        assertTrue(absent(round, "revealedAnswer"));
        assertTrue(absent(round, "answer"));
        assertTrue(absent(round, "completion"));

        String answersUrl = "/api/v1/word-scramble/sessions/" + sessionId + "/answers";
        assertEquals(400,
                player.post(answersUrl,
                        "{\"requestId\":\"" + UUID.randomUUID() + "\",\"answer\":\""
                                + "a".repeat(answer.length() + 1) + "\"}")
                        .getResponse().getStatus(),
                "wrong length is a client error");
        assertEquals(400,
                player.post(answersUrl, "{\"requestId\":\"" + UUID.randomUUID() + "\",\"answer\":\"12\"}")
                        .getResponse().getStatus());
        assertEquals(400, player.post(answersUrl, "{\"answer\":\"abcd\"}").getResponse().getStatus(),
                "requestId is mandatory");

        String wrong = (answer.charAt(0) == 'z' ? "q" : "z") + answer.substring(1);
        UUID request = UUID.randomUUID();
        JsonNode first = player.body(player.post(answersUrl,
                "{\"requestId\":\"" + request + "\",\"answer\":\"" + wrong.toUpperCase() + "\"}"));
        assertFalse(first.get("correct").asBoolean());
        assertEquals(1, first.get("attemptNumber").asInt());
        assertEquals(4, first.get("attemptsRemaining").asInt());
        JsonNode replay = player.body(
                player.post(answersUrl, "{\"requestId\":\"" + request + "\",\"answer\":\"" + wrong + "\"}"));
        assertEquals(1, replay.get("attemptNumber").asInt(), "same requestId is idempotent");

        JsonNode attempts = player
                .body(player.get("/api/v1/word-scramble/sessions/" + sessionId + "/attempts"));
        assertEquals(1, attempts.size());
        assertEquals(wrong, attempts.get(0).get("submittedAnswer").asText());
        assertEquals(1, player.body(player.get(roundUrl)).get("attemptsUsed").asInt(),
                "state survives a refresh");

        JsonNode win = player.body(player.post(answersUrl,
                "{\"requestId\":\"" + UUID.randomUUID() + "\",\"answer\":\"" + answer + "\"}"));
        assertTrue(win.get("correct").asBoolean());
        assertEquals("SOLVED", win.get("roundStatus").asText());
        JsonNode completion = win.get("completion");
        for (String field : new String[] { "baseScore", "attemptBonus", "timeBonus", "totalEarnedScore",
                "sessionAccumulatedScore", "attemptsUsed", "attemptsRemaining" })
            assertTrue(completion.has(field), field);
        int earned = completion.get("totalEarnedScore").asInt();
        assertEquals(100 + 30 + completion.get("timeBonus").asInt(), earned);

        JsonNode finished = player.body(player.get(roundUrl));
        assertEquals(answer, finished.get("revealedAnswer").asText());
        assertEquals(earned, finished.get("completion").get("totalEarnedScore").asInt());
        assertEquals("COMPLETED",
                player.body(player.get("/api/v1/game-sessions/" + sessionId)).get("status").asText());
        assertEquals(409,
                player.post(answersUrl,
                        "{\"requestId\":\"" + UUID.randomUUID() + "\",\"answer\":\"" + answer + "\"}")
                        .getResponse().getStatus(),
                "a solved round cannot be rewarded twice");

        dispatcher.dispatch();
        JsonNode stats = player.body(player.get("/api/v1/players/me/statistics"));
        assertEquals(1, stats.get("gamesPlayed").asInt());
        assertEquals(1, stats.get("gamesWon").asInt());
        assertEquals(100, stats.get("winRate").asInt());
        assertEquals(earned, stats.get("totalScore").asInt());
        assertEquals("WORD_SCRAMBLE", stats.get("byGame").get(0).get("gameType").asText());

        // Another signed-in player sees the session as non-existent and cannot answer it.
        Browser stranger = new Browser();
        stranger.signUp(newName());
        assertEquals(404, stranger.get(roundUrl).getResponse().getStatus());
        assertEquals(404,
                stranger.post(answersUrl,
                        "{\"requestId\":\"" + UUID.randomUUID() + "\",\"answer\":\"" + answer + "\"}")
                        .getResponse().getStatus());
        assertEquals(404, stranger.get("/api/v1/word-scramble/sessions/" + sessionId + "/attempts")
                .getResponse().getStatus());
    }

    @Test
    void timeoutEndpointClosesTheRoundOnTheServerAndOffersRecoveryWithoutRevealingTheWord() throws Exception {
        Browser player = new Browser();
        player.signUp(newName());
        String sessionId = player.body(player.post("/api/v1/game-sessions",
                "{\"gameType\":\"WORD_SCRAMBLE\",\"difficulty\":\"HARD\"}")).get("id").asText();
        String answer = jdbc.queryForObject(
                "select p.answer from word_scramble_puzzles p join game_rounds r on r.id=p.game_round_id where r.game_session_id = ?::uuid",
                String.class, sessionId);

        JsonNode early = player
                .body(player.post("/api/v1/game-sessions/" + sessionId + "/round/timeout", "{}"));
        assertEquals("ACTIVE", early.get("roundStatus").asText(), "the client cannot end a round early");

        jdbc.update(
                "update game_rounds set deadline_at = now() - interval '1 second' where game_session_id = ?::uuid",
                sessionId);
        MvcResult late = player.post("/api/v1/game-sessions/" + sessionId + "/round/timeout", "{}");
        JsonNode timedOut = player.body(late);
        assertEquals("RECOVERY_PENDING", timedOut.get("sessionStatus").asText());
        assertEquals("EXPIRED", timedOut.get("roundStatus").asText());
        assertTrue(timedOut.get("recoveryAvailable").asBoolean());
        assertEquals(2, timedOut.get("livesRemaining").asInt());

        MvcResult pending = player.get("/api/v1/word-scramble/sessions/" + sessionId + "/round");
        assertFalse(pending.getResponse().getContentAsString().contains(answer),
                "the word stays hidden while Fish Rescue can restore the puzzle");
        JsonNode session = player.body(player.get("/api/v1/game-sessions/" + sessionId));
        assertTrue(session.get("recovery").get("available").asBoolean());
        assertEquals(409,
                player.post("/api/v1/word-scramble/sessions/" + sessionId + "/answers",
                        "{\"requestId\":\"" + UUID.randomUUID() + "\",\"answer\":\"" + answer + "\"}")
                        .getResponse().getStatus());
    }
}
