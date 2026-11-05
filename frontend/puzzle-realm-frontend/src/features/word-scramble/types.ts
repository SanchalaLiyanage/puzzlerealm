import type { ApiDifficulty, RoundStatus } from '../game-session/types'

/** Mirrors com.puzzlerealm.backend.wordscramble.dto.*. The answer is only ever sent once the game is over. */

export interface WordScrambleCompletion {
  roundId: string
  difficulty: ApiDifficulty
  attemptsUsed: number
  attemptsRemaining: number
  baseScore: number
  attemptBonus: number
  timeBonus: number
  totalEarnedScore: number
  sessionAccumulatedScore: number
  completedAt: string
}

export interface WordScrambleRound {
  roundId: string
  scrambledLetters: string
  wordLength: number
  difficulty: ApiDifficulty
  /** Already includes attempts restored by Fish Rescue. */
  maxAttempts: number
  attemptsUsed: number
  remainingAttempts: number
  deadlineAt: string
  serverTime: string
  status: RoundStatus
  /** Present only after the round is solved or lost for good; never while it can still be played. */
  revealedAnswer?: string
  completion?: WordScrambleCompletion
}

export interface WordScrambleAttempt {
  attemptId: string
  requestId: string
  attemptNumber: number
  submittedAnswer: string
  correct: boolean
  remainingAttempts: number
  roundStatus: RoundStatus
  earnedScore?: number
  createdAt: string
}

export interface WordScrambleAnswerRequest {
  requestId: string
  answer: string
}

export interface WordScrambleAnswerResult {
  requestId: string
  submittedAnswer: string
  correct: boolean
  attemptNumber: number
  attemptsRemaining: number
  roundStatus: RoundStatus
  createdAt: string
  completion?: WordScrambleCompletion
}

export interface WordScrambleDifficultyOption {
  value: ApiDifficulty
  label: string
  letters: string
  attempts: number
  seconds: number
}

/** Display copy for the lobby; the backend (app.word-scramble.*) remains the source of truth for the rules. */
export const wordScrambleDifficulties: WordScrambleDifficultyOption[] = [
  { value: 'EASY', label: 'Easy', letters: '3–4', attempts: 5, seconds: 120 },
  { value: 'MEDIUM', label: 'Medium', letters: '5–6', attempts: 4, seconds: 90 },
  { value: 'HARD', label: 'Hard', letters: '7–9', attempts: 3, seconds: 60 },
]
