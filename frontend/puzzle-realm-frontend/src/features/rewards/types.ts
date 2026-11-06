/** Mirrors the backend RewardsDtos contract. Everything the page needs arrives in one overview. */
export interface RewardsOverview {
  summary: RewardsSummary
  catalog: CatalogItem[]
  redemptions: Redemption[]
  achievements: Achievement[]
}

export interface RewardsSummary {
  availablePoints: number
  lifetimePoints: number
  rewardsClaimed: number
  achievementsUnlocked: number
  achievementsTotal: number
  /** Cheapest reward the player cannot afford yet; null when everything purchasable is affordable. */
  nextReward: NextReward | null
}

export interface NextReward {
  code: string
  name: string
  cost: number
  pointsNeeded: number
}

export interface CatalogItem {
  code: string
  name: string
  description: string
  icon: string
  cost: number
  affordable: boolean
  limitReached: boolean
  owned: number
}

export interface Redemption {
  id: string
  code: string
  name: string
  icon: string
  cost: number
  redeemedAt: string
}

export interface Achievement {
  code: string
  title: string
  description: string
  icon: string
  unlocked: boolean
  unlockedAt: string | null
  progress: number
  target: number
}

export type RewardTab = 'store' | 'mine' | 'achievements'
export type StoreFilter = 'ALL' | 'AFFORDABLE' | 'LOCKED'

export const REWARD_TABS: { value: RewardTab; label: string }[] = [
  { value: 'store', label: 'Reward Store' },
  { value: 'mine', label: 'My Rewards' },
  { value: 'achievements', label: 'Achievements' },
]

export const STORE_FILTERS: { value: StoreFilter; label: string }[] = [
  { value: 'ALL', label: 'All Rewards' },
  { value: 'AFFORDABLE', label: 'Affordable' },
  { value: 'LOCKED', label: 'Not yet affordable' },
]
