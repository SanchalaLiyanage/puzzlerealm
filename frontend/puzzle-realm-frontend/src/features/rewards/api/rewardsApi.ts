import { httpClient } from '../../../api/httpClient'
import type { RewardsOverview } from '../types'

export const rewardsApi = {
  /** The caller is identified by the session cookie, never by a parameter, so a player can only ever see their own wallet. */
  overview: async () => (await httpClient.get<RewardsOverview>('/api/v1/rewards')).data,
  /** Spends points server-side (the balance check lives there) and returns the refreshed overview. */
  redeem: async (rewardCode: string) =>
    (await httpClient.post<RewardsOverview>('/api/v1/rewards/redemptions', { rewardCode })).data,
}
