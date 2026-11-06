import { useMutation, useQuery } from '@tanstack/react-query'
import { useEffect, useRef } from 'react'
import { gameSessionApi } from '../api/gameSessionApi'
import { derivePhase } from '../logic/phase'
import type { GameSession, RoundStatus } from '../types'
import { useCountdown } from './useCountdown'

export const sessionKey = (sessionId: string) => ['game-session', sessionId] as const

/** The authoritative session snapshot (status, lives, score, recovery state). */
export function useGameSession(sessionId: string) {
  return useQuery({ queryKey: sessionKey(sessionId), queryFn: () => gameSessionApi.get(sessionId) })
}

/** Server time minus client time, captured when a round was fetched, so the countdown tolerates clock skew. */
export const clockOffsetFrom = (serverTime: string) => Date.parse(serverTime) - Date.now()

interface RoundClock {
  status: RoundStatus
  deadlineAt: string
  clockOffsetMs: number
}

interface RoundLifecycleInput {
  sessionId: string
  session?: GameSession
  round?: RoundClock
  /** Re-fetches every query that belongs to the game; called after the server answers a timeout request. */
  refresh: () => unknown
}

/**
 * Game-agnostic round lifecycle shared by every puzzle: a display-only countdown, the screen derived from
 * authoritative backend state, and exactly one `/round/timeout` request per deadline.
 */
export function useRoundLifecycle({ sessionId, session, round, refresh }: RoundLifecycleInput) {
  const remainingMs = useCountdown(round?.deadlineAt, round?.clockOffsetMs)
  const phase = derivePhase({ session, round, remainingMs })

  const timeout = useMutation({
    mutationFn: () => gameSessionApi.timeout(sessionId),
    onSettled: () => void refresh(),
  })

  const timedOutFor = useRef<string | null>(null)
  const deadline = round?.deadlineAt ?? null
  const { mutate: requestTimeout } = timeout
  useEffect(() => {
    if (phase === 'timing-out' && deadline && timedOutFor.current !== deadline) {
      timedOutFor.current = deadline
      requestTimeout()
    }
  }, [phase, deadline, requestTimeout])

  const retryTimeout = () => {
    timedOutFor.current = null
    requestTimeout()
  }

  return { remainingMs, phase, timeout, retryTimeout }
}
