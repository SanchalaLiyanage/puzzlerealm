import { useEffect, useState } from 'react'

/**
 * Milliseconds remaining until a server deadline. The offset (server time minus client time,
 * captured when the deadline was fetched) keeps the display honest on skewed clocks.
 * This is display only: the backend enforces the real deadline.
 */
export function useCountdown(
  deadlineAt: string | undefined,
  clockOffsetMs = 0,
  tickMs = 250,
): number {
  const [now, setNow] = useState(() => Date.now())

  useEffect(() => {
    if (!deadlineAt) return
    const id = window.setInterval(() => setNow(Date.now()), tickMs)
    return () => window.clearInterval(id)
  }, [deadlineAt, tickMs])

  if (!deadlineAt) return 0
  return Math.max(0, Date.parse(deadlineAt) - (now + clockOffsetMs))
}
