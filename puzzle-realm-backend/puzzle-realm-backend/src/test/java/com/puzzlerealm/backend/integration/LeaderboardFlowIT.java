package com.puzzlerealm.backend.integration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.puzzlerealm.backend.auth.entity.PlayerProfile;
import com.puzzlerealm.backend.auth.entity.User;
import com.puzzlerealm.backend.auth.repository.PlayerProfileRepository;
import com.puzzlerealm.backend.auth.repository.UserRepository;
import com.puzzlerealm.backend.event.model.RoundSolvedEvent;
import com.puzzlerealm.backend.event.outbox.DomainEventDispatcher;
import com.puzzlerealm.backend.event.outbox.DomainEventDispatcher.DispatchedDomainEvent;
import com.puzzlerealm.backend.event.outbox.EventTypes;
import com.puzzlerealm.backend.fishgame.client.FishGameApiClient;
import com.puzzlerealm.backend.fishgame.domain.FishGamePuzzle;
import com.puzzlerealm.backend.game.domain.Difficulty;
import com.puzzlerealm.backend.game.domain.GameType;
import com.puzzlerealm.backend.game.entity.GameSession;
import com.puzzlerealm.backend.game.repository.GameSessionRepository;
import com.puzzlerealm.backend.leaderboard.domain.LeaderboardGame;
import com.puzzlerealm.backend.leaderboard.entity.ScoreAward;
import com.puzzlerealm.backend.leaderboard.repository.ScoreAwardRepository;
import com.puzzlerealm.backend.leaderboard.service.LeaderboardProjector;
import com.puzzlerealm.backend.security.AuthenticatedUser;
import java.net.URI;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/**
 * Complete game -> score persisted -> event delivered -> leaderboard ranked, through the real security chain, JPA and
 * Flyway schema on PostgreSQL. The clock is fixed in 2030 so the DAILY/WEEKLY/MONTHLY windows contain only this test's
 * awards, which keeps assertions exact even on a database that already holds other players.
 */
@SpringBootTest(properties = { "app.outbox.fixed-delay=PT1H", "app.ocean-quest.sweep-delay=PT1H",
        "app.security.rate-limit.mutation-per-minute=100000" })
@AutoConfigureMockMvc
class LeaderboardFlowIT {
    // 2030-01-01 is a Tuesday: the week began Monday 2029-12-31 and the month began 2030-01-01.
    static final Instant NOW = Instant.parse("2030-01-01T12:00:00Z");

    static final class TestClock extends Clock {
        private final AtomicReference<Instant> now = new AtomicReference<>(NOW);

        @Override
        public ZoneId getZone() {
            return ZoneId.of("UTC");
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return this;
        }

        @Override
        public Instant instant() {
            return now.get();
        }
    }

    @TestConfiguration
    static class Config {
        @Bean
        @Primary
        TestClock testClock() {
            return new TestClock();
        }
    }

    @DynamicPropertySource
    static void database(DynamicPropertyRegistry registry) {
        IntegrationFixtures.database(registry);
    }

    @AfterEach
    void cleanUp() {
        IntegrationFixtures.purgeUsers(jdbc, "lbit\\_%@example.test");
    }

    @MockBean
    FishGameApiClient fishApi;
    @Autowired
    MockMvc mvc;
    @Autowired
    ObjectMapper json;
    @Autowired
    JdbcTemplate jdbc;
    @Autowired
    UserRepository users;
    @Autowired
    PlayerProfileRepository profiles;
    @Autowired
    ScoreAwardRepository awards;
    @Autowired
    GameSessionRepository sessions;
    @Autowired
    LeaderboardProjector projector;
    @Autowired
    DomainEventDispatcher dispatcher;
    @Autowired
    TestClock clock;

    private AuthenticatedUser alice, bob, carol, dave;
    private UUID aliceId, bobId, carolId;

