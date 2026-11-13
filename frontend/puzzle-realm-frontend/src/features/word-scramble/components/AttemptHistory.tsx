import { Check, X } from 'lucide-react'
import type { WordScrambleAttempt } from '../types'

interface AttemptHistoryProps {
  attempts: WordScrambleAttempt[]
  wordLength: number
  maxAttempts: number
}

/** Earlier answers with a clear correct / incorrect marker, padded with empty rows for attempts still available. */
export function AttemptHistory({ attempts, wordLength, maxAttempts }: AttemptHistoryProps) {
  const emptyRows = Math.max(0, maxAttempts - attempts.length)

  return (
    <section aria-labelledby="attempts-heading" className="glass rounded-3xl p-5 sm:p-6">
      <h2 id="attempts-heading" className="font-display text-lg font-bold text-white">
        Previous attempts
      </h2>

      <ol className="mt-4 space-y-2" aria-label="Answers so far">
        {attempts.map((attempt) => (
          <li
            key={attempt.requestId}
            data-testid="attempt-row"
            className="flex items-center justify-between gap-3 rounded-2xl border border-white/10 bg-white/[0.04] px-4 py-3"
          >
            <span className="w-6 text-sm font-semibold text-slate-400">
              {attempt.attemptNumber}
            </span>
            <span className="flex flex-wrap gap-1" aria-label={`Answer ${attempt.submittedAnswer}`}>
              {attempt.submittedAnswer.split('').map((letter, i) => (
                <span
                  key={i}
                  className="grid size-8 place-items-center rounded-lg bg-realm-950/80 font-display text-base font-bold uppercase text-white ring-1 ring-white/10"
                >
                  {letter}
                </span>
              ))}
            </span>
            {attempt.correct ? (
              <span className="flex items-center gap-1 text-sm font-semibold text-emerald-300">
                <Check className="size-4" aria-hidden="true" /> Correct
              </span>
            ) : (
              <span className="flex items-center gap-1 text-sm text-rose-300">
                <X className="size-4" aria-hidden="true" /> Not it
              </span>
            )}
          </li>
        ))}
        {Array.from({ length: emptyRows }, (_, i) => (
          <li
            key={`empty-${i}`}
            aria-hidden="true"
            className="flex items-center justify-between gap-3 rounded-2xl border border-dashed border-white/10 px-4 py-3"
          >
            <span className="w-6 text-sm text-slate-600">{attempts.length + i + 1}</span>
            <span className="flex flex-wrap gap-1">
              {Array.from({ length: wordLength }, (_, d) => (
                <span
                  key={d}
                  className="grid size-8 place-items-center rounded-lg bg-white/[0.03] text-slate-700"
                >
                  ·
                </span>
              ))}
            </span>
            <span className="w-16" />
          </li>
        ))}
      </ol>
    </section>
  )
}
