import { httpClient } from '../../../api/httpClient'
import type { GameSession, StartGameRequest, TimeoutResponse } from '../types'

const base = '/api/v1/game-sessions'

export const gameSessionApi = {
  start: async (request: StartGameRequest) =>
    (await httpClient.post<GameSession>(base, request)).data,
  get: async (sessionId: string) =>
    (await httpClient.get<GameSession>(`${base}/${sessionId}`)).data,
  /** Resolves to null when the player has no unfinished session (the API answers 404). */
  active: async (): Promise<GameSession | null> => {
    const response = await httpClient.get<GameSession>(`${base}/active`, {
      validateStatus: (s) => s === 200 || s === 404,
    })
    return response.status === 200 ? response.data : null
  },
  timeout: async (sessionId: string) =>
    (await httpClient.post<TimeoutResponse>(`${base}/${sessionId}/round/timeout`)).data,
  abandon: async (sessionId: string) => {
    await httpClient.post(`${base}/${sessionId}/abandon`)
  },
}
