import { useEffect } from 'react'
import { useSettings } from '../hooks/useSettings'
import { applyAppearance, clearAppearance } from '../logic/appearance'

/**
 * Applies the saved text size and motion preference app-wide. Mounted once in the signed-in shell, so the choice holds
 * on every page, and removed again on sign-out so the next visitor on a shared device gets the defaults.
 */
export function AppearanceEffects() {
  const { data } = useSettings()
  const textSize = data?.appearance.textSize
  const reducedMotion = data?.appearance.reducedMotion

  useEffect(() => {
    if (!textSize || reducedMotion === undefined) return
    applyAppearance({ textSize, reducedMotion })
  }, [textSize, reducedMotion])

  useEffect(() => clearAppearance, [])
  return null
}
