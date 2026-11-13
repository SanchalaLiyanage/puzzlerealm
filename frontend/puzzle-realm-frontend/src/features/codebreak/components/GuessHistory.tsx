import type { CodebreakGuess } from '../types'

function Pegs({ exact, misplaced }: { exact: number; misplaced: number }) {
  return (
    <div className="flex items-center gap-4 text-sm">
      <span className="flex items-center gap-1.5 text-gold-300" title="Right digit, right position">
        <span
          className="size-3 rounded-full bg-gold-400 shadow-[0_0_8px_rgba(245,185,66,0.7)]"
          aria-hidden="true"
        />
        <span aria-label={`${exact} exact`}>{exact}</span>
      </span>
      <span
        className="flex items-center gap-1.5 text-slate-200"
        title="Right digit, wrong position"
      >
        <span className="size-3 rounded-full border-2 border-slate-300" aria-hidden="true" />
        <span aria-label={`${misplaced} misplaced`}>{misplaced}</span>
      </span>
    </div>
  )
}

interface GuessHistoryProps {
  guesses: CodebreakGuess[]
  codeLength: number
  maxAttempts: number
}

/** Past guesses with exact / misplaced feedback, padded with empty rows for the attempts still available. */
export function GuessHistory({ guesses, codeLength, maxAttempts }: GuessHistoryProps) {
  const emptyRows = Math.max(0, maxAttempts - guesses.length)

  return (
    <section aria-labelledby="history-heading" className="glass rounded-3xl p-5 sm:p-6">
      <div className="flex items-center justify-between">
        <h2 id="history-heading" className="font-display text-lg font-bold text-white">
          Guess history
        </h2>
        <p className="flex items-center gap-4 text-xs text-slate-400">
          <span className="flex items-center gap-1.5">
            <span className="size-2.5 rounded-full bg-gold-400" aria-hidden="true" /> Exact
          </span>
          <span className="flex items-center gap-1.5">
            <span className="size-2.5 rounded-full border-2 border-slate-300" aria-hidden="true" />{' '}
            Misplaced
          </span>
        </p>
      </div>

      <ol className="mt-4 space-y-2" aria-label="Guesses so far">
        {guesses.map((guess) => (
          <li
            key={guess.requestId}
            data-testid="guess-row"
            className="flex items-center justify-between gap-3 rounded-2xl border border-white/10 bg-white/[0.04] px-4 py-3"
          >
            <span className="w-6 text-sm font-semibold text-slate-400">{guess.attemptNumber}</span>
            <span className="flex gap-1.5" aria-label={`Guess ${guess.guess}`}>
              {guess.guess.split('').map((digit, i) => (
                <span
                  key={i}
                  className="grid size-9 place-items-center rounded-lg bg-realm-950/80 font-display text-lg font-bold text-white ring-1 ring-white/10"
                >
                  {digit}
                </span>
              ))}
            </span>
            <Pegs exact={guess.exactMatches} misplaced={guess.misplacedMatches} />
          </li>
        ))}
        {Array.from({ length: emptyRows }, (_, i) => (
          <li
            key={`empty-${i}`}
            aria-hidden="true"
            className="flex items-center justify-between gap-3 rounded-2xl border border-dashed border-white/10 px-4 py-3"
          >
            <span className="w-6 text-sm text-slate-600">{guesses.length + i + 1}</span>
            <span className="flex gap-1.5">
              {Array.from({ length: codeLength }, (_, d) => (
                <span
                  key={d}
                  className="grid size-9 place-items-center rounded-lg bg-white/[0.03] text-slate-700"
                >
                  ·
                </span>
              ))}
            </span>
            <span className="w-14" />
          </li>
        ))}
      </ol>
    </section>
  )
}