    @BeforeEach
    void setUp() {
        alice = newPlayer("alice");
        bob = newPlayer("bob");
        carol = newPlayer("carol");
        dave = newPlayer("dave");
        aliceId = playerId(alice);
        bobId = playerId(bob);
        carolId = playerId(carol);
        when(fishApi.retrievePuzzle())
                .thenAnswer(i -> new FishGamePuzzle(URI.create("https://fish.example/data/pic.png"), 3, 2));
    }

    private AuthenticatedUser newPlayer(String name) {
        String tag = "lbit_" + name + UUID.randomUUID().toString().substring(0, 8);
        var user = users.saveAndFlush(new User(tag + "@example.test", tag, "hash", NOW));
        var profile = new PlayerProfile(user, NOW);
        profile.updateIdentity("Hero " + name + tag.substring(tag.length() - 6), "coral", NOW);
        profiles.saveAndFlush(profile);
        return AuthenticatedUser.of(user.getId(), user.getEmail(), "hash", true, "PLAYER");
    }

    private UUID playerId(AuthenticatedUser as) {
        return profiles.findByUserId(as.id()).orElseThrow().getId();
    }

    private void award(UUID player, LeaderboardGame game, int points, Instant at) {
        awards.saveAndFlush(new ScoreAward(UUID.randomUUID(), player, game, points, at));
    }

    private MvcResult call(MockHttpServletRequestBuilder request, AuthenticatedUser as, int expectedStatus)
            throws Exception {
        var result = mvc.perform(request.with(user(as)).with(csrf()).contentType(MediaType.APPLICATION_JSON))
                .andReturn();
        assertEquals(expectedStatus, result.getResponse().getStatus(),
                result.getResponse().getContentAsString());
        return result;
    }

    private JsonNode board(AuthenticatedUser as, String query) throws Exception {
        return json.readTree(
                call(get("/api/v1/leaderboard?" + query), as, 200).getResponse().getContentAsString());
    }

    private static List<String> names(JsonNode board) {
        List<String> names = new ArrayList<>();
        board.get("entries").forEach(e -> names.add(e.get("displayName").asText()));
        return names;
    }

    private String name(AuthenticatedUser as) {
        return profiles.findByUserId(as.id()).orElseThrow().getDisplayName();
    }

    @Test
    void requiresAuthentication() throws Exception {
        assertEquals(401, mvc.perform(get("/api/v1/leaderboard")).andReturn().getResponse().getStatus());
    }

    @Test
    void ranksByPointsAndBreaksTiesDeterministicallyByWhoReachedTheTotalFirst() throws Exception {
        award(aliceId, LeaderboardGame.CODEBREAK, 300, NOW.minusSeconds(3600));
        award(carolId, LeaderboardGame.WORD_SCRAMBLE, 300, NOW.minusSeconds(60)); // same total, reached later
        award(bobId, LeaderboardGame.CODEBREAK, 200, NOW.minusSeconds(7200));
        award(bobId, LeaderboardGame.WORD_SCRAMBLE, 300, NOW.minusSeconds(120)); // bob: 500 overall
        JsonNode overall = board(carol, "game=OVERALL&range=DAILY");
        assertEquals(List.of(name(bob), name(alice), name(carol)), names(overall));
        assertEquals(1, overall.at("/entries/0/rank").asInt());
        assertEquals(500, overall.at("/entries/0/totalPoints").asInt());
        assertEquals(3, overall.get("totalPlayers").asInt());
        assertEquals(name(bob), overall.at("/topPlayer/displayName").asText());
        // The caller's position comes from the session, and only their own row is flagged.
        assertEquals(3, overall.at("/me/rank").asInt());
        assertTrue(overall.at("/me/currentPlayer").asBoolean());
        assertTrue(overall.at("/entries/2/currentPlayer").asBoolean());
        assertFalse(overall.at("/entries/0/currentPlayer").asBoolean());
        // Same request again gives the same order.
        assertEquals(names(overall), names(board(alice, "game=OVERALL&range=DAILY")));
    }

