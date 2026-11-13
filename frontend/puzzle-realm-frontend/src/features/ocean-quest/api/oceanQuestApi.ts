import { httpClient } from '../../../api/httpClient'
import type {
  AnswerRequest,
  AnswerResult,
  HistoryEntry,
  LeaderboardEntry,
  Mission,
  Run,
  Stats,
} from '../types'

const base = '/api/v1/ocean-quest'

export const oceanQuestApi = {
  missions: async () => (await httpClient.get<Mission[]>(`${base}/missions`)).data,
  /** Starts a mission, or resumes the player's active run of it. */
  start: async (code: string) => (await httpClient.post<Run>(`${base}/missions/${code}/runs`)).data,
  run: async (runId: string) => (await httpClient.get<Run>(`${base}/runs/${runId}`)).data,
  /** Makes sure the run has a current challenge; the server fetches a Fish API picture only if needed. */
  challenge: async (runId: string) =>
    (await httpClient.post<Run>(`${base}/runs/${runId}/challenge`)).data,
  answer: async (runId: string, challengeId: string, request: AnswerRequest) =>
    (
      await httpClient.post<AnswerResult>(
        `${base}/runs/${runId}/challenges/${challengeId}/answers`,
        request,
      )
    ).data,
  abandon: async (runId: string) =>
    (await httpClient.post<Run>(`${base}/runs/${runId}/abandon`)).data,
  history: async (limit = 8) =>
    (await httpClient.get<HistoryEntry[]>(`${base}/runs`, { params: { limit } })).data,
  stats: async () => (await httpClient.get<Stats>(`${base}/stats`)).data,
  leaderboard: async (mission: string) =>
    (await httpClient.get<LeaderboardEntry[]>(`${base}/leaderboard`, { params: { mission } })).data,
}
