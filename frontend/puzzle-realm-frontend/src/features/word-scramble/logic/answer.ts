/** Client-side answer helpers. They only guide input; the server validates and judges every answer. */

/** Keeps letters only, lower-cased. */
export function sanitizeAnswer(raw: string): string {
  return raw.toLowerCase().replace(/[^a-z]/g, '')
}

/**
 * Appends as many of `typed` as the scrambled pool still allows (respecting duplicate letters)
 * and never grows past the word length, so the player cannot type letters that are not in the puzzle.
 */
export function constrainToPool(typed: string, scrambled: string): string {
  const remaining = new Map<string, number>()
  for (const letter of scrambled.toLowerCase())
    remaining.set(letter, (remaining.get(letter) ?? 0) + 1)
  let result = ''
  for (const letter of sanitizeAnswer(typed)) {
    const left = remaining.get(letter) ?? 0
    if (left > 0 && result.length < scrambled.length) {
      result += letter
      remaining.set(letter, left - 1)
    }
  }
  return result
}

export interface Tile {
  index: number
  letter: string
  used: boolean
}

/** Marks which scrambled tiles the current answer has consumed (duplicate letters consume the first free tile). */
export function tilesFor(scrambled: string, answer: string): Tile[] {
  const used = new Map<string, number>()
  for (const letter of answer) used.set(letter, (used.get(letter) ?? 0) + 1)
  return scrambled
    .toLowerCase()
    .split('')
    .map((letter, index) => {
      const left = used.get(letter) ?? 0
      if (left > 0) {
        used.set(letter, left - 1)
        return { index, letter, used: true }
      }
      return { index, letter, used: false }
    })
}

export function validateAnswer(answer: string, length: number): string | null {
  if (answer.length < length) return `Use all ${length} letters.`
  return null
}
