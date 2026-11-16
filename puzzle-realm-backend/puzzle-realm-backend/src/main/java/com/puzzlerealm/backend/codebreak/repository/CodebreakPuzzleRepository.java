package com.puzzlerealm.backend.codebreak.repository;

import com.puzzlerealm.backend.codebreak.domain.CodebreakPuzzle;
import com.puzzlerealm.backend.game.repository.GameRoundRepository;
import java.time.Instant;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Repository;

/**
 * Reads and writes a Codebreak round's secret code. The code is stored in the round's {@code puzzle} document, so this
 * is the only class that knows the document's shape.
 */
@Repository
public class CodebreakPuzzleRepository {
    private final GameRoundRepository rounds;

    public CodebreakPuzzleRepository(GameRoundRepository rounds) {
        this.rounds = rounds;
    }

    public boolean existsByGameRoundId(UUID roundId) {
        return rounds.findById(roundId).map(r -> r.getPuzzle() != null).orElse(false);
    }

    public Optional<CodebreakPuzzle> findByGameRoundId(UUID roundId) {
        return rounds.findById(roundId).map(r -> r.getPuzzle()).map(CodebreakPuzzleRepository::read);
    }

    public void save(UUID roundId, CodebreakPuzzle puzzle) {
        rounds.findById(roundId).orElseThrow(() -> new IllegalStateException("Round was not found"))
                .attachPuzzle(Map.of("secretCode", puzzle.getSecretCode(), "codeLength", puzzle.getCodeLength(),
                        "createdAt", puzzle.getCreatedAt().toString()));
    }

    private static CodebreakPuzzle read(Map<String, Object> document) {
        return new CodebreakPuzzle((String) document.get("secretCode"),
                ((Number) document.get("codeLength")).intValue(), Instant.parse((String) document.get("createdAt")));
    }
}
