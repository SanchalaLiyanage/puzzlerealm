package com.puzzlerealm.backend.wordscramble.repository;

import com.puzzlerealm.backend.wordscramble.entity.WordScramblePuzzle;
import java.util.*;
import org.springframework.data.jpa.repository.JpaRepository;

public interface WordScramblePuzzleRepository extends JpaRepository<WordScramblePuzzle, UUID> {
    boolean existsByGameRoundId(UUID gameRoundId);

    Optional<WordScramblePuzzle> findByGameRoundId(UUID gameRoundId);
}
