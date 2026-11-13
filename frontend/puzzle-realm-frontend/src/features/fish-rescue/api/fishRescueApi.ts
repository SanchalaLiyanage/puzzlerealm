import { httpClient } from '../../../api/httpClient'
import type { RescueAnswerRequest, RescueChallenge, RescueResult } from '../types'

const base = '/api/v1/fish-rescue/challenges'

export const fishRescueApi = {
  start: async (gameSessionId: string) =>
    (await httpClient.post<RescueChallenge>(base, { gameSessionId })).data,
  get: async (challengeId: string) =>
    (await httpClient.get<RescueChallenge>(`${base}/${challengeId}`)).data,
  answer: async (challengeId: string, request: RescueAnswerRequest) =>
    (await httpClient.post<RescueResult>(`${base}/${challengeId}/answers`, request)).data,
}
