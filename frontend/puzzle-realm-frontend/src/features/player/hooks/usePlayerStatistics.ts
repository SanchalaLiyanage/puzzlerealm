import { useQuery } from '@tanstack/react-query'
import { useAuth } from '../../auth/hooks/useAuth'
import { statisticsApi } from '../api/playerApi'

export const statisticsQueryKey = ['player', 'statistics'] as const

/** Win/loss figures for the signed-in player. Refetched on mount because results arrive via asynchronous events. */
export function usePlayerStatistics() {
  const { data: user } = useAuth()
  return useQuery({
    queryKey: statisticsQueryKey,
    queryFn: statisticsApi.mine,
    enabled: Boolean(user),
    staleTime: 0,
    refetchOnMount: 'always',
  })
}
