import { deriveDigitInsights } from '../logic/deduce'
import type { CodebreakGuess } from '../types'

const styles = {
  unknown: 'border-white/15 bg-white/[0.04] text-slate-200',
  eliminated: 'border-rose-400/30 bg-rose-400/10 text-slate-500 line-through',
  'in-code': 'border-gold-400/60 bg-gold-400/15 text-gold-300',
} as const

const labels = {
  unknown: 'not yet known',
  eliminated: 'not in the code',
  'in-code': 'in the code',
} as const

/** Auto-updating digit board: only shows facts that follow with certainty from earlier feedback. */
export function DigitTracker({ guesses }: { guesses: CodebreakGuess[] }) {
  const insights = deriveDigitInsights(guesses)
  return (
    <section aria-labelledby="tracker-heading" className="glass mt-6 rounded-3xl p-5 sm:p-6">
      <h2 id="tracker-heading" className="font-display text-lg font-bold text-white">
        Digit tracker
      </h2>
      <p className="mt-1 text-xs text-slate-400">
        Digits are crossed out automatically when a guess proves they are not in the code.
      </p>
      <ul className="mt-4 grid grid-cols-5 gap-2 sm:grid-cols-10" aria-label="Digit status">
        {insights.map(({ digit, status }) => (
          <li
            key={digit}
            aria-label={`${digit}: ${labels[status]}`}
            data-status={status}
            className={`grid h-11 place-items-center rounded-xl border font-display text-lg font-bold transition ${styles[status]}`}
          >
            {digit}
          </li>
        ))}
      </ul>
    </section>
  )
}
