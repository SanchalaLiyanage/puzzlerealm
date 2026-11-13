import { httpClient } from '../../../api/httpClient'
import type { CodebreakGuess, CodebreakGuessRequest, CodebreakRound } from '../types'

const base = (sessionId: string) => `/api/v1/codebreak/sessions/${sessionId}`

export const codebreakApi = {
  round: async (sessionId: string) =>
    (await httpClient.get<CodebreakRound>(`${base(sessionId)}/round`)).data,
  history: async (sessionId: string) =>
    (await httpClient.get<CodebreakGuess[]>(`${base(sessionId)}/guesses`)).data,
  submit: async (sessionId: string, request: CodebreakGuessRequest) =>
    (await httpClient.post<CodebreakGuess>(`${base(sessionId)}/guesses`, request)).data,
}
