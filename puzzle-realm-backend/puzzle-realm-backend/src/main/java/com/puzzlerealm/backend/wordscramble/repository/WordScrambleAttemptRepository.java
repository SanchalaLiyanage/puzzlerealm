package com.puzzlerealm.backend.wordscramble.repository;

import com.puzzlerealm.backend.wordscramble.entity.WordScrambleAttempt;
import java.util.*;
import org.springframework.data.jpa.repository.JpaRepository;

public interface WordScrambleAttemptRepository extends JpaRepository<WordScrambleAttempt, UUID> {
    Optional<WordScrambleAttempt> findByRoundIdAndRequestId(UUID roundId, UUID requestId);

    List<WordScrambleAttempt> findByRoundIdOrderByAttemptNumberAsc(UUID roundId);
}
