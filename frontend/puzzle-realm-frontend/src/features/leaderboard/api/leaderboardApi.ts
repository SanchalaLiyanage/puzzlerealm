import { httpClient } from '../../../api/httpClient'
import type { LeaderboardPage, LeaderboardQuery } from '../types'

export const leaderboardApi = {
  /** Rankings are aggregated and paged on the server; the caller is identified by the session, never by a parameter. */
  get: async (query: LeaderboardQuery) =>
    (await httpClient.get<LeaderboardPage>('/api/v1/leaderboard', { params: query })).data,
}
