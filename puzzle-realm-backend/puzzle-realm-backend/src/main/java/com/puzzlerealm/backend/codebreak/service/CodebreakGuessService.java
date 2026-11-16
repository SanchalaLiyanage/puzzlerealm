package com.puzzlerealm.backend.codebreak.service;

import com.puzzlerealm.backend.auth.repository.PlayerRepository;
import com.puzzlerealm.backend.codebreak.domain.CodebreakGuessEvaluation;
import com.puzzlerealm.backend.codebreak.domain.CodebreakPuzzle;
import com.puzzlerealm.backend.codebreak.domain.CodebreakGuessEvaluator;
import com.puzzlerealm.backend.codebreak.dto.*;
import com.puzzlerealm.backend.codebreak.entity.*;
import com.puzzlerealm.backend.codebreak.repository.*;
import com.puzzlerealm.backend.common.exception.InvalidGameStateException;
import com.puzzlerealm.backend.common.exception.ResourceNotFoundException;
import com.puzzlerealm.backend.event.model.RoundSolvedEvent;
import com.puzzlerealm.backend.game.domain.*;
import com.puzzlerealm.backend.game.entity.*;
import com.puzzlerealm.backend.game.repository.*;
import com.puzzlerealm.backend.game.service.RoundFailureService;
import com.puzzlerealm.backend.security.CurrentUserProvider;
import java.time.Clock;
import java.util.*;
import org.springframework.stereotype.Service;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CodebreakGuessService {
    private final GameSessionRepository sessions;
    private final GameRoundRepository rounds;
    private final CodebreakPuzzleRepository puzzles;
    private final CodebreakGuessRepository guesses;
    private final PlayerRepository players;
    private final CurrentUserProvider current;
    private final RoundFailureService failures;
    private final Clock clock;
    private final CodebreakScoringService scoring;
    private final DifficultyRuleBook rules;
    private final ApplicationEventPublisher events;
    private final CodebreakGuessEvaluator evaluator = new CodebreakGuessEvaluator();

    public CodebreakGuessService(GameSessionRepository sessions, GameRoundRepository rounds,
            CodebreakPuzzleRepository puzzles, CodebreakGuessRepository guesses,
            PlayerRepository players, CurrentUserProvider current, RoundFailureService failures,
            Clock clock, CodebreakScoringService scoring, DifficultyRuleBook rules,
            ApplicationEventPublisher events) {
        this.sessions = sessions;
        this.rounds = rounds;
        this.puzzles = puzzles;
        this.guesses = guesses;
        this.players = players;
        this.current = current;
        this.failures = failures;
        this.clock = clock;
        this.scoring = scoring;
        this.rules = rules;
        this.events = events;
    }

    /** Expiry detected during a guess must persist, so the resulting InvalidGameStateException does not roll back. */
    @Transactional(noRollbackFor = InvalidGameStateException.class)
    public CodebreakGuessResponse submit(UUID sessionId, CodebreakGuessRequest request) {
        UUID playerId = playerId();
        GameSession session = sessions.findByIdAndPlayerIdForUpdate(sessionId, playerId)
                .orElseThrow(() -> new ResourceNotFoundException("Game session was not found"));
        requireCodebreak(session);
        GameRound round = currentRound(session);
        Optional<CodebreakGuess> existing = guesses.findByRoundIdAndRequestId(round.getId(),
                request.requestId());
        if (existing.isPresent())
            return response(existing.get(), round, session);
            
            //If the deadline is reached, the backend processes the expiry and rejects the new guess.
        if (round.getStatus() == GameRoundStatus.ACTIVE && !clock.instant().isBefore(round.getDeadlineAt())) {
            failures.expire(sessionId, playerId);
            throw new InvalidGameStateException("Round has expired");
        }
        if (session.getStatus() != GameSessionStatus.ACTIVE || round.getStatus() != GameRoundStatus.ACTIVE)
            throw new InvalidGameStateException("Round is not active");
        CodebreakPuzzle puzzle = puzzles.findByGameRoundId(round.getId())
                .orElseThrow(() -> new ResourceNotFoundException("CODEBREAK puzzle was not found"));
        validateGuess(request.guess(), puzzle.getCodeLength());
        int maxAttempts = maxAttempts(session.getDifficulty(), round);
        if (round.getAttemptsUsed() >= maxAttempts)
            throw new InvalidGameStateException("Maximum attempts reached");
        CodebreakGuessEvaluation evaluation = evaluator.evaluate(puzzle.getSecretCode(), request.guess());
        round.recordAttempt();
        boolean solved = evaluation.exactMatches() == puzzle.getCodeLength();
        CodebreakGuess saved = guesses.save(
                new CodebreakGuess(round, request.requestId(), request.guess(), evaluation.exactMatches(),
                        evaluation.misplacedMatches(), round.getAttemptsUsed(), solved, clock.instant()));
        if (solved) {
            var now = clock.instant();
            var score = scoring.score(session.getDifficulty(), round.getAttemptsUsed(), maxAttempts,
                    round.getDeadlineAt(), now);
            round.recordScore(score.baseScore(), score.attemptBonus(), score.timeBonus());
            players.findByUserId(current.userId()).ifPresent(p -> p.awardExperience(score.total(), now));
            session.awardScore(score.total());
            round.solve(now);
            session.complete();
            events.publishEvent(new RoundSolvedEvent(UUID.randomUUID(), session.getId(), round.getId(),
                    playerId, score.total(), now));
        } else if (round.getAttemptsUsed() == maxAttempts)
            failures.exhaust(sessionId, playerId);
        return response(saved, round, session);
    }

    @Transactional(readOnly = true)
    public CodebreakRoundResponse round(UUID sessionId) {
        GameSession s = owned(sessionId);
        requireCodebreak(s);
        GameRound r = currentRound(s);
        CodebreakPuzzle p = puzzles.findByGameRoundId(r.getId())
                .orElseThrow(() -> new ResourceNotFoundException("CODEBREAK puzzle was not found"));
        return new CodebreakRoundResponse(r.getId(), p.getCodeLength(), maxAttempts(s.getDifficulty(), r),
                r.getAttemptsUsed(), r.getStatus(), r.getDeadlineAt(), clock.instant());
    }

    @Transactional(readOnly = true)
    public List<CodebreakGuessResponse> history(UUID sessionId) {
        GameSession s = owned(sessionId);
        requireCodebreak(s);
        GameRound r = currentRound(s);
        return guesses.findByRoundIdOrderByAttemptNumberAsc(r.getId()).stream().map(g -> response(g, r, s))
                .toList();
    }

    private void validateGuess(String guess, int length) {
        if (guess == null || !guess.matches("\\d{" + length + "}")
                || guess.chars().distinct().count() != length)
            throw new IllegalArgumentException("Guess must contain exactly " + length + " unique digits");
    }

    private int maxAttempts(Difficulty d, GameRound r) {
        return rules.forDifficulty(d).maxAttempts() + r.getBonusAttempts();
    }

    private GameRound currentRound(GameSession s) {
        return rounds.findTopByGameSessionIdOrderByRoundNumberDesc(s.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Round was not found"));
    }

    private GameSession owned(UUID id) {
        return sessions.findByIdAndPlayerId(id, playerId())
                .orElseThrow(() -> new ResourceNotFoundException("Game session was not found"));
    }

    private UUID playerId() {
        return players.findByUserId(current.userId())
                .orElseThrow(() -> new ResourceNotFoundException("Player profile was not found")).getId();
    }

    private void requireCodebreak(GameSession s) {
        if (s.getGameType() != GameType.CODEBREAK)
            throw new InvalidGameStateException("Session is not a CODEBREAK game");
    }

    private CodebreakGuessResponse response(CodebreakGuess g, GameRound r, GameSession s) {
        CodebreakCompletionResponse completion = r.getStatus() == GameRoundStatus.SOLVED
                ? new CodebreakCompletionResponse(r.getId(), r.getStatus(), s.getDifficulty(),
                        r.getAttemptsUsed(), maxAttempts(s.getDifficulty(), r) - r.getAttemptsUsed(),
                        r.getBaseScore(), r.getAttemptBonus(), r.getTimeBonus(), r.getEarnedScore(),
                        s.getScore(), r.getCompletedAt())
                : null;
        return new CodebreakGuessResponse(g.getRequestId(), g.getGuessValue(), g.getExactMatches(),
                g.getMisplacedMatches(), g.getAttemptNumber(), r.getStatus(), g.getCreatedAt(), completion);
    }
}
