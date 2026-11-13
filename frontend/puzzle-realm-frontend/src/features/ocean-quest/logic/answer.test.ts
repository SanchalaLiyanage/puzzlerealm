import { describe, expect, it } from 'vitest'
import { clockFraction, parseFishCount } from './answer'

describe('parseFishCount', () => {
  it('accepts whole numbers up to three digits', () => {
    expect(parseFishCount(' 7 ')).toEqual({ value: 7, message: null })
    expect(parseFishCount('0').value).toBe(0)
    expect(parseFishCount('999').value).toBe(999)
  })
  it('rejects empty, fractional, negative and oversized input', () => {
    for (const bad of ['', '  ', '1.5', '-2', 'x', '1000'])
      expect(parseFishCount(bad).value).toBeNull()
    expect(parseFishCount('').message).toMatch(/enter how many/i)
  })
})

describe('clockFraction', () => {
  it('is the share of the window that remains, clamped to 0..1', () => {
    expect(clockFraction('2030-01-01T00:00:00Z', '2030-01-01T00:00:40Z', 10_000)).toBe(0.25)
    expect(clockFraction('2030-01-01T00:00:00Z', '2030-01-01T00:00:40Z', 90_000)).toBe(1)
    expect(clockFraction('2030-01-01T00:00:00Z', '2030-01-01T00:00:40Z', -5)).toBe(0)
    expect(clockFraction('2030-01-01T00:00:40Z', '2030-01-01T00:00:00Z', 1000)).toBe(0)
  })
})
