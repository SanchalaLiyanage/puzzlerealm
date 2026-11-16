package com.puzzlerealm.backend.wordscramble.repository;

import com.puzzlerealm.backend.game.domain.Difficulty;
import com.puzzlerealm.backend.game.repository.GameRoundRepository;
import com.puzzlerealm.backend.wordscramble.domain.WordScrambleRoundPuzzle;
import java.time.Instant;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Repository;

/**
 * Reads and writes a Word Scramble round's word. It is stored in the round's {@code puzzle} document, so this is the
 * only class that knows the document's shape.
 */
@Repository
public class WordScramblePuzzleRepository {
    private final GameRoundRepository rounds;

    public WordScramblePuzzleRepository(GameRoundRepository rounds) {
        this.rounds = rounds;
    }

    public boolean existsByGameRoundId(UUID roundId) {
        return rounds.findById(roundId).map(r -> r.getPuzzle() != null).orElse(false);
    }

    public Optional<WordScrambleRoundPuzzle> findByGameRoundId(UUID roundId) {
        return rounds.findById(roundId).map(r -> r.getPuzzle()).map(WordScramblePuzzleRepository::read);
    }

    public void save(UUID roundId, WordScrambleRoundPuzzle puzzle) {
        rounds.findById(roundId).orElseThrow(() -> new IllegalStateException("Round was not found"))
                .attachPuzzle(Map.of("answer", puzzle.getAnswer(), "scrambledLetters", puzzle.getScrambledLetters(),
                        "difficulty", puzzle.getDifficulty().name(), "createdAt", puzzle.getCreatedAt().toString()));
    }

    private static WordScrambleRoundPuzzle read(Map<String, Object> document) {
        return new WordScrambleRoundPuzzle((String) document.get("answer"), (String) document.get("scrambledLetters"),
                Difficulty.valueOf((String) document.get("difficulty")),
                Instant.parse((String) document.get("createdAt")));
    }
}
