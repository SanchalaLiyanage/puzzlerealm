import { Crown, Trophy } from 'lucide-react'
import type { LeaderboardEntry } from '../types'
import { formatPoints } from '../format'
import { LevelBadge } from './LeaderboardTable'
import { PlayerAvatar } from './PlayerAvatar'

/** Showcase for whoever is first on the selected board. Hidden by the page when nobody has scored yet. */
export function TopPlayerCard({ player }: { player: LeaderboardEntry }) {
  return (
    <aside aria-label="Top player" className="flex flex-col items-center rounded-3xl border border-gold-400/50 bg-linear-to-b from-realm-800 to-realm-900 px-6 py-8 text-center shadow-[0_0_40px_rgba(245,185,66,0.12)]">
      <Trophy className="size-28 text-gold-400 drop-shadow-[0_0_24px_rgba(245,185,66,0.45)] sm:size-32" strokeWidth={1.25} aria-hidden="true" />
      <h2 className="mt-4 font-display text-xl font-bold text-gold-300">Top Player</h2>
      <div className="relative mt-5">
        <Crown className="absolute -top-4 left-1/2 size-7 -translate-x-1/2 fill-gold-400 text-gold-400" aria-hidden="true" />
        <PlayerAvatar name={player.displayName} avatarKey={player.avatarKey} size="lg" />
      </div>
      <p className="mt-4 max-w-full truncate font-display text-xl font-bold text-white">{player.displayName}</p>
      <div className="mt-3"><LevelBadge level={player.level} /></div>
      <p className="mt-4 font-display text-lg font-bold text-gold-300">{formatPoints(player.totalPoints)} Points</p>
    </aside>
  )
}
