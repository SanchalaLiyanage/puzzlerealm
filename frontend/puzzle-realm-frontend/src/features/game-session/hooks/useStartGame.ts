import { useMutation } from '@tanstack/react-query'
import { useNavigate } from 'react-router-dom'
import { gameSessionApi } from '../api/gameSessionApi'
import type { GameType, StartGameRequest } from '../types'

const routes: Partial<Record<GameType, string>> = {
  CODEBREAK: 'codebreak',
  WORD_SCRAMBLE: 'word-scramble',
}

/** Where a session's game screen lives; games without a front end fall back to the lobby. */
export const gameRoute = (gameType: GameType, sessionId: string) =>
  routes[gameType] ? `/play/${routes[gameType]}/${sessionId}` : '/play'

/** Starts a server-side session and opens its game screen. */
export function useStartGame() {
  const navigate = useNavigate()
  return useMutation({
    mutationFn: (request: StartGameRequest) => gameSessionApi.start(request),
    onSuccess: (session) => navigate(gameRoute(session.gameType, session.id)),
  })
}