    @Test
    void gameTabsOnlyCountThatGamesPoints() throws Exception {
        award(aliceId, LeaderboardGame.CODEBREAK, 100, NOW.minusSeconds(10));
        award(aliceId, LeaderboardGame.WORD_SCRAMBLE, 400, NOW.minusSeconds(10));
        award(bobId, LeaderboardGame.CODEBREAK, 250, NOW.minusSeconds(10));
        award(carolId, LeaderboardGame.OCEAN_QUEST, 90, NOW.minusSeconds(10));
        JsonNode codebreak = board(alice, "game=CODEBREAK&range=DAILY");
        assertEquals(List.of(name(bob), name(alice)), names(codebreak));
        assertEquals(100, codebreak.at("/me/totalPoints").asInt());
        assertEquals(List.of(name(alice)), names(board(alice, "game=WORD_SCRAMBLE&range=DAILY")));
        assertEquals(List.of(name(carol)), names(board(alice, "game=OCEAN_QUEST&range=DAILY")));
        assertEquals(List.of(name(alice), name(bob), name(carol)),
                names(board(alice, "game=OVERALL&range=DAILY")));
    }

    @Test
    void timeFiltersUseTheScoreAwardTimestamp() throws Exception {
        award(aliceId, LeaderboardGame.CODEBREAK, 100, Instant.parse("2030-01-01T00:00:00Z")); // today (inclusive lower bound)
        award(bobId, LeaderboardGame.CODEBREAK, 100, Instant.parse("2029-12-31T10:00:00Z")); // Monday: this week, last month
        award(carolId, LeaderboardGame.CODEBREAK, 100, Instant.parse("2029-12-30T23:59:59Z")); // Sunday: previous week
        assertEquals(List.of(name(alice)), names(board(alice, "range=DAILY")));
        assertEquals(List.of(name(bob), name(alice)), names(board(alice, "range=WEEKLY")),
                "equal totals: bob reached 100 first");
        assertEquals(List.of(name(alice)), names(board(alice, "range=MONTHLY")));
        JsonNode all = board(alice, "range=ALL_TIME&size=50");
        assertTrue(names(all).containsAll(List.of(name(alice), name(bob), name(carol))));
        // A player with nothing in the window has no rank rather than a misleading one.
        JsonNode daily = board(carol, "range=DAILY");
        assertTrue(daily.at("/me/rank").isNull());
        assertEquals(0, daily.at("/me/totalPoints").asInt());
    }

    @Test
    void paginationIsServerSideWithStableOrderAndAConstantTopPlayer() throws Exception {
        AuthenticatedUser eve = newPlayer("eve");
        award(aliceId, LeaderboardGame.CODEBREAK, 500, NOW.minusSeconds(50));
        award(bobId, LeaderboardGame.CODEBREAK, 400, NOW.minusSeconds(50));
        award(carolId, LeaderboardGame.CODEBREAK, 300, NOW.minusSeconds(50));
        award(playerId(dave), LeaderboardGame.CODEBREAK, 200, NOW.minusSeconds(50));
        award(playerId(eve), LeaderboardGame.CODEBREAK, 100, NOW.minusSeconds(50));
        JsonNode p0 = board(eve, "range=DAILY&page=0&size=2");
        JsonNode p1 = board(eve, "range=DAILY&page=1&size=2");
        JsonNode p2 = board(eve, "range=DAILY&page=2&size=2");
        assertEquals(List.of(name(alice), name(bob)), names(p0));
        assertEquals(List.of(name(carol), name(dave)), names(p1));
        assertEquals(List.of(name(eve)), names(p2));
        assertEquals(3, p0.get("totalPages").asInt());
        assertEquals(5, p0.get("totalPlayers").asInt());
        assertEquals(3, p1.at("/entries/0/rank").asInt());
        assertEquals(name(alice), p2.at("/topPlayer/displayName").asText(),
                "top player stays the leader on every page");
        assertEquals(5, p0.at("/me/rank").asInt(), "my rank is global, not page-relative");
        assertEquals(0, board(eve, "range=DAILY&page=9&size=2").get("entries").size());
    }

