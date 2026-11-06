import { Crown, Star } from 'lucide-react'
import { formatPoints } from '../format'
import type { LeaderboardEntry } from '../types'
import { PlayerAvatar } from './PlayerAvatar'

const ROW_COLUMNS = 'grid grid-cols-[3.5rem_minmax(0,1fr)_auto_5rem] items-center gap-x-3 px-3 sm:grid-cols-[4.5rem_minmax(0,1fr)_7rem_6rem] sm:gap-x-4 sm:px-4'

const PODIUM: Record<number, { row: string; crown: string; label: string }> = {
  1: { row: 'border-gold-400/70 bg-gold-400/15 shadow-[0_0_24px_rgba(245,185,66,0.12)]', crown: 'text-gold-400', label: 'Gold' },
  2: { row: 'border-slate-300/40 bg-slate-300/5', crown: 'text-slate-300', label: 'Silver' },
  3: { row: 'border-[#cd7f32]/50 bg-[#cd7f32]/10', crown: 'text-[#cd7f32]', label: 'Bronze' },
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
      {podium ? <Crown className={`size-5 ${podium.crown}`} aria-label={`${podium.label} rank`} role="img" /> : <span className="w-5" aria-hidden="true" />}
      {rank}
    </span>
  )
}

function Row({ entry }: { entry: LeaderboardEntry }) {
  const rank = entry.rank ?? 0
  const podium = PODIUM[rank]
  const style = entry.currentPlayer ? 'border-aqua-400/50 bg-aqua-400/10' : (podium?.row ?? 'border-transparent bg-white/[0.02]')
  return (
    <div role="row" aria-current={entry.currentPlayer ? 'true' : undefined} className={`${ROW_COLUMNS} rounded-xl border py-2.5 ${style}`}>
      <div role="cell"><RankCell rank={rank} /></div>
      <div role="cell" className="flex min-w-0 items-center gap-3">
        <PlayerAvatar name={entry.displayName} avatarKey={entry.avatarKey} />
        <span className="truncate font-semibold text-white">{entry.displayName}{entry.currentPlayer && <span className="ml-2 text-xs font-medium text-aqua-400">(you)</span>}</span>
      </div>
      <div role="cell" className="justify-self-center"><LevelBadge level={entry.level} /></div>
      <div role="cell" className="text-right font-display font-bold tabular-nums text-white">{formatPoints(entry.totalPoints)}</div>
    </div>
  )
}

/** Ranked rows for the current page. Gold, silver and bronze mark the podium; the signed-in player is flagged by the server. */
export function LeaderboardTable({ entries }: { entries: LeaderboardEntry[] }) {
  return (
    <div role="table" aria-label="Player rankings" className="rounded-2xl border border-white/10 bg-realm-900/60 p-2">
      <div role="rowgroup">
        <div role="row" className={`${ROW_COLUMNS} py-3 text-xs font-semibold uppercase tracking-wider text-slate-400 sm:text-sm`}>
          <span role="columnheader">Rank</span>
          <span role="columnheader">Player</span>
          <span role="columnheader" className="text-center">Level</span>
          <span role="columnheader" className="text-right">Points</span>
        </div>
      </div>
      <div role="rowgroup" className="space-y-1.5">
        {entries.map((entry) => <Row key={`${entry.rank}-${entry.displayName}`} entry={entry} />)}
      </div>
    </div>
  )
}

/** The signed-in player's own standing, pinned below the table whichever page is showing. */
export function MyRankRow({ me }: { me: LeaderboardEntry }) {
  return (
    <section aria-label="Your ranking" className="rounded-2xl border border-indigo-400/50 bg-linear-to-r from-indigo-500/20 to-realm-800/60 p-2">
      <div className={`${ROW_COLUMNS} py-2.5`}>
        <span className="inline-flex w-fit rounded-full bg-indigo-500/40 px-3 py-1 font-display text-sm font-bold text-white">{me.rank ? `#${me.rank}` : 'Unranked'}</span>
        <span className="flex min-w-0 items-center gap-3">
          <PlayerAvatar name={me.displayName} avatarKey={me.avatarKey} />
          <span className="truncate font-semibold text-white">{me.displayName}</span>
        </span>
        <span className="justify-self-center"><LevelBadge level={me.level} /></span>
        <span className="text-right font-display font-bold tabular-nums text-white">{formatPoints(me.totalPoints)}</span>
      </div>
      {!me.rank && <p className="px-4 pb-2 text-sm text-slate-400">Win a round in this category to earn a place on the board.</p>}
    </section>
  )
}
