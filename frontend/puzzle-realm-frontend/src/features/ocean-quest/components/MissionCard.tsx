import { Lock, Play, RotateCcw, Target, Timer, Trophy } from 'lucide-react'
import { buttonStyles } from '../../../components/ui/buttonStyles'
import { difficultyLabel, missionTheme } from '../logic/missionTheme'
import type { Mission } from '../types'

interface MissionCardProps {
  mission: Mission
  pending: boolean
  onStart: (mission: Mission) => void
}

export function MissionCard({ mission, pending, onStart }: MissionCardProps) {
  const theme = missionTheme(mission.code)
  const Icon = theme.icon
  const resuming = Boolean(mission.activeRunId)

  return (
    <article
      aria-label={mission.name}
      className={`lift relative isolate flex flex-col overflow-hidden rounded-3xl border bg-linear-to-br p-7 ${theme.frame} ${mission.unlocked ? '' : 'opacity-80'}`}
    >
      <span
        className={`absolute left-0 top-0 h-[3px] w-16 rounded-br ${theme.accent}`}
        aria-hidden="true"
      />
      <div
        className="pointer-events-none absolute -right-10 -top-10 -z-10 size-48 rounded-full bg-white/5 blur-3xl animate-glow"
        aria-hidden="true"
      />

      <div className="flex items-start justify-between">
        <span
          className={`grid size-14 place-items-center rounded-2xl bg-white/5 ring-1 ring-white/10 ${theme.text}`}
        >
          <Icon className="size-7 animate-float" aria-hidden="true" />
        </span>
        <span className="rounded-full border border-white/15 px-3 py-1 text-xs font-medium text-slate-200">
          {difficultyLabel(mission.difficulty)}
        </span>
      </div>

      <h3 className="mt-6 font-display text-2xl font-bold text-white">{mission.name}</h3>
      <p className="mt-1 text-xs font-semibold uppercase tracking-[0.2em] text-slate-400">
        {theme.depth}
      </p>
      <p className="mt-3 text-sm leading-relaxed text-slate-300">{mission.tagline}</p>

      <dl className="mt-6 grid grid-cols-3 gap-2 text-center text-xs">
        <div className="rounded-xl bg-white/5 px-2 py-3">
          <dt className="sr-only">Pictures</dt>
          <Target className="mx-auto mb-1 size-4 text-slate-400" aria-hidden="true" />
          <dd className="font-semibold text-white">{mission.challengeCount} pictures</dd>
        </div>
        <div className="rounded-xl bg-white/5 px-2 py-3">
          <dt className="sr-only">Time per picture</dt>
          <Timer className="mx-auto mb-1 size-4 text-slate-400" aria-hidden="true" />
          <dd className="font-semibold text-white">{mission.secondsPerChallenge}s each</dd>
        </div>
        <div className="rounded-xl bg-white/5 px-2 py-3">
          <dt className="sr-only">Attempts per picture</dt>
          <RotateCcw className="mx-auto mb-1 size-4 text-slate-400" aria-hidden="true" />
          <dd className="font-semibold text-white">
            {mission.maxAttempts} {mission.maxAttempts === 1 ? 'try' : 'tries'}
          </dd>
        </div>
      </dl>

      <div className="mt-6 flex items-center justify-between gap-3 text-sm">
        <span className="flex items-center gap-2 text-slate-300">
          <Trophy className="size-4 text-gold-400" aria-hidden="true" />
          Best{' '}
          <strong className="font-semibold tabular-nums text-white">
            {mission.bestScore.toLocaleString()}
          </strong>
        </span>
        {mission.timesPassed > 0 && (
          <span className="text-xs text-emerald-300">Cleared ×{mission.timesPassed}</span>
        )}
      </div>

      {mission.unlocked ? (
        <button
          type="button"
          disabled={pending}
          onClick={() => onStart(mission)}
          className={buttonStyles('primary', 'lg', 'mt-6 w-full')}
        >
          <Play className="size-4" aria-hidden="true" />{' '}
          {resuming ? 'Resume mission' : 'Start mission'}
        </button>
      ) : (
        <p className="mt-6 flex items-center justify-center gap-2 rounded-xl border border-dashed border-white/20 px-4 py-3 text-sm text-slate-300">
          <Lock className="size-4" aria-hidden="true" /> {mission.unlockRequirement ?? 'Locked'}
        </p>
      )}
    </article>
  )
}
