import type { GameSession, RoundStatus } from '../types'

export type GamePhase = 'loading' | 'playing' | 'timing-out' | 'won' | 'rescue' | 'lost'

interface PhaseInput {
  session?: Pick<GameSession, 'status' | 'recovery'>
  round?: { status: RoundStatus }
  /** Milliseconds left on the server-authoritative deadline. */
  remainingMs: number
}

/**
 * Maps authoritative backend state to the screen the player should see.
 * The client never decides an outcome itself; it only reflects session/round status.
 */
export function derivePhase({ session, round, remainingMs }: PhaseInput): GamePhase {
  if (!session || !round) return 'loading'
  if (round.status === 'SOLVED') return 'won'

  switch (session.status) {
    case 'ACTIVE':
      if (round.status === 'ACTIVE') return remainingMs <= 0 ? 'timing-out' : 'playing'
      // Round already closed server-side but the session snapshot is stale: wait for the refetch.
      return 'loading'
    case 'RECOVERY_PENDING': {
      const { challengeId, challengeStatus, recoveriesRemaining } = session.recovery
      const challengeOver = challengeStatus === 'FAILED' || challengeStatus === 'EXPIRED'
      if (challengeOver || (!challengeId && recoveriesRemaining <= 0)) return 'lost'
      return 'rescue'
    }
    default:
      return 'lost'
  }
}
