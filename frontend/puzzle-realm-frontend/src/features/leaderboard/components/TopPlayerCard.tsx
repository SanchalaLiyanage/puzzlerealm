import { Crown, Trophy } from 'lucide-react'
import type { LeaderboardEntry } from '../types'
import { formatPoints } from '../format'
import { LevelBadge } from './LeaderboardTable'
import { PlayerAvatar } from './PlayerAvatar'

/** Showcase for whoever is first on the selected board. Hidden by the page when nobody has scored yet. */
export function TopPlayerCard({ player }: { player: LeaderboardEntry }) {
  return (
    <aside
      aria-label="Top player"
      className="relative overflow-hidden rounded-3xl border border-gold-400/50 bg-linear-to-b from-realm-800 to-realm-900 px-6 py-8 text-center shadow-[0_0_50px_rgba(245,185,66,0.14)]"
    >
      <div
        className="pointer-events-none absolute -top-24 left-1/2 size-72 -translate-x-1/2 rounded-full bg-gold-400/20 blur-3xl animate-glow"
        aria-hidden="true"
      />
      <div className="relative flex flex-col items-center">
        <span className="inline-flex items-center gap-2 rounded-full border border-gold-400/40 bg-gold-400/10 px-3 py-1 text-xs font-semibold uppercase tracking-widest text-gold-300">
          <Trophy className="size-4" aria-hidden="true" />
          <h2 className="font-display">Top Player</h2>
        </span>
        <div className="relative mt-9">
          <Crown
            className="absolute -top-8 left-1/2 size-9 -translate-x-1/2 fill-gold-400 text-gold-400 drop-shadow-[0_0_12px_rgba(245,185,66,0.7)]"
            aria-hidden="true"
          />
          <div className="rounded-full bg-linear-to-b from-gold-300 to-gold-500 p-1 shadow-[0_0_40px_rgba(245,185,66,0.45)]">
            <PlayerAvatar
              name={player.displayName}
              avatarKey={player.avatarKey}
              imageUrl={player.avatarUrl ?? undefined}
              size="hero"
              ringClassName="ring-4 ring-realm-900"
            />
          </div>
        </div>
        <p className="mt-5 max-w-full truncate font-display text-2xl font-extrabold text-white">
          {player.displayName}
        </p>
        <div className="mt-3">
          <LevelBadge level={player.level} />
        </div>
        <p className="mt-5 font-display text-2xl font-extrabold text-gradient-gold">
          {formatPoints(player.totalPoints)} Points
        </p>
      </div>
    </aside>
  )
}
