/** Mirrors com.puzzlerealm.backend.leaderboard.dto.LeaderboardResponse. Public player data only. */

export type LeaderboardGame = 'OVERALL' | 'CODEBREAK' | 'WORD_SCRAMBLE' | 'OCEAN_QUEST'
export type LeaderboardRange = 'DAILY' | 'WEEKLY' | 'MONTHLY' | 'ALL_TIME'

export interface LeaderboardEntry {
  /** Null when the player has no points in the selected window. */
  rank: number | null
  displayName: string
  avatarKey: string
  /** Present only when the player uploaded a picture; otherwise render the built-in avatarKey avatar. */
  avatarUrl?: string | null
  level: number
  totalPoints: number
  currentPlayer: boolean
}

export interface LeaderboardPage {
  game: LeaderboardGame
  range: LeaderboardRange
  page: number
  size: number
  totalPlayers: number
  totalPages: number
  entries: LeaderboardEntry[]
  topPlayer: LeaderboardEntry | null
  me: LeaderboardEntry
}

export interface LeaderboardQuery {
  game: LeaderboardGame
  range: LeaderboardRange
  page: number
  size: number
}

export const GAME_TABS: { value: LeaderboardGame; label: string }[] = [
  { value: 'OVERALL', label: 'Overall' },
  { value: 'CODEBREAK', label: 'Codebreak' },
  { value: 'WORD_SCRAMBLE', label: 'Word Scramble' },
  { value: 'OCEAN_QUEST', label: 'Ocean Quest' },
]

export const RANGE_OPTIONS: { value: LeaderboardRange; label: string }[] = [
  { value: 'DAILY', label: 'Today' },
  { value: 'WEEKLY', label: 'This Week' },
  { value: 'MONTHLY', label: 'This Month' },
  { value: 'ALL_TIME', label: 'All Time' },
]
