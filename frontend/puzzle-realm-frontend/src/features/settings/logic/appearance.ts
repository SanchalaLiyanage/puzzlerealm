import type { Preferences, TextSize } from '../types'

/** Root font sizes in px. MEDIUM equals the app's built-in default (14px), so players who never opened Settings see no change. */
export const TEXT_SIZE_PX: Record<TextSize, number> = { SMALL: 13, MEDIUM: 14, LARGE: 16 }

/**
 * Applies the appearance preferences to the document. Text scales through the root font size (everything is in rem),
 * and reduced motion through a data attribute that the stylesheet honours in addition to the OS-level setting.
 */
export function applyAppearance(
  appearance: Preferences['appearance'],
  root: HTMLElement = document.documentElement,
) {
  root.style.fontSize = `${TEXT_SIZE_PX[appearance.textSize]}px`
  if (appearance.reducedMotion) root.setAttribute('data-reduced-motion', 'true')
  else root.removeAttribute('data-reduced-motion')
}

export function clearAppearance(root: HTMLElement = document.documentElement) {
  root.style.removeProperty('font-size')
  root.removeAttribute('data-reduced-motion')
}
