import { httpClient } from '../../../api/httpClient'
import type {
  WordScrambleAnswerRequest,
  WordScrambleAnswerResult,
  WordScrambleAttempt,
  WordScrambleRound,
} from '../types'

const base = (sessionId: string) => `/api/v1/word-scramble/sessions/${sessionId}`

export const wordScrambleApi = {
//Get the current puzzle and round state
  round: async (sessionId: string) =>
    (await httpClient.get<WordScrambleRound>(`${base(sessionId)}/round`)).data,
    
    //Get the player’s attempt history
  attempts: async (sessionId: string) =>
    (await httpClient.get<WordScrambleAttempt[]>(`${base(sessionId)}/attempts`)).data,
    
    //Submit an answer
  submit: async (sessionId: string, request: WordScrambleAnswerRequest) =>
    (await httpClient.post<WordScrambleAnswerResult>(`${base(sessionId)}/answers`, request)).data,
}
