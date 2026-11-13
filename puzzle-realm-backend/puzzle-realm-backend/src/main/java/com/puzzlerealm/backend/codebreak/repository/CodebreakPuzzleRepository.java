package com.puzzlerealm.backend.codebreak.repository;

import com.puzzlerealm.backend.codebreak.entity.CodebreakPuzzle;
import java.util.*;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CodebreakPuzzleRepository extends JpaRepository<CodebreakPuzzle, UUID> {
    boolean existsByGameRoundId(UUID id);

    Optional<CodebreakPuzzle> findByGameRoundId(UUID id);
}
