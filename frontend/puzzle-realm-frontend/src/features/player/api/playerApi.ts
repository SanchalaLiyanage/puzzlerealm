import { httpClient } from '../../../api/httpClient'

export interface PlayerIdentity {
  playerId: string
  username: string
  displayName: string
  avatarKey: string
  level: number
  experiencePoints: number
}

export const playerApi = {
  me: async () => (await httpClient.get<PlayerIdentity>('/api/v1/players/me')).data,
  /** Updates only the signed-in player's own identity; the server ignores any other target. */
  updateProfile: async (request: { displayName: string; avatarKey: string }) => (await httpClient.patch<PlayerIdentity>('/api/v1/players/me', request)).data,
}

export interface GameStatistics {
  gameType: 'CODEBREAK' | 'WORD_SCRAMBLE' | 'FISH_RESCUE'
  gamesPlayed: number
  gamesWon: number
  gamesLost: number
  /** Percentage 0-100, absent until a game has finished. */
  winRate?: number
  totalScore: number
  bestScore: number
}

export interface PlayerStatistics extends Omit<GameStatistics, 'gameType'> {
  byGame: GameStatistics[]
}

export const statisticsApi = {
  /** Read model built asynchronously from domain events, so it can trail a just-finished game by a few seconds. */
  mine: async () => (await httpClient.get<PlayerStatistics>('/api/v1/players/me/statistics')).data,
}
