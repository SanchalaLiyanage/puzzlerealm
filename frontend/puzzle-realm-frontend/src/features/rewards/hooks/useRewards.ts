import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { rewardsApi } from '../api/rewardsApi'

export const rewardsQueryKey = ['rewards', 'overview'] as const

/** Points arrive through asynchronous events, so always refetch on mount instead of trusting a cached balance. */
export function useRewards() {
  return useQuery({
    queryKey: rewardsQueryKey,
    queryFn: rewardsApi.overview,
    staleTime: 0,
    refetchOnMount: 'always',
  })
}

/** The server returns the refreshed overview, so the cache is replaced directly with no extra round trip. */
export function useRedeemReward() {
  const client = useQueryClient()
  return useMutation({
    mutationFn: (rewardCode: string) => rewardsApi.redeem(rewardCode),
    onSuccess: (overview) => client.setQueryData(rewardsQueryKey, overview),
  })
}
