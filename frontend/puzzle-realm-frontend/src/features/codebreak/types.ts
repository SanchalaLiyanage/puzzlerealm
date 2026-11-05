import type { ApiDifficulty, RoundStatus } from '../game-session/types'

/** Mirrors com.puzzlerealm.backend.codebreak.dto.*. The secret code is never part of any response. */

export interface CodebreakRound {
  roundId: string
  codeLength: number
  /** Already includes guesses restored by Fish Rescue. */
  maxAttempts: number
  attemptsUsed: number
  status: RoundStatus
  deadlineAt: string
  serverTime: string
}

export interface CodebreakCompletion {
  roundId: string
  roundStatus: RoundStatus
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

export interface CodebreakGuess {
  requestId: string
  guess: string
  exactMatches: number
  misplacedMatches: number
  attemptNumber: number
  roundStatus: RoundStatus
  createdAt: string
  completion: CodebreakCompletion | null
}

export interface CodebreakGuessRequest {
  requestId: string
  guess: string
}

export interface DifficultyOption {
  value: ApiDifficulty
  label: string
  digits: number
  attempts: number
  minutes: number
}

/** Display copy for the difficulty picker; the backend remains the source of truth for the rules. */
export const difficultyOptions: DifficultyOption[] = [
  { value: 'EASY', label: 'Easy', digits: 3, attempts: 8, minutes: 3 },
  { value: 'MEDIUM', label: 'Medium', digits: 4, attempts: 7, minutes: 2 },
  { value: 'HARD', label: 'Hard', digits: 5, attempts: 6, minutes: 1 },
]
