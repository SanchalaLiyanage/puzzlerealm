package com.puzzlerealm.backend.wordscramble.service;

import com.puzzlerealm.backend.auth.repository.PlayerProfileRepository;
import com.puzzlerealm.backend.common.exception.InvalidGameStateException;
import com.puzzlerealm.backend.common.exception.ResourceNotFoundException;
import com.puzzlerealm.backend.event.model.RoundSolvedEvent;
import com.puzzlerealm.backend.event.model.WordScrambleAnswerSubmittedEvent;
import com.puzzlerealm.backend.game.domain.Difficulty;
import com.puzzlerealm.backend.game.domain.GameRoundStatus;
import com.puzzlerealm.backend.game.domain.GameSessionStatus;
import com.puzzlerealm.backend.game.domain.GameType;
import com.puzzlerealm.backend.game.entity.GameRound;
import com.puzzlerealm.backend.game.entity.GameSession;
import com.puzzlerealm.backend.game.repository.GameRoundRepository;
import com.puzzlerealm.backend.game.repository.GameSessionRepository;
import com.puzzlerealm.backend.game.service.GameRoundCompletionService;
import com.puzzlerealm.backend.game.service.RoundFailureService;
import com.puzzlerealm.backend.security.CurrentUserProvider;
import com.puzzlerealm.backend.wordscramble.config.WordScrambleProperties;
import com.puzzlerealm.backend.wordscramble.dto.WordScrambleAttemptResponse;
import com.puzzlerealm.backend.wordscramble.dto.WordScrambleCompletionResponse;
import com.puzzlerealm.backend.wordscramble.dto.WordScrambleRoundResponse;
import com.puzzlerealm.backend.wordscramble.dto.WordScrambleSubmission;
import com.puzzlerealm.backend.wordscramble.dto.WordScrambleSubmissionResult;
import com.puzzlerealm.backend.wordscramble.entity.WordScrambleAttempt;
import com.puzzlerealm.backend.wordscramble.entity.WordScramblePuzzle;
import com.puzzlerealm.backend.wordscramble.repository.WordScrambleAttemptRepository;
import com.puzzlerealm.backend.wordscramble.repository.WordScramblePuzzleRepository;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Word Scramble gameplay use cases. Lifecycle transitions that are not specific to this game (expiry,
 * exhaustion hand-off to Fish Rescue, completion) are delegated to the shared game services; this class
 * owns only answer validation, attempt bookkeeping and Word Scramble scoring.
 */
@Service
public class WordScrambleSubmissionService {
    private final GameSessionRepository sessions;
    private final GameRoundRepository rounds;
    private final WordScramblePuzzleRepository puzzles;
    private final WordScrambleAttemptRepository attempts;
    private final PlayerProfileRepository profiles;
    private final CurrentUserProvider current;
    private final RoundFailureService failures;
    private final GameRoundCompletionService completion;
    private final WordScrambleScoringService scoring;
    private final WordScrambleProperties rules;
    private final ApplicationEventPublisher events;
    private final Clock clock;

    public WordScrambleSubmissionService(GameSessionRepository sessions, GameRoundRepository rounds,
            WordScramblePuzzleRepository puzzles,
            WordScrambleAttemptRepository attempts, PlayerProfileRepository profiles,
            CurrentUserProvider current,
            RoundFailureService failures, GameRoundCompletionService completion,
            WordScrambleScoringService scoring,
            WordScrambleProperties rules, ApplicationEventPublisher events, Clock clock) {
        this.sessions = sessions;
        this.rounds = rounds;
        this.puzzles = puzzles;
        this.attempts = attempts;
        this.profiles = profiles;
        this.current = current;
        this.failures = failures;
        this.completion = completion;
        this.scoring = scoring;
        this.rules = rules;
        this.events = events;
        this.clock = clock;
    }

    /**
     * Expiry detected while answering must be persisted, so the resulting {@link InvalidGameStateException}
     * (HTTP 409) does not roll the transaction back.
     */
    @Transactional(noRollbackFor = InvalidGameStateException.class)
    public WordScrambleSubmissionResult submit(UUID sessionId, WordScrambleSubmission request) {
        if (request == null || request.requestId() == null)
            throw new IllegalArgumentException("requestId is required");
        UUID playerId = playerId();
        // The session row lock serialises concurrent answers, timeouts and Fish Rescue finalisation for this game.
        GameSession session = sessions.findByIdAndPlayerIdForUpdate(sessionId, playerId)
                .orElseThrow(() -> new ResourceNotFoundException("Game session was not found"));
        requireWordScramble(session);
        GameRound round = currentRound(session);

        var prior = attempts.findByRoundIdAndRequestId(round.getId(), request.requestId());
        if (prior.isPresent()) {
            if (!prior.get().getSubmittedAnswer().equals(letters(request.answer())))
                throw new IllegalArgumentException("requestId was already used with a different answer");
            return result(prior.get(), round, session);
        }

        Instant now = clock.instant();
        if (round.getStatus() == GameRoundStatus.ACTIVE && !now.isBefore(round.getDeadlineAt())) {
            failures.expire(sessionId, playerId);
            throw new InvalidGameStateException("Round has expired");
        }
        if (session.getStatus() != GameSessionStatus.ACTIVE || round.getStatus() != GameRoundStatus.ACTIVE)
            throw new InvalidGameStateException("Round is not active");

        WordScramblePuzzle puzzle = puzzle(round);
        String answer = letters(request.answer());
        if (answer.length() != puzzle.getAnswer().length())
            throw new IllegalArgumentException(
                    "Answer must contain exactly " + puzzle.getAnswer().length() + " letters");
        int maxAttempts = maxAttempts(session, round);
        if (round.getAttemptsUsed() >= maxAttempts)
            throw new InvalidGameStateException("Maximum attempts reached");

        boolean correct = puzzle.getAnswer().toLowerCase(Locale.ROOT).equals(answer);
        round.recordAttempt();
        WordScrambleAttempt saved = attempts.save(new WordScrambleAttempt(round, request.requestId(), answer,
                correct, round.getAttemptsUsed(), now));
        events.publishEvent(new WordScrambleAnswerSubmittedEvent(UUID.randomUUID(), session.getId(),
                round.getId(), playerId, round.getAttemptsUsed(), correct, now));

        if (correct) {
            var score = scoring.score(session.getDifficulty(), round.getAttemptsUsed(), maxAttempts,
                    round.getDeadlineAt(), now);
            round.recordScore(score.baseScore(), score.attemptBonus(), score.timeBonus());
            session.awardScore(score.total());
            profiles.findByUserId(current.userId()).ifPresent(p -> p.awardExperience(score.total(), now));
            completion.complete(session, round, now);
            events.publishEvent(new RoundSolvedEvent(UUID.randomUUID(), session.getId(), round.getId(),
                    playerId, score.total(), now));
        } else if (round.getAttemptsUsed() >= maxAttempts) {
            failures.exhaust(sessionId, playerId);
        }
        return result(saved, round, session);
    }

