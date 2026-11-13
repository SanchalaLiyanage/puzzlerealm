import type { AuthUser } from '../../auth/types'
import type { PlayerIdentity } from '../../player/api/playerApi'
import type { PlayerSettings } from '../types'

export interface DataExport {
  exportedAt: string
  account: { username: string; email: string; role: AuthUser['role'] }
  profile: { displayName: string; avatarKey?: string; level?: number; experiencePoints?: number }
  settings: PlayerSettings | null
}

/** Everything the app holds about the signed-in player that is visible to them. Never includes credentials. */
export function buildDataExport(
  user: AuthUser,
  profile: PlayerIdentity | undefined,
  settings: PlayerSettings | undefined,
  now: Date = new Date(),
): DataExport {
  return {
    exportedAt: now.toISOString(),
    account: { username: user.username, email: user.email, role: user.role },
    profile: {
      displayName: profile?.displayName ?? user.displayName,
      avatarKey: profile?.avatarKey,
      level: profile?.level,
      experiencePoints: profile?.experiencePoints,
    },
    settings: settings ?? null,
  }
}

export function exportFileName(username: string, now: Date = new Date()): string {
  return `puzzle-realm-${username}-${now.toISOString().slice(0, 10)}.json`
}

/** Hands the browser a file to save; nothing is sent to a server. */
export function downloadJson(data: unknown, fileName: string) {
  const url = URL.createObjectURL(
    new Blob([JSON.stringify(data, null, 2)], { type: 'application/json' }),
  )
  const link = document.createElement('a')
  link.href = url
  link.download = fileName
  document.body.append(link)
  link.click()
  link.remove()
  URL.revokeObjectURL(url)
}
