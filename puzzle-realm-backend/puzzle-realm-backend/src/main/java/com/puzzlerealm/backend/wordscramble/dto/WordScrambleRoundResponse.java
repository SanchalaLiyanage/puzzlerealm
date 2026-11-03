package com.puzzlerealm.backend.wordscramble.dto;
import com.puzzlerealm.backend.game.domain.*; import java.time.Instant; import java.util.UUID;
public record WordScrambleRoundResponse(UUID roundId,String scrambledLetters,Difficulty difficulty,int maxAttempts,int remainingAttempts,Instant deadlineAt,GameRoundStatus status){}
