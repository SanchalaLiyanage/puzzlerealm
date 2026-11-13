import { describe, expect, it } from 'vitest'
import { MAX_SOURCE_BYTES, validateAvatarFile } from './avatarFile'
import { levelProgress } from './level'

describe('validateAvatarFile', () => {
  it('accepts the supported raster formats', () => {
    for (const type of ['image/jpeg', 'image/png', 'image/webp'])
      expect(validateAvatarFile({ type, size: 1000 })).toBeNull()
  })

  it('refuses scriptable or animated formats and other files', () => {
    for (const type of ['image/svg+xml', 'image/gif', 'application/pdf', ''])
      expect(validateAvatarFile({ type, size: 1000 })).toMatch(/JPEG, PNG or WebP/)
  })

  it('refuses very large sources', () => {
    expect(validateAvatarFile({ type: 'image/png', size: MAX_SOURCE_BYTES + 1 })).toMatch(
      /too large/,
    )
  })
})

describe('levelProgress', () => {
  it('derives progress inside the current level', () => {
    expect(levelProgress(0)).toMatchObject({ into: 0, remaining: 500, fraction: 0 })
    expect(levelProgress(1200)).toMatchObject({ into: 200, remaining: 300, fraction: 0.4 })
    expect(levelProgress(500)).toMatchObject({ into: 0, fraction: 0 })
  })
})
