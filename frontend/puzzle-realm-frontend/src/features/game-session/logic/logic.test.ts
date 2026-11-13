import { describe, expect, it } from 'vitest'
import { formatClock } from './clock'
import { derivePhase } from './phase'

const baseRecovery = {
  available: false,
  sourceRoundId: null,
  recoveriesUsed: 0,
  recoveriesRemaining: 1,
  challengeId: null,
  challengeStatus: null,
  reservationInProgress: false,
}

describe('formatClock', () => {
  it('formats mm:ss and rounds partial seconds up', () => {
    expect(formatClock(125_000)).toBe('02:05')
    expect(formatClock(1)).toBe('00:01')
    expect(formatClock(0)).toBe('00:00')
    expect(formatClock(-500)).toBe('00:00')
  })
})

describe('derivePhase', () => {
  const active = { status: 'ACTIVE' as const, recovery: baseRecovery }

  it('waits for data', () => {
    expect(derivePhase({ remainingMs: 1000 })).toBe('loading')
  })
  it('plays while the server round is active and time remains', () => {
    expect(derivePhase({ session: active, round: { status: 'ACTIVE' }, remainingMs: 5000 })).toBe(
      'playing',
    )
  })
  it('asks the server to close the round once the deadline passes', () => {
    expect(derivePhase({ session: active, round: { status: 'ACTIVE' }, remainingMs: 0 })).toBe(
      'timing-out',
    )
  })
  it('shows the win screen for a solved round', () => {
    expect(
      derivePhase({
        session: { status: 'COMPLETED', recovery: baseRecovery },
        round: { status: 'SOLVED' },
        remainingMs: 0,
      }),
    ).toBe('won')
  })
  it('offers Fish Rescue only when the backend put the session in RECOVERY_PENDING', () => {
    const session = {
      status: 'RECOVERY_PENDING' as const,
      recovery: { ...baseRecovery, available: true },
    }
    expect(derivePhase({ session, round: { status: 'EXPIRED' }, remainingMs: 0 })).toBe('rescue')
  })
  it('keeps showing the challenge while one is in progress', () => {
    const session = {
      status: 'RECOVERY_PENDING' as const,
      recovery: { ...baseRecovery, challengeId: 'c1', challengeStatus: 'ACTIVE' },
    }
    expect(derivePhase({ session, round: { status: 'EXPIRED' }, remainingMs: 0 })).toBe('rescue')
  })
  it('ends the game when the rescue was failed or expired', () => {
    for (const challengeStatus of ['FAILED', 'EXPIRED']) {
      const session = {
        status: 'RECOVERY_PENDING' as const,
        recovery: { ...baseRecovery, challengeId: 'c1', challengeStatus },
      }
      expect(derivePhase({ session, round: { status: 'EXPIRED' }, remainingMs: 0 })).toBe('lost')
    }
  })
  it('ends the game when no recoveries remain', () => {
    const session = {
      status: 'RECOVERY_PENDING' as const,
      recovery: { ...baseRecovery, recoveriesRemaining: 0 },
    }
    expect(derivePhase({ session, round: { status: 'EXPIRED' }, remainingMs: 0 })).toBe('lost')
  })
  it('treats failed sessions as lost', () => {
    expect(
      derivePhase({
        session: { status: 'FAILED', recovery: baseRecovery },
        round: { status: 'FAILED' },
        remainingMs: 0,
      }),
    ).toBe('lost')
  })
  it('resumes playing after a successful recovery', () => {
    const session = {
      status: 'ACTIVE' as const,
      recovery: {
        ...baseRecovery,
        recoveriesUsed: 1,
        recoveriesRemaining: 0,
        challengeId: 'c1',
        challengeStatus: 'COMPLETED',
      },
    }
    expect(derivePhase({ session, round: { status: 'ACTIVE' }, remainingMs: 30_000 })).toBe(
      'playing',
    )
  })
})
