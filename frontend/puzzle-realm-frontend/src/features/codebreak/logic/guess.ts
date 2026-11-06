/** Client-side guess checks that mirror the backend rules (the server still validates everything). */
export function validateGuess(digits: string[], length: number): string | null {
  const entered = digits.filter(Boolean)
  if (entered.length < length) return `Enter all ${length} digits.`
  if (new Set(entered).size !== entered.length) return 'Each digit can be used only once.'
  return null
}

export function emptyDigits(length: number): string[] {
  return Array.from({ length }, () => '')
}
