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
import com.puzzlerealm.backend.auth.entity.Player;
import com.puzzlerealm.backend.auth.repository.PlayerRepository;
import com.puzzlerealm.backend.event.outbox.DomainEventDispatcher;
import com.puzzlerealm.backend.event.outbox.DomainEventDispatcher.DispatchedDomainEvent;
import com.puzzlerealm.backend.fishgame.client.FishGameApiClient;
import com.puzzlerealm.backend.fishgame.domain.FishGamePuzzle;
import com.puzzlerealm.backend.fishgame.exception.FishGameProviderException;
import com.puzzlerealm.backend.oceanquest.service.OceanQuestAchievementProjector;
import com.puzzlerealm.backend.oceanquest.service.OceanQuestRunStore;
import com.puzzlerealm.backend.security.AuthenticatedUser;
import java.net.URI;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicReference;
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
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/**
 * End to end through the real security chain, controllers, services, JPA and Flyway schema (PostgreSQL).
 * Only the external Fish API client is replaced by a mock, and the clock is controllable so deadlines are deterministic.
 */
@SpringBootTest(properties = { "app.outbox.fixed-delay=PT1H", "app.ocean-quest.sweep-delay=PT1H",
        "app.security.rate-limit.mutation-per-minute=100000" })
@AutoConfigureMockMvc
class OceanQuestFlowIT {
    static final class TestClock extends Clock {
        private final AtomicReference<Instant> now = new AtomicReference<>(
                Instant.parse("2030-01-01T00:00:00Z"));

        void advance(Duration d) {
            now.updateAndGet(i -> i.plus(d));
        }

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

    @org.springframework.test.context.DynamicPropertySource
    static void database(org.springframework.test.context.DynamicPropertyRegistry registry) {
        IntegrationFixtures.database(registry);
    }

