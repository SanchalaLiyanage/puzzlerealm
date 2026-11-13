package com.puzzlerealm.backend.codebreak.repository;

import com.puzzlerealm.backend.codebreak.entity.CodebreakGuess;
import java.util.*;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CodebreakGuessRepository extends JpaRepository<CodebreakGuess, UUID> {
    Optional<CodebreakGuess> findByRoundIdAndRequestId(UUID roundId, UUID requestId);

    List<CodebreakGuess> findByRoundIdOrderByAttemptNumberAsc(UUID roundId);

    long countByRoundId(UUID roundId);
}
