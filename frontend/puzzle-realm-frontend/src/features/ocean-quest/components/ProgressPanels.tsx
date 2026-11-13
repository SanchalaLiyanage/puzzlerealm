import { useQuery } from '@tanstack/react-query'
import { Award, Crosshair, Flame, Medal, Trophy } from 'lucide-react'
import { useState } from 'react'
import { oceanQuestApi } from '../api/oceanQuestApi'
import type { HistoryEntry, Mission, Stats } from '../types'

export function StatsPanel({ stats }: { stats: Stats }) {
  const tiles = [
    { icon: Trophy, label: 'Total points', value: stats.totalPoints.toLocaleString() },
    { icon: Crosshair, label: 'Accuracy', value: `${Math.round(stats.accuracy * 100)}%` },
    { icon: Flame, label: 'Best streak', value: String(stats.bestStreak) },
    {
      icon: Medal,
      label: 'Missions cleared',
      value: `${stats.missionsPassed} / ${stats.missionsPlayed}`,
    },
  ]
  return (
    <section aria-labelledby="oq-stats" className="glass rounded-3xl p-6">
      <h2 id="oq-stats" className="font-display text-xl font-bold text-white">
        Your expedition
      </h2>
      <dl className="mt-5 grid grid-cols-2 gap-3">
        {tiles.map(({ icon: Icon, label, value }) => (
          <div key={label} className="rounded-2xl bg-white/5 px-4 py-3">
            <Icon className="size-4 text-gold-400" aria-hidden="true" />
            <dd className="mt-1 font-display text-2xl font-bold tabular-nums text-white">
              {value}
            </dd>
            <dt className="text-xs uppercase tracking-widest text-slate-400">{label}</dt>
          </div>
        ))}
      </dl>
      <p className="mt-4 text-xs text-slate-400">
        {stats.challengesSolved} of {stats.challengesAttempted} pictures counted correctly.
      </p>
    </section>
  )
}

export function AchievementsPanel({ stats }: { stats: Stats }) {
  return (
    <section aria-labelledby="oq-achievements" className="glass rounded-3xl p-6">
      <h2 id="oq-achievements" className="font-display text-xl font-bold text-white">
        Achievements
      </h2>
      <ul className="mt-5 grid gap-3 sm:grid-cols-2">
        {stats.achievements.map((a) => (
          <li
            key={a.code}
            data-unlocked={a.unlocked}
            className={`flex gap-3 rounded-2xl border px-4 py-3 ${a.unlocked ? 'border-gold-400/40 bg-gold-400/10' : 'border-white/10 bg-white/[0.02] opacity-60'}`}
          >
            <Award
              className={`mt-0.5 size-5 shrink-0 ${a.unlocked ? 'text-gold-400' : 'text-slate-500'}`}
              aria-hidden="true"
            />
            <div>
              <p className="text-sm font-semibold text-white">
                {a.title} <span className="sr-only">{a.unlocked ? '(unlocked)' : '(locked)'}</span>
              </p>
              <p className="text-xs text-slate-400">{a.description}</p>
            </div>
          </li>
        ))}
      </ul>
    </section>
  )
}

export function LeaderboardPanel({ missions }: { missions: Mission[] }) {
  const [code, setCode] = useState(missions[0]?.code ?? 'CORAL_FRONTIER')
  const board = useQuery({
    queryKey: ['ocean-quest', 'leaderboard', code],
    queryFn: () => oceanQuestApi.leaderboard(code),
  })
  return (
    <section aria-labelledby="oq-board" className="glass rounded-3xl p-6">
      <h2 id="oq-board" className="font-display text-xl font-bold text-white">
        Leaderboard
      </h2>
      <div role="tablist" aria-label="Leaderboard mission" className="mt-4 flex flex-wrap gap-2">
        {missions.map((m) => (
          <button
            key={m.code}
            role="tab"
            type="button"
            aria-selected={m.code === code}
            onClick={() => setCode(m.code)}
            className={`rounded-full px-3 py-1 text-xs font-semibold transition ${m.code === code ? 'bg-gold-400 text-realm-950' : 'bg-white/5 text-slate-300 hover:bg-white/10'}`}
          >
            {m.name}
          </button>
        ))}
      </div>
      {board.isLoading && <p className="mt-5 text-sm text-slate-400">Loading scores…</p>}
      {board.isError && (
        <p role="alert" className="mt-5 text-sm text-rose-300">
          The leaderboard could not be loaded.
        </p>
      )}
      {board.data && board.data.length === 0 && (
        <p className="mt-5 text-sm text-slate-400">
          No finished expeditions yet. Be the first on the board.
        </p>
      )}
      {board.data && board.data.length > 0 && (
        <ol className="mt-5 divide-y divide-white/10">
          {board.data.map((row) => (
            <li key={row.rank} className="flex items-center justify-between py-2.5 text-sm">
              <span className="flex items-center gap-3 text-slate-200">
                <span
                  className={`grid size-6 place-items-center rounded-full text-xs font-bold ${row.rank === 1 ? 'bg-gold-400 text-realm-950' : 'bg-white/10 text-slate-300'}`}
                >
                  {row.rank}
                </span>
                {row.displayName}
              </span>
              <span className="font-semibold tabular-nums text-white">
                {row.score.toLocaleString()}
              </span>
            </li>
          ))}
        </ol>
      )}
    </section>
  )
}

export function HistoryPanel({ entries }: { entries: HistoryEntry[] }) {
  return (
    <section aria-labelledby="oq-history" className="glass rounded-3xl p-6">
      <h2 id="oq-history" className="font-display text-xl font-bold text-white">
        Recent expeditions
      </h2>
      {entries.length === 0 ? (
        <p className="mt-5 text-sm text-slate-400">Your finished missions will be logged here.</p>
      ) : (
        <ul className="mt-5 divide-y divide-white/10">
          {entries.map((e) => (
            <li key={e.runId} className="flex items-center justify-between gap-3 py-2.5 text-sm">
              <span className="text-slate-200">
                {e.missionName}
                <span
                  className={`ml-2 rounded-full px-2 py-0.5 text-[0.7rem] font-semibold ${e.status === 'PASSED' ? 'bg-emerald-400/15 text-emerald-300' : 'bg-rose-400/15 text-rose-300'}`}
                >
                  {e.status === 'PASSED' ? 'Cleared' : 'Not cleared'}
                </span>
              </span>
              <span className="text-right tabular-nums text-slate-300">
                <strong className="text-white">{e.score.toLocaleString()}</strong> ·{' '}
                {e.correctCount}/{e.totalChallenges}
              </span>
            </li>
          ))}
        </ul>
      )}
    </section>
  )
}
