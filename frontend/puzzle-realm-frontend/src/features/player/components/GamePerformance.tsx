import { CaseSensitive, Fish, KeyRound, type LucideIcon } from 'lucide-react'
import { Link } from 'react-router-dom'
import type { GameStatistics } from '../api/playerApi'

const GAME_META: Record<
  GameStatistics['gameType'],
  { name: string; icon: LucideIcon; bar: string }
> = {
  CODEBREAK: { name: 'Codebreak', icon: KeyRound, bar: 'from-sky-400 to-aqua-400' },
  WORD_SCRAMBLE: { name: 'Word Scramble', icon: CaseSensitive, bar: 'from-amber-400 to-gold-300' },
  FISH_RESCUE: { name: 'Fish Rescue', icon: Fish, bar: 'from-cyan-400 to-emerald-300' },
}

/** One row per game with a win-rate bar. Games the player has not played yet are listed but muted. */
export function GamePerformance({
  games,
  loading,
}: {
  games: GameStatistics[] | undefined
  loading: boolean
}) {
  const played = games?.filter((game) => game.gamesPlayed > 0) ?? []

  return (
    <section aria-labelledby="performance-heading" className="glass rounded-3xl p-6 sm:p-7">
      <h2 id="performance-heading" className="font-display text-xl font-bold text-white">
        Game performance
      </h2>
      {loading ? (
        <div className="mt-5 space-y-5" role="status" aria-label="Loading performance">
          {[0, 1].map((row) => (
            <div key={row} className="h-14 animate-pulse rounded-xl bg-white/5" />
          ))}
        </div>
      ) : played.length === 0 ? (
        <p className="mt-4 text-slate-300">
          No finished games yet.{' '}
          <Link to="/play" className="font-semibold text-gold-400 hover:text-gold-300">
            Start a game
          </Link>{' '}
          and your results will appear here.
        </p>
      ) : (
        <ul className="mt-5 space-y-5">
          {played.map((game) => {
            const meta = GAME_META[game.gameType]
            const rate = game.winRate ?? 0
            return (
              <li key={game.gameType}>
                <div className="flex items-center justify-between gap-3">
                  <p className="flex items-center gap-3 font-semibold text-white">
                    <span className="grid size-9 place-items-center rounded-lg bg-black/30 ring-1 ring-white/10">
                      <meta.icon className="size-4.5 text-gold-300" aria-hidden="true" />
                    </span>
                    {meta.name}
                  </p>
                  <p className="text-sm text-slate-300">
                    <span className="font-semibold text-white">{game.gamesWon}</span> won of{' '}
                    {game.gamesPlayed} · best {game.bestScore.toLocaleString()}
                  </p>
                </div>
                <div
                  role="progressbar"
                  aria-label={`${meta.name} win rate`}
                  aria-valuemin={0}
                  aria-valuemax={100}
                  aria-valuenow={Math.round(rate)}
                  className="mt-2.5 h-2 overflow-hidden rounded-full bg-white/10"
                >
                  <div
                    className={`h-full rounded-full bg-linear-to-r ${meta.bar}`}
                    style={{ width: `${rate}%` }}
                  />
                </div>
                <p className="mt-1 text-right text-xs text-slate-400">
                  {Math.round(rate)}% win rate
                </p>
              </li>
            )
          })}
        </ul>
      )}
    </section>
  )
}
