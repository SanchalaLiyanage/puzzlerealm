import { useQuery } from '@tanstack/react-query'
import { Check, Play } from 'lucide-react'
import { useState } from 'react'
import { Link } from 'react-router-dom'
import { toApiError } from '../../../api/httpClient'
import { Container } from '../../../components/layout/Container'
import { buttonStyles } from '../../../components/ui/buttonStyles'
import { ErrorMessage } from '../../../components/ui/ErrorMessage'
import { LoadingSpinner } from '../../../components/ui/LoadingSpinner'
import { PageIntro } from '../../../components/ui/PageIntro'
import { useAuth } from '../../auth/hooks/useAuth'
import { useSettings } from '../../settings/hooks/useSettings'
import { difficulties, games, type Difficulty } from '../../games/catalog'
import { gameSessionApi } from '../api/gameSessionApi'
import { gameRoute, useStartGame } from '../hooks/useStartGame'
import type { ApiDifficulty } from '../types'

const playable = games.filter((game) => game.kind === 'Primary game')
const toApi = (level: Difficulty) => level.toUpperCase() as ApiDifficulty

export function GameLobbyPage() {
  const { data: user } = useAuth()
  const [gameId, setGameId] = useState(playable[0].id)
  const { data: settings } = useSettings()
  // Until the player picks one, the lobby starts on their saved preference (Easy before settings load or for new players).
  const [picked, setDifficulty] = useState<Difficulty | null>(null)
  const preferred = settings
    ? ((settings.gameplay.preferredDifficulty.charAt(0) +
        settings.gameplay.preferredDifficulty.slice(1).toLowerCase()) as Difficulty)
    : 'Easy'
  const difficulty = picked ?? preferred
  const startGame = useStartGame()
  const active = useQuery({
    queryKey: ['game-session', 'active'],
    queryFn: gameSessionApi.active,
    retry: false,
  })
  const selected = playable.find((game) => game.id === gameId) ?? playable[0]
  const rule = selected.rules?.find((r) => r.difficulty === difficulty)
  const startType = selected.gameType
  const canStart = Boolean(startType)
  const resumable =
    active.data && games.some((g) => g.gameType === active.data.gameType) ? active.data : null
  const resumeGame = resumable && games.find((g) => g.gameType === resumable.gameType)
  const resumeLabel =
    resumable && resumable.difficulty.charAt(0) + resumable.difficulty.slice(1).toLowerCase()

  return (
    <Container className="py-10 sm:py-14">
      <PageIntro
        eyebrow="Game Hub"
        title={user ? `Ready, ${user.displayName}?` : 'Ready to play?'}
        description="Pick a game and a difficulty. The timer starts the moment your round begins."
      />

      {resumable && (
        <div className="mt-8 flex flex-wrap items-center justify-between gap-4 rounded-2xl border border-gold-400/40 bg-gold-400/10 px-5 py-4">
          <p className="text-sm text-slate-100">
            You have an unfinished <strong>{resumeGame?.name}</strong> game
            {resumeLabel ? ` (${resumeLabel})` : ''}.
          </p>
          <Link
            to={gameRoute(resumable.gameType, resumable.id)}
            className={buttonStyles('primary', 'md')}
          >
            <Play className="size-4" aria-hidden="true" /> Resume
          </Link>
        </div>
      )}

      <div className="mt-12 grid gap-8 lg:grid-cols-[1.4fr_1fr]">
        <section aria-labelledby="pick-game">
          <h2
            id="pick-game"
            className="text-sm font-semibold uppercase tracking-[0.2em] text-slate-400"
          >
            1 · Choose a game
          </h2>
          <div
            role="radiogroup"
            aria-labelledby="pick-game"
            className="mt-4 grid gap-4 sm:grid-cols-2"
          >
            {playable.map(({ id, name, icon: Icon, summary, accent, gameType }) => {
              const active = id === gameId
              return (
                <button
                  key={id}
                  type="button"
                  role="radio"
                  aria-checked={active}
                  onClick={() => setGameId(id)}
                  className={`relative rounded-2xl border glass p-6 text-left transition hover:-translate-y-0.5 ${
                    active
                      ? `${accent.border} ring-2 ring-gold-400/60`
                      : 'border-white/10 hover:border-white/25'
                  }`}
                >
                  {active && (
                    <Check
                      className="absolute right-4 top-4 size-5 text-gold-400"
                      aria-hidden="true"
                    />
                  )}
                  <Icon className={`size-8 ${accent.text}`} aria-hidden="true" />
                  <span className="mt-4 block font-display text-xl font-bold text-white">
                    {name}
                  </span>
                  <span className="mt-1 block text-sm text-slate-300">{summary}</span>
                  {!gameType && (
                    <span className="mt-3 inline-block rounded-full bg-white/10 px-2.5 py-0.5 text-xs text-slate-300">
                      Coming soon
                    </span>
                  )}
                </button>
              )
            })}
          </div>
        </section>

        <section
          aria-labelledby="pick-difficulty"
          className="rounded-2xl border border-white/10 glass p-6"
        >
          <h2
            id="pick-difficulty"
            className="text-sm font-semibold uppercase tracking-[0.2em] text-slate-400"
          >
            2 · Difficulty
          </h2>
          <div
            role="radiogroup"
            aria-labelledby="pick-difficulty"
            className="mt-4 grid grid-cols-3 gap-2 rounded-xl bg-realm-950/60 p-1"
          >
            {difficulties.map((level) => (
              <button
                key={level}
                type="button"
                role="radio"
                aria-checked={level === difficulty}
                onClick={() => setDifficulty(level)}
                className={`rounded-lg py-2 text-sm font-semibold transition ${
                  level === difficulty
                    ? 'bg-gold-400 text-realm-950'
                    : 'text-slate-300 hover:bg-white/5'
                }`}
              >
                {level}
              </button>
            ))}
          </div>
          <p className="mt-4 min-h-6 text-sm text-slate-300">
            {rule ? rule.detail : 'Difficulty adjusts the challenge for this game.'}
          </p>

          {startGame.isError && (
            <div className="mt-4">
              <ErrorMessage message={toApiError(startGame.error).message} />
            </div>
          )}
          {active.isLoading && (
            <p className="sr-only" role="status">
              Checking for an unfinished game
            </p>
          )}

          <button
            type="button"
            disabled={!startType || startGame.isPending}
            onClick={() =>
              startType && startGame.mutate({ gameType: startType, difficulty: toApi(difficulty) })
            }
            className={buttonStyles('primary', 'lg', 'mt-6 w-full')}
          >
            {startGame.isPending ? <LoadingSpinner /> : null} Start {selected.name}
          </button>
          {!canStart && (
            <p className="mt-3 text-center text-xs text-slate-500">
              {selected.name} is not playable in the app yet.
            </p>
          )}
        </section>
      </div>
    </Container>
  )
}
