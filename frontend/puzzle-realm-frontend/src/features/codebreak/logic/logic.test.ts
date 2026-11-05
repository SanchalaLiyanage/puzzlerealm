import { describe, expect, it } from 'vitest'
import { emptyDigits, validateGuess } from './guess'

describe('validateGuess', () => {
  it('requires every digit', () => {
    expect(validateGuess(['1', '2', ''], 3)).toMatch(/all 3 digits/)
  })
  it('rejects repeated digits', () => {
    expect(validateGuess(['1', '2', '1'], 3)).toMatch(/only once/)
  })
  it('accepts unique digits including a leading zero', () => {
    expect(validateGuess(['0', '1', '2', '3'], 4)).toBeNull()
  })
  it('creates blank inputs', () => {
    expect(emptyDigits(5)).toEqual(['', '', '', '', ''])
  })
})
