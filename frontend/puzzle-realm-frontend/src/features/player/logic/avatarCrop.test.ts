import { describe, expect, it } from 'vitest'
import { clampOffset, clampZoom, coverScale, sourceRect } from './avatarCrop'

describe('avatar crop geometry', () => {
  it('covers the viewport with the shorter side', () => {
    expect(coverScale(800, 400, 200)).toBe(0.5)
    expect(coverScale(300, 900, 300)).toBe(1)
  })

  it('shows the centred square of a landscape image at zoom 1', () => {
    expect(sourceRect({ x: 0, y: 0 }, 800, 400, 200, 1)).toEqual({ sx: 200, sy: 0, size: 400 })
  })

  it('shrinks the source region as the player zooms in', () => {
    expect(sourceRect({ x: 0, y: 0 }, 400, 400, 200, 2)).toEqual({ sx: 100, sy: 100, size: 200 })
  })

  it('never lets the image leave empty space inside the viewport', () => {
    // A square image at zoom 1 has no slack, so any drag is cancelled.
    expect(clampOffset({ x: 90, y: -90 }, 400, 400, 200, 1)).toEqual({ x: 0, y: 0 })
    // At zoom 2 the image is 400px wide in a 200px viewport: 100px of slack each way.
    expect(clampOffset({ x: 500, y: -500 }, 400, 400, 200, 2)).toEqual({ x: 100, y: -100 })
    const rect = sourceRect({ x: 500, y: 500 }, 400, 400, 200, 2)
    expect(rect.sx).toBeGreaterThanOrEqual(0)
    expect(rect.sy).toBeGreaterThanOrEqual(0)
    expect(rect.sx + rect.size).toBeLessThanOrEqual(400)
  })

  it('keeps zoom within bounds', () => {
    expect(clampZoom(0.2)).toBe(1)
    expect(clampZoom(99)).toBe(4)
  })
})
