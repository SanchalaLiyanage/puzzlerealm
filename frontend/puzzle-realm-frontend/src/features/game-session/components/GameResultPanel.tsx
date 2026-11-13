import { Frown, PartyPopper, RotateCcw } from 'lucide-react'
import type { ReactNode } from 'react'
import { Link } from 'react-router-dom'
import { buttonStyles } from '../../../components/ui/buttonStyles'

export interface ScoreBreakdown {
  baseScore: number
  attemptBonus: number
  timeBonus: number
  totalEarnedScore: number
}

interface GameResultPanelProps {
  outcome: 'won' | 'lost'
  winTitle: string
  winMessage: string
  lossMessage: string
  /** Scores come straight from the server's completion payload; the client never computes them. */
  completion?: ScoreBreakdown | null
  /** Extra content such as the revealed word. */
  children?: ReactNode
  onPlayAgain: () => void
  playAgainPending?: boolean
}

function Row({ label, value }: { label: string; value: number }) {
  return (
    <div className="flex justify-between text-sm">
      <dt className="text-slate-300">{label}</dt>
      <dd className="font-semibold tabular-nums text-white">+{value}</dd>
    </div>
  )
}

/** End-of-round screen shared by every puzzle: outcome, server-computed score breakdown and next actions. */
export function GameResultPanel({
  outcome,
  winTitle,
  winMessage,
  lossMessage,
  completion,
  children,
  onPlayAgain,
  playAgainPending,
}: GameResultPanelProps) {
  const won = outcome === 'won'
  const Icon = won ? PartyPopper : Frown

  return (
    <section
      aria-labelledby="result-heading"
      className={`glass rounded-3xl p-8 text-center ${won ? 'shadow-[0_0_60px_-10px_rgba(245,185,66,0.35)]' : ''}`}
    >
      <Icon
        className={`mx-auto size-12 ${won ? 'text-gold-400' : 'text-slate-400'}`}
        aria-hidden="true"
      />
      <h2 id="result-heading" className="mt-4 font-display text-3xl font-extrabold text-white">
        {won ? winTitle : 'Round over'}
      </h2>
      <p className="mt-2 text-slate-300">{won ? winMessage : lossMessage}</p>
      {children}

      {won && completion && (
        <dl className="mx-auto mt-6 max-w-xs space-y-2 rounded-2xl bg-realm-950/60 p-4">
          <Row label="Base score" value={completion.baseScore} />
          <Row label="Attempt bonus" value={completion.attemptBonus} />
          <Row label="Time bonus" value={completion.timeBonus} />
          <div className="flex justify-between border-t border-white/10 pt-2 font-display text-lg font-bold">
            <dt className="text-gold-300">Total earned</dt>
            <dd className="tabular-nums text-gold-300">{completion.totalEarnedScore}</dd>
          </div>
        </dl>
      )}

      <div className="mt-8 flex flex-col justify-center gap-3 sm:flex-row">
        <button
          type="button"
          onClick={onPlayAgain}
          disabled={playAgainPending}
          className={buttonStyles('primary', 'lg')}
        >
          <RotateCcw className="size-4" aria-hidden="true" /> Play again
        </button>
        <Link to="/play" className={buttonStyles('outline', 'lg')}>
          Change difficulty
        </Link>
        <Link to="/dashboard" className={buttonStyles('ghost', 'lg')}>
          Dashboard
        </Link>
      </div>
    </section>
  )
}
