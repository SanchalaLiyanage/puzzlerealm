/** Parses the fish-count field. The server re-validates everything; this only spares an obviously bad round trip. */
export function parseFishCount(raw: string): { value: number | null; message: string | null } {
  const text = raw.trim()
  if (text === '') return { value: null, message: 'Enter how many fish you counted.' }
  if (!/^\d{1,3}$/.test(text))
    return { value: null, message: 'Use a whole number between 0 and 999.' }
  return { value: Number(text), message: null }
}

/** Share of the challenge clock still left, 0..1, for the progress bar. Display only; the backend owns the deadline. */
export function clockFraction(issuedAt: string, deadlineAt: string, remainingMs: number): number {
  const total = Date.parse(deadlineAt) - Date.parse(issuedAt)
  if (!(total > 0)) return 0
  return Math.max(0, Math.min(1, remainingMs / total))
}
