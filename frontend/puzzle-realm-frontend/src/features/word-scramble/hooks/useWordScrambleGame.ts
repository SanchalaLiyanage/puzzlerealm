import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { toApiError } from '../../../api/httpClient'
import {
  clockOffsetFrom,
  sessionKey,
  useGameSession,
  useRoundLifecycle,
} from '../../game-session/hooks/useRoundLifecycle'
import { wordScrambleApi } from '../api/wordScrambleApi'
import type { WordScrambleAnswerRequest } from '../types'

export const roundKey = (sessionId: string) => ['word-scramble', sessionId, 'round'] as const
export const attemptsKey = (sessionId: string) => ['word-scramble', sessionId, 'attempts'] as const

/** Everything the Word Scramble screen needs, driven by authoritative backend state. */
export function useWordScrambleGame(sessionId: string) {
  const queryClient = useQueryClient()

  const session = useGameSession(sessionId)
  const round = useQuery({
    queryKey: roundKey(sessionId),
    enabled: session.isSuccess,
    queryFn: async () => {
      const data = await wordScrambleApi.round(sessionId)
      return { ...data, clockOffsetMs: clockOffsetFrom(data.serverTime) }
    },
  })
  const attempts = useQuery({
    queryKey: attemptsKey(sessionId),
    enabled: session.isSuccess,
    queryFn: () => wordScrambleApi.attempts(sessionId),
  })

  const refresh = () =>
    Promise.all([
      queryClient.invalidateQueries({ queryKey: sessionKey(sessionId) }),
      queryClient.invalidateQueries({ queryKey: roundKey(sessionId) }),
      queryClient.invalidateQueries({ queryKey: attemptsKey(sessionId) }),
    ])

  const { remainingMs, phase, timeout, retryTimeout } = useRoundLifecycle({
    sessionId,
    session: session.data,
    round: round.data,
    refresh,
  })

//useMutation is used because submitting an answer changes server state.
  const submit = useMutation({
    mutationFn: (request: WordScrambleAnswerRequest) => wordScrambleApi.submit(sessionId, request),
    onSuccess: () => void refresh(),
    onError: (error) => {
      // 409 means the server closed the round (expired / exhausted); adopt its state.
      if (toApiError(error).status === 409) void refresh()
    },
  })

  return { session, round, attempts, phase, remainingMs, submit, timeout, retryTimeout, refresh }
}
