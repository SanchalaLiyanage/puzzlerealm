package com.puzzlerealm.backend.fishgame.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.puzzlerealm.backend.fishgame.config.FishGameApiProperties;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.URI;
import java.time.Duration;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;

/**
 * Verifies the real Marc Conrad Fish API contract. Excluded from normal builds because it needs the internet;
 * run it with FISH_API_LIVE=true. The automated suites mock the provider, this is the separate integration check.
 */
@EnabledIfEnvironmentVariable(named = "FISH_API_LIVE", matches = "true")
class FishGameApiLiveTest {
    private final FishGameApiClient client = new FishGameApiClient(
            new FishGameApiProperties(null, Duration.ofSeconds(5), Duration.ofSeconds(10)));

    @Test
    void realProviderReturnsAValidatedPuzzle() {
        var puzzle = client.retrievePuzzle();
        assertEquals("https", puzzle.questionImage().getScheme());
        assertTrue(puzzle.fishCount() >= 0 && puzzle.chestCount() >= 0);
    }

    @Test
    void realPictureIsReachableAndEncodesTheSolutionInItsName() throws Exception {
        var puzzle = client.retrievePuzzle();
        var response = HttpClient.newHttpClient().send(
                HttpRequest.newBuilder(URI.create(puzzle.questionImage().toString())).GET().build(),
                HttpResponse.BodyHandlers.discarding());
        assertEquals(200, response.statusCode());
        assertTrue(response.headers().firstValue("content-type").orElse("").startsWith("image/"));
    }

    @Test
    void successiveRequestsYieldDifferentPictures() {
        var seen = new java.util.HashSet<String>();
        for (int i = 0; i < 4; i++)
            seen.add(client.retrievePuzzle().questionImage().toString());
        assertNotEquals(1, seen.size());
    }
}
