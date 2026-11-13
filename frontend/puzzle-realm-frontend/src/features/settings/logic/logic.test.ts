import { describe, expect, it } from 'vitest'
import { DEFAULT_PREFERENCES } from '../types'
import { applyAppearance, clearAppearance, TEXT_SIZE_PX } from './appearance'
import { buildDataExport, exportFileName } from './exportData'
import {
  passwordStrength,
  samePreferences,
  validateDisplayName,
  validatePasswordForm,
} from './validation'

describe('validateDisplayName', () => {
  it('trims before measuring and accepts 3 to 32 characters', () => {
    expect(validateDisplayName('  ab  ')).toMatch(/at least 3/i)
    expect(validateDisplayName('abc')).toBeNull()
    expect(validateDisplayName('x'.repeat(32))).toBeNull()
    expect(validateDisplayName('x'.repeat(33))).toMatch(/at most 32/i)
  })
})

describe('validatePasswordForm', () => {
  it('requires every field, the minimum length and a matching confirmation', () => {
    expect(validatePasswordForm({ current: '', next: 'short', confirm: 'nope' })).toEqual({
      current: 'Enter your current password.',
      next: 'Use at least 12 characters.',
      confirm: 'The passwords do not match.',
    })
  })

  it('rejects reusing the current password', () => {
    const errors = validatePasswordForm({
      current: 'same-password-1',
      next: 'same-password-1',
      confirm: 'same-password-1',
    })
    expect(errors.next).toMatch(/different/i)
  })

  it('accepts a valid form', () => {
    expect(
      validatePasswordForm({
        current: 'old-password-1',
        next: 'brand-new-pass-1',
        confirm: 'brand-new-pass-1',
      }),
    ).toEqual({})
  })
})

describe('passwordStrength', () => {
  it('grades by length first, then variety', () => {
    expect(passwordStrength('short').level).toBe(0)
    expect(passwordStrength('alllowercase').label).toBe('Weak')
    expect(passwordStrength('lowercaseUPPER').label).toBe('Fair')
    expect(passwordStrength('Mixed-Case-1x').label).toBe('Good')
    expect(passwordStrength('A-much-better-pass-1!').label).toBe('Strong')
  })
})

describe('samePreferences', () => {
  it('compares every field', () => {
    expect(samePreferences(DEFAULT_PREFERENCES, structuredClone(DEFAULT_PREFERENCES))).toBe(true)
    const changed = structuredClone(DEFAULT_PREFERENCES)
    changed.privacy.showOnLeaderboard = false
    expect(samePreferences(DEFAULT_PREFERENCES, changed)).toBe(false)
  })
})

describe('appearance', () => {
  it('maps text size to a root font size and toggles the reduced-motion flag', () => {
    const root = document.createElement('html')
    applyAppearance({ textSize: 'LARGE', reducedMotion: true }, root)
    expect(root.style.fontSize).toBe(`${TEXT_SIZE_PX.LARGE}px`)
    expect(root.getAttribute('data-reduced-motion')).toBe('true')
    applyAppearance({ textSize: 'SMALL', reducedMotion: false }, root)
    expect(root.style.fontSize).toBe('13px')
    expect(root.hasAttribute('data-reduced-motion')).toBe(false)
    clearAppearance(root)
    expect(root.style.fontSize).toBe('')
  })

  it('MEDIUM matches the stylesheet default so unsaved players see no change', () => {
    expect(TEXT_SIZE_PX.MEDIUM).toBe(14)
  })
})

describe('data export', () => {
  const user = {
    userId: 'u',
    username: 'sam',
    email: 'sam@example.com',
    playerId: 'p',
    displayName: 'Sam',
    role: 'PLAYER' as const,
  }

  it('contains account, profile and settings but no credentials', () => {
    const now = new Date('2026-06-10T08:00:00Z')
    const data = buildDataExport(
      user,
      {
        playerId: 'p',
        username: 'sam',
        displayName: 'Captain',
        avatarKey: 'ocean',
        level: 2,
        experiencePoints: 600,
      },
      { ...DEFAULT_PREFERENCES, updatedAt: null },
      now,
    )
    expect(data.exportedAt).toBe('2026-06-10T08:00:00.000Z')
    expect(data.profile).toMatchObject({ displayName: 'Captain', avatarKey: 'ocean', level: 2 })
    expect(JSON.stringify(data)).not.toMatch(/password|hash/i)
    expect(exportFileName('sam', now)).toBe('puzzle-realm-sam-2026-06-10.json')
  })

  it('falls back to the account display name while the profile is still loading', () => {
    expect(buildDataExport(user, undefined, undefined).profile.displayName).toBe('Sam')
  })
})
