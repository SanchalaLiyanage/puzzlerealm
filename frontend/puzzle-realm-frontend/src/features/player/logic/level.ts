/** Mirrors PlayerProfile.XP_PER_LEVEL on the backend: level = floor(xp / 500) + 1. */
export const XP_PER_LEVEL = 500

export interface LevelProgress {
  /** XP earned inside the current level. */
  into: number
  /** XP the current level spans. */
  span: number
  remaining: number
  /** 0 to 1. */
  fraction: number
}

export function levelProgress(experiencePoints: number): LevelProgress {
  const xp = Math.max(0, experiencePoints)
  const into = xp % XP_PER_LEVEL
  return { into, span: XP_PER_LEVEL, remaining: XP_PER_LEVEL - into, fraction: into / XP_PER_LEVEL }
}
