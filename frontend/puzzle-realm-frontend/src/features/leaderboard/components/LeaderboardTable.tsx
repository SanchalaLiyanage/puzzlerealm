import { Crown, Star } from 'lucide-react'
import { formatPoints } from '../format'
import type { LeaderboardEntry } from '../types'
import { PlayerAvatar } from './PlayerAvatar'

const ROW_COLUMNS =
  'grid grid-cols-[3.5rem_minmax(0,1fr)_auto_5.5rem] items-center gap-x-3 px-3 sm:grid-cols-[4.5rem_minmax(0,1fr)_7rem_8rem] sm:gap-x-4 sm:px-4'

interface PodiumStyle {
  row: string
  crown: string
  ring: string
  bar: string
  label: string
}

const PODIUM: Record<number, PodiumStyle> = {
  1: {
    row: 'border-gold-400/60 bg-linear-to-r from-gold-400/20 via-gold-400/5 to-transparent shadow-[0_0_28px_rgba(245,185,66,0.14)]',
    crown: 'text-gold-400',
    ring: 'ring-2 ring-gold-400 shadow-[0_0_16px_rgba(245,185,66,0.5)]',
    bar: 'from-gold-300 to-gold-500',
    label: 'Gold',
  },
  2: {
    row: 'border-slate-300/35 bg-linear-to-r from-slate-300/15 via-slate-300/5 to-transparent',
    crown: 'text-slate-300',
    ring: 'ring-2 ring-slate-300',
    bar: 'from-slate-200 to-slate-400',
    label: 'Silver',
  },
  3: {
    row: 'border-[#cd7f32]/45 bg-linear-to-r from-[#cd7f32]/20 via-[#cd7f32]/5 to-transparent',
    crown: 'text-[#cd7f32]',
    ring: 'ring-2 ring-[#cd7f32]',
    bar: 'from-[#e6a15c] to-[#cd7f32]',
    label: 'Bronze',
  },
}

export function LevelBadge({ level }: { level: number }) {
  return (
    <span className="inline-flex items-center gap-1.5 rounded-full border border-white/10 bg-white/5 px-2.5 py-1 text-xs font-semibold text-white sm:text-sm">
      <Star className="size-3.5 fill-gold-400 text-gold-400" aria-hidden="true" />
      Lv. {level}
    </span>
  )
}

function RankCell({ rank }: { rank: number }) {
  const podium = PODIUM[rank]
  return (
    <span className="flex items-center gap-2 font-display text-base font-bold text-white sm:text-lg">
      {podium ? (
        <Crown
          className={`size-5 ${podium.crown}`}
          aria-label={`${podium.label} rank`}
          role="img"
        />
      ) : (
        <span className="w-5" aria-hidden="true" />
      )}
      {rank}
    </span>
  )
}

function Row({
  entry,
  leaderPoints,
  index,
}: {
  entry: LeaderboardEntry
  leaderPoints: number
  index: number
}) {
  const rank = entry.rank ?? 0
  const podium = PODIUM[rank]
  const style = entry.currentPlayer
    ? 'border-aqua-400/50 bg-aqua-400/10'
    : (podium?.row ?? 'border-white/5 bg-white/[0.02] hover:bg-white/[0.05]')
  const share =
    leaderPoints > 0 ? Math.max(4, Math.round((entry.totalPoints / leaderPoints) * 100)) : 0
  return (
    <div
      role="row"
      aria-current={entry.currentPlayer ? 'true' : undefined}
      style={{ animationDelay: `${Math.min(index, 10) * 45}ms` }}
      className={`${ROW_COLUMNS} animate-fade-up rounded-xl border py-3 transition-colors ${style}`}
    >
      <div role="cell">
        <RankCell rank={rank} />
      </div>
      <div role="cell" className="flex min-w-0 items-center gap-3">
        <PlayerAvatar
          name={entry.displayName}
          avatarKey={entry.avatarKey}
          imageUrl={entry.avatarUrl ?? undefined}
          size="md"
          ringClassName={podium?.ring ?? 'ring-2 ring-white/20'}
        />
        <div className="min-w-0 flex-1">
          <p className="truncate font-semibold text-white">
            {entry.displayName}
            {entry.currentPlayer && (
              <span className="ml-2 text-xs font-medium text-aqua-400">(you)</span>
            )}
          </p>
          <div
            className="mt-1.5 hidden h-1 overflow-hidden rounded-full bg-white/10 sm:block"
            aria-hidden="true"
          >
            <div
              className={`h-full rounded-full bg-linear-to-r ${podium?.bar ?? 'from-aqua-400/60 to-aqua-400'}`}
              style={{ width: `${share}%` }}
            />
          </div>
        </div>
      </div>
      <div role="cell" className="justify-self-center">
        <LevelBadge level={entry.level} />
      </div>
      <div role="cell" className="text-right font-display font-bold tabular-nums text-white">
        {formatPoints(entry.totalPoints)}
      </div>
    </div>
  )
}

/** Ranked rows for the current page. Gold, silver and bronze mark the podium; the signed-in player is flagged by the server. */
export function LeaderboardTable({ entries }: { entries: LeaderboardEntry[] }) {
  const leaderPoints = Math.max(0, ...entries.map((entry) => entry.totalPoints))
  return (
    <div role="table" aria-label="Player rankings" className="glass rounded-2xl p-2">
      <div role="rowgroup">
        <div
          role="row"
          className={`${ROW_COLUMNS} py-3 text-xs font-semibold uppercase tracking-wider text-slate-400 sm:text-sm`}
        >
          <span role="columnheader">Rank</span>
          <span role="columnheader">Player</span>
          <span role="columnheader" className="text-center">
            Level
          </span>
          <span role="columnheader" className="text-right">
            Points
          </span>
        </div>
      </div>
      <div role="rowgroup" className="space-y-1.5">
        {entries.map((entry, index) => (
          <Row
            key={`${entry.rank}-${entry.displayName}`}
            entry={entry}
            leaderPoints={leaderPoints}
            index={index}
          />
        ))}
      </div>
    </div>
  )
}

/** The signed-in player's own standing, pinned below the table whichever page is showing. */
export function MyRankRow({ me }: { me: LeaderboardEntry }) {
  return (
    <section
      aria-label="Your ranking"
      className="rounded-2xl border border-indigo-400/50 bg-linear-to-r from-indigo-500/25 via-realm-800/70 to-realm-800/60 p-2 shadow-[0_0_30px_rgba(99,102,241,0.15)]"
    >
      <div className={`${ROW_COLUMNS} py-2.5`}>
        <span className="inline-flex w-fit rounded-full bg-indigo-500/40 px-3 py-1 font-display text-sm font-bold text-white">
          {me.rank ? `#${me.rank}` : 'Unranked'}
        </span>
        <span className="flex min-w-0 items-center gap-3">
          <PlayerAvatar
            name={me.displayName}
            avatarKey={me.avatarKey}
            imageUrl={me.avatarUrl ?? undefined}
            size="md"
            ringClassName="ring-2 ring-indigo-300/70"
          />
          <span className="truncate font-semibold text-white">{me.displayName}</span>
        </span>
        <span className="justify-self-center">
          <LevelBadge level={me.level} />
        </span>
        <span className="text-right font-display font-bold tabular-nums text-white">
          {formatPoints(me.totalPoints)}
        </span>
      </div>
      {!me.rank && (
        <p className="px-4 pb-2 text-sm text-slate-400">
          Win a round in this category to earn a place on the board.
        </p>
      )}
    </section>
  )
}
