import type { ChallengeStatus } from '../game-session/types'

/** Mirrors com.puzzlerealm.backend.fishrescue.dto.FishRescueDtos. */

export interface RescueChallenge {
  challengeId: string
  imageUrl: string
  status: ChallengeStatus
  expiresAt: string
}

export interface RescueAnswerRequest {
  requestId: string
  fishCount: number
}

export interface RescueResult {
  correct: boolean
  status: ChallengeStatus
  recoveryGranted: boolean
  newDeadlineAt: string | null
  recoveriesRemaining: number | null
}