    @Transactional(readOnly = true)
    public WordScrambleRoundResponse currentRound(UUID sessionId) {
        GameSession session = owned(sessionId);
        GameRound round = currentRound(session);
        WordScramblePuzzle puzzle = puzzle(round);
        int max = maxAttempts(session, round);
        boolean playable = round.getStatus() == GameRoundStatus.ACTIVE
                || (round.getStatus() == GameRoundStatus.EXPIRED
                        && session.getStatus() == GameSessionStatus.RECOVERY_PENDING);
        boolean lost = round.getStatus() == GameRoundStatus.FAILED
                || session.getStatus() == GameSessionStatus.FAILED;
        String revealed = round.getStatus() == GameRoundStatus.SOLVED || (!playable && lost)
                ? puzzle.getAnswer()
                : null;
        return new WordScrambleRoundResponse(round.getId(), puzzle.getScrambledLetters(),
                puzzle.getAnswer().length(), session.getDifficulty(),
                max, round.getAttemptsUsed(), Math.max(0, max - round.getAttemptsUsed()),
                round.getDeadlineAt(), clock.instant(), round.getStatus(),
                revealed, completionOf(round, session, max));
    }

    @Transactional(readOnly = true)
    public List<WordScrambleAttemptResponse> history(UUID sessionId) {
        GameSession session = owned(sessionId);
        GameRound round = currentRound(session);
        int max = maxAttempts(session, round);
        return attempts.findByRoundIdOrderByAttemptNumberAsc(round.getId()).stream()
                .map(a -> new WordScrambleAttemptResponse(a.getId(), a.getRequestId(), a.getAttemptNumber(),
                        a.getSubmittedAnswer(), a.isCorrect(),
                        Math.max(0, max - a.getAttemptNumber()), round.getStatus(),
                        round.getEarnedScore() == 0 || !a.isCorrect() ? null : round.getEarnedScore(),
                        a.getCreatedAt()))
                .toList();
    }

    private WordScrambleSubmissionResult result(WordScrambleAttempt attempt, GameRound round,
            GameSession session) {
        int max = maxAttempts(session, round);
        return new WordScrambleSubmissionResult(attempt.getRequestId(), attempt.getSubmittedAnswer(),
                attempt.isCorrect(), attempt.getAttemptNumber(),
                Math.max(0, max - attempt.getAttemptNumber()), round.getStatus(), attempt.getCreatedAt(),
                attempt.isCorrect() ? completionOf(round, session, max) : null);
    }

    private WordScrambleCompletionResponse completionOf(GameRound round, GameSession session, int max) {
        if (round.getStatus() != GameRoundStatus.SOLVED)
            return null;
        return new WordScrambleCompletionResponse(round.getId(), session.getDifficulty(),
                round.getAttemptsUsed(), Math.max(0, max - round.getAttemptsUsed()),
                round.getBaseScore(), round.getAttemptBonus(), round.getTimeBonus(), round.getEarnedScore(),
                session.getScore(), round.getCompletedAt());
    }

    private int maxAttempts(GameSession session, GameRound round) {
        Difficulty difficulty = session.getDifficulty();
        return rules.forDifficulty(difficulty).maxAttempts() + round.getBonusAttempts();
    }

    private static String letters(String answer) {
        if (answer == null)
            throw new IllegalArgumentException("Answer is required");
        String normalized = answer.trim();
        if (normalized.isEmpty() || !normalized.matches("[A-Za-z]+"))
            throw new IllegalArgumentException("Answer must contain letters");
        return normalized.toLowerCase(Locale.ROOT);
    }

    private GameSession owned(UUID sessionId) {
        GameSession session = sessions.findByIdAndPlayerId(sessionId, playerId())
                .orElseThrow(() -> new ResourceNotFoundException("Game session was not found"));
        requireWordScramble(session);
        return session;
    }

    private static void requireWordScramble(GameSession session) {
        if (session.getGameType() != GameType.WORD_SCRAMBLE)
            throw new InvalidGameStateException("Session is not a Word Scramble game");
    }

    private WordScramblePuzzle puzzle(GameRound round) {
        return puzzles.findByGameRoundId(round.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Word Scramble puzzle was not found"));
    }

    private UUID playerId() {
        return profiles.findByUserId(current.userId())
                .orElseThrow(() -> new ResourceNotFoundException("Player profile was not found")).getId();
    }

    private GameRound currentRound(GameSession session) {
        return rounds.findTopByGameSessionIdOrderByRoundNumberDesc(session.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Round was not found"));
    }
}
