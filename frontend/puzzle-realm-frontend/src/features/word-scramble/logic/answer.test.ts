import { describe, expect, it } from 'vitest'
import { constrainToPool, sanitizeAnswer, tilesFor, validateAnswer } from './answer'

describe('sanitizeAnswer', () => {
  it('lower-cases and drops everything except letters', () => {
    expect(sanitizeAnswer(' Ki-T3e! ')).toBe('kite')
  })
})

describe('constrainToPool', () => {
  it('keeps only letters that exist in the scramble, respecting duplicates', () => {
    expect(constrainToPool('bannnaa', 'nanaba')).toBe('bannaa')
    expect(constrainToPool('zzz', 'abc')).toBe('')
  })
  it('never exceeds the word length', () => {
    expect(constrainToPool('abcdef', 'abc')).toBe('abc')
  })
  it('allows each repeated letter exactly as often as it appears', () => {
    expect(constrainToPool('ooo', 'bolalon')).toBe('oo')
  })
})

describe('tilesFor', () => {
  it('marks consumed tiles, using the first free tile for duplicate letters', () => {
    const tiles = tilesFor('lolab', 'lo')
    expect(tiles.map((t) => t.used)).toEqual([true, true, false, false, false])
  })
  it('leaves every tile free for an empty answer', () => {
    expect(tilesFor('abc', '').every((t) => !t.used)).toBe(true)
  })
})

describe('validateAnswer', () => {
  it('requires the full word length', () => {
    expect(validateAnswer('ab', 4)).toMatch(/all 4 letters/)
    expect(validateAnswer('abcd', 4)).toBeNull()
  })
})
