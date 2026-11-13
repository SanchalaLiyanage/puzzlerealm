import { Delete, Eraser, Send } from 'lucide-react'
import { useRef, useState, type FormEvent } from 'react'
import { toApiError } from '../../../api/httpClient'
import { buttonStyles } from '../../../components/ui/buttonStyles'
import { ErrorMessage } from '../../../components/ui/ErrorMessage'
import { LoadingSpinner } from '../../../components/ui/LoadingSpinner'
import { constrainToPool, tilesFor, validateAnswer } from '../logic/answer'
import type { WordScrambleAnswerRequest, WordScrambleAttempt } from '../types'

interface AnswerPanelProps {
  scrambledLetters: string
  attemptsLeft: number
  isSubmitting: boolean
  submitError: unknown
  lastAttempt?: WordScrambleAttempt
  onSubmit: (request: WordScrambleAnswerRequest) => Promise<unknown>
}

/**
 * Letter tiles plus a text field that share one piece of state (the typed answer). The answer is sent with a
 * stable requestId so a retry after a network failure is idempotent on the server.
 */
export function AnswerPanel({
  scrambledLetters,
  attemptsLeft,
  isSubmitting,
  submitError,
  lastAttempt,
  onSubmit,
}: AnswerPanelProps) {
  const [answer, setAnswer] = useState('')
  const [localError, setLocalError] = useState<string | null>(null)
  const pending = useRef<{ answer: string; requestId: string } | null>(null)
  const input = useRef<HTMLInputElement>(null)
  const length = scrambledLetters.length
  const tiles = tilesFor(scrambledLetters, answer)

  const change = (next: string) => {
    setAnswer(constrainToPool(next, scrambledLetters))
    setLocalError(null)
  }

  const handleSubmit = async (event?: FormEvent) => {
    event?.preventDefault()
    if (isSubmitting) return
    const problem = validateAnswer(answer, length)
    setLocalError(problem)
    if (problem) return

    if (pending.current?.answer !== answer)
      pending.current = { answer, requestId: crypto.randomUUID() }
    try {
      await onSubmit({ requestId: pending.current.requestId, answer })
      pending.current = null
      setAnswer('')
    } catch {
      // Surfaced through submitError; keep the typed answer so the player can retry.
    }
  }

  const apiMessage = submitError ? answerError(submitError, length) : null

  return (
    <section aria-labelledby="answer-heading" className="glass rounded-3xl p-6 sm:p-8">
      <h2 id="answer-heading" className="text-center font-display text-xl font-bold text-white">
        Unscramble the letters
      </h2>
      <p className="mt-1 text-center text-sm text-slate-300">
        Tap the tiles or type your answer. It uses all {length} letters.
      </p>

      <ul aria-label="Scrambled letters" className="mt-6 flex flex-wrap justify-center gap-2.5">
        {tiles.map((tile) => (
          <li key={tile.index}>
            <button
              type="button"
              disabled={tile.used || isSubmitting}
              aria-label={`Letter ${tile.letter.toUpperCase()}`}
              onClick={() => {
                change(answer + tile.letter)
                input.current?.focus()
              }}
              className={`grid size-12 place-items-center rounded-xl font-display text-2xl font-extrabold uppercase transition sm:size-14 ${
                tile.used
                  ? 'bg-white/5 text-slate-600 ring-1 ring-white/5'
                  : 'bg-gold-400 text-realm-950 shadow-[0_6px_0_0_rgba(168,115,10,0.9)] hover:-translate-y-0.5 active:translate-y-1 active:shadow-none'
              }`}
            >
              {tile.letter}
            </button>
          </li>
        ))}
      </ul>

      <form onSubmit={handleSubmit} className="mx-auto mt-6 max-w-md" noValidate>
        <label htmlFor="word-answer" className="sr-only">
          Your answer
        </label>
        <input
          id="word-answer"
          ref={input}
          value={answer}
          onChange={(e) => change(e.target.value)}
          disabled={isSubmitting}
          maxLength={length}
          autoComplete="off"
          autoCapitalize="none"
          autoCorrect="off"
          spellCheck={false}
          autoFocus
          placeholder={'·'.repeat(length)}
          aria-invalid={Boolean(localError)}
          aria-describedby="answer-help"
          className={`h-14 w-full rounded-2xl border bg-realm-950/70 text-center font-display text-3xl font-extrabold uppercase tracking-[0.3em] text-white placeholder:text-slate-700 focus:outline-none focus:ring-2 ${
            localError
              ? 'border-rose-400 focus:ring-rose-400/30'
              : 'border-white/25 focus:border-gold-400 focus:ring-gold-400/30'
          }`}
        />

        <div id="answer-help" className="mt-3 min-h-6 text-center">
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

        <div className="mt-3 flex flex-wrap items-center justify-center gap-3">
          <button
            type="button"
            onClick={() => change(answer.slice(0, -1))}
            disabled={!answer || isSubmitting}
            className={buttonStyles('ghost', 'md')}
            aria-label="Delete last letter"
          >
            <Delete className="size-4" aria-hidden="true" /> Undo
          </button>
          <button
            type="button"
            onClick={() => change('')}
            disabled={!answer || isSubmitting}
            className={buttonStyles('ghost', 'md')}
          >
            <Eraser className="size-4" aria-hidden="true" /> Clear
          </button>
          <button
            type="submit"
            disabled={isSubmitting}
            className={buttonStyles('primary', 'lg', 'min-w-44')}
          >
            {isSubmitting ? <LoadingSpinner /> : <Send className="size-4" aria-hidden="true" />}{' '}
            Submit answer
          </button>
        </div>
      </form>

      <p role="status" className="mt-4 min-h-5 text-center text-sm text-slate-300">
        {lastAttempt && !lastAttempt.correct
          ? `“${lastAttempt.submittedAnswer.toUpperCase()}” is not the word. ${attemptsLeft} ${attemptsLeft === 1 ? 'attempt' : 'attempts'} left.`
          : ''}
      </p>
    </section>
  )
}

function answerError(error: unknown, length: number) {
  const { status, message } = toApiError(error)
  if (status === 400) return `Enter ${length} letters (A to Z only).`
  if (status === 409) return 'This round has just ended. Updating…'
  if (status === undefined)
    return 'Cannot reach the server. Your answer was not lost, so try again.'
  return message
}
