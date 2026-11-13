import { describe, expect, it } from 'vitest'
import { emptyDigits, validateGuess } from './guess'
import { deriveDigitInsights, describeFeedback } from './deduce'
import type { CodebreakGuess } from '../types'

const g = (guess: string, exactMatches: number, misplacedMatches: number): CodebreakGuess => ({
  requestId: guess,
  guess,
  exactMatches,
  misplacedMatches,
  attemptNumber: 1,
  roundStatus: 'ACTIVE',
  createdAt: '',
  completion: null,
})

describe('deduction helpers', () => {
  it('eliminates digits of a 0/0 guess (the reported screenshot scenario)', () => {
    const insights = deriveDigitInsights([
      g('768', 0, 1),
      g('765', 0, 1),
      g('743', 0, 0),
      g('621', 0, 0),
    ])
    const out = insights.filter((i) => i.status === 'eliminated').map((i) => i.digit)
    expect(out).toEqual(['1', '2', '3', '4', '6', '7'])
  })
  it('marks every digit of a fully-matching guess as in the code', () => {
    const insights = deriveDigitInsights([g('012', 0, 3)])
    expect(insights.filter((i) => i.status === 'in-code').map((i) => i.digit)).toEqual([
      '0',
      '1',
      '2',
    ])
  })
  it('describes feedback in plain English', () => {
    expect(describeFeedback(0, 0, 3)).toMatch(/none/i)
    expect(describeFeedback(1, 2, 3)).toBe(
      '1 digit is correct and in the right place, 2 digits are in the code but in the wrong place.',
    )
    expect(describeFeedback(3, 0, 3)).toMatch(/cracked/i)
  })
})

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
