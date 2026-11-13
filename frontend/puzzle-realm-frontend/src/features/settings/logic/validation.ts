import {
  DISPLAY_NAME_MAX,
  DISPLAY_NAME_MIN,
  PASSWORD_MAX,
  PASSWORD_MIN,
  type Preferences,
} from '../types'

/** Returns the reason a display name is unacceptable, or null. Mirrors the server rule (trimmed, 3-32 characters). */
export function validateDisplayName(value: string): string | null {
  const name = value.trim()
  if (name.length < DISPLAY_NAME_MIN) return `Use at least ${DISPLAY_NAME_MIN} characters.`
  if (name.length > DISPLAY_NAME_MAX) return `Use at most ${DISPLAY_NAME_MAX} characters.`
  return null
}

export interface PasswordForm {
  current: string
  next: string
  confirm: string
}

export type PasswordErrors = Partial<Record<keyof PasswordForm, string>>

/** Client-side checks only save a round trip; the server stays the authority (and rejects a wrong current password). */
export function validatePasswordForm({ current, next, confirm }: PasswordForm): PasswordErrors {
  const errors: PasswordErrors = {}
  if (!current) errors.current = 'Enter your current password.'
  if (next.length < PASSWORD_MIN) errors.next = `Use at least ${PASSWORD_MIN} characters.`
  else if (next.length > PASSWORD_MAX) errors.next = `Use at most ${PASSWORD_MAX} characters.`
  else if (current && next === current)
    errors.next = 'Choose a password different from your current one.'
  if (confirm !== next) errors.confirm = 'The passwords do not match.'
  return errors
}

export type StrengthLevel = 0 | 1 | 2 | 3 | 4

export interface PasswordStrength {
  level: StrengthLevel
  label: string
}

const LABELS = ['Too short', 'Weak', 'Fair', 'Good', 'Strong'] as const

/**
 * A simple, explainable strength estimate: length is what matters most, then variety. It only guides the player;
 * the sole hard rule is the minimum length, which the server enforces.
 */
export function passwordStrength(password: string): PasswordStrength {
  if (password.length < PASSWORD_MIN) return { level: 0, label: LABELS[0] }
  const variety = [/[a-z]/, /[A-Z]/, /\d/, /[^A-Za-z0-9]/].filter((rule) =>
    rule.test(password),
  ).length
  let score = variety >= 3 ? 2 : variety === 2 ? 1 : 0
  if (password.length >= 16) score += 1
  if (password.length >= 20 && variety >= 2) score += 1
  const level = Math.min(4, Math.max(1, score + 1)) as StrengthLevel
  return { level, label: LABELS[level] }
}

export function samePreferences(a: Preferences, b: Preferences): boolean {
  return (
    a.appearance.textSize === b.appearance.textSize &&
    a.appearance.reducedMotion === b.appearance.reducedMotion &&
    a.gameplay.preferredDifficulty === b.gameplay.preferredDifficulty &&
    a.notifications.rewardAlerts === b.notifications.rewardAlerts &&
    a.notifications.leaderboardAlerts === b.notifications.leaderboardAlerts &&
    a.notifications.weeklyDigest === b.notifications.weeklyDigest &&
    a.privacy.showOnLeaderboard === b.privacy.showOnLeaderboard
  )
}