    @Test
    void rejectsInvalidParametersAndNeverLeaksPrivateFields() throws Exception {
        call(get("/api/v1/leaderboard?size=0"), alice, 400);
        call(get("/api/v1/leaderboard?size=51"), alice, 400);
        call(get("/api/v1/leaderboard?page=-1"), alice, 400);
        call(get("/api/v1/leaderboard?game=FISH_RESCUE"), alice, 400);
        call(get("/api/v1/leaderboard?range=YEARLY"), alice, 400);
        award(aliceId, LeaderboardGame.CODEBREAK, 100, NOW.minusSeconds(10));
        String raw = call(get("/api/v1/leaderboard?range=DAILY"), bob, 200).getResponse()
                .getContentAsString();
        assertFalse(raw.contains("example.test"), raw);
        assertFalse(raw.toLowerCase().contains("email"), raw);
        assertFalse(raw.toLowerCase().contains("password"), raw);
        assertFalse(raw.contains("lbit_"), "usernames are not public");
        assertFalse(raw.contains(aliceId.toString()), "player ids are not public");
    }

    @Test
    void deliveredEventsAreIdempotentAndRankTheEarner() throws Exception {
        GameSession session = sessions.saveAndFlush(
                new GameSession(aliceId, GameType.CODEBREAK, Difficulty.EASY, NOW, NOW.plusSeconds(120)));
        UUID outboxId = UUID.randomUUID();
        String payload = json.writeValueAsString(new RoundSolvedEvent(UUID.randomUUID(), session.getId(),
                UUID.randomUUID(), aliceId, 275, NOW.minusSeconds(5)));
        var delivery = new DispatchedDomainEvent(outboxId, EventTypes.ROUND_SOLVED, payload);
        projector.on(delivery);
        projector.on(delivery);
        projector.on(delivery);
        JsonNode codebreak = board(alice, "game=CODEBREAK&range=DAILY");
        assertEquals(275, codebreak.at("/me/totalPoints").asInt(), "a redelivery must not add points again");
        assertEquals(1, codebreak.at("/me/rank").asInt());
        assertEquals(1, jdbc.queryForObject("select count(*) from score_awards where event_id = ?",
                Integer.class, outboxId));
    }

    @Test
    void completingAnOceanQuestMissionUpdatesTheLeaderboardThroughTheOutbox() throws Exception {
        String runId = json
                .readTree(call(post("/api/v1/ocean-quest/missions/CORAL_FRONTIER/runs"), alice, 200)
                        .getResponse().getContentAsString())
                .get("id").asText();
        JsonNode last = null;
        for (int i = 0; i < 5; i++) {
            String cid = json.readTree(call(post("/api/v1/ocean-quest/runs/{r}/challenge", runId), alice, 200)
                    .getResponse().getContentAsString()).at("/challenge/id").asText();
            last = json.readTree(call(post("/api/v1/ocean-quest/runs/{r}/challenges/{c}/answers", runId, cid)
                    .content("{\"requestId\":\"" + UUID.randomUUID() + "\",\"fishCount\":3}"), alice, 200)
                    .getResponse().getContentAsString());
        }
        int serverScore = last.at("/run/score").asInt();
        assertTrue(serverScore > 0);
        // Not visible until the outbox delivers: the board is an asynchronous read model of persisted facts.
        assertEquals(0, board(alice, "game=OCEAN_QUEST&range=DAILY").at("/me/totalPoints").asInt());
        for (int i = 0; i < 3; i++)
            dispatcher.dispatch();
        JsonNode oq = board(alice, "game=OCEAN_QUEST&range=DAILY");
        assertEquals(serverScore, oq.at("/me/totalPoints").asInt());
        assertEquals(1, oq.at("/me/rank").asInt());
        assertEquals(serverScore,
                board(alice, "game=OVERALL&range=DAILY").at("/topPlayer/totalPoints").asInt());
        // Dispatching again (retries) never double counts.
        for (int i = 0; i < 2; i++)
            dispatcher.dispatch();
        assertEquals(serverScore, board(alice, "game=OCEAN_QUEST&range=DAILY").at("/me/totalPoints").asInt());
    }
}
