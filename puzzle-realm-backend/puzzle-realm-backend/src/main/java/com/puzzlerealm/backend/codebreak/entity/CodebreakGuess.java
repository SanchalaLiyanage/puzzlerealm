package com.puzzlerealm.backend.codebreak.entity;

import com.puzzlerealm.backend.common.persistence.Attempt;
import com.puzzlerealm.backend.game.entity.GameRound;
import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;

/** A Codebreak guess and its feedback: an {@code attempts} row with kind CODEBREAK. */
@Entity
@DiscriminatorValue("CODEBREAK")
public class CodebreakGuess extends Attempt {
    protected CodebreakGuess() {
    }

    public CodebreakGuess(GameRound round, UUID requestId, String guessValue, int exactMatches,
            int misplacedMatches, int attemptNumber, boolean correct, Instant createdAt) {
        super(round.getId(), null, requestId, attemptNumber, correct,
                Map.of("guess", guessValue, "exactMatches", exactMatches, "misplacedMatches", misplacedMatches),
                createdAt);
    }

    public String getGuessValue() {
        return text("guess");
    }

    public int getExactMatches() {
        return number("exactMatches");
    }

    public int getMisplacedMatches() {
        return number("misplacedMatches");
    }
}
