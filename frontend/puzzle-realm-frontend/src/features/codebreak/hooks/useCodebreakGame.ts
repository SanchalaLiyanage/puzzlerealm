import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { toApiError } from '../../../api/httpClient'
import {
  clockOffsetFrom,
  sessionKey,
  useGameSession,
  useRoundLifecycle,
} from '../../game-session/hooks/useRoundLifecycle'
import { codebreakApi } from '../api/codebreakApi'
import type { CodebreakGuess, CodebreakGuessRequest } from '../types'

export const roundKey = (sessionId: string) => ['codebreak', sessionId, 'round'] as const
export const historyKey = (sessionId: string) => ['codebreak', sessionId, 'history'] as const

/** Everything the CODEBREAK screen needs, driven by authoritative backend state. */
export function useCodebreakGame(sessionId: string) {
  const queryClient = useQueryClient()

  const session = useGameSession(sessionId)
  
  //Fetching the round
  const round = useQuery({
    queryKey: roundKey(sessionId),
    enabled: session.isSuccess,
    queryFn: async () => {
      const data = await codebreakApi.round(sessionId)
      return { ...data, clockOffsetMs: clockOffsetFrom(data.serverTime) }
    },
  })
  const history = useQuery({
    queryKey: historyKey(sessionId),
    enabled: session.isSuccess,
    queryFn: () => codebreakApi.history(sessionId),
  })

  const refresh = () =>
    Promise.all([
      queryClient.invalidateQueries({ queryKey: sessionKey(sessionId) }),
      queryClient.invalidateQueries({ queryKey: roundKey(sessionId) }),
      queryClient.invalidateQueries({ queryKey: historyKey(sessionId) }),
    ])

  const { remainingMs, phase, timeout, retryTimeout } = useRoundLifecycle({
    sessionId,
    session: session.data,
    round: round.data,
    refresh,
  })

  const submit = useMutation({
    mutationFn: (request: CodebreakGuessRequest) => codebreakApi.submit(sessionId, request),
    onSuccess: (guess) => {
      queryClient.setQueryData<CodebreakGuess[]>(historyKey(sessionId), (current = []) =>
        current.some((g) => g.requestId === guess.requestId) ? current : [...current, guess],
      )
      void refresh()
    },
    onError: (error) => {
      // 409 means the server closed the round (expired / exhausted); sync to the authoritative state.
      if (toApiError(error).status === 409) void refresh()
    },
  })

  return { session, round, history, phase, remainingMs, submit, timeout, retryTimeout, refresh }
}
