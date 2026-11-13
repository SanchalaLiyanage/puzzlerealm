package com.puzzlerealm.backend.fishgame.client;

import static org.junit.jupiter.api.Assertions.*;
import com.puzzlerealm.backend.fishgame.config.FishGameApiProperties;
import com.puzzlerealm.backend.fishgame.exception.FishGameProviderException;
import com.sun.net.httpserver.*;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.concurrent.atomic.*;
import org.junit.jupiter.api.*;

class FishGameApiClientTest {
    private HttpServer server;
    private final AtomicReference<String> body = new AtomicReference<>();
    private final AtomicInteger status = new AtomicInteger(200);
    private final AtomicLong delay = new AtomicLong();

    @BeforeEach
    void start() throws Exception {
        server = HttpServer.create(new InetSocketAddress(0), 0);
        server.createContext("/fish", e -> {
            try {
                Thread.sleep(delay.get());
                byte[] out = body.get().getBytes(StandardCharsets.UTF_8);
                e.getResponseHeaders().set("Content-Type", "application/json");
                e.sendResponseHeaders(status.get(), out.length);
                try (var stream = e.getResponseBody()) {
                    stream.write(out);
                }
            } catch (InterruptedException ex) {
                Thread.currentThread().interrupt();
            }
        });
        server.start();
    }

    @AfterEach
    void stop() {
        server.stop(0);
    }

    private FishGameApiClient client(Duration read) {
        return new FishGameApiClient(new FishGameApiProperties(
                "http://localhost:" + server.getAddress().getPort() + "/fish", Duration.ofSeconds(1), read));
    }

    @Test
    void retrievesValidatedPuzzle() {
        body.set("{\"question\":\"https://example.test/fish.png\",\"fish\":5,\"chest\":7}");
        var puzzle = client(Duration.ofSeconds(1)).retrievePuzzle();
        assertEquals(5, puzzle.fishCount());
        assertEquals(7, puzzle.chestCount());
        assertEquals("https", puzzle.questionImage().getScheme());
    }

    @Test
    void rejectsMissingQuestionOrCounts() {
        for (String value : new String[] { "{\"fish\":1,\"chest\":2}",
                "{\"question\":\"https://x/a.png\",\"chest\":2}",
                "{\"question\":\"https://x/a.png\",\"fish\":1}" }) {
            body.set(value);
            assertThrows(FishGameProviderException.class,
                    () -> client(Duration.ofSeconds(1)).retrievePuzzle());
        }
    }

    @Test
    void rejectsNegativeCountsAndNonHttpsQuestion() {
        for (String value : new String[] { "{\"question\":\"https://x/a.png\",\"fish\":-1,\"chest\":2}",
                "{\"question\":\"http://x/a.png\",\"fish\":1,\"chest\":2}" }) {
            body.set(value);
            assertThrows(FishGameProviderException.class,
                    () -> client(Duration.ofSeconds(1)).retrievePuzzle());
        }
    }

    @Test
    void mapsMalformedJsonAndHttpErrors() {
        body.set("not-json");
        assertThrows(FishGameProviderException.class, () -> client(Duration.ofSeconds(1)).retrievePuzzle());
        body.set("error");
        status.set(503);
        assertThrows(FishGameProviderException.class, () -> client(Duration.ofSeconds(1)).retrievePuzzle());
    }

    @Test
    void mapsProviderReadTimeout() {
        body.set("{\"question\":\"https://x/a.png\",\"fish\":1,\"chest\":2}");
        delay.set(300);
        assertThrows(FishGameProviderException.class, () -> client(Duration.ofMillis(50)).retrievePuzzle());
    }
}
