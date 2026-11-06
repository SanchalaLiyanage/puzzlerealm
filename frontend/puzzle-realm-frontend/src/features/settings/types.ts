/** Mirrors the backend SettingsDtos contract. Groups match the sections of the page. */
export type TextSize = 'SMALL' | 'MEDIUM' | 'LARGE'
export type DifficultyPreference = 'EASY' | 'MEDIUM' | 'HARD'

export interface Preferences {
  appearance: { textSize: TextSize; reducedMotion: boolean }
  gameplay: { preferredDifficulty: DifficultyPreference }
  notifications: { rewardAlerts: boolean; leaderboardAlerts: boolean; weeklyDigest: boolean }
  privacy: { showOnLeaderboard: boolean }
}

/** What the server returns: the preferences plus when they were last saved (null until the first save). */
export interface PlayerSettings extends Preferences {
  updatedAt: string | null
}

export interface ChangePasswordRequest {
  currentPassword: string
  newPassword: string
}

export const DEFAULT_PREFERENCES: Preferences = {
  appearance: { textSize: 'MEDIUM', reducedMotion: false },
  gameplay: { preferredDifficulty: 'EASY' },
  notifications: { rewardAlerts: true, leaderboardAlerts: true, weeklyDigest: false },
  privacy: { showOnLeaderboard: true },
}

export const AVATARS = [
  { key: 'default', label: 'Gold' },
  { key: 'coral', label: 'Coral' },
  { key: 'ocean', label: 'Ocean' },
  { key: 'star', label: 'Star' },
] as const

export const DISPLAY_NAME_MIN = 3
export const DISPLAY_NAME_MAX = 32
export const PASSWORD_MIN = 12
export const PASSWORD_MAX = 72
