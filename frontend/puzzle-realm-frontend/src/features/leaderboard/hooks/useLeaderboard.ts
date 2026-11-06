import { keepPreviousData, useQuery } from '@tanstack/react-query'
import { leaderboardApi } from '../api/leaderboardApi'
import type { LeaderboardQuery } from '../types'

/** Scores arrive through asynchronous events, so always refetch on mount; keep the old page visible while switching filters. */
export function useLeaderboard(query: LeaderboardQuery) {
  return useQuery({
    queryKey: ['leaderboard', query.game, query.range, query.page, query.size],
    queryFn: () => leaderboardApi.get(query),
    placeholderData: keepPreviousData,
    staleTime: 0,
    refetchOnMount: 'always',
  })
}