    @org.junit.jupiter.api.AfterEach
    void cleanUp() {
        IntegrationFixtures.purgeUsers(jdbc, "oqit\\_%@example.test");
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
    PlayerRepository players;
    @Autowired
    TestClock clock;
    @Autowired
    DomainEventDispatcher dispatcher;
    @Autowired
    OceanQuestAchievementProjector projector;
    @Autowired
    OceanQuestRunStore store;

    private AuthenticatedUser alice;
    private AuthenticatedUser mallory;
    private UUID alicePlayer;

    @BeforeEach
    void setUp() {
        alice = newPlayer("alice");
        mallory = newPlayer("mallory");
        alicePlayer = players.findByUserId(alice.id()).orElseThrow().getId();
        when(fishApi.retrievePuzzle())
                .thenAnswer(i -> new FishGamePuzzle(URI.create("https://fish.example/data/pic.png"), 3, 2));
    }

    private AuthenticatedUser newPlayer(String name) {
        String tag = "oqit_" + name + UUID.randomUUID().toString().substring(0, 8);
        var player = players.saveAndFlush(new Player(tag + "@example.test", tag, "hash", clock.instant()));
        return AuthenticatedUser.of(player.getUserId(), player.getEmail(), "hash", true, "PLAYER");
    }

    private MvcResult call(MockHttpServletRequestBuilder request, AuthenticatedUser as, int expectedStatus)
            throws Exception {
        var result = mvc.perform(request.with(user(as)).with(csrf()).contentType(MediaType.APPLICATION_JSON))
                .andReturn();
        assertEquals(expectedStatus, result.getResponse().getStatus(),
                result.getResponse().getContentAsString());
        return result;
    }

    private static boolean absent(JsonNode node, String field) {
        return node.path(field).isMissingNode() || node.path(field).isNull();
    }

    private JsonNode body(MvcResult r) throws Exception {
        return json.readTree(r.getResponse().getContentAsString());
    }

    private JsonNode startRun(AuthenticatedUser as, String mission) throws Exception {
        return body(call(post("/api/v1/ocean-quest/missions/{c}/runs", mission), as, 200));
    }

    private JsonNode challenge(AuthenticatedUser as, String runId) throws Exception {
        return body(call(post("/api/v1/ocean-quest/runs/{r}/challenge", runId), as, 200));
    }

    private MvcResult answer(AuthenticatedUser as, String runId, String challengeId, UUID requestId,
            int count, int status) throws Exception {
        return call(post("/api/v1/ocean-quest/runs/{r}/challenges/{c}/answers", runId, challengeId)
                .content("{\"requestId\":\"" + requestId + "\",\"fishCount\":" + count + "}"), as, status);
    }

    /** Plays one whole mission, answering every picture correctly (the mocked provider always shows three fish). */
    private JsonNode playPerfectMission(AuthenticatedUser as, String mission) throws Exception {
        JsonNode run = startRun(as, mission);
        String runId = run.get("id").asText();
        JsonNode last = null;
        for (int i = 0; i < run.get("totalChallenges").asInt(); i++) {
            JsonNode state = challenge(as, runId);
            last = body(answer(as, runId, state.at("/challenge/id").asText(), UUID.randomUUID(), 3, 200));
        }
        return last;
    }

    @Test
    void missionCatalogueShowsThreeMissionsWithOnlyTheFirstUnlocked() throws Exception {
        JsonNode missions = body(call(get("/api/v1/ocean-quest/missions"), alice, 200));
        assertEquals(3, missions.size());
        assertEquals("CORAL_FRONTIER", missions.get(0).get("code").asText());
        assertEquals(5, missions.get(0).get("challengeCount").asInt());
        assertTrue(missions.get(0).get("unlocked").asBoolean());
        assertFalse(missions.get(1).get("unlocked").asBoolean());
        assertEquals("Pass Coral Frontier to unlock", missions.get(1).get("unlockRequirement").asText());
        assertEquals(10, missions.get(2).get("challengeCount").asInt());
        call(post("/api/v1/ocean-quest/missions/TWILIGHT_CURRENT/runs"), alice, 409);
        call(post("/api/v1/ocean-quest/missions/NOWHERE/runs"), alice, 400);
    }

    @Test
    void requiresAuthentication() throws Exception {
        assertEquals(401,
                mvc.perform(get("/api/v1/ocean-quest/missions")).andReturn().getResponse().getStatus());
        assertEquals(403,
                mvc.perform(post("/api/v1/ocean-quest/missions/CORAL_FRONTIER/runs").with(user(alice)))
                        .andReturn().getResponse().getStatus());
    }

    @Test
    void startingTwiceResumesTheSameRunAndNeverLeaksTheAnswer() throws Exception {
        JsonNode first = startRun(alice, "CORAL_FRONTIER");
        JsonNode second = startRun(alice, "CORAL_FRONTIER");
        assertEquals(first.get("id").asText(), second.get("id").asText());
        assertTrue(first.get("needsChallenge").asBoolean());
        MvcResult res = call(post("/api/v1/ocean-quest/runs/{r}/challenge", first.get("id").asText()), alice,
                200);
        String raw = res.getResponse().getContentAsString();
        JsonNode ch = json.readTree(raw).get("challenge");
        assertEquals("https://fish.example/data/pic.png", ch.get("imageUrl").asText());
        assertEquals(3, ch.get("maxAttempts").asInt());
        assertTrue(absent(ch, "revealedFishCount"),
                "answer must not be revealed while the challenge is open");
        assertFalse(raw.contains("expected"), raw);
        assertFalse(raw.contains("chest"), raw);
        // Asking again does not draw a second picture.
        String firstId = ch.get("id").asText();
        assertEquals(firstId, challenge(alice, first.get("id").asText()).at("/challenge/id").asText());
    }

    @Test
    void wrongAnswersConsumeAttemptsThenRevealTheCountOnceClosed() throws Exception {
        String runId = startRun(alice, "CORAL_FRONTIER").get("id").asText();
        String cid = challenge(alice, runId).at("/challenge/id").asText();
        JsonNode r1 = body(answer(alice, runId, cid, UUID.randomUUID(), 9, 200));
        assertFalse(r1.get("correct").asBoolean());
        assertEquals(2, r1.get("attemptsRemaining").asInt());
        assertEquals("ACTIVE", r1.get("challengeStatus").asText());
        assertTrue(absent(r1, "revealedFishCount"));
        answer(alice, runId, cid, UUID.randomUUID(), 8, 200);
        JsonNode r3 = body(answer(alice, runId, cid, UUID.randomUUID(), 7, 200));
        assertEquals("FAILED", r3.get("challengeStatus").asText());
        assertEquals(3, r3.get("revealedFishCount").asInt());
        assertEquals(1, r3.at("/run/finishedChallenges").asInt());
        assertEquals(0, r3.at("/run/score").asInt());
        answer(alice, runId, cid, UUID.randomUUID(), 3, 409); // closed challenges accept nothing more
    }

    @Test
    void perfectMissionIsScoredByTheServerAndUnlocksTheNextMission() throws Exception {
        JsonNode last = playPerfectMission(alice, "CORAL_FRONTIER");
        JsonNode run = last.get("run");
        assertEquals("PASSED", run.get("status").asText());
        assertTrue(run.get("passed").asBoolean());
        assertEquals(5, run.get("correctCount").asInt());
        assertEquals(5, run.get("bestStreak").asInt());
        assertEquals(170 + 175 + 180 + 185 + 190, run.get("score").asInt());
        assertEquals(5, run.get("results").size());
        assertEquals(3, run.at("/results/0/revealedFishCount").asInt());
        JsonNode missions = body(call(get("/api/v1/ocean-quest/missions"), alice, 200));
        assertTrue(missions.get(1).get("unlocked").asBoolean());
        assertEquals(900, missions.get(0).get("bestScore").asInt());
        assertEquals(1, body(call(get("/api/v1/ocean-quest/runs"), alice, 200)).size());
        // The finished run is persisted and can be re-read (refresh recovery) without side effects.
        JsonNode reread = body(call(get("/api/v1/ocean-quest/runs/{r}", run.get("id").asText()), alice, 200));
        assertEquals("PASSED", reread.get("status").asText());
        JsonNode board = body(
                call(get("/api/v1/ocean-quest/leaderboard?mission=CORAL_FRONTIER"), alice, 200));
        assertTrue(board.size() >= 1 && board.get(0).get("score").asInt() >= 900);
        call(post("/api/v1/ocean-quest/missions/TWILIGHT_CURRENT/runs"), alice, 200);
    }

    @Test
    void resubmittingTheSameRequestIsIdempotentAndAReusedIdWithAnotherAnswerIsRejected() throws Exception {
        String runId = startRun(alice, "CORAL_FRONTIER").get("id").asText();
        String cid = challenge(alice, runId).at("/challenge/id").asText();
        UUID request = UUID.randomUUID();
        JsonNode a = body(answer(alice, runId, cid, request, 3, 200));
        JsonNode b = body(answer(alice, runId, cid, request, 3, 200));
        assertTrue(a.get("correct").asBoolean() && b.get("correct").asBoolean());
        assertEquals(a.get("pointsEarned").asInt(), b.get("pointsEarned").asInt());
        assertEquals(170, b.at("/run/score").asInt(), "points must be granted exactly once");
        assertEquals(1, b.at("/run/finishedChallenges").asInt());
        assertEquals(1,
                jdbc.queryForObject("select count(*) from attempts where kind = 'OCEAN_QUEST' and challenge_id = ?",
                        Integer.class, UUID.fromString(cid)));
        answer(alice, runId, cid, request, 4, 409);
    }

    @Test
    void simultaneousDuplicateSubmissionsScoreOnlyOnce() throws Exception {
        String runId = startRun(alice, "CORAL_FRONTIER").get("id").asText();
        String cid = challenge(alice, runId).at("/challenge/id").asText();
        UUID request = UUID.randomUUID();
        ExecutorService pool = Executors.newFixedThreadPool(6);
        try {
            List<Callable<Integer>> tasks = new ArrayList<>();
            for (int i = 0; i < 6; i++)
                tasks.add(() -> answer(alice, runId, cid, request, 3, 200).getResponse().getStatus());
            for (Future<Integer> f : pool.invokeAll(tasks))
                assertEquals(200, f.get());
        } finally {
            pool.shutdownNow();
        }
        assertEquals(1,
                jdbc.queryForObject("select count(*) from attempts where kind = 'OCEAN_QUEST' and challenge_id = ?",
                        Integer.class, UUID.fromString(cid)));
        assertEquals(170, jdbc.queryForObject("select score from ocean_quest_runs where id = ?",
                Integer.class, UUID.fromString(runId)));
        assertEquals(1, jdbc.queryForObject(
                "select count(*) from domain_event_outbox where aggregate_id = ? and event_type = 'OCEAN_QUEST_CHALLENGE_SOLVED'",
                Integer.class, UUID.fromString(runId)));
    }

    @Test
    void simultaneousStartsCreateASingleActiveRun() throws Exception {
        ExecutorService pool = Executors.newFixedThreadPool(5);
        try {
            List<Callable<String>> tasks = new ArrayList<>();
            for (int i = 0; i < 5; i++)
                tasks.add(() -> startRun(alice, "CORAL_FRONTIER").get("id").asText());
            var ids = new java.util.HashSet<String>();
            for (Future<String> f : pool.invokeAll(tasks))
                ids.add(f.get());
            assertEquals(1, ids.size());
        } finally {
            pool.shutdownNow();
        }
        assertEquals(1,
                jdbc.queryForObject(
                        "select count(*) from ocean_quest_runs where player_id = ? and status = 'ACTIVE'",
                        Integer.class, alicePlayer));
    }

    @Test
    void anotherPlayerCannotSeeOrAnswerARun() throws Exception {
        String runId = startRun(alice, "CORAL_FRONTIER").get("id").asText();
        String cid = challenge(alice, runId).at("/challenge/id").asText();
        call(get("/api/v1/ocean-quest/runs/{r}", runId), mallory, 404);
        call(post("/api/v1/ocean-quest/runs/{r}/challenge", runId), mallory, 404);
        answer(mallory, runId, cid, UUID.randomUUID(), 3, 404);
        call(post("/api/v1/ocean-quest/runs/{r}/abandon", runId), mallory, 404);
        assertEquals(0,
                jdbc.queryForObject("select count(*) from attempts where kind = 'OCEAN_QUEST' and challenge_id = ?",
                        Integer.class, UUID.fromString(cid)));
    }

    @Test
    void deadlinesAreEnforcedByTheServerAndTimeoutsAreRecordedAndPublished() throws Exception {
        String runId = startRun(alice, "CORAL_FRONTIER").get("id").asText();
        JsonNode first = challenge(alice, runId);
        String cid = first.at("/challenge/id").asText();
        assertEquals(45, Duration.between(Instant.parse(first.at("/challenge/issuedAt").asText()),
                Instant.parse(first.at("/challenge/deadlineAt").asText())).toSeconds());

        clock.advance(Duration.ofSeconds(46));
        JsonNode late = body(answer(alice, runId, cid, UUID.randomUUID(), 3, 200)); // a correct but late answer earns nothing
        assertFalse(late.get("correct").asBoolean());
        assertEquals("TIMED_OUT", late.get("challengeStatus").asText());
        assertEquals(0, late.at("/run/score").asInt());
        assertEquals(1, late.at("/run/finishedChallenges").asInt());

        // Timing out while away: the next visit settles the overdue challenge before anything else.
        JsonNode second = challenge(alice, runId);
        clock.advance(Duration.ofSeconds(60));
        JsonNode refreshed = body(call(get("/api/v1/ocean-quest/runs/{r}", runId), alice, 200));
        assertEquals(2, refreshed.get("finishedChallenges").asInt());
        assertTrue(refreshed.get("needsChallenge").asBoolean());
        assertTrue(absent(refreshed, "challenge"));
        assertEquals(second.at("/challenge/id").asText(), refreshed.at("/results/1/id").asText());
        assertEquals(2, jdbc.queryForObject(
                "select count(*) from domain_event_outbox where aggregate_id = ? and event_type = 'OCEAN_QUEST_CHALLENGE_TIMED_OUT'",
                Integer.class, UUID.fromString(runId)));
    }

    @Test
    void sweeperClosesAbandonedChallengesAndFailedMissionsStayFailed() throws Exception {
        String runId = startRun(alice, "CORAL_FRONTIER").get("id").asText();
        for (int i = 0; i < 5; i++) {
            challenge(alice, runId);
            clock.advance(Duration.ofSeconds(50));
            assertTrue(store.sweepExpired(50) >= 1);
        }
        JsonNode run = body(call(get("/api/v1/ocean-quest/runs/{r}", runId), alice, 200));
        assertEquals("FAILED", run.get("status").asText());
        assertFalse(run.get("passed").asBoolean());
        assertEquals(1, jdbc.queryForObject(
                "select count(*) from domain_event_outbox where aggregate_id = ? and event_type = 'OCEAN_QUEST_MISSION_COMPLETED'",
                Integer.class, UUID.fromString(runId)));
        call(post("/api/v1/ocean-quest/missions/TWILIGHT_CURRENT/runs"), alice, 409); // a failed mission does not unlock the next
        assertEquals(0, store.sweepExpired(50));
    }

    @Test
    void providerFailureLeavesTheRunIntactAndCanBeRetried() throws Exception {
        String runId = startRun(alice, "CORAL_FRONTIER").get("id").asText();
        when(fishApi.retrievePuzzle())
                .thenThrow(new FishGameProviderException(FishGameProviderException.Category.TIMEOUT, "slow"));
        MvcResult failed = call(post("/api/v1/ocean-quest/runs/{r}/challenge", runId), alice, 503);
        assertEquals("FISH_GAME_PROVIDER_TIMEOUT", body(failed).get("code").asText());
        assertEquals(0, jdbc.queryForObject("select count(*) from challenges where kind = 'OCEAN_QUEST' and run_id = ?",
                Integer.class, UUID.fromString(runId)));
        org.mockito.Mockito.doReturn(new FishGamePuzzle(URI.create("https://fish.example/again.png"), 1, 1))
                .when(fishApi).retrievePuzzle();
        assertEquals("https://fish.example/again.png",
                challenge(alice, runId).at("/challenge/imageUrl").asText());
    }

    @Test
    void abandoningFreesTheMissionWithoutScoringOrEvents() throws Exception {
        String runId = startRun(alice, "CORAL_FRONTIER").get("id").asText();
        challenge(alice, runId);
        JsonNode abandoned = body(call(post("/api/v1/ocean-quest/runs/{r}/abandon", runId), alice, 200));
        assertEquals("ABANDONED", abandoned.get("status").asText());
        assertEquals(0, jdbc.queryForObject("select count(*) from domain_event_outbox where aggregate_id = ?",
                Integer.class, UUID.fromString(runId)));
        assertFalse(startRun(alice, "CORAL_FRONTIER").get("id").asText().equals(runId));
    }

    @Test
    void achievementsAreAwardedFromEventsExactlyOnceEvenWhenEventsAreRedelivered() throws Exception {
        playPerfectMission(alice, "CORAL_FRONTIER");
        for (int i = 0; i < 4; i++)
            dispatcher.dispatch();
        JsonNode stats = body(call(get("/api/v1/ocean-quest/stats"), alice, 200));
        List<String> unlocked = new ArrayList<>();
        stats.get("achievements").forEach(a -> {
            if (a.get("unlocked").asBoolean())
                unlocked.add(a.get("code").asText());
        });
        assertTrue(unlocked.containsAll(
                List.of("FIRST_CATCH", "SHARP_EYE", "SPEED_SPOTTER", "CORAL_PIONEER", "FLAWLESS_DIVE")),
                unlocked.toString());
        assertFalse(unlocked.contains("DEEP_DIVER"));
        assertEquals(5, stats.get("challengesSolved").asInt());
        assertEquals(1.0, stats.get("accuracy").asDouble());
        assertEquals(900, stats.get("totalPoints").asInt());

        // Redeliver every Ocean Quest event for this player: nothing may be unlocked or announced twice.
        int before = jdbc.queryForObject("select count(*) from player_achievements where code in ('FIRST_CATCH','SHARP_EYE','SPEED_SPOTTER','CORAL_PIONEER','TWILIGHT_WALKER','DEEP_DIVER','FLAWLESS_DIVE') and player_id = ?",
                Integer.class, alicePlayer);
        int announcedBefore = jdbc.queryForObject(
                "select count(*) from domain_event_outbox where aggregate_id = ? and event_type = 'OCEAN_QUEST_ACHIEVEMENT_UNLOCKED'",
                Integer.class, alicePlayer);
        var events = jdbc.queryForList(
                "select id, event_type, payload from domain_event_outbox where event_type like 'OCEAN_QUEST_%' and payload like ?",
                "%" + alicePlayer + "%");
        for (var row : events)
            projector.on(new DispatchedDomainEvent((UUID) row.get("ID"), (String) row.get("EVENT_TYPE"),
                    (String) row.get("PAYLOAD")));
        assertEquals(before,
                jdbc.queryForObject("select count(*) from player_achievements where code in ('FIRST_CATCH','SHARP_EYE','SPEED_SPOTTER','CORAL_PIONEER','TWILIGHT_WALKER','DEEP_DIVER','FLAWLESS_DIVE') and player_id = ?",
                        Integer.class, alicePlayer));
        assertEquals(announcedBefore, jdbc.queryForObject(
                "select count(*) from domain_event_outbox where aggregate_id = ? and event_type = 'OCEAN_QUEST_ACHIEVEMENT_UNLOCKED'",
                Integer.class, alicePlayer));
        assertEquals(unlocked.size(), before);
    }

    @Test
    void standaloneMissionsNeverTouchGameSessionsOrRecoveryState() throws Exception {
        playPerfectMission(alice, "CORAL_FRONTIER");
        assertEquals(0, jdbc.queryForObject("select count(*) from game_sessions where player_id = ?",
                Integer.class, alicePlayer));
        assertEquals(0, jdbc.queryForObject("select count(*) from challenges where kind = 'FISH_RESCUE' and player_id = ?",
                Integer.class, alicePlayer));
    }
}
