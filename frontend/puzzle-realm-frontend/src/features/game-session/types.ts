/** Types mirror the backend DTOs (com.puzzlerealm.backend.game.dto / fishrescue.dto). */

export type ApiDifficulty = 'EASY' | 'MEDIUM' | 'HARD'
export type GameType = 'CODEBREAK' | 'WORD_SCRAMBLE' | 'FISH_RESCUE'
export type RoundStatus = 'PREPARING' | 'ACTIVE' | 'SOLVED' | 'EXPIRED' | 'FAILED'
export type SessionStatus =
  | 'PREPARING'
  | 'ACTIVE'
  | 'RECOVERY_PENDING'
  | 'COMPLETED'
  | 'FAILED'
  | 'ABANDONED'
export type ChallengeStatus = 'ACTIVE' | 'COMPLETED' | 'FAILED' | 'EXPIRED' | (string & {})

export interface RecoveryStatus {
  available: boolean
  sourceRoundId: string | null
  recoveriesUsed: number
  recoveriesRemaining: number
  challengeId: string | null
  challengeStatus: ChallengeStatus | null
  reservationInProgress: boolean
}

export interface GameSession {
  id: string
  gameType: GameType
  difficulty: ApiDifficulty
  status: SessionStatus
  remainingLives: number
  score: number
  deadline: string
  recovery: RecoveryStatus
}

export interface StartGameRequest {
  gameType: GameType
  difficulty: ApiDifficulty
}

export interface TimeoutResponse {
  sessionStatus: SessionStatus
  roundStatus: RoundStatus
  livesRemaining: number
  deadlineAt: string
  serverTime: string
  recoveryAvailable: boolean
}
