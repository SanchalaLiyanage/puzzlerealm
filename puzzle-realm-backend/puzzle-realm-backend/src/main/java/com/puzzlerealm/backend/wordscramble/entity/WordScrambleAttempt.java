package com.puzzlerealm.backend.wordscramble.entity;

import com.puzzlerealm.backend.common.persistence.Attempt;
import com.puzzlerealm.backend.game.entity.GameRound;
import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;

/** A submitted Word Scramble answer: an {@code attempts} row with kind WORD_SCRAMBLE. */
@Entity
@DiscriminatorValue("WORD_SCRAMBLE")
public class WordScrambleAttempt extends Attempt {
    protected WordScrambleAttempt() {
    }

    public WordScrambleAttempt(GameRound round, UUID requestId, String answer, boolean correct, int number,
            Instant at) {
        super(round.getId(), null, requestId, number, correct, Map.of("answer", answer), at);
    }

    public String getSubmittedAnswer() {
        return text("answer");
    }
}
