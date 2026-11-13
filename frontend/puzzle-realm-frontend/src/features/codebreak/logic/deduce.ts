import type { CodebreakGuess } from '../types'

export type DigitStatus = 'unknown' | 'eliminated' | 'in-code'

export interface DigitInsight {
  digit: string
  status: DigitStatus
}

/**
 * Derives what is *logically certain* from the guess history, without ever leaking the secret:
 *  - a guess scoring 0 exact / 0 misplaced rules out every digit it contains;
 *  - a guess whose exact+misplaced total equals its length proves all its digits are in the code.
 * Everything else stays 'unknown' (the player can still reason about it).
 */
export function deriveDigitInsights(guesses: CodebreakGuess[]): DigitInsight[] {
  const status = new Map<string, DigitStatus>()
  for (const g of guesses) {
    const total = g.exactMatches + g.misplacedMatches
    if (total === 0) g.guess.split('').forEach((d) => status.set(d, 'eliminated'))
    else if (total === g.guess.length) g.guess.split('').forEach((d) => status.set(d, 'in-code'))
  }
  return Array.from({ length: 10 }, (_, i) => {
    const digit = String(i)
    return { digit, status: status.get(digit) ?? 'unknown' }
  })
}

/** Plain-English summary of a guess result. */
export function describeFeedback(exact: number, misplaced: number, codeLength: number): string {
  if (exact === codeLength) return 'Code cracked!'
  if (exact === 0 && misplaced === 0) return 'None of these digits are in the code.'
  const parts: string[] = []
  if (exact > 0)
    parts.push(`${exact} ${exact === 1 ? 'digit is' : 'digits are'} correct and in the right place`)
  if (misplaced > 0)
    parts.push(
      `${misplaced} ${misplaced === 1 ? 'digit is' : 'digits are'} in the code but in the wrong place`,
    )
  return `${parts.join(', ')}.`
}
