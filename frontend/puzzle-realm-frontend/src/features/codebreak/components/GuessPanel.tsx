import { Send } from 'lucide-react'
import { useRef, useState } from 'react'
import { toApiError } from '../../../api/httpClient'
import { buttonStyles } from '../../../components/ui/buttonStyles'
import { ErrorMessage } from '../../../components/ui/ErrorMessage'
import { LoadingSpinner } from '../../../components/ui/LoadingSpinner'
import { describeFeedback } from '../logic/deduce'
import { emptyDigits, validateGuess } from '../logic/guess'
import type { CodebreakGuess, CodebreakGuessRequest } from '../types'
import { CodeInput } from './CodeInput'

interface GuessPanelProps {
  codeLength: number
  attemptsLeft: number
  isSubmitting: boolean
  submitError: unknown
  lastGuess?: CodebreakGuess
  onSubmit: (request: CodebreakGuessRequest) => Promise<unknown>
}

/** Collects a guess, validates it locally and submits it with a stable requestId so retries are idempotent. */
export function GuessPanel({
  codeLength,
  attemptsLeft,
  isSubmitting,
  submitError,
  lastGuess,
  onSubmit,
}: GuessPanelProps) {
  const [digits, setDigits] = useState(() => emptyDigits(codeLength))
  const [localError, setLocalError] = useState<string | null>(null)
  const pending = useRef<{ guess: string; requestId: string } | null>(null)

  const handleSubmit = async () => {
    if (isSubmitting) return
    const problem = validateGuess(digits, codeLength)
    setLocalError(problem)
    if (problem) return

    const guess = digits.join('')
    // Re-sending the same guess after a network failure must reuse its requestId.
    if (pending.current?.guess !== guess)
      pending.current = { guess, requestId: crypto.randomUUID() }
    try {
      await onSubmit({ requestId: pending.current.requestId, guess })
      pending.current = null
      setDigits(emptyDigits(codeLength))
    } catch {
      // The error is surfaced through submitError; keep the digits so the player can retry.
    }
  }

  const apiMessage = submitError ? guessError(submitError, codeLength) : null

  return (
    <section aria-labelledby="guess-heading" className="glass rounded-3xl p-6 sm:p-8">
      <h2 id="guess-heading" className="text-center font-display text-xl font-bold text-white">
        Enter your guess
      </h2>
      <p className="mt-1 text-center text-sm text-slate-300">
        {codeLength} different digits. Leading zeros are allowed.
      </p>
      <p className="mx-auto mt-3 max-w-md rounded-xl border border-white/10 bg-white/[0.03] px-3 py-2 text-center text-xs text-slate-400">
        <span className="font-semibold text-gold-300">● Exact</span> = right digit, right place.{' '}
        <span className="font-semibold text-slate-200">○ Misplaced</span> = right digit, wrong
        place. Digits never repeat.
      </p>

      <div className="mt-6">
        <CodeInput
          digits={digits}
          onChange={(d) => {
            setDigits(d)
            setLocalError(null)
          }}
          onSubmit={handleSubmit}
          disabled={isSubmitting}
          invalid={Boolean(localError)}
        />
      </div>

      <div className="mx-auto mt-4 min-h-6 max-w-md text-center">
        {localError ? (
          <p role="alert" className="text-sm text-rose-300">
            {localError}
          </p>
        ) : null}
        {!localError && apiMessage ? <ErrorMessage message={apiMessage} /> : null}
        {!localError && !apiMessage && attemptsLeft === 1 ? (
          <p className="text-sm font-semibold text-gold-300">Last attempt: make it count!</p>
        ) : null}
      </div>

      <div className="mt-4 flex justify-center">
        <button
          type="button"
          onClick={handleSubmit}
          disabled={isSubmitting}
          className={buttonStyles('primary', 'lg', 'min-w-44')}
        >
          {isSubmitting ? <LoadingSpinner /> : <Send className="size-4" aria-hidden="true" />}{' '}
          Submit guess
        </button>
      </div>

      <p role="status" className="mt-4 min-h-5 text-center text-sm text-slate-300">
        {lastGuess
          ? `Last guess ${lastGuess.guess}: ${describeFeedback(lastGuess.exactMatches, lastGuess.misplacedMatches, codeLength)}`
          : ''}
      </p>
    </section>
  )
}

function guessError(error: unknown, length: number) {
  const { status, message } = toApiError(error)
  if (status === 400) return `Guess ${length} different digits.`
  if (status === 409) return 'This round has just ended. Updating…'
  if (status === undefined) return 'Cannot reach the server. Your guess was not lost, so try again.'
  return message
}
