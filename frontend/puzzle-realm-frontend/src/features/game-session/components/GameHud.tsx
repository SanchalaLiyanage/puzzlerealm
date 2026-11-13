import { Heart, Hourglass, Target, Trophy, type LucideIcon } from 'lucide-react'
import { formatClock } from '../logic/clock'

function Stat({
  icon: Icon,
  label,
  value,
  tone = 'text-white',
}: {
  icon: LucideIcon
  label: string
  value: string
  tone?: string
}) {
  return (
    <div className="glass flex items-center gap-3 rounded-2xl px-4 py-3">
      <Icon className="size-5 shrink-0 text-gold-400" aria-hidden="true" />
      <div>
        <p className="text-[0.7rem] font-semibold uppercase tracking-widest text-slate-400">
          {label}
        </p>
        <p className={`font-display text-xl font-bold tabular-nums ${tone}`}>{value}</p>
      </div>
    </div>
  )
}

interface GameHudProps {
  remainingMs: number
  attemptsLeft: number
  maxAttempts: number
  lives: number
  score: number
  running: boolean
}

export function GameHud({
  remainingMs,
  attemptsLeft,
  maxAttempts,
  lives,
  score,
  running,
}: GameHudProps) {
  const urgent = running && remainingMs <= 15_000
  return (
    <div className="grid grid-cols-2 gap-3 lg:grid-cols-4">
      <Stat
        icon={Hourglass}
        label="Time left"
        value={formatClock(remainingMs)}
        tone={urgent ? 'text-rose-300' : 'text-white'}
      />
      <Stat icon={Target} label="Attempts left" value={`${attemptsLeft} / ${maxAttempts}`} />
      <Stat icon={Heart} label="Lives" value={String(lives)} />
      <Stat icon={Trophy} label="Score" value={score.toLocaleString()} />
      {/* Announced politely and only at coarse intervals so screen readers are not flooded. */}
      <p className="sr-only" role="timer" aria-live="off">
        {formatClock(remainingMs)} remaining
      </p>
    </div>
  )
}
