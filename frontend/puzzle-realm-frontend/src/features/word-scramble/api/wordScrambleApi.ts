import { httpClient } from '../../../api/httpClient'
import type {
  WordScrambleAnswerRequest,
  WordScrambleAnswerResult,
  WordScrambleAttempt,
  WordScrambleRound,
} from '../types'

const base = (sessionId: string) => `/api/v1/word-scramble/sessions/${sessionId}`

export const wordScrambleApi = {
  round: async (sessionId: string) =>
    (await httpClient.get<WordScrambleRound>(`${base(sessionId)}/round`)).data,
  attempts: async (sessionId: string) =>
    (await httpClient.get<WordScrambleAttempt[]>(`${base(sessionId)}/attempts`)).data,
  submit: async (sessionId: string, request: WordScrambleAnswerRequest) =>
    (await httpClient.post<WordScrambleAnswerResult>(`${base(sessionId)}/answers`, request)).data,
}
