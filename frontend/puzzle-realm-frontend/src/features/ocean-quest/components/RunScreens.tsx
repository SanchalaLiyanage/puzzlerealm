import { Check, Flame, Hourglass, ImageOff, RotateCcw, Send, Target, Trophy, X } from 'lucide-react'
import { useState, type FormEvent } from 'react'
import { Link } from 'react-router-dom'
import { buttonStyles } from '../../../components/ui/buttonStyles'
import { ErrorMessage } from '../../../components/ui/ErrorMessage'
import { formatClock } from '../../game-session/logic/clock'
import { clockFraction } from '../logic/answer'
import { difficultyLabel, missionTheme } from '../logic/missionTheme'
import type { Challenge, Run, ScoreBreakdown } from '../types'

function Stat({
  icon: Icon,
  label,
  value,
  tone = 'text-white',
}: {
  icon: typeof Target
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

export function RunHeader({ run }: { run: Run }) {
  const theme = missionTheme(run.missionCode)
  const Icon = theme.icon
  return (
    <header className="flex flex-wrap items-center justify-between gap-4">
      <div className="flex items-center gap-4">
        <span
          className={`grid size-12 place-items-center rounded-2xl bg-white/5 ring-1 ring-white/10 ${theme.text}`}
        >
          <Icon className="size-6" aria-hidden="true" />
        </span>
        <div>
          <h1 className="font-display text-2xl font-bold text-white">{run.missionName}</h1>
          <p className="text-xs font-semibold uppercase tracking-[0.2em] text-slate-400">
            {difficultyLabel(run.difficulty)} · {theme.depth}
          </p>
        </div>
      </div>
      <ol
        className="flex items-center gap-1.5"
        aria-label={`${run.finishedChallenges} of ${run.totalChallenges} pictures finished`}
      >
        {Array.from({ length: run.totalChallenges }, (_, i) => {
          const done = run.results[i]
          const tone = done
            ? done.status === 'SOLVED'
              ? 'bg-emerald-400'
              : 'bg-rose-400'
            : i === run.finishedChallenges
              ? 'bg-gold-400 animate-glow'
              : 'bg-white/15'
          return <li key={i} className={`h-2 w-6 rounded-full ${tone}`} />
        })}
      </ol>
    </header>
  )
}

interface PlayScreenProps {
  run: Run
  challenge: Challenge
  remainingMs: number
  notice: string | null
  error: string | null
  pending: boolean
  value: string
  onValue: (v: string) => void
  onSubmit: () => void
}

export function PlayScreen({
  run,
  challenge,
  remainingMs,
  notice,
  error,
  pending,
  value,
  onValue,
  onSubmit,
}: PlayScreenProps) {
  const [imageState, setImageState] = useState<'loading' | 'ready' | 'failed'>('loading')
  const [imageAttempt, setImageAttempt] = useState(0)
  const fraction = clockFraction(challenge.issuedAt, challenge.deadlineAt, remainingMs)
  const urgent = remainingMs <= 8_000

  const submit = (event: FormEvent) => {
    event.preventDefault()
    onSubmit()
  }

  return (
    <div className="mt-8 grid gap-6 lg:grid-cols-[1.5fr_1fr]">
      <section
        aria-label={`Picture ${challenge.number} of ${run.totalChallenges}`}
        className="glass relative overflow-hidden rounded-3xl p-4"
      >
        <div className="relative grid min-h-64 place-items-center overflow-hidden rounded-2xl bg-linear-to-b from-[#0a3f52] to-[#06202c]">
          {imageState === 'loading' && (
            <div
              role="status"
              aria-label="Loading picture"
              className="absolute inset-0 animate-pulse bg-white/5"
            />
          )}
          {imageState === 'failed' ? (
            <div className="flex flex-col items-center gap-3 p-8 text-center text-slate-300">
              <ImageOff className="size-8" aria-hidden="true" />
              <p className="text-sm">
                The picture could not be loaded. The clock is still running.
              </p>
              <button
                type="button"
                className={buttonStyles('outline', 'md')}
                onClick={() => {
                  setImageState('loading')
                  setImageAttempt((n) => n + 1)
                }}
              >
                Reload picture
              </button>
            </div>
          ) : (
            <img
              key={imageAttempt}
              src={challenge.imageUrl}
              alt="Underwater scene: count the fish"
              referrerPolicy="no-referrer"
              onLoad={() => setImageState('ready')}
              onError={() => setImageState('failed')}
              className={`relative max-h-[28rem] w-full object-contain transition-opacity duration-500 ${imageState === 'ready' ? 'opacity-100' : 'opacity-0'}`}
            />
          )}
        </div>
        <div className="mt-4" aria-hidden="true">
          <div className="h-2 overflow-hidden rounded-full bg-white/10">
            <div
              className={`h-full rounded-full transition-[width] duration-300 ease-linear ${urgent ? 'bg-rose-400' : 'bg-linear-to-r from-cyan-300 to-gold-400'}`}
              style={{ width: `${fraction * 100}%` }}
            />
          </div>
        </div>
      </section>

      <div className="flex flex-col gap-5">
        <div className="grid grid-cols-2 gap-3">
          <Stat
            icon={Hourglass}
            label="Time left"
            value={formatClock(remainingMs)}
            tone={urgent ? 'text-rose-300' : 'text-white'}
          />
          <Stat
            icon={Target}
            label="Tries left"
            value={`${challenge.attemptsRemaining} / ${challenge.maxAttempts}`}
          />
          <Stat icon={Flame} label="Streak" value={String(run.currentStreak)} />
          <Stat icon={Trophy} label="Score" value={run.score.toLocaleString()} />
          <p className="sr-only" role="timer" aria-live="off">
            {formatClock(remainingMs)} remaining
          </p>
        </div>

        <form onSubmit={submit} className="glass rounded-3xl p-6" noValidate>
          <h2 className="font-display text-xl font-bold text-white">How many fish do you see?</h2>
          <label htmlFor="fish-count" className="mt-4 block text-sm font-medium text-slate-300">
            Your count
          </label>
          <input
            id="fish-count"
            inputMode="numeric"
            autoComplete="off"
            autoFocus
            value={value}
            onChange={(e) => onValue(e.target.value.replace(/\D/g, '').slice(0, 3))}
            className="mt-2 w-full rounded-xl border border-white/15 bg-realm-950/60 px-4 py-3 text-center font-display text-3xl font-bold tabular-nums text-white outline-none transition focus:border-gold-400"
          />
          <button
            type="submit"
            disabled={pending}
            className={buttonStyles('primary', 'lg', 'mt-4 w-full')}
          >
            <Send className="size-4" aria-hidden="true" /> {pending ? 'Checking…' : 'Submit answer'}
          </button>
          <div aria-live="polite" className="mt-4 space-y-3">
            {error && <ErrorMessage message={error} />}
            {notice && !error && (
              <p className="rounded-xl border border-amber-300/30 bg-amber-300/10 px-4 py-3 text-sm text-amber-100">
                {notice}
              </p>
            )}
          </div>
        </form>
      </div>
    </div>
  )
}

const rows: [keyof ScoreBreakdown, string][] = [
  ['base', 'Base'],
  ['timeBonus', 'Speed'],
  ['attemptBonus', 'Clean tries'],
  ['streakBonus', 'Streak'],
]

interface OutcomeProps {
  challenge: Challenge
  breakdown: ScoreBreakdown | null
  lastOne: boolean
  onContinue: () => void
}

export function OutcomeCard({ challenge, breakdown, lastOne, onContinue }: OutcomeProps) {
  const solved = challenge.status === 'SOLVED'
  const title = solved
    ? 'Nicely counted!'
    : challenge.status === 'TIMED_OUT'
      ? 'Time’s up'
      : 'Out of tries'
  const count = challenge.revealedFishCount
  return (
    <section
      aria-labelledby="outcome-title"
      className={`glass mx-auto mt-8 max-w-xl animate-fade-up rounded-3xl border p-8 text-center ${solved ? 'border-emerald-400/40' : 'border-rose-400/30'}`}
    >
      <span
        className={`mx-auto grid size-14 place-items-center rounded-full ${solved ? 'bg-emerald-400/15 text-emerald-300' : 'bg-rose-400/15 text-rose-300'}`}
      >
        {solved ? (
          <Check className="size-7" aria-hidden="true" />
        ) : (
          <X className="size-7" aria-hidden="true" />
        )}
      </span>
      <h2 id="outcome-title" className="mt-4 font-display text-3xl font-extrabold text-white">
        {title}
      </h2>
      {count !== undefined && count !== null && (
        <p className="mt-2 text-slate-300">
          There {count === 1 ? 'was' : 'were'} <strong className="text-white">{count}</strong>{' '}
          {count === 1 ? 'fish' : 'fish'} in this picture.
        </p>
      )}
      <p className="mt-4 font-display text-4xl font-extrabold text-gradient-gold">
        +{challenge.earnedPoints}
      </p>
      {solved && breakdown && (
        <dl className="mx-auto mt-5 max-w-xs divide-y divide-white/10 rounded-xl border border-white/10 text-sm">
          {rows.map(([key, label]) => (
            <div key={key} className="flex justify-between px-4 py-2">
              <dt className="text-slate-300">{label}</dt>
              <dd className="font-semibold tabular-nums text-white">+{breakdown[key]}</dd>
            </div>
          ))}
        </dl>
      )}
      <button
        type="button"
        autoFocus
        onClick={onContinue}
        className={buttonStyles('primary', 'lg', 'mt-8')}
      >
        {lastOne ? 'View mission results' : 'Next picture'}
      </button>
    </section>
  )
}

const statusText: Record<string, string> = {
  SOLVED: 'Correct',
  FAILED: 'Missed',
  TIMED_OUT: 'Timed out',
}

interface ResultsProps {
  run: Run
  starting: boolean
  startError: string | null
  onPlayAgain: () => void
}

export function ResultsScreen({ run, starting, startError, onPlayAgain }: ResultsProps) {
  const passed = run.status === 'PASSED'
  return (
    <section
      aria-labelledby="results-title"
      className="mx-auto mt-8 max-w-3xl animate-fade-up space-y-6"
    >
      <div
        className={`glass rounded-3xl border p-8 text-center ${passed ? 'border-gold-400/40' : 'border-white/15'}`}
      >
        <p className="text-xs font-semibold uppercase tracking-[0.3em] text-gold-400">
          Mission report
        </p>
        <h2 id="results-title" className="mt-3 font-display text-3xl font-extrabold text-white">
          {run.status === 'ABANDONED'
            ? 'Mission abandoned'
            : passed
              ? 'Mission cleared'
              : 'Mission not cleared'}
        </h2>
        <p className="mt-2 text-slate-300">
          {passed
            ? 'The next, deeper mission is now open.'
            : run.status === 'ABANDONED'
              ? 'Your progress was not scored.'
              : 'Too many pictures slipped by. Surface, regroup and dive again.'}
        </p>
        <p className="mt-6 font-display text-6xl font-extrabold tabular-nums text-gradient-gold">
          {run.score.toLocaleString()}
        </p>
        <p className="text-xs uppercase tracking-widest text-slate-400">Final score</p>
        <dl className="mt-6 grid grid-cols-3 gap-3 text-center">
          <div className="rounded-2xl bg-white/5 px-3 py-3">
            <dd className="font-display text-2xl font-bold text-white">
              {run.correctCount}/{run.totalChallenges}
            </dd>
            <dt className="text-xs uppercase tracking-widest text-slate-400">Correct</dt>
          </div>
          <div className="rounded-2xl bg-white/5 px-3 py-3">
            <dd className="font-display text-2xl font-bold text-white">
              {Math.round(run.accuracy * 100)}%
            </dd>
            <dt className="text-xs uppercase tracking-widest text-slate-400">Accuracy</dt>
          </div>
          <div className="rounded-2xl bg-white/5 px-3 py-3">
            <dd className="font-display text-2xl font-bold text-white">{run.bestStreak}</dd>
            <dt className="text-xs uppercase tracking-widest text-slate-400">Best streak</dt>
          </div>
        </dl>
      </div>

      <div className="glass rounded-3xl p-6">
        <h3 className="font-display text-lg font-bold text-white">Picture by picture</h3>
        <ol className="mt-4 divide-y divide-white/10 text-sm">
          {run.results.map((c) => (
            <li key={c.id} className="flex items-center justify-between py-2.5">
              <span className="text-slate-200">
                #{c.number} · {c.revealedFishCount ?? '–'} fish
              </span>
              <span className={c.status === 'SOLVED' ? 'text-emerald-300' : 'text-rose-300'}>
                {statusText[c.status] ?? c.status}
              </span>
              <span className="w-16 text-right font-semibold tabular-nums text-white">
                +{c.earnedPoints}
              </span>
            </li>
          ))}
        </ol>
      </div>

      {startError && <ErrorMessage message={startError} />}
      <div className="flex flex-wrap justify-center gap-3">
        <button
          type="button"
          disabled={starting}
          onClick={onPlayAgain}
          className={buttonStyles('primary', 'lg')}
        >
          <RotateCcw className="size-4" aria-hidden="true" /> Dive again
        </button>
        <Link to="/games/ocean-quest" className={buttonStyles('outline', 'lg')}>
          All missions
        </Link>
        <Link to="/dashboard" className={buttonStyles('ghost', 'lg')}>
          Dashboard
        </Link>
      </div>
    </section>
  )
}
