import { Calendar, ChevronLeft, ChevronRight, Trophy } from 'lucide-react'
import { useState } from 'react'
import { toApiError } from '../../../api/httpClient'
import { Container } from '../../../components/layout/Container'
import { EmptyState } from '../../../components/ui/EmptyState'
import { ErrorMessage } from '../../../components/ui/ErrorMessage'
import { LoadingSpinner } from '../../../components/ui/LoadingSpinner'
import { LeaderboardTable, MyRankRow } from '../components/LeaderboardTable'
import { TopPlayerCard } from '../components/TopPlayerCard'
import { useLeaderboard } from '../hooks/useLeaderboard'
import { GAME_TABS, RANGE_OPTIONS, type LeaderboardGame, type LeaderboardRange } from '../types'

const PAGE_SIZE = 10

export function LeaderboardPage() {
  const [game, setGame] = useState<LeaderboardGame>('OVERALL')
  const [range, setRange] = useState<LeaderboardRange>('MONTHLY')
  const [page, setPage] = useState(0)
  const { data, error, isPending, isFetching, refetch } = useLeaderboard({
    game,
    range,
    page,
    size: PAGE_SIZE,
  })

  const selectGame = (next: LeaderboardGame) => {
    setGame(next)
    setPage(0)
  }
  const selectRange = (next: LeaderboardRange) => {
    setRange(next)
    setPage(0)
  }
  const activeLabel = GAME_TABS.find((tab) => tab.value === game)?.label ?? 'Overall'

  return (
    <Container className="py-8 sm:py-10">
      <header className="flex items-center gap-4">
        <span className="grid size-14 shrink-0 place-items-center rounded-2xl border border-gold-400/40 bg-gold-400/10 shadow-[0_0_28px_rgba(245,185,66,0.2)] sm:size-16">
          <Trophy className="size-8 text-gold-400 sm:size-9" strokeWidth={1.5} aria-hidden="true" />
        </span>
        <div>
          <h1 className="font-display text-3xl font-extrabold tracking-tight text-white sm:text-4xl">
            Leaderboard
          </h1>
          <p className="mt-1 text-slate-300">
            See the top players, compare your rank, and climb higher!
          </p>
        </div>
      </header>

      <div role="tablist" aria-label="Game" className="mt-8 grid grid-cols-2 gap-3 lg:grid-cols-4">
        {GAME_TABS.map((tab) => {
          const selected = tab.value === game
          return (
            <button
              key={tab.value}
              type="button"
              role="tab"
              id={`tab-${tab.value}`}
              aria-selected={selected}
              aria-controls="leaderboard-panel"
              onClick={() => selectGame(tab.value)}
              className={`rounded-xl border px-4 py-3 text-sm font-semibold transition sm:text-base ${selected ? 'border-gold-400/70 bg-linear-to-b from-gold-400/25 to-gold-400/10 text-gold-300 shadow-[0_0_22px_rgba(245,185,66,0.18)]' : 'border-white/10 bg-realm-900/60 text-slate-200 hover:-translate-y-0.5 hover:border-white/25 hover:bg-white/10 hover:text-white'}`}
            >
              {tab.label}
            </button>
          )
        })}
      </div>

      <div className="mt-5 flex flex-wrap items-center gap-3">
        <label
          htmlFor="leaderboard-range"
          className="flex items-center gap-2 text-sm font-medium text-slate-300"
        >
          <Calendar className="size-5" aria-hidden="true" />
          Time Range
        </label>
        <select
          id="leaderboard-range"
          value={range}
          onChange={(event) => selectRange(event.target.value as LeaderboardRange)}
          className="rounded-xl border border-white/15 bg-realm-900 px-4 py-2.5 text-sm font-medium text-white"
        >
          {RANGE_OPTIONS.map((option) => (
            <option key={option.value} value={option.value}>
              {option.label}
            </option>
          ))}
        </select>
      </div>

      <div
        role="tabpanel"
        id="leaderboard-panel"
        aria-labelledby={`tab-${game}`}
        aria-busy={isFetching}
        className="mt-6"
      >
        {isPending ? (
          <div className="flex items-center gap-3 text-slate-300">
            <LoadingSpinner /> Loading rankings…
          </div>
        ) : error && !data ? (
          <div className="space-y-4">
            <ErrorMessage message={toApiError(error).message} />
            <button
              type="button"
              onClick={() => void refetch()}
              className="rounded-xl border border-white/15 px-4 py-2 text-sm font-semibold text-white hover:bg-white/10"
            >
              Try again
            </button>
          </div>
        ) : data && data.totalPlayers === 0 ? (
          <EmptyState
            icon={Trophy}
            title="No scores yet"
            description={`Nobody has scored in ${activeLabel} for this period. Win a round to take the first place.`}
          />
        ) : data ? (
          <div
            className={`grid gap-6 transition-opacity lg:grid-cols-[minmax(0,1fr)_20rem] ${isFetching ? 'opacity-70' : ''}`}
          >
            {data.topPlayer && (
              <div className="lg:sticky lg:top-6 lg:order-2 lg:self-start">
                <TopPlayerCard player={data.topPlayer} />
              </div>
            )}
            <div className="space-y-4 lg:order-1">
              {error && (
                <ErrorMessage message="Could not refresh the rankings. Showing the last loaded results." />
              )}
              {data.entries.length === 0 ? (
                <p className="rounded-2xl border border-white/10 p-6 text-center text-slate-300">
                  There are no players on this page.
                </p>
              ) : (
                <LeaderboardTable entries={data.entries} />
              )}
              <nav
                aria-label="Leaderboard pages"
                className="flex items-center justify-between gap-3"
              >
                <button
                  type="button"
                  onClick={() => setPage((p) => p - 1)}
                  disabled={page === 0}
                  className="inline-flex items-center gap-1 rounded-xl border border-white/15 px-4 py-2 text-sm font-semibold text-white enabled:hover:bg-white/10 disabled:opacity-40"
                >
                  <ChevronLeft className="size-4" aria-hidden="true" /> Previous
                </button>
                <p className="text-sm text-slate-300" aria-live="polite">
                  Page {data.page + 1} of {Math.max(data.totalPages, 1)}
                </p>
                <button
                  type="button"
                  onClick={() => setPage((p) => p + 1)}
                  disabled={page + 1 >= data.totalPages}
                  className="inline-flex items-center gap-1 rounded-xl border border-white/15 px-4 py-2 text-sm font-semibold text-white enabled:hover:bg-white/10 disabled:opacity-40"
                >
                  Next <ChevronRight className="size-4" aria-hidden="true" />
                </button>
              </nav>
              <MyRankRow me={data.me} />
            </div>
          </div>
        ) : null}
      </div>
    </Container>
  )
}
